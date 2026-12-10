package com.wuhui.wcl.net

import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * 健壮的下载工具（从零实现）。
 * 多镜像自动回退 + 长超时 + 进度回调，用于下载大文件（JRE 等）。
 */
object DownloadUtil {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(300, TimeUnit.SECONDS)
        .build()

    /** 镜像列表：依次尝试，前一个失败则用下一个。 */
    private val mirrors = listOf(
        { u: String -> u },
        { u: String -> "https://ghfast.top/$u" },
        { u: String -> "https://gh-proxy.com/$u" },
        { u: String -> "https://gh.llkk.cc/$u" },
    )

    /**
     * 下载文件。onProgress 回调 (已下载字节, 总字节，-1 表示未知)。
     */
    fun download(
        url: String,
        dest: File,
        onProgress: (Long, Long) -> Unit = { _, _ -> },
    ) {
        var lastError: Exception? = null
        for ((i, mirror) in mirrors.withIndex()) {
            try {
                downloadOne(mirror(url), dest, onProgress)
                return
            } catch (e: Exception) {
                lastError = e
                // 删除可能不完整的文件
                dest.delete()
            }
        }
        throw lastError ?: java.io.IOException("所有下载源均失败")
    }

    private fun downloadOne(url: String, dest: File, onProgress: (Long, Long) -> Unit) {
        dest.parentFile?.mkdirs()
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "WuhuiCraftLauncher/0.1.0")
            .build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) throw java.io.IOException("HTTP ${resp.code}")
            val total = resp.body?.contentLength() ?: -1L
            val input = resp.body?.byteStream() ?: throw java.io.IOException("空响应体")
            input.use { ins ->
                dest.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    var read = 0L
                    while (true) {
                        val n = ins.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        read += n
                        onProgress(read, total)
                    }
                }
            }
        }
    }
}
