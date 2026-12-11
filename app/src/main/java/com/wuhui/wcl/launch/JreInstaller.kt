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
 * 内置 ARM JRE 8 / 17 / 21 / 25 四套运行时（复用运行时基础设施），
 * 按版本需要的 Java 大版本自动选择，设置页也可手动指定。
 */
object JreInstaller {

    /** 内置支持的 Java 大版本。 */
    val SUPPORTED = listOf(25, 21, 17, 8)

    private const val JRE_BASE =
        "https://github.com/PojavLauncherTeam/android-openjdk-build-multiarch/releases/download"

    /** 目标 JRE 目录（files/runtime/jreXX）。 */
    fun targetDir(context: Context, major: Int): File =
        File(context.filesDir, "runtime/jre$major")

    fun isInstalled(context: Context, major: Int): Boolean {
        val java = File(targetDir(context, major), "bin/java")
        return java.exists() && java.length() > 0
    }

    /** 安装指定大版本的 JRE，返回 java 可执行路径。 */
    fun install(context: Context, major: Int, onProgress: (String) -> Unit): File {
        val target = targetDir(context, major)
        if (isInstalled(context, major)) {
            ensureExecutable(target)
            return File(target, "bin/java")
        }

        LogHub.log("jre", "安装 JRE$major 到 ${target.absolutePath}")
        val tarXz = File(context.cacheDir, "jre$major.tar.xz")

        // 1. 内置 assets 优先（本地、快、不需要网络）
        val assetPath = "runtime/jre/jre$major-arm64.tar.xz"
        val hasAsset = runCatching { context.assets.open(assetPath).use { true } }.getOrDefault(false)
        LogHub.log("jre", "内置 $assetPath 可用=$hasAsset")
        if (hasAsset) {
            onProgress("解压内置 JRE$major…")
            context.assets.open(assetPath).use { input ->
                tarXz.outputStream().use { output -> input.copyTo(output) }
            }
            extractTarXz(tarXz, target)
            tarXz.delete()
            ensureExecutable(target)
            return File(target, "bin/java")
        }

        // 2. 回退网络
        val fileName = jreFileName(major, abi())
        onProgress("下载 JRE$major…")
        DownloadUtil.download("$JRE_BASE/$fileName", tarXz) { done, total ->
            onProgress("下载 JRE$major：${done / 1024 / 1024}MB" +
                if (total > 0) " / ${total / 1024 / 1024}MB" else "")
        }
        onProgress("解压 JRE$major…")
        extractTarXz(tarXz, target)
        tarXz.delete()
        ensureExecutable(target)
        return File(target, "bin/java")
    }

    /** 给 bin 与 lib 下的可执行文件补权限（解压与外部存储不保留权限）。 */
    private fun ensureExecutable(jreDir: File) {
        val bin = File(jreDir, "bin")
        bin.listFiles()?.forEach { f ->
            if (f.isFile && !f.canExecute()) f.setExecutable(true, false)
        }
        File(jreDir, "lib").walkTopDown().forEach { f ->
            if (f.isFile && f.name.endsWith(".so") && !f.canExecute()) f.setExecutable(true, false)
        }
        val java = File(bin, "java")
        LogHub.log("jre", "java 可执行=${java.canExecute()} 大小=${java.length()}")
    }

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

    /** Pojav 发布包命名（网络回退用）。 */
    private fun jreFileName(major: Int, abi: String): String = when (major) {
        25 -> "jre25-${abi}-20250101-release.tar.xz"
        21 -> "jre21-${abi}-20240701-release.tar.xz"
        17 -> "jre17-${abi}-20210825-release.tar.xz"
        8 -> "jre8-${abi}-20200725-release.tar.xz"
        else -> "jre17-${abi}-20210825-release.tar.xz"
    }

    private fun extractTarXz(tarXz: File, destDir: File) {
        destDir.mkdirs()
        XZCompressorInputStream(FileInputStream(tarXz)).use { xz ->
            TarArchiveInputStream(xz).use { tar ->
                var entry = tar.nextTarEntry
                while (entry != null) {
                    // 防止路径穿越
                    val name = entry.name.removePrefix("./")
                    if (name.isNotBlank() && !name.contains("..")) {
                        val out = File(destDir, name)
                        if (entry.isDirectory) {
                            out.mkdirs()
                        } else {
                            out.parentFile?.mkdirs()
                            out.outputStream().use { os -> tar.copyTo(os) }
                            if (name.contains("bin/") || name.endsWith(".so")) {
                                out.setExecutable(true, false)
                            }
                        }
                    }
                    entry = tar.nextTarEntry
                }
            }
        }
    }
}
