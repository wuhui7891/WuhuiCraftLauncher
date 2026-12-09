package com.wuhui.wcl.net

import com.wuhui.wcl.model.NewsEntry
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Mojang 官方资讯源（从零实现）。
 * 数据源与官方启动器一致：launchercontent.mojang.com/news.json
 */
object MojangNews {

    private const val NEWS_URL = "https://launchercontent.mojang.com/news.json"
    private const val IMAGE_BASE = "https://www.minecraft.net"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    fun fetch(): List<NewsEntry> {
        val request = Request.Builder().url(NEWS_URL).build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw java.io.IOException("获取资讯失败 HTTP ${resp.code}")
            }
            val text = resp.body?.string() ?: ""
            return parse(text)
        }
    }

    private fun parse(text: String): List<NewsEntry> {
        val json = JSONObject(text)
        val entries = json.optJSONArray("entries") ?: return emptyList()
        val result = mutableListOf<NewsEntry>()
        for (i in 0 until entries.length()) {
            val e = entries.optJSONObject(i) ?: continue
            val imagePath = e.optJSONObject("newsPageImage")?.optString("url")
                ?: e.optJSONObject("playPageImage")?.optString("url")
            result.add(
                NewsEntry(
                    id = e.optString("id"),
                    title = e.optString("title"),
                    category = e.optString("category"),
                    date = e.optString("date"),
                    text = e.optString("text"),
                    imageUrl = imagePath?.takeIf { it.isNotBlank() }
                        ?.let { if (it.startsWith("http")) it else IMAGE_BASE + it },
                    readMoreLink = e.optString("readMoreLink").takeIf { it.isNotBlank() },
                )
            )
        }
        return result
    }
}
