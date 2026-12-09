package com.wuhui.wcl.control

import com.wuhui.wcl.model.ControlButton
import com.wuhui.wcl.model.ControlDirection
import com.wuhui.wcl.model.ControlLayout
import org.json.JSONArray
import org.json.JSONObject

/**
 * FCL 键位文件导入器（从零实现）。
 *
 * 仅解析 FCL 键位 JSON 的数据结构（viewData → buttonList/directionList），
 * 提取按钮位置尺寸与按键映射，转成本项目的 ControlLayout 模型。
 *
 * 坐标说明：
 *  - 尺寸：优先 percentageWidth/Height.size（0~1 相对屏幕比例）；
 *    绝对尺寸按 1000 基准近似归一化。
 *  - 位置：FCL 存的是像素坐标，导入时按横屏 1280×720 基准近似归一化。
 */
object FclControlImporter {

    private const val BASE_W = 1280f
    private const val BASE_H = 720f

    fun import(jsonText: String): ControlLayout {
        val root = JSONObject(jsonText)
        val viewData = root.optJSONObject("viewData") ?: root
        val name = root.optString("name").ifBlank { "导入的键位" }
        return ControlLayout(
            name = name,
            buttons = parseButtons(viewData.optJSONArray("buttonList")),
            directions = parseDirections(viewData.optJSONArray("directionList")),
        )
    }

    private fun parseButtons(arr: JSONArray?): List<ControlButton> {
        if (arr == null) return emptyList()
        val result = mutableListOf<ControlButton>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val base = obj.optJSONObject("baseInfo") ?: JSONObject()
            val press = obj.optJSONObject("event")
                ?.optJSONObject("pressEvent")
            val keys = press?.optJSONArray("outputKeycodes")?.let { codes ->
                (0 until codes.length())
                    .map { codes.optInt(it) }
                    .filter { it != 0 }
            } ?: emptyList()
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

    private fun size(base: JSONObject): Pair<Float, Float> {
        val pw = base.optJSONObject("percentageWidth")
        val ph = base.optJSONObject("percentageHeight")
        val w = pw?.optDouble("size")?.toFloat()
            ?: (base.optInt("absoluteWidth", 50) / 1000f)
        val h = ph?.optDouble("size")?.toFloat()
            ?: (base.optInt("absoluteHeight", 50) / 1000f)
        return w to h
    }

    private fun position(base: JSONObject): Pair<Float, Float> {
        val x = base.optInt("xPosition", 0) / BASE_W
        val y = base.optInt("yPosition", 0) / BASE_H
        return x to y
    }

    private fun firstKeycode(event: JSONObject, key: String): Int {
        val arr = event.optJSONArray(key) ?: return 0
        return if (arr.length() > 0) arr.optInt(0) else 0
    }
}
