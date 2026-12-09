package com.wuhui.wcl.model

/**
 * Modrinth 项目（模组/资源包/整合包）摘要。
 */
data class ModInfo(
    val projectId: String,
    val slug: String,
    val title: String,
    val description: String,
    val downloads: Long,
    val projectType: String,
)
