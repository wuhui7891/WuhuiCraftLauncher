package com.wuhui.wcl.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.wuhui.wcl.data.SettingsRepository

/**
 * 全局主题状态（可观察），供 WclTheme 读取以即时切换。
 */
object AppState {

    var theme by mutableStateOf(SettingsRepository.Theme.SYSTEM)
}
