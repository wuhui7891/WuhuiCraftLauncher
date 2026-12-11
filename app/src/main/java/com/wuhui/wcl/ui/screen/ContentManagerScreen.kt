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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import java.io.File

/**
 * 通用内容管理页：模组 / 材质包 / 光影。
 * 列出目录里的 .jar/.zip，支持导入和删除。
 */
@Composable
fun ContentManagerScreen(
    kind: ContentKind,
    versionId: String,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val dir = com.wuhui.wcl.data.VersionConfigRepository
        .effectiveGameDir(context, versionId)
        .let { File(it, kind.folder).apply { mkdirs() } }
    var items by remember { mutableStateOf(listFiles(dir)) }

    fun refresh() { items = listFiles(dir) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            copyToDir(context, uri, dir)
            refresh()
            Toast.makeText(context, "已导入", Toast.LENGTH_SHORT).show()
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
            Text(
                text = "管理${kind.label}",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            Button(onClick = { importLauncher.launch("*/*") }) {
                Text("导入")
            }
        }

        Text(
            text = "目录：${dir.absolutePath}（共 ${items.size} 个）",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )

        if (items.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("还没有${kind.label}", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.padding(6.dp))
                Text(
                    "点右上角「导入」选择 .jar / .zip 文件",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(items, key = { it.absolutePath }) { file ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = file.name,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = {
                                file.delete()
                                refresh()
                                Toast.makeText(context, "已删除 ${file.name}", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "删除")
                            }
                        }
                    }
                }
            }
        }
    }
}

enum class ContentKind(val label: String, val folder: String) {
    MOD("模组", "mods"),
    RESOURCEPACK("材质包", "resourcepacks"),
    SHADER("光影", "shaderpacks"),
}

private fun listFiles(dir: File): List<File> =
    dir.listFiles()
        ?.filter { it.isFile && (it.name.endsWith(".jar") || it.name.endsWith(".zip")) }
        ?.sortedBy { it.name }
        ?: emptyList()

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
