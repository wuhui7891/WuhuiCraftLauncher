package com.wuhui.wcl.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import android.widget.Toast
import com.wuhui.wcl.data.SettingsRepository
import com.wuhui.wcl.launch.Renderer
import com.wuhui.wcl.net.Mirror
import com.wuhui.wcl.ui.theme.AppState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * 设置页：主题、内存、游戏目录等（参考主流启动器设置项）。
 */
@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val theme = AppState.theme
    var memory by remember { mutableFloatStateOf(SettingsRepository.memoryMb(context).toFloat()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "设置",
            style = MaterialTheme.typography.headlineMedium,
        )

        // 外观
        SettingCard(title = "外观") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = theme == SettingsRepository.Theme.SYSTEM,
                    onClick = {
                        AppState.theme = SettingsRepository.Theme.SYSTEM
                        SettingsRepository.setTheme(context, SettingsRepository.Theme.SYSTEM)
                    },
                    label = { Text("跟随系统") },
                )
                FilterChip(
                    selected = theme == SettingsRepository.Theme.LIGHT,
                    onClick = {
                        AppState.theme = SettingsRepository.Theme.LIGHT
                        SettingsRepository.setTheme(context, SettingsRepository.Theme.LIGHT)
                    },
                    label = { Text("浅色") },
                )
                FilterChip(
                    selected = theme == SettingsRepository.Theme.DARK,
                    onClick = {
                        AppState.theme = SettingsRepository.Theme.DARK
                        SettingsRepository.setTheme(context, SettingsRepository.Theme.DARK)
                    },
                    label = { Text("深色") },
                )
            }
        }

        // 内存
        SettingCard(title = "内存分配") {
            Column {
                Text(
                    text = "${memory.roundToInt()} MB（${(memory / 1024).roundToInt()} GB）",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Slider(
                    value = memory,
                    onValueChange = { memory = it },
                    onValueChangeFinished = {
                        SettingsRepository.setMemoryMb(context, memory.roundToInt())
                    },
                    valueRange = 512f..8192f,
                    steps = 14,
                )
                Text(
                    text = "分配给 Minecraft 的最大内存，影响加载与流畅度",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // 游戏目录
        SettingCard(title = "游戏目录") {
            Column {
                var dirInput by remember {
                    mutableStateOf(SettingsRepository.gameDir(context))
                }
                OutlinedTextField(
                    value = dirInput,
                    onValueChange = { dirInput = it },
                    label = { Text("游戏目录路径") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = {
                    val p = dirInput.trim()
                    if (p.isNotEmpty()) {
                        SettingsRepository.setGameDir(context, p)
                        Toast.makeText(context, "已设置游戏目录", Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Text("保存目录")
                }
                Text(
                    text = "版本、模组、存档将存放于此目录",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // 下载源
        SettingCard(title = "下载源") {
            Column {
                var useMirror by remember { mutableStateOf(SettingsRepository.useMirror(context)) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = useMirror,
                        onClick = {
                            useMirror = true
                            Mirror.useMirror = true
                            SettingsRepository.setUseMirror(context, true)
                        },
                        label = { Text("镜像源（快）") },
                    )
                    FilterChip(
                        selected = !useMirror,
                        onClick = {
                            useMirror = false
                            Mirror.useMirror = false
                            SettingsRepository.setUseMirror(context, false)
                        },
                        label = { Text("官方源") },
                    )
                }
                Text(
                    text = "镜像源走 BMCLAPI 国内镜像，下载快；官方源走 Mojang 官方服务器（较慢）",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // 渲染器
        SettingCard(title = "渲染器") {
            Column {
                var renderer by remember { mutableStateOf(SettingsRepository.renderer(context)) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Renderer.entries.forEach { r ->
                        FilterChip(
                            selected = renderer == r,
                            onClick = {
                                renderer = r
                                SettingsRepository.setRenderer(context, r)
                            },
                            label = { Text(r.label) },
                        )
                    }
                }
                Text(
                    text = "渲染器决定 OpenGL 如何渲染，MG（MobileGlues）兼容性最好，默认推荐",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Java 运行时
        SettingCard(title = "Java 版本") {
            Column {
                var javaMajor by remember { mutableStateOf(SettingsRepository.javaMajor(context)) }
                var installing by remember { mutableStateOf(0) }
                var installMsg by remember { mutableStateOf("") }
                val scope = rememberCoroutineScope()
                val handler = remember { android.os.Handler(android.os.Looper.getMainLooper()) }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = javaMajor == 0,
                        onClick = {
                            javaMajor = 0
                            SettingsRepository.setJavaMajor(context, 0)
                        },
                        label = { Text("自动") },
                    )
                    listOf(25, 21, 17, 8).forEach { major ->
                        FilterChip(
                            selected = javaMajor == major,
                            onClick = {
                                javaMajor = major
                                SettingsRepository.setJavaMajor(context, major)
                            },
                            label = { Text("Java $major") },
                        )
                    }
                }
                Text(
                    text = "自动：按版本的 javaVersion 选（推荐）。也可手动指定，" +
                        "首次使用会自动解压内置运行时（约 20-40MB）",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (installing != 0) {
                    Text(
                        text = installMsg,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val majors = com.wuhui.wcl.launch.RuntimeManager.installedMajors(context)
                    Text(
                        text = if (majors.isEmpty()) "尚未安装任何 Java 运行时（首次启动自动安装）"
                        else "已安装：" + majors.joinToString(" / ") { "Java $it" },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                listOf(25, 21, 17, 8).forEach { major ->
                    val installed = com.wuhui.wcl.launch.RuntimeManager.isJreInstalled(context, major)
                    if (!installed) {
                        TextButton(onClick = {
                            installing = major
                            scope.launch(Dispatchers.IO) {
                                runCatching {
                                    com.wuhui.wcl.launch.JreInstaller.install(context, major) { msg ->
                                        handler.post { installMsg = msg }
                                    }
                                }.onSuccess {
                                    handler.post {
                                        installMsg = "Java $major 安装完成"
                                        installing = 0
                                    }
                                }.onFailure { e ->
                                    handler.post {
                                        installMsg = "Java $major 安装失败：${e.message}"
                                        installing = 0
                                    }
                                }
                            }
                        }) {
                            Text("安装 Java $major")
                        }
                    }
                }
            }
        }

        // 关于
        SettingCard(title = "关于") {
            Column {
                Text(
                    text = "Wuhui Craft Launcher",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "版本 0.1.0 · 从零原创 · Material 3",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SettingCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}
