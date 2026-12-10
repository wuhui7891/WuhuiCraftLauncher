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
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.wuhui.wcl.model.ModInfo
import com.wuhui.wcl.net.Modrinth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private fun typeLabel(type: String): String = when (type) {
    "mod" -> "模组"
    "modpack" -> "整合包"
    "resourcepack" -> "资源包"
    "shader" -> "光影"
    "datapack" -> "数据包"
    "plugin" -> "插件"
    else -> type
}

/**
 * 下载中心：搜索 Modrinth 并下载模组/资源包到本地下载目录。
 */
@Composable
fun DownloadScreen(onOpenVersion: () -> Unit = {}) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<ModInfo>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var downloadingSlug by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    fun load(queryText: String) {
        searching = true
        error = null
        scope.launch(Dispatchers.IO) {
            try {
                val list = Modrinth.search(queryText.trim())
                withContext(Dispatchers.Main) {
                    results = list
                    searching = false
                    if (list.isEmpty()) error = "没有结果"
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    searching = false
                    error = e.message ?: "加载失败"
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        load("") // 初始直接展示热门，无需搜索
    }

    fun download(mod: ModInfo) {
        if (downloadingSlug != null) return
        downloadingSlug = mod.slug
        scope.launch(Dispatchers.IO) {
            try {
                val (url, filename) = Modrinth.latestFile(mod.projectId)
                    ?: throw java.io.IOException("该项目没有可下载的文件")
                val dir = File(context.filesDir, "downloads")
                Modrinth.download(url, dir, filename)
                withContext(Dispatchers.Main) {
                    downloadingSlug = null
                    Toast.makeText(context, "已下载：$filename", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    downloadingSlug = null
                    Toast.makeText(context, "下载失败：${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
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
            Text(
                text = "下载中心",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f),
            )
            Button(onClick = onOpenVersion) {
                Icon(Icons.Outlined.SportsEsports, contentDescription = null)
                Text("下载游戏版本", modifier = Modifier.padding(start = 6.dp))
            }
        }
        Spacer(Modifier.padding(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("搜索模组 / 资源包") },
                singleLine = true,
                modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { load(query) }),
            )
            Spacer(Modifier.width(12.dp))
            Button(onClick = { load(query) }, enabled = !searching) {
                if (searching) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Icon(Icons.Outlined.Search, contentDescription = "搜索")
                }
                Spacer(Modifier.width(6.dp))
                Text("搜索")
            }
        }

        Spacer(Modifier.padding(8.dp))

        error?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(results, key = { it.projectId }) { mod ->
                ModItem(
                    mod = mod,
                    downloading = downloadingSlug == mod.slug,
                    onClick = { download(mod) },
                )
            }
        }
    }
}

@Composable
private fun ModItem(
    mod: ModInfo,
    downloading: Boolean,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = mod.title,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = typeLabel(mod.projectType),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Text(
                    text = mod.description.ifBlank { "（无描述）" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                )
                Text(
                    text = "下载 ${mod.downloads} 次",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (downloading) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            } else {
                Icon(
                    imageVector = Icons.Outlined.Download,
                    contentDescription = "下载",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
