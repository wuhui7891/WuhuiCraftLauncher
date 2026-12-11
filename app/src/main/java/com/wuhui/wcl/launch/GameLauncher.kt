package com.wuhui.wcl.launch

import android.content.Context
import com.wuhui.wcl.model.Account
import com.wuhui.wcl.model.VersionDetail
import com.wuhui.wcl.util.LogHub
import java.io.File

/**
 * 游戏启动器（从零实现）。
 * 组装启动命令并用 ProcessBuilder 拉起 JVM 游戏进程。
 *
 * 关键点：Android 上直接 exec 私有目录的 java 时，动态链接器找不到系统库
 * （报 library "libc.so" not found），必须把 /system/lib64 等加入 LD_LIBRARY_PATH。
 */
object GameLauncher {

    fun launch(
        context: Context,
        detail: VersionDetail,
        account: Account,
        gameDir: String,
        memoryMb: Int,
        jreBinDir: String,
        renderer: Renderer,
        nativesDir: String,
        nativeLibDir: String,
        extraJvmArgs: List<String> = emptyList(),
        extraGameArgs: List<String> = emptyList(),
        onLog: (String) -> Unit,
        onExit: (Int) -> Unit,
    ) {
        val javaFile = File(jreBinDir, "java")
        val jreHome = File(jreBinDir).parentFile?.absolutePath ?: jreBinDir
        LogHub.log("launch", "java 路径: ${javaFile.absolutePath} 存在=${javaFile.exists()} 可执行=${javaFile.canExecute()}")

        if (javaFile.exists() && !javaFile.canExecute()) {
            javaFile.setExecutable(true, false)
            LogHub.log("launch", "已补设 java 可执行权限: 现在可执行=${javaFile.canExecute()}")
        }

        val env = buildEnv(context, jreHome, jreBinDir, nativesDir, nativeLibDir, gameDir)

        // 预检：跑一次 java -version
        probeJava(javaFile, env)

        val command = LaunchArguments.build(
            detail = detail,
            account = account,
            gameDir = gameDir,
            memoryMb = memoryMb,
            renderer = renderer,
            nativesDir = nativesDir,
            nativeLibDir = nativeLibDir,
            extraJvmArgs = extraJvmArgs,
            extraGameArgs = extraGameArgs,
        )

        val cmd = mutableListOf<String>()
        cmd.add(javaFile.absolutePath)
        cmd.addAll(command.jvmArgs)
        cmd.add(command.mainClass)
        cmd.addAll(command.gameArgs)

        LogHub.log("launch", "渲染器: ${renderer.label} (${renderer.glName})")
        LogHub.log("launch", "LD_LIBRARY_PATH: ${env["LD_LIBRARY_PATH"]}")
        LogHub.log("launch", "工作目录: $gameDir")

        val pb = ProcessBuilder(cmd)
        pb.directory(File(gameDir))
        pb.redirectErrorStream(true)
        pb.environment().putAll(env)

        val process = try {
            pb.start()
        } catch (e: Exception) {
            LogHub.log("launch", "进程创建失败: ${e.javaClass.simpleName}: ${e.message}")
            throw e
        }
        LogHub.log("launch", "进程已启动")

        Thread {
            process.inputStream.bufferedReader().use { r ->
                r.forEachLine { line ->
                    LogHub.log("game", line)
                    onLog(line)
                }
            }
        }.start()

        Thread {
            val code = process.waitFor()
            LogHub.log("launch", "游戏进程退出，code=$code")
            onExit(code)
        }.start()
    }

    /**
     * 构造进程环境变量。
     * LD_LIBRARY_PATH 必须含系统库目录，否则 java 无法链接 libc.so。
     */
    private fun buildEnv(
        context: Context,
        jreHome: String,
        jreBinDir: String,
        nativesDir: String,
        nativeLibDir: String,
        gameDir: String,
    ): Map<String, String> {
        val lib64 = if (is64Bit()) "lib64" else "lib"
        val paths = mutableListOf<String>()
        paths.add(jreHome + "/lib")
        paths.add(jreHome + "/lib/server")
        paths.add(jreHome + "/lib/jli")
        paths.add(nativesDir)
        paths.add(nativeLibDir)
        paths.add(context.filesDir.absolutePath + "/runtime/jna")
        paths.add("/system/$lib64")
        paths.add("/vendor/$lib64")
        paths.add("/vendor/${lib64}/hw")
        paths.add("/system_ext/$lib64")
        paths.add("/product/$lib64")

        return mapOf(
            "LD_LIBRARY_PATH" to paths.joinToString(":"),
            "JAVA_HOME" to jreHome,
            "PATH" to "$jreBinDir:/system/bin:/system/xbin",
            "HOME" to gameDir,
            "TMPDIR" to context.cacheDir.absolutePath,
            "POJAV_NATIVEDIR" to nativeLibDir,
            "FCL_NATIVEDIR" to nativeLibDir,
        )
    }

    private fun is64Bit(): Boolean =
        android.os.Build.SUPPORTED_ABIS.any { it.contains("64") }

    /** 预检 java 可执行，失败信息记入日志。 */
    private fun probeJava(javaFile: File, env: Map<String, String>) {
        try {
            val pb = ProcessBuilder(javaFile.absolutePath, "-version")
            pb.redirectErrorStream(true)
            pb.environment().putAll(env)
            val p = pb.start()
            val out = p.inputStream.bufferedReader().readText()
            val code = p.waitFor()
            LogHub.log("probe", "java -version 退出码=$code")
            out.lines().filter { it.isNotBlank() }.take(8).forEach { LogHub.log("probe", it) }
        } catch (e: Exception) {
            LogHub.log("probe", "java 预检失败: ${e.javaClass.simpleName}: ${e.message}")
        }
    }
}
