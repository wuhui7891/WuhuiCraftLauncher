package com.wuhui.wcl.model

/**
 * Minecraft 版本信息（来自 Mojang 版本清单）。
 */
data class VersionInfo(
    val id: String,
    val type: String,
    val url: String,
    val releaseTime: String,
)
