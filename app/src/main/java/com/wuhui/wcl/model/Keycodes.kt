package com.wuhui.wcl.model

/**
 * Linux input keycode 与可读名称的映射（与 FCL 键位同体系）。
 * 只收录游戏常用键，未知按键回退为「键 N」。
 */
object Keycodes {

    private val names = mapOf(
        1 to "Esc", 14 to "退格", 15 to "Tab", 28 to "回车", 29 to "Ctrl",
        42 to "Shift", 56 to "Alt", 57 to "空格", 58 to "Caps",
        59 to "F1", 60 to "F2", 61 to "F3", 62 to "F4", 63 to "F5", 64 to "F6",
        65 to "F7", 66 to "F8", 67 to "F9", 68 to "F10", 87 to "F11", 88 to "F12",
        2 to "1", 3 to "2", 4 to "3", 5 to "4", 6 to "5",
        7 to "6", 8 to "7", 9 to "8", 10 to "9", 11 to "0",
        16 to "Q", 17 to "W", 18 to "E", 19 to "R", 20 to "T", 21 to "Y",
        22 to "U", 23 to "I", 24 to "O", 25 to "P",
        30 to "A", 31 to "S", 32 to "D", 33 to "F", 34 to "G", 35 to "H",
        36 to "J", 37 to "K", 38 to "L",
        44 to "Z", 45 to "X", 46 to "C", 47 to "V", 48 to "B", 49 to "N", 50 to "M",
        103 to "↑", 108 to "↓", 105 to "←", 106 to "→",
        272 to "鼠标左", 273 to "鼠标右",
    )

    fun name(code: Int): String = names[code] ?: "键$code"
}
