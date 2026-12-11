package com.wuhui.wcl.ui.screen

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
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
 * 版本管理主页：展示「已安装的版本」，顶部可进入「安装新版本」。
 */
@Composable
fun VersionScreen(
    onBack: () -> Unit,
    onInstallNew: () -> Unit,
    onEditVersion: (String) -> Unit,
) {
    val context = LocalContext.current
    val gameDir = SettingsRepository.gameDir(context)
    var selectedVersion by remember { mutableStateOf(SettingsRepository.selectedVersion(context)) }

    fun installedVersions(): List<String> {
        val dir = File(gameDir, "versions")
        return dir.listFiles()
            ?.filter { it.isDirectory }
            ?.filter {
                File(it, "${it.name}.jar").exists() || File(it, "${it.name}.json").exists()
            }
            ?.map { it.name }
            ?.sorted()
            ?: emptyList()
    }

    var installed by remember { mutableStateOf(installedVersions()) }

    fun refresh() {
        installed = installedVersions()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = "返回")
            }
            Text(
                text = "版本",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f),
            )
            Button(onClick = onInstallNew) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Text("安装新版本", modifier = Modifier.padding(start = 6.dp))
            }
        }

        Spacer(Modifier.padding(6.dp))

        if (installed.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "还没有已安装的版本",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.padding(6.dp))
                    Text(
                        text = "点右上角「安装新版本」下载游戏",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(installed, key = { it }) { id ->
                    InstalledVersionItem(
                        id = id,
                        selected = selectedVersion == id,
                        onClick = {
                            SettingsRepository.setSelectedVersion(context, id)
                            selectedVersion = id
                            Toast.makeText(context, "已选择 $id", Toast.LENGTH_SHORT).show()
                        },
                        onEdit = { onEditVersion(id) },
                        onDelete = {
                            File(gameDir, "versions/$id").deleteRecursively()
                            if (selectedVersion == id) selectedVersion = null
                            refresh()
                            Toast.makeText(context, "已删除 $id", Toast.LENGTH_SHORT).show()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun InstalledVersionItem(
    id: String,
    selected: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(selected = selected, onClick = onClick)
            Icon(
                imageVector = Icons.Outlined.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(26.dp),
                tint = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = runCatching { VersionConfigRepository.alias(context, id) }.getOrDefault("")
                    .takeIf { it.isNotBlank() }?.let { "$it  ($id)" } ?: id,
                style = MaterialTheme.typography.titleMedium,
                color = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp),
            )
            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "修改版本",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = "删除",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
