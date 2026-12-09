package com.wuhui.wcl.net

import com.wuhui.wcl.model.VersionInfo
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Mojang 版本清单客户端（从零实现）。
 * 数据源：Mojang 官方 version_manifest。
 */
object MojangVersions {

    private const val MANIFEST_URL =
        "https://launchermeta.mojang.com/mc/game/version_manifest_v2.json"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    /** 拉取全部版本（按清单顺序，新版本在前）。 */
    fun fetchManifest(): List<VersionInfo> {
        val request = Request.Builder().url(MANIFEST_URL).build()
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
