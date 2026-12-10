package com.wuhui.wcl.ui.screen

import android.media.MediaPlayer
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.File

/**
 * 音乐库：导入本地音频文件并播放。
 */
@Composable
fun MusicScreen() {
    val context = LocalContext.current
    val musicDir = remember { File(context.filesDir, "music").apply { mkdirs() } }
    var tracks by remember { mutableStateOf(loadTracks(musicDir)) }
    var playingName by remember { mutableStateOf<String?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    val player = remember {
        MediaPlayer().apply {
            setOnPreparedListener { mp ->
                mp.start()
                isPlaying = true
            }
            setOnCompletionListener {
                isPlaying = false
                playingName = null
            }
            setOnErrorListener { _, what, extra ->
                isPlaying = false
                playingName = null
                Toast.makeText(context, "播放出错（$what/$extra）", Toast.LENGTH_SHORT).show()
                true
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { runCatching { player.release() } }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        var ok = 0
        for (uri in uris) {
            try {
                val name = queryDisplayName(context, uri)
                    ?: "track_${System.currentTimeMillis()}.mp3"
                val dest = uniqueFile(musicDir, name)
                context.contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                ok++
            } catch (e: Exception) {
                // 单个文件失败不影响其它
            }
        }
        Toast.makeText(context, "已导入 $ok 首", Toast.LENGTH_SHORT).show()
        tracks = loadTracks(musicDir)
    }

    fun toggle(name: String) {
        val file = File(musicDir, name)
        if (!file.exists() || file.length() == 0L) {
            Toast.makeText(context, "文件不存在或为空", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            if (playingName == name && isPlaying) {
                player.pause()
                isPlaying = false
                return
            }
            player.reset()
            player.setDataSource(file.absolutePath)
            player.prepareAsync()
            playingName = name
            isPlaying = false
        } catch (e: Exception) {
            Toast.makeText(context, "无法播放：${e.message}", Toast.LENGTH_SHORT).show()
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
                text = "音乐",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f),
            )
            Button(onClick = { importLauncher.launch(arrayOf("audio/*")) }) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Text("导入音乐", modifier = Modifier.padding(start = 6.dp))
            }
        }

        Spacer(Modifier.padding(6.dp))

        if (tracks.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.MusicNote,
                        contentDescription = null,
                        modifier = Modifier.size(56.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.padding(8.dp))
                    Text(
                        text = "暂无音乐，点右上角「导入音乐」添加本地音频",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tracks, key = { it }) { name ->
                    MusicItem(
                        name = name,
                        playing = playingName == name,
                        isPlaying = isPlaying,
                        onClick = { toggle(name) },
                    )
                }
            }
        }
    }
}

@Composable
private fun MusicItem(
    name: String,
    playing: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (playing && isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = name,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp),
                color = if (playing) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

private fun loadTracks(dir: File): List<String> =
    dir.listFiles()?.filter { it.isFile && it.length() > 0 }?.map { it.name }?.sorted()
        ?: emptyList()

private fun uniqueFile(dir: File, name: String): File {
    var f = File(dir, name)
    var i = 1
    while (f.exists()) {
        val dot = name.lastIndexOf('.')
        val base = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        f = File(dir, "$base($i)$ext")
        i++
    }
    return f
}

private fun queryDisplayName(context: android.content.Context, uri: android.net.Uri): String? {
    try {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) {
                return cursor.getString(idx)
            }
        }
    } catch (e: Exception) {
        // 回退到路径段
    }
    return uri.lastPathSegment
}
