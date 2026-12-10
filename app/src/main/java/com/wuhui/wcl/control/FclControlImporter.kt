package com.wuhui.wcl.control

import com.wuhui.wcl.model.ControlButton
import com.wuhui.wcl.model.ControlDirection
import com.wuhui.wcl.model.ControlLayout
import org.json.JSONArray
import org.json.JSONObject

/**
 * FCL 键位文件导入器（从零实现）。
 *
 * FCL 键位导出格式（controller 格式）：
 * 顶层含 buttonStyles / directionStyles / viewGroups[]，
 * 每个 viewGroup 内有 viewData.buttonList / viewData.directionList。
 *
 * 坐标与尺寸均为千分比（0~1000），导入时除以 1000 归一化为 0~1。
 * 仅导入有按键映射的按钮（无 outputKeycodes 的纯 UI 控件忽略）。
 */
object FclControlImporter {

    fun import(jsonText: String): ControlLayout {
        val root = JSONObject(jsonText)
        val name = root.optString("name").ifBlank { "导入的键位" }

        val buttons = mutableListOf<ControlButton>()
        val directions = mutableListOf<ControlDirection>()

        // 遍历 viewGroups
        root.optJSONArray("viewGroups")?.let { groups ->
            for (gi in 0 until groups.length()) {
                val viewData = groups.optJSONObject(gi)?.optJSONObject("viewData") ?: continue
                buttons += parseButtons(viewData.optJSONArray("buttonList"))
                directions += parseDirections(viewData.optJSONArray("directionList"))
            }
        }

        // 兼容单组旧格式：顶层直接是 viewData
        if (buttons.isEmpty() && directions.isEmpty()) {
            val viewData = root.optJSONObject("viewData") ?: root
            buttons += parseButtons(viewData.optJSONArray("buttonList"))
            directions += parseDirections(viewData.optJSONArray("directionList"))
        }

        return ControlLayout(name = name, buttons = buttons, directions = directions)
    }

    private fun parseButtons(arr: JSONArray?): List<ControlButton> {
        if (arr == null) return emptyList()
        val result = mutableListOf<ControlButton>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val base = obj.optJSONObject("baseInfo") ?: JSONObject()
            val event = obj.optJSONObject("event") ?: JSONObject()

            // 优先 pressEvent，否则取首个有按键的事件
            val keys = eventKeycodes(event.optJSONObject("pressEvent"))
                .ifEmpty { eventKeycodes(event.optJSONObject("longPressEvent")) }
                .ifEmpty { eventKeycodes(event.optJSONObject("clickEvent")) }
                .ifEmpty { eventKeycodes(event.optJSONObject("doubleClickEvent")) }
            if (keys.isEmpty()) continue

            val (w, h) = size(base)
            val (x, y) = position(base)
            result.add(
                ControlButton(
                    id = obj.optString("id"),
                    label = obj.optString("text"),
                    x = x, y = y, width = w, height = h,
                    keys = keys,
                )
            )
        }
        return result
    }

    private fun parseDirections(arr: JSONArray?): List<ControlDirection> {
        if (arr == null) return emptyList()
        val result = mutableListOf<ControlDirection>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val base = obj.optJSONObject("baseInfo") ?: JSONObject()
            val event = obj.optJSONObject("event") ?: JSONObject()
            val up = firstKeycode(event, "upKeycode")
            val down = firstKeycode(event, "downKeycode")
            val left = firstKeycode(event, "leftKeycode")
            val right = firstKeycode(event, "rightKeycode")
            if (up == 0 && down == 0 && left == 0 && right == 0) continue

            val (w, h) = size(base)
            val (x, y) = position(base)
            result.add(
                ControlDirection(
                    id = obj.optString("id"),
                    x = x, y = y, width = w, height = h,
                    up = up, down = down, left = left, right = right,
                )
            )
        }
        return result
    }

    private fun eventKeycodes(event: JSONObject?): List<Int> {
        val arr = event?.optJSONArray("outputKeycodes") ?: return emptyList()
        return (0 until arr.length()).map { arr.optInt(it) }.filter { it != 0 }
    }

    private fun size(base: JSONObject): Pair<Float, Float> {
        val pw = base.optJSONObject("percentageWidth")
        val ph = base.optJSONObject("percentageHeight")
        val w = (pw?.optDouble("size") ?: 0.0).toFloat() / 1000f
        val h = (ph?.optDouble("size") ?: 0.0).toFloat() / 1000f
        return w to h
    }

    private fun position(base: JSONObject): Pair<Float, Float> {
        val x = base.optInt("xPosition", 0) / 1000f
        val y = base.optInt("yPosition", 0) / 1000f
        return x to y
    }

    private fun firstKeycode(event: JSONObject, key: String): Int {
        val arr = event.optJSONArray(key) ?: return 0
        return if (arr.length() > 0) arr.optInt(0) else 0
    }
}
