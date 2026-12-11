package com.wuhui.wcl.model

import org.json.JSONArray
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
            val rulesArr = lib.optJSONArray("rules")
            if (!rulesAllow(rulesArr)) continue
            val artifact = lib.optJSONObject("downloads")?.optJSONObject("artifact")
            val rules = rulesArr?.toString()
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
    val gameArgs = parseArgArray(arguments?.optJSONArray("game"))
    val jvmArgs = parseArgArray(arguments?.optJSONArray("jvm"))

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

/**
 * 解析 arguments 数组。元素可能是：
 *  - 普通字符串
 *  - {"rules":[...],"value":"..."} 对象（value 也可能是字符串数组）
 * 按平台规则过滤后，提取出纯字符串参数。
 */
private fun parseArgArray(arr: JSONArray?): List<String> {
    if (arr == null) return emptyList()
    val out = mutableListOf<String>()
    for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i)
        if (obj != null) {
            if (!rulesAllow(obj.optJSONArray("rules"))) continue
            when (val value = obj.opt("value")) {
                is String -> out.add(value)
                is JSONArray -> {
                    for (j in 0 until value.length()) {
                        value.optString(j).takeIf { it.isNotEmpty() }?.let { out.add(it) }
                    }
                }
            }
        } else {
            arr.optString(i).takeIf { it.isNotEmpty() }?.let { out.add(it) }
        }
    }
    return out
}

/**
 * 评估 Mojang 平台规则：本应用运行在 Android（按 Linux 处理，ARM 架构）。
 * 无规则 = 适用；有规则时初始不适用，最后一条匹配的规则决定结果。
 */
private fun rulesAllow(rules: JSONArray?): Boolean {
    if (rules == null || rules.length() == 0) return true
    var allowed = false
    for (i in 0 until rules.length()) {
        val rule = rules.optJSONObject(i) ?: continue
        if (osApplies(rule.optJSONObject("os"))) {
            allowed = rule.optString("action") == "allow"
        }
    }
    return allowed
}

/** 判断规则的 os 条件是否匹配当前 Android 设备。 */
private fun osApplies(os: JSONObject?): Boolean {
    if (os == null) return true
    val name = os.optString("name").lowercase()
    if (name.isNotBlank() && name != "linux" && name != "android") return false
    val arch = os.optString("arch").lowercase()
    if (arch.isNotBlank() && arch in setOf("x86", "x86_64", "ppc64", "ppc64le")) return false
    return true
}
