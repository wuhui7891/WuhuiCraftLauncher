package com.wuhui.wcl.model

/**
 * 键位布局（原创模型）。
 * 坐标统一用归一化 0~1（相对屏幕宽/高），渲染时再换算像素。
 */
data class ControlLayout(
    val name: String,
    val buttons: List<ControlButton>,
    val directions: List<ControlDirection>,
)

/**
 * 按键按钮：一块可触摸区域，按下触发若干游戏按键。
 * keys 存 Linux input keycode（与 FCL 同体系）。
 */
data class ControlButton(
    val id: String,
    val label: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val keys: List<Int>,
)

/**
 * 方向键（摇杆）：四向移动映射。
 */
data class ControlDirection(
    val id: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val up: Int,
    val down: Int,
    val left: Int,
    val right: Int,
)
