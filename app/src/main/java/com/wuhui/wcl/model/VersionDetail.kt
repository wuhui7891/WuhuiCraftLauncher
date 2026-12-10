package com.wuhui.wcl.model

import org.json.JSONObject

/**
 * 版本详情（解析 Mojang 版本 JSON）。
 * 保留下载与启动所需的关键字段。
 */
data class VersionDetail(
    val id: String,
    val mainClass: String,
    val javaMajor: Int,
    val assetIndexId: String,
    val assetIndexUrl: String,
    val clientJarUrl: String,
    val clientJarSize: Long,
    val libraries: List<Library>,
    val gameArgs: List<String>,
    val jvmArgs: List<String>,
    val minecraftArguments: String,
)

/**
 * 依赖库（含平台判断规则）。
 */
data class Library(
    val name: String,
    val artifactUrl: String?,
    val artifactPath: String?,
    val artifactSize: Long,
    val rules: String?,
)

/**
 * 解析版本 JSON。
 */
fun parseVersionDetail(jsonText: String): VersionDetail {
    val json = JSONObject(jsonText)
    val assetIndex = json.optJSONObject("assetIndex") ?: JSONObject()
    val client = json.optJSONObject("downloads")?.optJSONObject("client") ?: JSONObject()

    val libraries = mutableListOf<Library>()
    json.optJSONArray("libraries")?.let { arr ->
        for (i in 0 until arr.length()) {
            val lib = arr.optJSONObject(i) ?: continue
            val artifact = lib.optJSONObject("downloads")?.optJSONObject("artifact")
            val rules = lib.optJSONArray("rules")?.toString()
            if (artifact == null && rules == null) continue
            libraries.add(
                Library(
                    name = lib.optString("name"),
                    artifactUrl = artifact?.optString("url")?.takeIf { it.isNotBlank() },
                    artifactPath = artifact?.optString("path")?.takeIf { it.isNotBlank() },
                    artifactSize = artifact?.optLong("size") ?: 0L,
                    rules = rules,
                )
            )
        }
    }

    val arguments = json.optJSONObject("arguments")
    val gameArgs = arguments?.optJSONArray("game")?.let { arr ->
        (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotEmpty() } }
    } ?: emptyList()
    val jvmArgs = arguments?.optJSONArray("jvm")?.let { arr ->
        (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotEmpty() } }
    } ?: emptyList()

    return VersionDetail(
        id = json.optString("id"),
        mainClass = json.optString("mainClass"),
        javaMajor = json.optJSONObject("javaVersion")?.optInt("majorVersion") ?: 8,
        assetIndexId = assetIndex.optString("id"),
        assetIndexUrl = assetIndex.optString("url"),
        clientJarUrl = client.optString("url"),
        clientJarSize = client.optLong("size"),
        libraries = libraries,
        gameArgs = gameArgs,
        jvmArgs = jvmArgs,
        minecraftArguments = json.optString("minecraftArguments"),
    )
}
