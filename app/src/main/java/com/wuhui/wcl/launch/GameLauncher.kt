package com.wuhui.wcl.launch

import com.wuhui.wcl.model.Account
import com.wuhui.wcl.model.VersionDetail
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
        val command = LaunchArguments.build(
            detail = detail,
            account = account,
            gameDir = gameDir,
            memoryMb = memoryMb,
            renderer = renderer,
            nativesDir = nativesDir,
            nativeLibDir = nativeLibDir,
        )
        val java = File(jreBinDir, "java").absolutePath

        val cmd = mutableListOf<String>()
        cmd.add(java)
        cmd.addAll(command.jvmArgs)
        cmd.add(command.mainClass)
        cmd.addAll(command.gameArgs)

        val pb = ProcessBuilder(cmd)
        pb.directory(File(gameDir))
        pb.redirectErrorStream(true)

        val process = pb.start()
        Thread {
            process.inputStream.bufferedReader().use { reader ->
                reader.forEachLine { onLog(it) }
            }
            val code = process.waitFor()
            onExit(code)
        }.start()
    }
}
