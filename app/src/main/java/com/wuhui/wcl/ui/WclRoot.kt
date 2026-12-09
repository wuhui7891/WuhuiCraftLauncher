package com.wuhui.wcl.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Gamepad
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.wuhui.wcl.ui.screen.AccountScreen
import com.wuhui.wcl.ui.screen.ControlScreen
import com.wuhui.wcl.ui.screen.DownloadScreen
import com.wuhui.wcl.ui.screen.HomeScreen
import com.wuhui.wcl.ui.screen.MusicScreen
import com.wuhui.wcl.ui.screen.NewsScreen
import com.wuhui.wcl.ui.screen.SettingsScreen

/**
 * 应用根布局：横屏布局，左侧 Material 3 NavigationRail 导航 + 右侧页面内容。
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
    TopLevelDestination("settings", "设置", Icons.Outlined.Settings),
)

@Composable
fun WclRoot() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    Row(modifier = Modifier.fillMaxSize()) {
        NavigationRail(
            modifier = Modifier.fillMaxHeight(),
        ) {
            destinations.forEach { dest ->
                val selected = currentDestination?.hierarchy
                    ?.any { it.route == dest.route } == true
                NavigationRailItem(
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
                    icon = { Icon(dest.icon, contentDescription = dest.label) },
                    label = { Text(dest.label) },
                )
            }
            Spacer(Modifier.weight(1f))
        }

        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier
                .weight(1f)
                .padding(8.dp),
        ) {
            composable("home") { HomeScreen() }
            composable("download") { DownloadScreen() }
            composable("news") { NewsScreen() }
            composable("account") { AccountScreen() }
            composable("control") { ControlScreen() }
            composable("music") { MusicScreen() }
            composable("settings") { SettingsScreen() }
        }
    }
}
