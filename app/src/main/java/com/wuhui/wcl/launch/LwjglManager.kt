package com.wuhui.wcl.launch

import android.content.Context
import android.os.Build
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * LWJGL ARM 运行时管理器（从零实现）。
 *
 * Minecraft 依赖 x86 版 LWJGL，Android/ARM 需要 PojavLauncher 编译的
 * ARM 图形栈（gl4es/ANGLE/vgpu）+ patch 过的 LWJGL Java 层。
 * 这里负责下载这些复用基础设施并放置到 natives 目录。
 */
object LwjglManager {

    private const val LWJGL_VER = "3.3.3"
    private const val BASE =
        "https://github.com/FCL-Team/FoldCraftLauncher/raw/main"

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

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

    /** ARM 图形 native 库（相对 BASE 的 FCL/src/main/jniLibs/{abi}）。 */
    private val nativeLibs = listOf(
        "libgl4es_114.so",
        "libEGL_angle.so",
        "libGLESv2_angle.so",
        "libvgpu.so",
        "libvulkan_freedreno.so",
        "libunpack200.so",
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

    /** 下载 LWJGL jar 并覆盖到 maven 路径（替换 x86 版）。 */
    fun installJars(context: Context, libsDir: File, onProgress: (String) -> Unit) {
        val target = File(context.filesDir, "runtime/lwjgl/$LWJGL_VER").apply { mkdirs() }
        for (jar in lwjglJars) {
            val dest = File(target, jar)
            if (dest.exists() && dest.length() > 0) continue
            val url = "$BASE/LWJGL/$LWJGL_VER/libs/$LWJGL_VER/$jar"
            onProgress("下载 $jar")
            runCatching { download(url, dest) }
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
            runCatching { download(url, dest) }
        }
        nativeLibs.forEach { lib ->
            val src = File(target, lib)
            if (src.exists()) src.copyTo(File(nativesDir, lib), overwrite = true)
        }
    }

    private fun download(url: String, dest: File) {
        val urls = listOf(url, "https://ghfast.top/$url")
        var lastError: Exception? = null
        for (u in urls) {
            try {
                val request = Request.Builder()
                    .url(u)
                    .header("User-Agent", "WuhuiCraftLauncher/0.1.0")
                    .build()
                client.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) throw java.io.IOException("HTTP ${resp.code}")
                    resp.body?.byteStream()?.use { input ->
                        dest.outputStream().use { output -> input.copyTo(output) }
                    }
                }
                return
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw lastError ?: java.io.IOException("下载失败")
    }
}
