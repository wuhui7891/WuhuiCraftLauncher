package com.wuhui.wcl.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 应用内日志中枢（从零实现）。
 * 环形缓冲保留最近日志，供启动日志页展示，定位启动失败原因。
 */
object LogHub {

    private const val MAX_LINES = 400

    private val buffer = ArrayDeque<String>()
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    @Synchronized
    fun log(tag: String, message: String) {
        val line = "[${timeFormat.format(Date())}] [$tag] $message"
        if (buffer.size >= MAX_LINES) buffer.removeFirst()
        buffer.addLast(line)
        println(line)
    }

    @Synchronized
    fun lines(): List<String> = buffer.toList()

    @Synchronized
    fun clear() = buffer.clear()

    @Synchronized
    fun dump(): String = buffer.joinToString("\n")
}
