package com.wuhui.wcl.model

/**
 * Minecraft 官方资讯条目。
 */
data class NewsEntry(
    val id: String,
    val title: String,
    val category: String,
    val date: String,
    val text: String,
    val imageUrl: String?,
    val readMoreLink: String?,
)
