package com.wuhui.wcl.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import android.widget.Toast
import com.wuhui.wcl.data.AccountRepository
import com.wuhui.wcl.data.SettingsRepository
import com.wuhui.wcl.data.VersionConfigRepository
import com.wuhui.wcl.launch.GameLauncher
import com.wuhui.wcl.launch.JreInstaller
import com.wuhui.wcl.launch.LwjglManager
import com.wuhui.wcl.launch.RuntimeManager
import com.wuhui.wcl.model.parseVersionDetail
import com.wuhui.wcl.util.LogHub
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/**
 * 首页：横屏左右分栏。左栏账户 + 版本，右栏启动按钮 + 功能入口。
 */
@Composable
fun HomeScreen(
    onOpenVersion: () -> Unit = {},
    onNavigate: (String) -> Unit = {},
    onOpenLog: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var statusText by remember { mutableStateOf("") }
    var launching by remember { mutableStateOf(false) }
    val handler = remember { android.os.Handler(android.os.Looper.getMainLooper()) }

    fun launchGame() {
        if (launching) return
        LogHub.clear()
        val account = AccountRepository.selected(context)
        if (account == null) {
            Toast.makeText(context, "请先在「账户」页添加账户", Toast.LENGTH_SHORT).show()
            return
        }
        val versionId = SettingsRepository.selectedVersion(context)
        if (versionId == null) {
            Toast.makeText(context, "请先在「版本」页选择版本", Toast.LENGTH_SHORT).show()
            return
        }
        val gameDir = SettingsRepository.gameDir(context)
        LogHub.log("main", "选中版本=$versionId 游戏目录=$gameDir 账户=${account.name}")
        // 读取该版本的自定义启动参数
        val extraJvm = VersionConfigRepository.splitArgs(
            VersionConfigRepository.extraJvmArgs(context, versionId)
        )
        val extraGame = VersionConfigRepository.splitArgs(
            VersionConfigRepository.extraGameArgs(context, versionId)
        )
        val versionJson = File(gameDir, "versions/$versionId/$versionId.json")
        if (!versionJson.exists()) {
            Toast.makeText(context, "版本 $versionId 尚未下载，请先下载", Toast.LENGTH_SHORT).show()
            return
        }
        val detail = runCatching { parseVersionDetail(versionJson.readText()) }.getOrNull()
        if (detail == null) {
            Toast.makeText(context, "版本信息解析失败", Toast.LENGTH_SHORT).show()
            return
        }
        val memoryMb = SettingsRepository.memoryMb(context)
        launching = true
        scope.launch(Dispatchers.IO) {
            try {
                // 决定 Java 版本：手动指定优先，否则按版本 JSON 的 javaVersion
                val requestedMajor = SettingsRepository.javaMajor(context)
                val javaMajor = if (requestedMajor > 0) requestedMajor else detail.javaMajor
                LogHub.log("launch", "需要 Java $javaMajor（版本要求 ${detail.javaMajor}，设置 $requestedMajor）")
                var javaPath = RuntimeManager.resolveJava(context, javaMajor)
                if (javaPath == null) {
                    handler.post { statusText = "正在准备 Java $javaMajor 运行时…" }
                    JreInstaller.install(context, javaMajor) { msg ->
                        handler.post { statusText = msg }
                    }
                    javaPath = RuntimeManager.resolveJava(context, javaMajor)
                        ?: throw IOException("Java $javaMajor 运行时安装失败")
                }
                // 安装 LWJGL ARM 运行时（jar 到 libraries，native 到私有目录）
                handler.post { statusText = "准备图形运行时…" }
                val librariesDir = File(gameDir, "libraries")
                LwjglManager.installJars(context, librariesDir) { msg ->
                    handler.post { statusText = msg }
                }
                val nativesDir = LwjglManager.nativesDir(context)
                LwjglManager.preload(context) { msg ->
                    handler.post { statusText = msg }
                }

                handler.post { statusText = "正在启动游戏…" }
                val jreBin = javaPath.substringBeforeLast('/')
                val renderer = SettingsRepository.renderer(context)
                val nativeLibDir = context.applicationInfo.nativeLibraryDir
                GameLauncher.launch(
                    context = context,
                    detail = detail,
                    account = account,
                    gameDir = gameDir,
                    memoryMb = memoryMb,
                    jreBinDir = jreBin,
                    renderer = renderer,
                    nativesDir = nativesDir.absolutePath,
                    nativeLibDir = nativeLibDir,
                    extraJvmArgs = extraJvm,
                    extraGameArgs = extraGame,
                    onLog = { },
                    onExit = { code ->
                        handler.post {
                            launching = false
                            statusText = "游戏已退出（$code）"
                            Toast.makeText(context, "游戏已退出（$code）", Toast.LENGTH_SHORT).show()
                        }
                    },
                )
            } catch (e: Exception) {
                LogHub.log("launch", "启动异常: ${e.javaClass.simpleName}: ${e.message}")
                handler.post {
                    launching = false
                    statusText = "启动失败：${e.message}（点「查看日志」看详情）"
                }
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AccountCard()
            VersionCard(onClick = onOpenVersion)
            OutlinedButton(
                onClick = onOpenLog,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("查看日志")
            }
            Spacer(Modifier.weight(1f))
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            LaunchButton(onClick = { launchGame() })
            if (statusText.isNotEmpty()) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            FeatureGrid(onNavigate = onNavigate)
        }
    }
}

@Composable
private fun AccountCard() {
    val context = LocalContext.current
    val account = AccountRepository.selected(context)
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier.size(52.dp),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.primary,
            ) {
                Icon(
                    imageVector = Icons.Outlined.AccountCircle,
                    contentDescription = "账户头像",
                    modifier = Modifier.padding(10.dp),
                    tint = MaterialTheme.colorScheme.onPrimary,
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 16.dp),
            ) {
                Text(
                    text = account?.name ?: "未登录",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = account?.typeLabel ?: "在「账户」页添加离线或外置账户",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun VersionCard(onClick: () -> Unit) {
    val context = LocalContext.current
    val selected = SettingsRepository.selectedVersion(context)
    val displayName = selected?.let { id ->
        VersionConfigRepository.alias(context, id).takeIf { it.isNotBlank() } ?: id
    } ?: "未选择版本"
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.SportsEsports,
                contentDescription = "版本",
                tint = MaterialTheme.colorScheme.primary,
            )
            Column(modifier = Modifier.padding(start = 16.dp)) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = if (selected != null) "点击更换版本" else "点击选择版本",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun LaunchButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp),
        shape = MaterialTheme.shapes.large,
    ) {
        Text(
            text = "启动游戏",
            style = MaterialTheme.typography.titleLarge,
        )
    }
}

private data class Feature(
    val route: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
)

private val features = listOf(
    Feature("music", "音乐", "导入并播放本地音乐", Icons.Outlined.MusicNote),
    Feature("control", "键位", "自定义与导入键位", Icons.Outlined.Translate),
    Feature("multiplayer", "联机", "陶瓦联机", Icons.Outlined.SportsEsports),
)

@Composable
private fun FeatureGrid(onNavigate: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        features.forEach { feature ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                onClick = { onNavigate(feature.route) },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = feature.icon,
                        contentDescription = feature.title,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column(modifier = Modifier.padding(start = 16.dp)) {
                        Text(
                            text = feature.title,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = feature.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
