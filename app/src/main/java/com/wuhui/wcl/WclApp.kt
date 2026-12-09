package com.wuhui.wcl

import android.app.Application

/**
 * Wuhui Craft Launcher 应用入口。
 * 负责全局初始化（后续：存储目录、运行时探测、日志等）。
 */
class WclApp : Application() {

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        lateinit var instance: WclApp
            private set
    }
}
