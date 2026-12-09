package com.wuhui.wcl.terracotta

import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor
import net.burningtnt.terracotta.TerracottaAndroidAPI

/**
 * 陶瓦联机的 VpnService（从零实现）。
 * 由 Terracotta native 库触发，建立虚拟局域网隧道。
 */
class TerracottaVpnService : VpnService() {

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            val builder = Builder()
            val request = TerracottaAndroidAPI.getPendingVpnServiceRequest()
            val connection = request.startVpnService(builder)
            currentConnection = connection
        } catch (e: Exception) {
            runCatching {
                TerracottaAndroidAPI.getPendingVpnServiceRequest().reject()
            }
            stopSelf()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        runCatching { currentConnection?.close() }
        currentConnection = null
    }

    companion object {
        @Volatile
        var currentConnection: ParcelFileDescriptor? = null
            private set
    }
}
