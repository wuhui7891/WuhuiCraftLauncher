package com.wuhui.wcl.util

import org.json.JSONObject
import java.io.File
import java.util.zip.ZipFile

/**
 * 模组/资源包元数据扫描器（从零实现）。
 *
 * 「点进去自动检查装了什么」：
 * 打开 jar/zip，读取其中的元数据文件，得到真实的名称、版本、描述、作者，
 * 而不是只显示文件名。
 *
 * 支持的元数据：
 *  - Fabric：  fabric.mod.json
 *  - Quilt：   quilt.mod.json
 *  - Forge：   META-INF/mods.toml
 *  - NeoForge：META-INF/neoforge.mods.toml
 *  - 旧 Forge：mcmod.info
 *  - 资源包/光影：pack.mcmeta
 */
object ContentScanner {

    data class ContentInfo(
        val fileName: String,
        val displayName: String,
        val version: String,
        val description: String,
        val authors: String,
        val loader: String,
        val fileSize: Long,
        val filePath: String,
        val iconPath: String? = null,
        val error: String? = null,
    )

    /** 扫描目录下所有 .jar/.zip 并解析元数据。 */
    fun scan(dir: File): List<ContentInfo> {
        if (!dir.isDirectory) return emptyList()
        return dir.listFiles()
            ?.filter { it.isFile && (it.name.endsWith(".jar") || it.name.endsWith(".zip")) }
            ?.map { parse(it) }
            ?.sortedBy { it.displayName.lowercase() }
            ?: emptyList()
    }

    private fun parse(file: File): ContentInfo {
        val base = ContentInfo(
            fileName = file.name,
            displayName = file.nameWithoutExtension,
            version = "",
            description = "",
            authors = "",
            loader = "",
            fileSize = file.length(),
            filePath = file.absolutePath,
        )
        return try {
            ZipFile(file).use { zip ->
                when {
                    zip.getEntry("fabric.mod.json") != null -> parseFabric(zip, base, "Fabric")
                    zip.getEntry("quilt.mod.json") != null -> parseQuilt(zip, base)
                    zip.getEntry("META-INF/neoforge.mods.toml") != null ->
                        parseToml(zip, base, "META-INF/neoforge.mods.toml", "NeoForge")
                    zip.getEntry("META-INF/mods.toml") != null ->
                        parseToml(zip, base, "META-INF/mods.toml", "Forge")
                    zip.getEntry("mcmod.info") != null -> parseMcmod(zip, base)
                    zip.getEntry("pack.mcmeta") != null -> parsePackMeta(zip, base)
                    else -> base.copy(loader = "未知")
                }
            }
        } catch (e: Exception) {
            base.copy(error = e.message ?: "读取失败")
        }
    }

    /** Fabric / Quilt 的 fabric.mod.json。 */
    private fun parseFabric(zip: ZipFile, base: ContentInfo, loader: String): ContentInfo {
        val text = zip.getInputStream(zip.getEntry("fabric.mod.json")!!)
            .bufferedReader().use { it.readText() }
        val json = JSONObject(text)
        val authors = json.optJSONArray("authors")?.let { arr ->
            (0 until arr.length()).mapNotNull { i ->
                when (val a = arr.opt(i)) {
                    is String -> a
                    is JSONObject -> a.optString("name").takeIf { it.isNotBlank() }
                    else -> null
                }
            }.joinToString(", ")
        } ?: ""
        val icon = json.opt("icon").let { ic ->
            when (ic) {
                is String -> ic
                is JSONObject -> ic.keys().asSequence().firstOrNull()
                else -> null
            }
        }
        return base.copy(
            displayName = json.optString("name").ifBlank { base.displayName },
            version = json.optString("version"),
            description = json.optString("description"),
            authors = authors,
            loader = loader,
            iconPath = icon,
        )
    }

    private fun parseQuilt(zip: ZipFile, base: ContentInfo): ContentInfo {
        val text = zip.getInputStream(zip.getEntry("quilt.mod.json")!!)
            .bufferedReader().use { it.readText() }
        val json = JSONObject(text)
        val meta = json.optJSONObject("quilt_loader")?.optJSONObject("metadata") ?: JSONObject()
        return base.copy(
            displayName = meta.optString("name").ifBlank { base.displayName },
            version = json.optJSONObject("quilt_loader")?.optString("version") ?: "",
            description = meta.optString("description"),
            loader = "Quilt",
        )
    }

    /** Forge/NeoForge 的 mods.toml：提取第一个 [[mods]] 块的 modId/version/displayName/description。 */
    private fun parseToml(zip: ZipFile, base: ContentInfo, entry: String, loader: String): ContentInfo {
        val text = zip.getInputStream(zip.getEntry(entry)!!)
            .bufferedReader().use { it.readText() }
        var displayName = ""
        var version = ""
        var description = ""
        var authors = ""
        var inMods = false
        text.lines().forEach { raw ->
            val line = raw.trim()
            when {
                line.startsWith("[[mods]]") -> inMods = true
                line.startsWith("[[") && inMods && !line.startsWith("[[mods]]") -> inMods = false
                inMods && line.startsWith("modId") ->
                    if (displayName.isBlank()) displayName = valueOf(line)
                inMods && line.startsWith("displayName") ->
                    displayName = valueOf(line).ifBlank { displayName }
                inMods && line.startsWith("version") && !line.startsWith("versionRange") ->
                    if (version.isBlank()) version = valueOf(line)
                inMods && line.startsWith("description") ->
                    if (description.isBlank()) description = valueOf(line)
                inMods && (line.startsWith("authors") || line.startsWith("authorList")) ->
                    if (authors.isBlank()) authors = valueOf(line)
            }
        }
        return base.copy(
            displayName = displayName.ifBlank { base.displayName },
            version = version.replace("\${file.jarVersion}", ""),
            description = description,
            authors = authors,
            loader = loader,
        )
    }

    private fun valueOf(line: String): String =
        line.substringAfter("=", "").trim().trim('"', '\'')

    /** 旧版 Forge 的 mcmod.info（JSON 数组）。 */
    private fun parseMcmod(zip: ZipFile, base: ContentInfo): ContentInfo {
        val text = zip.getInputStream(zip.getEntry("mcmod.info")!!)
            .bufferedReader().use { it.readText() }
        val start = text.indexOf('[')
        if (start < 0) return base.copy(loader = "Forge")
        val first = org.json.JSONArray(text.substring(start)).optJSONObject(0)
            ?: return base.copy(loader = "Forge")

        // authorList 可能是字符串或数组
        val authors = when (val raw = first.opt("authorList")) {
            is String -> raw
            is org.json.JSONArray -> (0 until raw.length())
                .mapNotNull { raw.optString(it).takeIf { s -> s.isNotBlank() } }
                .joinToString(", ")
            else -> ""
        }

        return base.copy(
            displayName = first.optString("name").ifBlank { base.displayName },
            version = first.optString("version"),
            description = first.optString("description"),
            authors = authors,
            loader = "Forge",
        )
    }

    /** 资源包/光影的 pack.mcmeta。 */
    private fun parsePackMeta(zip: ZipFile, base: ContentInfo): ContentInfo {
        val text = zip.getInputStream(zip.getEntry("pack.mcmeta")!!)
            .bufferedReader().use { it.readText() }
        val pack = JSONObject(text).optJSONObject("pack") ?: JSONObject()
        return base.copy(
            description = pack.optString("description"),
            version = pack.opt("pack_format")?.toString() ?: "",
            loader = "资源包/光影",
        )
    }
}
