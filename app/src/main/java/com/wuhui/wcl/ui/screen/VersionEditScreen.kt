package com.wuhui.wcl.ui.screen

import android.widget.Toast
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.wuhui.wcl.data.SettingsRepository
import com.wuhui.wcl.data.VersionConfigRepository
import java.io.File

/**
 * 版本设置页（仿 FCL）：改别名、版本隔离、额外启动参数、查看版本 JSON。
 */
@Composable
fun VersionEditScreen(
    versionId: String,
    onBack: () -> Unit,
    onManage: (String) -> Unit,
) {
    val context = LocalContext.current
    val gameDir = SettingsRepository.gameDir(context)
    val jsonFile = File(gameDir, "versions/$versionId/$versionId.json")

    var alias by remember {
        mutableStateOf(VersionConfigRepository.alias(context, versionId))
    }
    var isolated by remember {
        mutableStateOf(VersionConfigRepository.isolated(context, versionId))
    }
    var extraJvm by remember {
        mutableStateOf(VersionConfigRepository.extraJvmArgs(context, versionId))
    }
    var extraGame by remember {
        mutableStateOf(VersionConfigRepository.extraGameArgs(context, versionId))
    }
    var showJson by remember { mutableStateOf(false) }
    val jsonText = remember {
        runCatching { if (jsonFile.exists()) jsonFile.readText() else "（未找到版本 JSON）" }
            .getOrDefault("（读取失败）")
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = "返回")
            }
            Text(
                text = "版本设置",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = {
                VersionConfigRepository.setAlias(context, versionId, alias)
                VersionConfigRepository.setIsolated(context, versionId, isolated)
                VersionConfigRepository.setExtraJvmArgs(context, versionId, extraJvm)
                VersionConfigRepository.setExtraGameArgs(context, versionId, extraGame)
                Toast.makeText(context, "已保存 $versionId 的设置", Toast.LENGTH_SHORT).show()
            }) {
                Text("保存")
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "版本：$versionId",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("基本信息", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = alias,
                        onValueChange = { alias = it },
                        label = { Text("版本别名（留空用原 ID）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("版本隔离", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = "开启后存档/模组独立存放于 versions/$versionId",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(checked = isolated, onCheckedChange = { isolated = it })
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("启动参数", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = extraJvm,
                        onValueChange = { extraJvm = it },
                        label = { Text("额外 JVM 参数（每行一条）") },
                        placeholder = { Text("-Dfml.earlyprogresswindow=false") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = extraGame,
                        onValueChange = { extraGame = it },
                        label = { Text("额外游戏参数（每行一条）") },
                        placeholder = { Text("--username Steve") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("内容管理", style = MaterialTheme.typography.titleMedium)
                    listOf(
                        "mod" to "管理模组",
                        "resourcepack" to "管理材质包",
                        "shader" to "管理光影",
                        "server" to "管理服务器",
                    ).forEach { (key, label) ->
                        OutlinedButton(
                            onClick = { onManage(key) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(label)
                        }
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("版本 JSON", style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(onClick = { showJson = !showJson }) {
                        Text(if (showJson) "收起" else "查看原始 JSON")
                    }
                    if (showJson) {
                        Text(
                            text = jsonText,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
