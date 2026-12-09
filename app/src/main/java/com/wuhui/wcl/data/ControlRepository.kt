package com.wuhui.wcl.data

import android.content.Context
import com.wuhui.wcl.model.ControlButton
import com.wuhui.wcl.model.ControlDirection
import com.wuhui.wcl.model.ControlLayout
import org.json.JSONArray
import org.json.JSONObject

/**
 * 键位布局本地存储（从零实现，JSON 持久化到 SharedPreferences）。
 */
object ControlRepository {

    private const val PREFS = "wcl_control"
    private const val KEY_LAYOUT = "layout"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(context: Context): ControlLayout? {
        val raw = prefs(context).getString(KEY_LAYOUT, null) ?: return null
        return try {
            fromJson(JSONObject(raw))
        } catch (e: Exception) {
            null
        }
    }

    fun save(context: Context, layout: ControlLayout) {
        prefs(context).edit().putString(KEY_LAYOUT, toJson(layout).toString()).apply()
    }

    fun clear(context: Context) {
        prefs(context).edit().remove(KEY_LAYOUT).apply()
    }

    private fun toJson(layout: ControlLayout): JSONObject {
        val buttons = JSONArray()
        layout.buttons.forEach { b ->
            buttons.put(
                JSONObject()
                    .put("id", b.id)
                    .put("label", b.label)
                    .put("x", b.x.toDouble())
                    .put("y", b.y.toDouble())
                    .put("width", b.width.toDouble())
                    .put("height", b.height.toDouble())
                    .put("keys", JSONArray(b.keys))
            )
        }
        val directions = JSONArray()
        layout.directions.forEach { d ->
            directions.put(
                JSONObject()
                    .put("id", d.id)
                    .put("x", d.x.toDouble())
                    .put("y", d.y.toDouble())
                    .put("width", d.width.toDouble())
                    .put("height", d.height.toDouble())
                    .put("up", d.up)
                    .put("down", d.down)
                    .put("left", d.left)
                    .put("right", d.right)
            )
        }
        return JSONObject()
            .put("name", layout.name)
            .put("buttons", buttons)
            .put("directions", directions)
    }

    private fun fromJson(obj: JSONObject): ControlLayout {
        val buttons = mutableListOf<ControlButton>()
        obj.optJSONArray("buttons")?.let { arr ->
            for (i in 0 until arr.length()) {
                val b = arr.optJSONObject(i) ?: continue
                val keys = mutableListOf<Int>()
                b.optJSONArray("keys")?.let { ka ->
                    for (j in 0 until ka.length()) keys.add(ka.optInt(j))
                }
                buttons.add(
                    ControlButton(
                        id = b.optString("id"),
                        label = b.optString("label"),
                        x = b.optDouble("x").toFloat(),
                        y = b.optDouble("y").toFloat(),
                        width = b.optDouble("width").toFloat(),
                        height = b.optDouble("height").toFloat(),
                        keys = keys,
                    )
                )
            }
        }
        val directions = mutableListOf<ControlDirection>()
        obj.optJSONArray("directions")?.let { arr ->
            for (i in 0 until arr.length()) {
                val d = arr.optJSONObject(i) ?: continue
                directions.add(
                    ControlDirection(
                        id = d.optString("id"),
                        x = d.optDouble("x").toFloat(),
                        y = d.optDouble("y").toFloat(),
                        width = d.optDouble("width").toFloat(),
                        height = d.optDouble("height").toFloat(),
                        up = d.optInt("up"),
                        down = d.optInt("down"),
                        left = d.optInt("left"),
                        right = d.optInt("right"),
                    )
                )
            }
        }
        return ControlLayout(
            name = obj.optString("name"),
            buttons = buttons,
            directions = directions,
        )
    }
}
