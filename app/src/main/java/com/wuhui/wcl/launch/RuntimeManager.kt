package com.wuhui.wcl.launch

import android.content.Context
import java.io.File

/**
 * 运行时管理器（从零实现）。
 * 管理 JRE 运行时（ARM Java）的安装与路径。
 * JRE 为复用基础设施（PojavLauncher 编译的 ARM OpenJDK），
 * 安装到 app 私有目录下的 runtime 目录。
 */
object RuntimeManager {

    fun runtimeDir(context: Context): File = File(context.filesDir, "runtime")

    fun jreDir(context: Context, major: Int): File = File(runtimeDir(context), "jre$major")

    fun javaBin(context: Context, major: Int): File = File(jreDir(context, major), "bin/java")

    /** JRE 是否已安装（对应大版本的 java 可执行存在）。 */
    fun isJreInstalled(context: Context, major: Int): Boolean =
        javaBin(context, major).exists()

    /**
     * 根据版本所需 Java 大版本，返回可用的 java 可执行路径；
     * 未安装返回 null。
     */
    fun resolveJava(context: Context, javaMajor: Int): String? {
        if (isJreInstalled(context, javaMajor)) {
            return javaBin(context, javaMajor).absolutePath
        }
        // 回退：任一大版本 JRE 都可用（8/17/21/25 向下兼容不足，仅做占位）
        listOf(javaMajor, 21, 17, 8).forEach { v ->
            if (isJreInstalled(context, v)) {
                return javaBin(context, v).absolutePath
            }
        }
        return null
    }
}
