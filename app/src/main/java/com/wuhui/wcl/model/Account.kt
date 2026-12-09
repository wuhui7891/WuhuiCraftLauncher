package com.wuhui.wcl.model

import java.nio.charset.StandardCharsets
import java.util.UUID

/**
 * 账户数据模型。
 * 支持两种登录方式：
 *  - 离线（Offline）：仅凭玩家名，UUID 按 Minecraft 离线规范派生。
 *  - 外置（External）：通过 authlib-injector / Yggdrasil 认证服务器登录。
 */
sealed class Account {
    abstract val type: String
    abstract val name: String
    abstract val uuid: String
    abstract val typeLabel: String

    data class Offline(
        override val name: String,
        override val uuid: String = offlineUuid(name),
    ) : Account() {
        override val type: String = "offline"
        override val typeLabel: String = "离线"
    }

    data class External(
        override val name: String,
        override val uuid: String,
        val server: String,
        val accessToken: String,
        val clientToken: String,
    ) : Account() {
        override val type: String = "external"
        override val typeLabel: String = "外置"
    }
}

/**
 * Minecraft 离线模式 UUID 派生规则：
 * UUID v3 = MD5("OfflinePlayer:" + 玩家名)
 */
fun offlineUuid(name: String): String =
    UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).toByteArray(StandardCharsets.UTF_8))
        .toString()
