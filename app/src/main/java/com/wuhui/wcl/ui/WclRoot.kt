package com.wuhui.wcl.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Gamepad
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.wuhui.wcl.launch.JreInstaller
import com.wuhui.wcl.launch.LwjglManager
import com.wuhui.wcl.ui.screen.AccountScreen
import com.wuhui.wcl.ui.screen.ContentKind
import com.wuhui.wcl.ui.screen.ContentManagerScreen
import com.wuhui.wcl.ui.screen.ControlScreen
import com.wuhui.wcl.ui.screen.DownloadScreen
import com.wuhui.wcl.ui.screen.HomeScreen
import com.wuhui.wcl.ui.screen.LogScreen
import com.wuhui.wcl.ui.screen.MultiplayerScreen
import com.wuhui.wcl.ui.screen.MusicScreen
import com.wuhui.wcl.ui.screen.NewsScreen
import com.wuhui.wcl.ui.screen.RemoteVersionScreen
import com.wuhui.wcl.ui.screen.RuntimeSetupScreen
import com.wuhui.wcl.ui.screen.ServerManagerScreen
import com.wuhui.wcl.ui.screen.SettingsScreen
import com.wuhui.wcl.ui.screen.StoragePermissionScreen
import com.wuhui.wcl.ui.screen.VersionEditScreen
import com.wuhui.wcl.ui.screen.VersionScreen
import com.wuhui.wcl.util.StoragePermission
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 应用根布局：横屏布局，左侧紧凑侧边栏 + 右侧页面内容。
 */
private data class TopLevelDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

private val destinations = listOf(
    TopLevelDestination("home", "首页", Icons.Outlined.Home),
    TopLevelDestination("download", "下载", Icons.Outlined.Download),
    TopLevelDestination("news", "资讯", Icons.Outlined.Article),
    TopLevelDestination("account", "账户", Icons.Outlined.AccountCircle),
    TopLevelDestination("control", "键位", Icons.Outlined.Gamepad),
    TopLevelDestination("music", "音乐", Icons.Outlined.MusicNote),
    TopLevelDestination("multiplayer", "联机", Icons.Outlined.Group),
    TopLevelDestination("settings", "设置", Icons.Outlined.Settings),
)

@Composable
fun WclRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // 1. 存储权限检查（runtime 权限 + 实测可写）
    var storageGranted by remember { mutableStateOf(StoragePermission.isGranted(context)) }
    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
    ) {
        storageGranted = StoragePermission.isGranted(context)
    }
    if (!storageGranted) {
        StoragePermissionScreen(
            onGrant = {
                // 先申请运行时权限；仍不行则引导去「所有文件访问」设置
                if (!StoragePermission.hasRuntimePermission(context)) {
                    permissionLauncher.launch(StoragePermission.requiredPermissions)
                } else {
                    StoragePermission.openAllFilesSettings(context)
                }
            },
            onCheck = { storageGranted = StoragePermission.isGranted(context) },
            onAllFiles = { StoragePermission.openAllFilesSettings(context) },
        )
        return
    }

    var runtimeReady by remember { mutableStateOf(false) }
    var runtimeProgress by remember { mutableStateOf("准备中…") }
    var runtimeError by remember { mutableStateOf<String?>(null) }
    var retryTrigger by remember { mutableStateOf(0) }
    val handler = remember { android.os.Handler(android.os.Looper.getMainLooper()) }

    fun setupRuntime() {
        runtimeError = null
        runtimeProgress = "检查运行环境…"
        scope.launch(Dispatchers.IO) {
            try {
                if (!JreInstaller.isInstalled(context)) {
                    JreInstaller.install(context) { msg -> handler.post { runtimeProgress = msg } }
                }
                LwjglManager.preload(context) { msg -> handler.post { runtimeProgress = msg } }
                handler.post { runtimeReady = true }
            } catch (e: Exception) {
                handler.post {
                    runtimeError = e.message ?: "初始化失败"
                    runtimeProgress = "初始化失败"
                }
            }
        }
    }

    LaunchedEffect(retryTrigger) {
        setupRuntime()
    }

    if (!runtimeReady) {
        RuntimeSetupScreen(
            progress = runtimeProgress,
            error = runtimeError,
            onRetry = { retryTrigger++ },
        )
        return
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    Row(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .width(68.dp)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            destinations.forEach { dest ->
                val selected = currentDestination?.hierarchy
                    ?.any { it.route == dest.route } == true
                RailItem(
                    label = dest.label,
                    icon = dest.icon,
                    selected = selected,
                    onClick = {
                        navController.navigate(dest.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
        }

        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier
                .weight(1f)
                .padding(8.dp),
        ) {
            composable("home") {
                HomeScreen(
                    onOpenVersion = { navController.navigate("version") },
                    onNavigate = { route ->
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onOpenLog = { navController.navigate("log") },
                )
            }
            composable("version") {
                VersionScreen(
                    onBack = { navController.popBackStack() },
                    onInstallNew = { navController.navigate("remote_version") },
                    onEditVersion = { id ->
                        navController.navigate("version_edit/${java.net.URLEncoder.encode(id, "UTF-8")}")
                    },
                )
            }
            composable("version_edit/{versionId}") { backStackEntry ->
                val encoded = backStackEntry.arguments?.getString("versionId") ?: ""
                val id = runCatching { java.net.URLDecoder.decode(encoded, "UTF-8") }
                    .getOrDefault(encoded)
                VersionEditScreen(
                    versionId = id,
                    onBack = { navController.popBackStack() },
                    onManage = { key ->
                        val enc = java.net.URLEncoder.encode(id, "UTF-8")
                        navController.navigate("content_manager/$key/$enc")
                    },
                )
            }
            composable("content_manager/{kind}/{versionId}") { backStackEntry ->
                val key = backStackEntry.arguments?.getString("kind") ?: "mod"
                val encoded = backStackEntry.arguments?.getString("versionId") ?: ""
                val id = runCatching { java.net.URLDecoder.decode(encoded, "UTF-8") }
                    .getOrDefault(encoded)
                when (key) {
                    "server" -> ServerManagerScreen(
                        versionId = id,
                        onBack = { navController.popBackStack() },
                    )
                    else -> {
                        val kind = when (key) {
                            "resourcepack" -> ContentKind.RESOURCEPACK
                            "shader" -> ContentKind.SHADER
                            else -> ContentKind.MOD
                        }
                        ContentManagerScreen(
                            kind = kind,
                            versionId = id,
                            onBack = { navController.popBackStack() },
                        )
                    }
                }
            }
            composable("remote_version") {
                RemoteVersionScreen(onBack = { navController.popBackStack() })
            }
            composable("log") { LogScreen(onBack = { navController.popBackStack() }) }
            composable("download") {
                DownloadScreen(onOpenVersion = { navController.navigate("version") })
            }
            composable("news") { NewsScreen() }
            composable("account") { AccountScreen() }
            composable("control") { ControlScreen() }
            composable("music") { MusicScreen() }
            composable("multiplayer") { MultiplayerScreen() }
            composable("settings") { SettingsScreen() }
        }
    }
}

@Composable
private fun RailItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .width(44.dp)
                .height(30.dp)
                .clip(RoundedCornerShape(50))
                .background(
                    if (selected) MaterialTheme.colorScheme.primaryContainer
                    else Color.Transparent
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(20.dp),
                tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = label,
            fontSize = 9.sp,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
