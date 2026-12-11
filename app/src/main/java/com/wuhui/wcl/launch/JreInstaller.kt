package com.wuhui.wcl.launch

import android.content.Context
import android.os.Build
import com.wuhui.wcl.net.DownloadUtil
import com.wuhui.wcl.util.LogHub
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.xz.XZCompressorInputStream
import java.io.File
import java.io.FileInputStream

/**
 * JRE 安装器（从零实现）。
 * 优先从 APK 内置 assets 解压 ARM JRE（复用运行时基础设施），
 * 内置缺失时回退网络下载。
 */
object JreInstaller {

    private const val JRE_BASE =
        "https://github.com/PojavLauncherTeam/android-openjdk-build-multiarch/releases/download/jre17-ec28559"

    /** 目标 JRE 目录（files/runtime/jre17）。 */
    fun targetDir(context: Context): File = File(context.filesDir, "runtime/jre17")

    fun isInstalled(context: Context): Boolean {
        val java = File(targetDir(context), "bin/java")
        return java.exists() && java.length() > 0
    }

    fun install(context: Context, onProgress: (String) -> Unit): File {
        val target = targetDir(context)
        if (isInstalled(context)) {
            ensureExecutable(target)
            return target
        }

        LogHub.log("jre", "开始安装 JRE 到 ${target.absolutePath}")
        val tarXz = File(context.cacheDir, "jre17.tar.xz")

        // 1. 优先从内置 assets 解压（本地，快）
        val assetPath = assetPath()
        if (assetPath != null) {
            val hasAsset = runCatching {
                context.assets.open(assetPath).use { true }
            }.getOrDefault(false)
            LogHub.log("jre", "内置资源 $assetPath 可用=$hasAsset")
            if (hasAsset) {
                onProgress("解压内置 JRE…")
                context.assets.open(assetPath).use { input ->
                    tarXz.outputStream().use { output -> input.copyTo(output) }
                }
                extractTarXz(tarXz, target)
                tarXz.delete()
                ensureExecutable(target)
                LogHub.log("jre", "内置 JRE 解压完成，java 存在=${File(target, "bin/java").exists()}")
                return target
            }
        }

        // 2. 回退网络下载（多镜像）
        val fileName = jreFileName(abi())
        onProgress("下载 JRE（${abi()}，约 38MB）…")
        LogHub.log("jre", "内置缺失，回退下载 $fileName")
        DownloadUtil.download(JRE_BASE + "/" + fileName, tarXz) { done, total ->
            val doneMb = done / (1024 * 1024)
            val tip = if (total > 0) {
                "下载 JRE：${doneMb}MB / ${total / (1024 * 1024)}MB"
            } else {
                "下载 JRE：${doneMb}MB"
            }
            onProgress(tip)
        }
        onProgress("解压 JRE…")
        extractTarXz(tarXz, target)
        tarXz.delete()
        ensureExecutable(target)
        LogHub.log("jre", "网络 JRE 解压完成，java 存在=${File(target, "bin/java").exists()}")
        return target
    }

    /** 给 bin 下所有文件与 lib 下 .so 补可执行位（解压与存储不保留权限）。 */
    private fun ensureExecutable(jreDir: File) {
        val bin = File(jreDir, "bin")
        bin.listFiles()?.forEach { f ->
            if (f.isFile && !f.canExecute()) f.setExecutable(true, false)
        }
        val lib = File(jreDir, "lib")
        lib.walkTopDown().forEach { f ->
            if (f.isFile && f.name.endsWith(".so") && !f.canExecute()) {
                f.setExecutable(true, false)
            }
        }
        val java = File(bin, "java")
        LogHub.log("jre", "java 可执行=${java.canExecute()} 大小=${java.length()}")
    }

    private fun abi(): String {
        val abis = Build.SUPPORTED_ABIS.toList()
        return when {
            abis.contains("arm64-v8a") -> "arm64-v8a"
            abis.contains("armeabi-v7a") -> "armeabi-v7a"
            abis.contains("x86_64") -> "x86_64"
            abis.contains("x86") -> "x86"
            else -> "arm64-v8a"
        }
    }

    /** 内置 assets 路径（仅 arm64 内置），其它架构返回 null。 */
    private fun assetPath(): String? = when (abi()) {
        "arm64-v8a" -> "runtime/jre/jre17-arm64.tar.xz"
        else -> null
    }

    private fun jreFileName(abi: String): String = when (abi) {
        "arm64-v8a" -> "jre17-arm64-20210825-release.tar.xz"
        "armeabi-v7a" -> "jre17-arm-20210914-release.tar.xz"
        "x86" -> "jre17-x86-20220225-release.tar.xz"
        "x86_64" -> "jre17-x86_64-20210825-release.tar.xz"
        else -> "jre17-arm64-20210825-release.tar.xz"
    }

    private fun extractTarXz(tarXz: File, destDir: File) {
        destDir.mkdirs()
        XZCompressorInputStream(FileInputStream(tarXz)).use { xz ->
            TarArchiveInputStream(xz).use { tar ->
                var entry = tar.nextTarEntry
                while (entry != null) {
                    val out = File(destDir, entry.name)
                    if (entry.isDirectory) {
                        out.mkdirs()
                    } else {
                        out.parentFile?.mkdirs()
                        out.outputStream().use { os -> tar.copyTo(os) }
                        if (entry.name.contains("bin/")) {
                            out.setExecutable(true, false)
                        }
                    }
                    entry = tar.nextTarEntry
                }
            }
        }
    }
}
