package io.github.aprilfi.tickdone.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aprilfi.tickdone.MainViewModel
import io.github.aprilfi.tickdone.ui.theme.Accent
import io.github.aprilfi.tickdone.ui.components.EdgeSwipeBack
import io.github.aprilfi.tickdone.util.TimeFormatter
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    vm: MainViewModel,
    onBack: () -> Unit,
    onOpenAchievements: () -> Unit
) {
    val state by vm.rewardState.collectAsStateWithLifecycle()
    val theme by vm.theme.collectAsStateWithLifecycle()
    val syncStatus by vm.syncStatus.collectAsStateWithLifecycle()
    val goal = state?.dailyGoal ?: 5
    val notify = state?.notifyMilestones ?: true

    val context = LocalContext.current
    val settings = vm.settings
    var webdavUrl by remember { mutableStateOf(settings.webdavUrl) }
    var webdavUser by remember { mutableStateOf(settings.webdavUser) }
    var webdavPass by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = vm.exportJson() ?: return@launch
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(text) }
                }
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull() ?: return@launch
                if (text.isNotBlank()) vm.importBackup(text)
            }
        }
    }

    EdgeSwipeBack(onBack = onBack) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                }
                Text(
                    text = "设置",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold
                )
            }

        SettingsCard {
            Row(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenAchievements).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    "我的成就",
                    modifier = Modifier.weight(1f).padding(start = 12.dp),
                    style = MaterialTheme.typography.bodyLarge
                )
                Icon(Icons.Rounded.ChevronRight, contentDescription = null)
            }
        }

        SettingsCard {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text("主题色", style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()).padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Accent.all.forEachIndexed { index, color ->
                        val selected = theme.accentIndex == index
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(color, CircleShape)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { vm.setAccent(index) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = Accent.names[index],
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
                Text("深色模式", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 14.dp))
                Row(
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("跟随系统" to 0, "浅色" to 1, "深色" to 2).forEach { (label, mode) ->
                        FilterChip(
                            selected = theme.darkMode == mode,
                            onClick = { vm.setDarkMode(mode) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        SettingsCard {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CloudSync, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        "WebDAV 同步",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = 10.dp)
                    )
                }
                Text(
                    "支持坚果云、Nextcloud 等。地址示例：https://dav.jianguoyun.com/dav/TickDone",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
                OutlinedTextField(
                    value = webdavUrl,
                    onValueChange = { webdavUrl = it },
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    label = { Text("服务器地址") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = webdavUser,
                    onValueChange = { webdavUser = it },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    label = { Text("账号") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = webdavPass,
                    onValueChange = { webdavPass = it },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    label = { Text("密码（留空则沿用已保存的）") },
                    singleLine = true
                )
                Row(
                    modifier = Modifier.padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(onClick = {
                        vm.saveWebdav(webdavUrl.trim(), webdavUser.trim(), webdavPass)
                        webdavPass = ""
                        vm.testWebdav()
                    }) { Text("保存并测试") }
                    TextButton(
                        onClick = { vm.syncNow() },
                        enabled = !syncStatus.running
                    ) { Text(if (syncStatus.running) "同步中…" else "立即同步") }
                }
                Text("同步间隔", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 10.dp))
                Row(
                    modifier = Modifier.padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("关闭" to 0, "15 分钟" to 15, "30 分钟" to 30, "60 分钟" to 60).forEach { (label, minutes) ->
                        FilterChip(
                            selected = settings.syncIntervalMinutes == minutes,
                            onClick = { vm.setSyncInterval(minutes) },
                            label = { Text(label) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(onClick = { exportLauncher.launch("tickdone-backup.json") }) { Text("导出备份") }
                    TextButton(onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) }) { Text("导入备份") }
                }
                syncStatus.lastResult?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                syncStatus.lastSyncAt?.let {
                    Text(
                        "上次同步：" + TimeFormatter.formatDateTime(it),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }

        SettingsCard {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("每日目标", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                TextButton(onClick = { if (goal > 1) vm.setDailyGoal(goal - 1) }) { Text("−") }
                Text("$goal 个", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                TextButton(onClick = { vm.setDailyGoal(goal + 1) }) { Text("＋") }
            }
        }

        SettingsCard {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    "连胜与达标通知",
                    modifier = Modifier.weight(1f).padding(start = 12.dp),
                    style = MaterialTheme.typography.bodyLarge
                )
                Switch(checked = notify, onCheckedChange = { vm.setNotifyMilestones(it) })
            }
        }

        SettingsCard {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text("关于", style = MaterialTheme.typography.titleMedium)
                Text(
                    "TickDone v0.4.0 · GPL-3.0\n本地优先 · 无广告 · 无埋点",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        content()
    }
}
