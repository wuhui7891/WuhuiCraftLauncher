package com.wuhui.wcl.launch

/**
 * 渲染器（从零定义的枚举，对应 PojavLauncher 渲染栈）。
 * glName/eglName 用于 -Dorg.lwjgl.opengl.libname / -Dorg.lwjgl.egl.libname。
 */
enum class Renderer(
    val glName: String,
    val eglName: String,
    val label: String,
) {
    MOBILEGLUES("libmobileglues.so", "libmobileglues.so", "MobileGlues（MG，推荐）"),
    NGG4ES("libng_gl4es.so", "libEGL.so", "Krypton Wrapper"),
    GL4ES("libgl4es_114.so", "libEGL.so", "Holy-GL4ES"),
    VGPU("libvgpu.so", "libEGL.so", "VGPU"),
    ZINK("libglxshim.so", "libEGL_mesa.so", "Zink");

    companion object {
        fun fromName(name: String?): Renderer =
            entries.firstOrNull { it.name == name } ?: MOBILEGLUES
    }
}
