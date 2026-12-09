package com.wuhui.wcl.util

import java.net.Inet4Address
import java.net.NetworkInterface

/**
 * 网络工具（从零实现）。
 */
object NetworkUtils {

    /**
     * 获取本机局域网 IPv4 地址（用于 Minecraft 局域网联机）。
     */
    fun localIPv4(): String? {
        return try {
            NetworkInterface.getNetworkInterfaces()?.toList()
                ?.flatMap { it.inetAddresses.toList() }
                ?.firstOrNull {
                    it is Inet4Address && !it.isLoopbackAddress && it.isSiteLocalAddress
                }
                ?.hostAddress
        } catch (e: Exception) {
            null
        }
    }
}
