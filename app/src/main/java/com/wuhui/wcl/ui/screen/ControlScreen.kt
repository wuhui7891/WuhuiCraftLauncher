package com.wuhui.wcl.ui.screen

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.wuhui.wcl.control.FclControlImporter
import com.wuhui.wcl.data.ControlRepository
import com.wuhui.wcl.model.ControlButton
import com.wuhui.wcl.model.ControlDirection
import com.wuhui.wcl.model.ControlLayout
import com.wuhui.wcl.model.Keycodes

/**
 * 键位页：查看当前键位布局、导入 FCL 键位文件。
 */
@Composable
fun ControlScreen() {
    val context = LocalContext.current
    var layout by remember { mutableStateOf(ControlRepository.load(context)) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            val text = readText(context, uri)
            val imported = FclControlImporter.import(text)
            ControlRepository.save(context, imported)
            layout = imported
            Toast.makeText(
                context,
                "导入成功：${imported.buttons.size} 按钮，${imported.directions.size} 方向",
                Toast.LENGTH_LONG,
            ).show()
        } catch (e: Exception) {
            Toast.makeText(context, "导入失败：${e.message}", Toast.LENGTH_LONG).show()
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
                text = "键位",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f),
            )
            Button(onClick = { importLauncher.launch(arrayOf("*/*")) }) {
                Icon(Icons.Outlined.FileUpload, contentDescription = null)
                Text("导入 FCL 键位", modifier = Modifier.padding(start = 6.dp))
            }
        }

        val current = layout
        if (current == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "还没有键位布局",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "点右上角「导入 FCL 键位」，选择 FCL 的键位 JSON 文件",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${current.name} · ${current.buttons.size} 按钮 · ${current.directions.size} 方向",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                OutlinedButton(onClick = {
                    ControlRepository.clear(context)
                    layout = null
                }) {
                    Icon(Icons.Outlined.Delete, contentDescription = null)
                    Text("清除", modifier = Modifier.padding(start = 6.dp))
                }
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(current.directions, key = { "d${it.id}" }) { d ->
                    DirectionItem(d)
                }
                items(current.buttons, key = { "b${it.id}" }) { b ->
                    ButtonItem(b)
                }
            }
        }
    }
}

@Composable
private fun ButtonItem(button: ControlButton) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = button.label.ifBlank { "（未命名按钮）" },
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "位置 (${"%.2f".format(button.x)}, ${"%.2f".format(button.y)}) · 尺寸 ${"%.2f".format(button.width)}×${"%.2f".format(button.height)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = button.keys.joinToString("、") { Keycodes.name(it) },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun DirectionItem(direction: ControlDirection) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "方向键",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "位置 (${"%.2f".format(direction.x)}, ${"%.2f".format(direction.y)})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = "↑${Keycodes.name(direction.up)} ↓${Keycodes.name(direction.down)} " +
                    "←${Keycodes.name(direction.left)} →${Keycodes.name(direction.right)}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

private fun readText(context: android.content.Context, uri: Uri): String {
    return context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
        it.readText()
    } ?: throw java.io.IOException("无法读取文件")
}
