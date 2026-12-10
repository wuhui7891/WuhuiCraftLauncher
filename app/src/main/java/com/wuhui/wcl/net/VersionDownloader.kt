package com.wuhui.wcl.net

import com.wuhui.wcl.model.parseVersionDetail
import com.wuhui.wcl.model.VersionInfo
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * Minecraft 版本下载器（从零实现）。
 * 下载版本 JSON、资源索引、资源文件、主 jar 与依赖库到游戏目录。
 * 统一走 BMCLAPI 镜像。
 */
object VersionDownloader {

    private const val USER_AGENT = "WuhuiCraftLauncher/0.1.0"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private data class AssetObject(val hash: String, val size: Long)

    /**
     * 下载一个版本。回调 (已完成, 总数, 阶段描述)。
     * 在调用线程执行（建议放 IO 线程）。
     */
    fun downloadVersion(
        version: VersionInfo,
        gameDir: File,
        onProgress: (Int, Int, String) -> Unit,
    ) {
        // 1. 版本 JSON
        onProgress(0, 1, "下载版本信息")
        val versionJson = getText(Mirror.map(version.url))
        val detail = parseVersionDetail(versionJson)
        val versionDir = File(gameDir, "versions/${detail.id}").apply { mkdirs() }
        File(versionDir, "${detail.id}.json").writeText(versionJson)

        // 2. 资源索引
        val indexText = getText(Mirror.map(detail.assetIndexUrl))
        val indexDir = File(gameDir, "assets/indexes").apply { mkdirs() }
        File(indexDir, "${detail.assetIndexId}.json").writeText(indexText)
        val objects = parseAssetIndex(indexText)

        // 3. 资源文件
        val objectDir = File(gameDir, "assets/objects")
        val total = objects.size
        val done = AtomicInteger(0)
        val lock = Object()
        objects.values.toList().chunked(8).forEach { chunk ->
            val threads = chunk.map { obj ->
                Thread {
                    try {
                        val dest = File(objectDir, "${obj.hash.substring(0, 2)}/${obj.hash}")
                        if (!dest.exists() || dest.length() != obj.size) {
                            download(Mirror.assetUrl(obj.hash), dest)
                        }
                    } catch (e: Exception) {
                        // 单个资源失败不中断整体
                    } finally {
                        val d = done.incrementAndGet()
                        if (d % 20 == 0 || d == total) {
                            synchronized(lock) { onProgress(d, total, "下载资源") }
                        }
                    }
                }
            }
            threads.forEach { it.start() }
            threads.forEach { it.join() }
        }

        // 4. 主 jar
        onProgress(total, total + 1, "下载主程序")
        val jar = File(versionDir, "${detail.id}.jar")
        if (!jar.exists() || jar.length() != detail.clientJarSize) {
            download(Mirror.map(detail.clientJarUrl), jar)
        }

        // 5. 依赖库
        val libs = detail.libraries.filter { it.artifactUrl != null && it.artifactPath != null }
        var libDone = 0
        for (lib in libs) {
            val dest = File(gameDir, "libraries/${lib.artifactPath}")
            if (!dest.exists() || dest.length() != lib.artifactSize) {
                runCatching { download(Mirror.map(lib.artifactUrl!!), dest) }
            }
            libDone++
            if (libDone % 5 == 0 || libDone == libs.size) {
                onProgress(libDone, libs.size, "下载依赖库")
            }
        }

        onProgress(1, 1, "完成")
    }

    private fun parseAssetIndex(text: String): Map<String, AssetObject> {
        val json = JSONObject(text)
        val objects = json.optJSONObject("objects") ?: return emptyMap()
        val result = mutableMapOf<String, AssetObject>()
        objects.keys().forEach { key ->
            val obj = objects.optJSONObject(key) ?: return@forEach
            result[key] = AssetObject(
                hash = obj.optString("hash"),
                size = obj.optLong("size"),
            )
        }
        return result
    }

    private fun getText(url: String): String {
        val request = Request.Builder().url(url).header("User-Agent", USER_AGENT).build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) throw java.io.IOException("下载失败 HTTP ${resp.code}")
            return resp.body?.string() ?: ""
        }
    }

    private fun download(url: String, dest: File) {
        dest.parentFile?.mkdirs()
        val request = Request.Builder().url(url).header("User-Agent", USER_AGENT).build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) throw java.io.IOException("下载失败 HTTP ${resp.code}")
            resp.body?.byteStream()?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            }
        }
    }
}
