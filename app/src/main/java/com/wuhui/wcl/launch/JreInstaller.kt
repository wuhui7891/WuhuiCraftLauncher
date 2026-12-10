package com.wuhui.wcl.launch

import android.content.Context
import android.os.Build
import com.wuhui.wcl.net.DownloadUtil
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

    fun isInstalled(context: Context): Boolean = File(targetDir(context), "bin/java").exists()

    fun install(context: Context, onProgress: (String) -> Unit): File {
        val target = targetDir(context)
        if (isInstalled(context)) return target

        val tarXz = File(context.cacheDir, "jre17.tar.xz")

        // 1. 优先从内置 assets 解压（本地，快）
        val assetPath = assetPath()
        if (assetPath != null) {
            val hasAsset = runCatching {
                context.assets.open(assetPath).use { }.let { true }
            }.getOrDefault(false)
            if (hasAsset) {
                onProgress("解压内置 JRE…")
                context.assets.open(assetPath).use { input ->
                    tarXz.outputStream().use { output -> input.copyTo(output) }
                }
                extractTarXz(tarXz, target)
                tarXz.delete()
                return target
            }
        }

        // 2. 回退网络下载（多镜像）
        val fileName = jreFileName(abi())
        onProgress("下载 JRE（${abi()}，约 38MB）…")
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
        return target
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
