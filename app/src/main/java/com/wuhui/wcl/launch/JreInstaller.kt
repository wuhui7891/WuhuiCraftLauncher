package com.wuhui.wcl.launch

import android.content.Context
import android.os.Build
import okhttp3.OkHttpClient
import okhttp3.Request
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.xz.XZCompressorInputStream
import java.io.File
import java.io.FileInputStream
import java.util.concurrent.TimeUnit

/**
 * JRE 安装器（从零实现）。
 * 下载并解压 PojavLauncher 编译的 ARM JRE（复用运行时基础设施）。
 */
object JreInstaller {

    private const val JRE_BASE =
        "https://github.com/PojavLauncherTeam/android-openjdk-build-multiarch/releases/download/jre17-ec28559"

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    /** 目标 JRE 目录（files/runtime/jre17）。 */
    fun targetDir(context: Context): File = File(context.filesDir, "runtime/jre17")

    fun isInstalled(context: Context): Boolean = File(targetDir(context), "bin/java").exists()

    /**
     * 安装 JRE（未安装时）。回调提示进度文本。
     * 返回 JRE 目录，失败抛异常。
     */
    fun install(context: Context, onProgress: (String) -> Unit): File {
        val target = targetDir(context)
        if (isInstalled(context)) return target

        val abi = abi()
        val fileName = jreFileName(abi)
        onProgress("下载 JRE（$abi）…")
        val tarXz = File(context.cacheDir, fileName)
        download(JRE_BASE + "/" + fileName, tarXz)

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

    private fun jreFileName(abi: String): String = when (abi) {
        "arm64-v8a" -> "jre17-arm64-20210825-release.tar.xz"
        "armeabi-v7a" -> "jre17-arm-20210914-release.tar.xz"
        "x86" -> "jre17-x86-20220225-release.tar.xz"
        "x86_64" -> "jre17-x86_64-20210825-release.tar.xz"
        else -> "jre17-arm64-20210825-release.tar.xz"
    }

    private fun download(url: String, dest: File) {
        // 优先直连，失败回退镜像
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
        throw lastError ?: java.io.IOException("下载 JRE 失败")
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
                        // bin 目录下的文件需要可执行权限（尤其 java）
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
