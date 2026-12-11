package com.wuhui.wcl.launch

import android.content.Context
import android.os.Build
import com.wuhui.wcl.net.DownloadUtil
import com.wuhui.wcl.util.LogHub
import java.io.File

/**
 * LWJGL ARM 运行时管理器（从零实现）。
 *
 * Minecraft 依赖 x86 版 LWJGL，Android/ARM 需要 PojavLauncher 编译的
 * ARM 图形栈（gl4es/ANGLE/vgpu）+ patch 过的 LWJGL Java 层。
 * 这里负责下载这些复用基础设施并放置到对应目录。
 */
object LwjglManager {

    private const val LWJGL_VER = "3.3.3"
    private const val BASE =
        "https://github.com/FCL-Team/FoldCraftLauncher/raw/main"

    /** patch 过的 LWJGL Java 层 jar（相对 BASE 的 LWJGL/3.3.3/libs/3.3.3）。 */
    private val lwjglJars = listOf(
        "lwjgl.jar",
        "lwjgl-glfw.jar",
        "lwjgl-opengl.jar",
        "lwjgl-openal.jar",
        "lwjgl-stb.jar",
        "lwjgl-tinyfd.jar",
        "lwjgl-jemalloc.jar",
    )

    /** LWJGL 核心 native 库 + JNA（运行时复制到 natives 目录，供 JVM 加载）。 */
    private val nativeLibs = listOf(
        "liblwjgl.so",
        "liblwjgl_opengl.so",
        "liblwjgl_stb.so",
        "liblwjgl_tinyfd.so",
        "liblwjgl_nanovg.so",
        "liblwjgl_vma.so",
        "libfreetype.so",
        "libshaderc.so",
        "libjnidispatch.so",
    )

    fun abi(): String {
        val abis = Build.SUPPORTED_ABIS.toList()
        return when {
            abis.contains("arm64-v8a") -> "arm64-v8a"
            abis.contains("armeabi-v7a") -> "armeabi-v7a"
            abis.contains("x86_64") -> "x86_64"
            abis.contains("x86") -> "x86"
            else -> "arm64-v8a"
        }
    }

    /** native 库目录（应用私有目录，外部存储是 noexec 无法 dlopen）。 */
    fun nativesDir(context: Context): File =
        File(context.filesDir, "runtime/lwjgl-natives/${abi()}").apply { mkdirs() }

    /** 预下载 LWJGL jar 与 native 库到全局缓存（首次启动引导用，assets 优先）。 */
    fun preload(context: Context, onProgress: (String) -> Unit) {
        val target = File(context.filesDir, "runtime/lwjgl/$LWJGL_VER").apply { mkdirs() }
        for (jar in lwjglJars) {
            val dest = File(target, jar)
            if (dest.exists() && dest.length() > 0) continue
            if (!copyFromAsset(context, "runtime/lwjgl/jar/$jar", dest)) {
                val url = "$BASE/LWJGL/$LWJGL_VER/libs/$LWJGL_VER/$jar"
                onProgress("下载 $jar")
                runCatching { DownloadUtil.download(url, dest) }
            }
        }
        val ntarget = nativesDir(context)
        for (lib in nativeLibs) {
            val dest = File(ntarget, lib)
            if (dest.exists() && dest.length() > 0) continue
            val fromAsset = if (abi() == "arm64-v8a") {
                copyFromAsset(context, "runtime/lwjgl/natives-arm64/$lib", dest)
            } else false
            if (!fromAsset) {
                val url = "$BASE/FCL/src/main/jniLibs/${abi()}/$lib"
                onProgress("下载 $lib")
                runCatching { DownloadUtil.download(url, dest) }
            }
        }
        // 私有目录内 .so 补可执行位，保证 dlopen 成功
        ntarget.listFiles()?.forEach { if (it.isFile && !it.canExecute()) it.setExecutable(true, false) }
        LogHub.log("lwjgl", "native 目录 ${ntarget.absolutePath} 文件数=${ntarget.listFiles()?.size ?: 0}")
    }

    private fun copyFromAsset(context: Context, assetName: String, dest: File): Boolean {
        return runCatching {
            context.assets.open(assetName).use { input ->
                dest.parentFile?.mkdirs()
                dest.outputStream().use { output -> input.copyTo(output) }
            }
            dest.length() > 0
        }.getOrDefault(false)
    }

    /** 下载 LWJGL jar 并覆盖到 maven 路径（替换 x86 版）。 */
    fun installJars(context: Context, libsDir: File, onProgress: (String) -> Unit) {
        val target = File(context.filesDir, "runtime/lwjgl/$LWJGL_VER").apply { mkdirs() }
        for (jar in lwjglJars) {
            val dest = File(target, jar)
            if (dest.exists() && dest.length() > 0) continue
            val url = "$BASE/LWJGL/$LWJGL_VER/libs/$LWJGL_VER/$jar"
            onProgress("下载 $jar")
            runCatching { DownloadUtil.download(url, dest) }
        }
        // 复制到 maven 路径：org/lwjgl/{name}/{version}/{name}-{version}.jar
        lwjglJars.forEach { jar ->
            val src = File(target, jar)
            if (!src.exists()) return@forEach
            val name = jar.removeSuffix(".jar")
            val mavenPath = File(libsDir, "org/lwjgl/$name/$LWJGL_VER/$name-$LWJGL_VER.jar")
            mavenPath.parentFile?.mkdirs()
            src.copyTo(mavenPath, overwrite = true)
        }
    }

    /** 下载 ARM 图形 native 库到 natives 目录。 */
    fun installNatives(context: Context, nativesDir: File, onProgress: (String) -> Unit) {
        val target = File(context.filesDir, "runtime/lwjgl-natives/${abi()}").apply { mkdirs() }
        for (lib in nativeLibs) {
            val dest = File(target, lib)
            if (dest.exists() && dest.length() > 0) continue
            val url = "$BASE/FCL/src/main/jniLibs/${abi()}/$lib"
            onProgress("下载 $lib")
            runCatching { DownloadUtil.download(url, dest) }
        }
        nativeLibs.forEach { lib ->
            val src = File(target, lib)
            if (src.exists()) src.copyTo(File(nativesDir, lib), overwrite = true)
        }
    }
}
