package com.wuhui.wcl.net

import com.wuhui.wcl.model.VersionInfo
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Mojang 版本清单客户端（从零实现）。
 * 走 BMCLAPI 镜像，提升大陆访问速度。
 */
object MojangVersions {

    private const val USER_AGENT = "WuhuiCraftLauncher/0.1.0"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    /** 拉取全部版本（按清单顺序，新版本在前）。 */
    fun fetchManifest(): List<VersionInfo> {
        val request = Request.Builder()
            .url(Mirror.versionManifest())
            .header("User-Agent", USER_AGENT)
            .build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw java.io.IOException("获取版本清单失败 HTTP ${resp.code}")
            }
            val text = resp.body?.string() ?: ""
            return parse(text)
        }
    }

    private fun parse(text: String): List<VersionInfo> {
        val json = JSONObject(text)
        val arr = json.optJSONArray("versions") ?: return emptyList()
        val result = mutableListOf<VersionInfo>()
        for (i in 0 until arr.length()) {
            val v = arr.optJSONObject(i) ?: continue
            result.add(
                VersionInfo(
                    id = v.optString("id"),
                    type = v.optString("type"),
                    url = v.optString("url"),
                    releaseTime = v.optString("releaseTime"),
                )
            )
        }
        return result
    }
}
