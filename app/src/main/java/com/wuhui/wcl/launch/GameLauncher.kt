package com.wuhui.wcl.launch

import com.wuhui.wcl.model.Account
import com.wuhui.wcl.model.VersionDetail
import com.wuhui.wcl.util.LogHub
import java.io.File

/**
 * 游戏启动器（从零实现）。
 * 组装启动命令并用 ProcessBuilder 拉起 JVM 游戏进程。
 */
object GameLauncher {

    fun launch(
        detail: VersionDetail,
        account: Account,
        gameDir: String,
        memoryMb: Int,
        jreBinDir: String,
        renderer: Renderer,
        nativesDir: String,
        nativeLibDir: String,
        onLog: (String) -> Unit,
        onExit: (Int) -> Unit,
    ) {
        val javaFile = File(jreBinDir, "java")
        LogHub.log("launch", "java 路径: ${javaFile.absolutePath} 存在=${javaFile.exists()} 可执行=${javaFile.canExecute()}")

        // 确保可执行位（解压可能丢失权限）
        if (javaFile.exists() && !javaFile.canExecute()) {
            javaFile.setExecutable(true, false)
            LogHub.log("launch", "已补设 java 可执行权限: 现在可执行=${javaFile.canExecute()}")
        }

        // 预检：跑一次 java -version，把 stderr/stdout 记进日志，便于定位
        probeJava(javaFile, nativeLibDir)

        val command = LaunchArguments.build(
            detail = detail,
            account = account,
            gameDir = gameDir,
            memoryMb = memoryMb,
            renderer = renderer,
            nativesDir = nativesDir,
            nativeLibDir = nativeLibDir,
        )

        val cmd = mutableListOf<String>()
        cmd.add(javaFile.absolutePath)
        cmd.addAll(command.jvmArgs)
        cmd.add(command.mainClass)
        cmd.addAll(command.gameArgs)

        LogHub.log("launch", "渲染器: ${renderer.label} (${renderer.glName})")
        LogHub.log("launch", "工作目录: $gameDir")
        LogHub.log("launch", "命令: ${cmd.joinToString(" ").take(1500)}")

        val pb = ProcessBuilder(cmd)
        pb.directory(File(gameDir))
        pb.redirectErrorStream(true)

        val process = pb.start()
        val reader = Thread {
            process.inputStream.bufferedReader().use { r ->
                r.forEachLine { line ->
                    LogHub.log("game", line)
                    onLog(line)
                }
            }
        }
        reader.start()

        Thread {
            val code = process.waitFor()
            LogHub.log("launch", "游戏进程退出，code=$code")
            onExit(code)
        }.start()
    }

    /** 预检 java 可执行，失败信息记入日志。 */
    private fun probeJava(javaFile: File, nativeLibDir: String) {
        try {
            val pb = ProcessBuilder(javaFile.absolutePath, "-version")
            pb.redirectErrorStream(true)
            pb.environment()["LD_LIBRARY_PATH"] = nativeLibDir
            val p = pb.start()
            val out = p.inputStream.bufferedReader().readText()
            val code = p.waitFor()
            LogHub.log("probe", "java -version 退出码=$code")
            out.lines().filter { it.isNotBlank() }.take(6).forEach { LogHub.log("probe", it) }
        } catch (e: Exception) {
            LogHub.log("probe", "java 预检失败: ${e.javaClass.simpleName}: ${e.message}")
        }
    }
}
