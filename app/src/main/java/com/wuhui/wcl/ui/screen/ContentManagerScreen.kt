package com.wuhui.wcl.ui.screen

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import com.wuhui.wcl.data.VersionConfigRepository
import com.wuhui.wcl.util.ContentScanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 内容管理页（模组 / 材质包 / 光影）。
 * 点进去自动扫描目录，解析每个 jar/zip 的元数据，
 * 显示真实名称、版本、加载器、描述，而不是只有文件名。
 */
@Composable
fun ContentManagerScreen(
    kind: ContentKind,
    versionId: String,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dir = remember(versionId, kind) {
        File(
            VersionConfigRepository.effectiveGameDir(context, versionId),
            kind.folder,
        ).apply { mkdirs() }
    }

    var items by remember { mutableStateOf<List<ContentScanner.ContentInfo>>(emptyList()) }
    var scanning by remember { mutableStateOf(true) }

    suspend fun rescan() {
        scanning = true
        items = withContext(Dispatchers.IO) { ContentScanner.scan(dir) }
        scanning = false
    }

    // 进入页面自动扫描
    LaunchedEffect(dir.absolutePath) { rescan() }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                withContext(Dispatchers.IO) { copyToDir(context, uri, dir) }
                rescan()
                Toast.makeText(context, "已导入", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = "返回")
            }
            Column(Modifier.weight(1f)) {
                Text("${kind.label}（${items.size}）", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = dir.absolutePath,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { scope.launch { rescan() } }) {
                Icon(Icons.Outlined.Refresh, contentDescription = "重新扫描")
            }
            Button(onClick = { importLauncher.launch("*/*") }) {
                Text("导入")
            }
        }

        when {
            scanning -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("正在扫描已安装的${kind.label}…",
                        style = MaterialTheme.typography.bodyMedium)
                }
            }
            items.isEmpty() -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("没有检测到${kind.label}", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "点右上角「导入」选择 .jar / .zip，或把文件放进上面的目录",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(items, key = { it.filePath }) { info ->
                        ContentCard(
                            info = info,
                            onDelete = {
                                scope.launch {
                                    withContext(Dispatchers.IO) { File(info.filePath).delete() }
                                    rescan()
                                    Toast.makeText(context, "已删除 ${info.displayName}",
                                        Toast.LENGTH_SHORT).show()
                                }
                            },
                        )
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun ContentCard(info: ContentScanner.ContentInfo, onDelete: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = info.displayName,
                        style = MaterialTheme.typography.titleSmall,
                    )
                    if (info.version.isNotBlank()) {
                        Text(
                            text = "  v${info.version}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                if (info.description.isNotBlank()) {
                    Text(
                        text = info.description.replace("\n", " ").take(180),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (info.loader.isNotBlank()) {
                        AssistChip(
                            onClick = {},
                            label = { Text(info.loader, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(
                            text = formatSize(info.fileSize),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (info.authors.isNotBlank()) {
                    Text(
                        text = "作者：${info.authors}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (info.error != null) {
                    Text(
                        text = "无法解析元数据：${info.error}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Text(
                    text = info.fileName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.Delete, contentDescription = "删除")
            }
        }
    }
}

private fun formatSize(bytes: Long): String = when {
    bytes >= 1024 * 1024 -> "${bytes / 1024 / 1024} MB"
    bytes >= 1024 -> "${bytes / 1024} KB"
    else -> "$bytes B"
}

enum class ContentKind(val label: String, val folder: String) {
    MOD("模组", "mods"),
    RESOURCEPACK("材质包", "resourcepacks"),
    SHADER("光影", "shaderpacks"),
}

private fun copyToDir(context: Context, uri: Uri, dir: File) {
    dir.mkdirs()
    val name = getDisplayName(context, uri) ?: "import_${System.currentTimeMillis()}.jar"
    val dest = File(dir, name)
    context.contentResolver.openInputStream(uri)?.use { input ->
        dest.outputStream().use { output -> input.copyTo(output) }
    }
}

private fun getDisplayName(context: Context, uri: Uri): String? {
    val cursor = context.contentResolver.query(uri, null, null, null, null)
    return cursor?.use {
        val idx = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
        if (idx >= 0 && it.moveToFirst()) it.getString(idx) else null
    }
}
