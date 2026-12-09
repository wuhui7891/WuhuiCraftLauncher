package com.wuhui.wcl.ui.screen

import android.app.Activity
import android.content.Intent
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
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.wuhui.wcl.data.AccountRepository
import com.wuhui.wcl.terracotta.TerracottaManager
import net.burningtnt.terracotta.TerracottaAndroidAPI
import org.json.JSONObject
import kotlinx.coroutines.delay

private fun stateLabel(state: String): String = when (state) {
    "waiting" -> "等待中"
    "host-scanning" -> "正在创建房间…"
    "host-starting" -> "正在启动…"
    "host-ok" -> "房间已创建"
    "guest-connecting" -> "正在连接房间…"
    "guest-starting" -> "正在启动…"
    "guest-ok" -> "已连接"
    "exception" -> "出错了"
    else -> state
}

/**
 * 联机页：陶瓦联机（创建房间 / 加入房间）。
 */
@Composable
fun MultiplayerScreen() {
    val context = LocalContext.current
    val activity = context as? Activity

    var state by remember { mutableStateOf("waiting") }
    var roomCode by remember { mutableStateOf<String?>(null) }
    var joinUrl by remember { mutableStateOf<String?>(null) }
    var initError by remember { mutableStateOf<String?>(null) }
    var inputCode by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    val vpnLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            TerracottaManager.startVpnService(context)
        } else {
            runCatching {
                TerracottaAndroidAPI.getPendingVpnServiceRequest().reject()
            }
        }
    }

    LaunchedEffect(Unit) {
        try {
            TerracottaManager.init(
                context,
                onPrepare = { intent -> vpnLauncher.launch(intent) },
                onReady = { TerracottaManager.startVpnService(context) },
            )
            while (true) {
                delay(500)
                val json = runCatching { TerracottaManager.state() }.getOrNull() ?: continue
                runCatching { JSONObject(json) }.getOrNull()?.let { obj ->
                    val st = obj.optString("state")
                    if (st.isNotEmpty()) {
                        state = st
                        obj.optString("code").takeIf { it.isNotBlank() }?.let { roomCode = it }
                        obj.optString("url").takeIf { it.isNotBlank() }?.let { joinUrl = it }
                    }
                }
            }
        } catch (e: Exception) {
            initError = e.message ?: "初始化失败"
        }
    }

    fun playerName(): String? =
        AccountRepository.selected(context)?.name

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {
        Text(
            text = "联机",
            style = MaterialTheme.typography.headlineMedium,
        )
        Spacer(Modifier.height(12.dp))

        initError?.let {
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "联机组件不可用：$it",
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        // 状态卡片
        Card(
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Group,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column(modifier = Modifier.padding(start = 12.dp)) {
                    Text(
                        text = "状态：${stateLabel(state)}",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    roomCode?.let {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "邀请码：$it",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            OutlinedButton(
                                onClick = {
                                    val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                                        as android.content.ClipboardManager
                                    cm.setPrimaryClip(
                                        android.content.ClipData.newPlainText("邀请码", it)
                                    )
                                    Toast.makeText(context, "邀请码已复制", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.padding(start = 8.dp),
                            ) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = "复制")
                            }
                        }
                    }
                    joinUrl?.let {
                        Text(
                            text = "服务器：$it",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // 创建房间
        Button(
            onClick = {
                busy = true
                runCatching { TerracottaManager.createRoom(playerName()) }
                    .onFailure { Toast.makeText(context, "创建失败：${it.message}", Toast.LENGTH_SHORT).show() }
                busy = false
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy && initError == null,
        ) {
            Text("创建房间")
        }

        Spacer(Modifier.height(12.dp))

        // 加入房间
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = inputCode,
                onValueChange = { inputCode = it },
                label = { Text("邀请码") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(12.dp))
            Button(
                onClick = {
                    val code = inputCode.trim()
                    if (code.isEmpty()) {
                        Toast.makeText(context, "请输入邀请码", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    busy = true
                    runCatching { TerracottaManager.joinRoom(code, playerName()) }
                        .onFailure {
                            Toast.makeText(context, "加入失败：${it.message}", Toast.LENGTH_SHORT).show()
                        }
                    busy = false
                },
                enabled = !busy && initError == null,
            ) {
                Text("加入房间")
            }
        }
    }
}
