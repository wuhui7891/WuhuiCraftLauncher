package com.wuhui.wcl.ui.screen

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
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
import com.wuhui.wcl.data.SettingsRepository
import com.wuhui.wcl.model.VersionInfo
import com.wuhui.wcl.net.MojangVersions
import com.wuhui.wcl.net.VersionDownloader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private fun typeLabel(type: String): String = when (type) {
    "release" -> "正式版"
    "snapshot" -> "快照"
    "old_beta" -> "旧测试版"
    "old_alpha" -> "旧预览版"
    else -> type
}

/**
 * 版本页：展示 Mojang 官方版本清单，选择/下载版本。
 */
@Composable
fun VersionScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var versions by remember { mutableStateOf<List<VersionInfo>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var filter by remember { mutableStateOf("release") }
    var downloading by remember { mutableStateOf<String?>(null) }
    var progressText by remember { mutableStateOf("") }
    var progressFraction by remember { mutableStateOf(0f) }
    var selectedVersion by remember { mutableStateOf(SettingsRepository.selectedVersion(context)) }

    LaunchedEffect(Unit) {
        try {
            versions = withContext(Dispatchers.IO) { MojangVersions.fetchManifest() }
        } catch (e: Exception) {
            error = e.message ?: "获取版本失败"
        }
        loading = false
    }

    fun download(version: VersionInfo) {
        if (downloading != null) return
        downloading = version.id
        progressText = "准备下载…"
        val handler = android.os.Handler(android.os.Looper.getMainLooper())
        scope.launch(Dispatchers.IO) {
            try {
                val gameDir = File(SettingsRepository.gameDir(context))
                VersionDownloader.downloadVersion(
                    version = version,
                    gameDir = gameDir,
                    onProgress = { done, total, stage ->
                        val frac = if (total == 0) 0f else done.toFloat() / total
                        handler.post {
                            progressText = "$stage（$done/$total）"
                            progressFraction = frac
                        }
                    },
                )
                handler.post {
                    downloading = null
                    Toast.makeText(context, "下载完成：${version.id}", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                handler.post {
                    downloading = null
                    Toast.makeText(context, "下载失败：${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val gameDir = SettingsRepository.gameDir(context)

    fun isDownloaded(id: String): Boolean =
        File(gameDir, "versions/$id/$id.jar").exists()

    fun deleteVersion(version: VersionInfo) {
        val dir = File(gameDir, "versions/${version.id}")
        if (dir.exists()) {
            dir.deleteRecursively()
            Toast.makeText(context, "已删除 ${version.id}", Toast.LENGTH_SHORT).show()
        }
    }

    val filtered = when (filter) {
        "release" -> versions.filter { it.type == "release" }
        "snapshot" -> versions.filter { it.type == "snapshot" }
        else -> versions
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
            )
            Spacer(Modifier.weight(1f))
            FilterChip(
                selected = filter == "release",
                onClick = { filter = "release" },
                label = { Text("正式版") },
            )
            Spacer(Modifier.width(8.dp))
            FilterChip(
                selected = filter == "snapshot",
                onClick = { filter = "snapshot" },
                label = { Text("快照") },
            )
        }

        downloading?.let {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                Text(
                    text = "正在下载 $it：$progressText",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                LinearProgressIndicator(
                    progress = { progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                )
            }
        }

        Spacer(Modifier.padding(6.dp))

        when {
            loading -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }

            error != null -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = error ?: "",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }

            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered, key = { it.id }) { v ->
                    VersionItem(
                        version = v,
                        selected = selectedVersion == v.id,
                        downloaded = isDownloaded(v.id),
                        downloading = downloading == v.id,
                        onClick = {
                            SettingsRepository.setSelectedVersion(context, v.id)
                            selectedVersion = v.id
                            Toast.makeText(context, "已选择 ${v.id}", Toast.LENGTH_SHORT).show()
                        },
                        onDownload = { download(v) },
                        onDelete = { deleteVersion(v) },
                    )
                }
            }
        }
    }
}

@Composable
private fun VersionItem(
    version: VersionInfo,
    selected: Boolean,
    downloaded: Boolean,
    downloading: Boolean,
    onClick: () -> Unit,
    onDownload: () -> Unit,
    onDelete: () -> Unit,
) {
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
            // 选中标记（单选按钮）
            RadioButton(
                selected = selected,
                onClick = onClick,
            )
            // 版本类型图标
            Icon(
                imageVector = when (version.type) {
                    "snapshot" -> Icons.Outlined.BugReport
                    "old_beta", "old_alpha" -> Icons.Outlined.History
                    else -> Icons.Outlined.CheckCircle
                },
                contentDescription = null,
                modifier = Modifier.size(26.dp),
                tint = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // 标题 + 标签 + 副标题
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = version.id,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.width(8.dp))
                    // 类型标签 badge
                    Text(
                        text = typeLabel(version.type),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .background(
                                MaterialTheme.colorScheme.primaryContainer,
                                RoundedCornerShape(4.dp),
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                Text(
                    text = when {
                        downloading -> "下载中…"
                        downloaded -> "已安装 · 点击启动"
                        else -> version.releaseTime
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // 右侧操作
            when {
                downloading -> CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                downloaded -> IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "删除",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                else -> IconButton(onClick = onDownload) {
                    Icon(
                        imageVector = Icons.Outlined.Download,
                        contentDescription = "下载",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}
