package com.wuhui.wcl.net

import com.wuhui.wcl.model.ModInfo
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Modrinth 开放 API 客户端（从零实现）。
 * Modrinth API 无需鉴权，是主流的模组/资源包下载源。
 *
 *  - 搜索：GET /v2/search?query={q}
 *  - 版本：GET /v2/project/{id}/version
 */
object Modrinth {

    private const val BASE = "https://api.modrinth.com/v2"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private const val USER_AGENT = "WuhuiCraftLauncher/0.1 (from-zero launcher)"

    /**
     * 搜索项目。query 为空时返回热门（按下载量排序）。
     */
    fun search(query: String = "", limit: Int = 20): List<ModInfo> {
        val url = if (query.isBlank()) {
            "$BASE/search?limit=$limit&index=downloads"
        } else {
            val q = URLEncoder.encode(query, "UTF-8")
            "$BASE/search?query=$q&limit=$limit&index=relevance"
        }
        val json = getJson(url)
        val hits = json.optJSONArray("hits") ?: return emptyList()
        val result = mutableListOf<ModInfo>()
        for (i in 0 until hits.length()) {
            val h = hits.optJSONObject(i) ?: continue
            result.add(
                ModInfo(
                    projectId = h.optString("project_id"),
                    slug = h.optString("slug"),
                    title = h.optString("title"),
                    description = h.optString("description"),
                    downloads = h.optLong("downloads"),
                    projectType = h.optString("project_type"),
                )
            )
        }
        return result
    }

    /**
     * 取项目最新版本的下载信息。
     * 返回 (下载链接, 文件名)。
     */
    fun latestFile(projectId: String): Pair<String, String>? {
        val arr = getArray("$BASE/project/$projectId/version")
        if (arr.length() == 0) return null
        val version = arr.optJSONObject(0) ?: return null
        val files = version.optJSONArray("files") ?: return null
        for (i in 0 until files.length()) {
            val f = files.optJSONObject(i) ?: continue
            if (f.optBoolean("primary")) {
                return f.optString("url") to f.optString("filename")
            }
        }
        // 无 primary 标记时退回第一个文件
        val first = files.optJSONObject(0) ?: return null
        return first.optString("url") to first.optString("filename")
    }

    /**
     * 下载文件到目标目录，返回落盘文件。
     */
    fun download(url: String, destDir: File, filename: String): File {
        if (!destDir.exists()) destDir.mkdirs()
        val dest = File(destDir, filename)
        val request = Request.Builder().url(url).header("User-Agent", USER_AGENT).build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw java.io.IOException("下载失败 HTTP ${resp.code}")
            }
            val body = resp.body ?: throw java.io.IOException("空响应体")
            body.byteStream().use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            }
        }
        return dest
    }

    private fun getJson(url: String): JSONObject {
        val request = Request.Builder().url(url).header("User-Agent", USER_AGENT).build()
        client.newCall(request).execute().use { resp ->
            val text = resp.body?.string() ?: ""
            if (!resp.isSuccessful) {
                throw java.io.IOException("请求失败 HTTP ${resp.code}")
            }
            return JSONObject(text)
        }
    }

    private fun getArray(url: String): JSONArray {
        val request = Request.Builder().url(url).header("User-Agent", USER_AGENT).build()
        client.newCall(request).execute().use { resp ->
            val text = resp.body?.string() ?: ""
            if (!resp.isSuccessful) {
                throw java.io.IOException("请求失败 HTTP ${resp.code}")
            }
            return JSONArray(text)
        }
    }
}
