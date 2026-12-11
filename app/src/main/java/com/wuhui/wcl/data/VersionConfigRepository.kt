package com.wuhui.wcl.data

import android.content.Context

/**
 * 单个版本的独立配置（从零实现）。
 * 仿主流启动器（FCL/PCL）的「版本设置」：别名、版本隔离、
 * 额外 JVM/游戏参数、自定义 Java 路径。
 * 按版本 id 分文件存储，互不影响。
 */
object VersionConfigRepository {

    private const val PREFS_PREFIX = "wcl_ver_"

    private fun prefs(context: Context, versionId: String) =
        context.getSharedPreferences(PREFS_PREFIX + versionId.hashCode(), Context.MODE_PRIVATE)

    /** 版本别名（显示名），空则用原 id。 */
    fun alias(context: Context, versionId: String): String =
        prefs(context, versionId).getString("alias", "") ?: ""

    fun setAlias(context: Context, versionId: String, alias: String) {
        prefs(context, versionId).edit().putString("alias", alias).apply()
    }

    /** 版本隔离：true=使用 versions/<id> 作为独立游戏目录（存档/模组不混）。 */
    fun isolated(context: Context, versionId: String): Boolean =
        prefs(context, versionId).getBoolean("isolated", false)

    fun setIsolated(context: Context, versionId: String, value: Boolean) {
        prefs(context, versionId).edit().putBoolean("isolated", value).apply()
    }

    /** 额外 JVM 参数（每行一条，启动前插入）。 */
    fun extraJvmArgs(context: Context, versionId: String): String =
        prefs(context, versionId).getString("extra_jvm", "") ?: ""

    fun setExtraJvmArgs(context: Context, versionId: String, value: String) {
        prefs(context, versionId).edit().putString("extra_jvm", value).apply()
    }

    /** 额外游戏参数（每行一条，追加在 ${'$'}gameArgs 后）。 */
    fun extraGameArgs(context: Context, versionId: String): String =
        prefs(context, versionId).getString("extra_game", "") ?: ""

    fun setExtraGameArgs(context: Context, versionId: String, value: String) {
        prefs(context, versionId).edit().putString("extra_game", value).apply()
    }

    /** 版本实际使用的游戏目录（考虑版本隔离）。 */
    fun effectiveGameDir(context: Context, versionId: String): String {
        val base = SettingsRepository.gameDir(context)
        return if (isolated(context, versionId)) "$base/versions/$versionId" else base
    }

    /** 把多行文本拆成参数列表（去空行、去首尾空格）。 */
    fun splitArgs(text: String): List<String> =
        text.lines().map { it.trim() }.filter { it.isNotEmpty() }
}
