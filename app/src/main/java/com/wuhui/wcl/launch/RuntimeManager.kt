package com.wuhui.wcl.launch

import android.content.Context
import java.io.File

/**
 * 运行时管理器（从零实现）。
 * 按版本 JSON 的 javaVersion.majorVersion 选择对应 JRE；
 * 设置页可手动覆盖（便于某些整合包需要特定 Java）。
 */
object RuntimeManager {

    fun runtimeDir(context: Context): File = File(context.filesDir, "runtime")

    fun jreDir(context: Context, major: Int): File = File(runtimeDir(context), "jre$major")

    fun javaBin(context: Context, major: Int): File = File(jreDir(context, major), "bin/java")

    fun isJreInstalled(context: Context, major: Int): Boolean =
        javaBin(context, major).exists() && javaBin(context, major).length() > 0

    /**
     * 根据版本所需 Java 大版本返回 java 路径；未安装返回 null。
     * 优先精确匹配，其次就近回退（21→25→17）。
     */
    fun resolveJava(context: Context, javaMajor: Int): String? {
        if (isJreInstalled(context, javaMajor)) return javaBin(context, javaMajor).absolutePath
        val fallback = when {
            javaMajor >= 25 -> listOf(25, 21)
            javaMajor >= 21 -> listOf(21, 25)
            javaMajor >= 17 -> listOf(17, 21)
            else -> listOf(8, 17)
        }
        fallback.forEach { v ->
            if (isJreInstalled(context, v)) return javaBin(context, v).absolutePath
        }
        return null
    }

    /** 已安装的 Java 大版本列表。 */
    fun installedMajors(context: Context): List<Int> =
        JreInstaller.SUPPORTED.filter { isJreInstalled(context, it) }
}
