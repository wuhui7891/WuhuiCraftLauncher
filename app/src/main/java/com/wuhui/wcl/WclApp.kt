package com.wuhui.wcl

import android.app.Application
import com.wuhui.wcl.data.SettingsRepository
import com.wuhui.wcl.net.Mirror
import com.wuhui.wcl.ui.theme.AppState

/**
 * Wuhui Craft Launcher 应用入口。
 * 负责全局初始化（存储目录、设置加载等）。
 */
class WclApp : Application() {

    override fun onCreate() {
        super.onCreate()
        instance = this
        AppState.theme = SettingsRepository.theme(this)
        Mirror.useMirror = SettingsRepository.useMirror(this)
    }

    companion object {
        lateinit var instance: WclApp
            private set
    }
}
