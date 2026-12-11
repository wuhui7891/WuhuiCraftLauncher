package com.wuhui.wcl.launch

import com.wuhui.wcl.model.Account
import com.wuhui.wcl.model.VersionDetail

/**
 * 启动参数拼接器（从零实现）。
 * 依据版本 JSON 的 arguments 模板 + 登录令牌，生成最终 JVM 启动命令。
 */
object LaunchArguments {

    data class LaunchCommand(
        val jvmArgs: List<String>,
        val gameArgs: List<String>,
        val mainClass: String,
        val classpath: String,
    )

    fun build(
        detail: VersionDetail,
        account: Account,
        gameDir: String,
        memoryMb: Int,
        renderer: Renderer,
        nativesDir: String,
        nativeLibDir: String,
        extraJvmArgs: List<String> = emptyList(),
        extraGameArgs: List<String> = emptyList(),
    ): LaunchCommand {
        val versionDir = "$gameDir/versions/${detail.id}"
        val classpath = buildClasspath(detail, gameDir)

        val vars = mapOf(
            "auth_player_name" to account.name,
            "version_name" to detail.id,
            "game_directory" to gameDir,
            "assets_root" to "$gameDir/assets",
            "assets_index_name" to detail.assetIndexId,
            "auth_uuid" to account.uuid,
            "auth_access_token" to accountToken(account),
            "user_type" to userType(account),
            "version_type" to "release",
            // 关键：natives 必须在应用私有目录（外部存储 noexec，无法 dlopen）
            "natives_directory" to nativesDir,
            "launcher_name" to "Wuhui Craft Launcher",
            "launcher_version" to "0.1.0",
            "classpath" to classpath,
            "library_directory" to "$gameDir/libraries",
            "user_properties" to "{}",
        )

        return LaunchCommand(
            jvmArgs = renderJvm(detail, vars, memoryMb, renderer, nativesDir, nativeLibDir) + extraJvmArgs,
            gameArgs = renderGame(detail, vars) + extraGameArgs,
            mainClass = detail.mainClass,
            classpath = classpath,
        )
    }

    private fun buildClasspath(detail: VersionDetail, gameDir: String): String {
        val parts = mutableListOf<String>()
        detail.libraries.forEach { lib ->
            lib.artifactPath?.let { parts.add("$gameDir/libraries/$it") }
        }
        parts.add("$gameDir/versions/${detail.id}/${detail.id}.jar")
        return parts.joinToString(":")
    }

    private fun renderJvm(
        detail: VersionDetail,
        vars: Map<String, String>,
        memoryMb: Int,
        renderer: Renderer,
        nativesDir: String,
        nativeLibDir: String,
    ): List<String> {
        val result = mutableListOf<String>()
        result.add("-Xmx${memoryMb}m")
        // LWJGL 渲染器与 native 配置
        result.add("-Dorg.lwjgl.opengl.libname=${renderer.glName}")
        result.add("-Dorg.lwjgl.egl.libname=${renderer.eglName}")
        result.add("-Dorg.lwjgl.openal.libname=$nativeLibDir/libopenal.so")
        result.add("-Dorg.lwjgl.freetype.libname=$nativesDir/libfreetype.so")
        result.add("-Dorg.lwjgl.librarypath=$nativesDir")
        result.add("-Dorg.lwjgl.system.allocator=system")
        result.add("-Dglfwstub.initEgl=false")
        result.add("-Djna.library.path=$nativesDir")
        detail.jvmArgs.forEach { arg -> result.add(render(arg, vars)) }
        return result
    }

    private fun renderGame(detail: VersionDetail, vars: Map<String, String>): List<String> {
        if (detail.gameArgs.isNotEmpty()) {
            return detail.gameArgs.map { render(it, vars) }
        }
        // 旧版 minecraftArguments（空格分隔模板）
        if (detail.minecraftArguments.isNotBlank()) {
            return detail.minecraftArguments.trim().split(" ")
                .filter { it.isNotBlank() }
                .map { render(it, vars) }
        }
        return emptyList()
    }

    private fun render(template: String, vars: Map<String, String>): String {
        var result = template
        vars.forEach { (key, value) ->
            result = result.replace("\${$key}", value)
        }
        return result
    }

    private fun accountToken(account: Account): String = when (account) {
        is Account.Offline -> account.uuid
        is Account.External -> account.accessToken
    }

    private fun userType(account: Account): String = when (account) {
        is Account.Offline -> "legacy"
        is Account.External -> "mojang"
    }
}
