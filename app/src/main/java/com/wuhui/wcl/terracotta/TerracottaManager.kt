package com.wuhui.wcl.terracotta

import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.Handler
import android.os.Looper
import net.burningtnt.terracotta.TerracottaAndroidAPI

/**
 * 陶瓦联机管理器（从零实现）。
 * 负责初始化 Terracotta 后端、处理 VpnService 授权与启动。
 */
object TerracottaManager {

    @Volatile
    private var initialized = false

    /**
     * 初始化 Terracotta 后端。
     *
     * @param context 应用上下文
     * @param onPrepare 需要用户授权 VPN 时回调（传入授权 Intent，由 UI 发起）
     * @param onReady 已授权或无需授权，直接启动 VpnService
     */
    @Synchronized
    fun init(
        context: Context,
        onPrepare: (Intent) -> Unit,
        onReady: () -> Unit,
    ) {
        if (initialized) return
        val appContext = context.applicationContext
        TerracottaAndroidAPI.initialize(appContext) {
            Handler(Looper.getMainLooper()).post {
                try {
                    val prepareIntent = VpnService.prepare(appContext)
                    if (prepareIntent != null) {
                        onPrepare(prepareIntent)
                    } else {
                        onReady()
                    }
                } catch (e: Exception) {
                    runCatching {
                        TerracottaAndroidAPI.getPendingVpnServiceRequest().reject()
                    }
                }
            }
        }
        initialized = true
    }

    fun startVpnService(context: Context) {
        context.startService(Intent(context, TerracottaVpnService::class.java))
    }

    fun state(): String = TerracottaAndroidAPI.getState()

    /** 房主创建房间（等待客人加入）。 */
    fun createRoom(player: String?) {
        TerracottaAndroidAPI.setScanning(null, player, null)
    }

    /** 加入方用邀请码加入房间。 */
    fun joinRoom(code: String, player: String?) {
        TerracottaAndroidAPI.setGuesting(code, player, null)
    }

    fun parseRoomCode(room: String): TerracottaAndroidAPI.RoomType? =
        TerracottaAndroidAPI.parseRoomCode(room)
}
