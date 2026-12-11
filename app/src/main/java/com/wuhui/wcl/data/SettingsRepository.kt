package com.wuhui.wcl.data

import android.content.Context
import android.os.Environment
import com.wuhui.wcl.launch.Renderer

/**
 * 启动器全局设置存储（从零实现，SharedPreferences 持久化）。
 * 参考主流启动器的设置项：主题、内存、游戏目录等。
 */
object SettingsRepository {

    enum class Theme { SYSTEM, LIGHT, DARK }

    private const val PREFS = "wcl_settings"
    private const val KEY_THEME = "theme"
    private const val KEY_MEMORY = "memory_mb"
    private const val KEY_GAME_DIR = "game_dir"
    private const val KEY_SELECTED_VERSION = "selected_version"
    private const val KEY_DOWNLOAD_SOURCE = "download_source"
    private const val KEY_RENDERER = "renderer"
    private const val KEY_JAVA_MAJOR = "java_major"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun theme(context: Context): Theme {
        val raw = prefs(context).getString(KEY_THEME, null) ?: return Theme.SYSTEM
        return runCatching { Theme.valueOf(raw) }.getOrDefault(Theme.SYSTEM)
    }

    fun setTheme(context: Context, theme: Theme) {
        prefs(context).edit().putString(KEY_THEME, theme.name).apply()
    }

    /** JVM 内存分配（MB），默认 2048。 */
    fun memoryMb(context: Context): Int =
        prefs(context).getInt(KEY_MEMORY, 2048)

    fun setMemoryMb(context: Context, mb: Int) {
        prefs(context).edit().putInt(KEY_MEMORY, mb).apply()
    }

    /** 游戏数据目录，默认外部存储 games/.minecraft（文件管理器可见）。 */
    fun gameDir(context: Context): String {
        val custom = prefs(context).getString(KEY_GAME_DIR, null)
        return custom ?: Environment.getExternalStorageDirectory()
            .absolutePath + "/games/.minecraft"
    }

    fun setGameDir(context: Context, path: String) {
        prefs(context).edit().putString(KEY_GAME_DIR, path).apply()
    }

    /** 当前选中的游戏版本 id。 */
    fun selectedVersion(context: Context): String? =
        prefs(context).getString(KEY_SELECTED_VERSION, null)

    fun setSelectedVersion(context: Context, versionId: String) {
        prefs(context).edit().putString(KEY_SELECTED_VERSION, versionId).apply()
    }

    /** 是否使用镜像下载源（true=BMCLAPI 镜像，false=Mojang 官方源）。 */
    fun useMirror(context: Context): Boolean =
        prefs(context).getBoolean(KEY_DOWNLOAD_SOURCE, true)

    fun setUseMirror(context: Context, useMirror: Boolean) {
        prefs(context).edit().putBoolean(KEY_DOWNLOAD_SOURCE, useMirror).apply()
    }

    /** 当前选择的渲染器。 */
    fun renderer(context: Context): Renderer =
        Renderer.fromName(prefs(context).getString(KEY_RENDERER, null))

    fun setRenderer(context: Context, renderer: Renderer) {
        prefs(context).edit().putString(KEY_RENDERER, renderer.name).apply()
    }

    /**
     * 手动指定的 Java 大版本；0 表示「自动」（按版本 JSON 的 javaVersion 决定）。
     */
    fun javaMajor(context: Context): Int = prefs(context).getInt(KEY_JAVA_MAJOR, 0)

    fun setJavaMajor(context: Context, major: Int) {
        prefs(context).edit().putInt(KEY_JAVA_MAJOR, major).apply()
    }
}
