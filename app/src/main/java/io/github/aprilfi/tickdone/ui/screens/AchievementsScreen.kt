package io.github.aprilfi.tickdone.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aprilfi.tickdone.MainViewModel
import io.github.aprilfi.tickdone.data.model.CompletionEvent
import io.github.aprilfi.tickdone.util.levelOf
import io.github.aprilfi.tickdone.ui.components.EdgeSwipeBack
import java.time.LocalDate

@Composable
fun AchievementsScreen(
    vm: MainViewModel,
    onBack: () -> Unit
) {
    val state by vm.rewardState.collectAsStateWithLifecycle()
    val events by vm.completionEvents.collectAsStateWithLifecycle()
    val today = remember { LocalDate.now() }
    val totalCompletions = events.sumOf { it.count }
    val todayCount = events.firstOrNull { it.date == today.toString() }?.count ?: 0
    val yesterdayHasEvent = events.any { it.date == today.minusDays(1).toString() }
    val longest = state?.longestStreak ?: 0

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
                text = "我的成就",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatCard("🔥 连续打卡", "${state?.currentStreak ?: 0} 天", Modifier.weight(1f))
            StatCard("⭐ 总积分", "${state?.totalPoints ?: 0}", Modifier.weight(1f))
            StatCard("🏆 等级", "Lv.${levelOf(state?.totalPoints ?: 0)}", Modifier.weight(1f))
            StatCard("✅ 总完成", "$totalCompletions", Modifier.weight(1f))
        }

        Card(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("今日目标", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "$todayCount / ${state?.dailyGoal ?: 5}",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Text(
                    text = "每天完成 ${state?.dailyGoal ?: 5} 个任务额外 +3 分",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
                if (!yesterdayHasEvent) {
                    TextButton(
                        onClick = { vm.makeUpYesterday() },
                        enabled = (state?.totalPoints ?: 0) >= 5,
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Text(if ((state?.totalPoints ?: 0) >= 5) "补签昨天（-5 分）" else "积分不足，无法补签（需 5 分）")
                    }
                } else {
                    Text(
                        "昨天已打卡，无需补签",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }

        HeatmapCard(events, today)

        Card(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("成就徽章", style = MaterialTheme.typography.titleMedium)
                val badges = listOf(
                    Triple("🚀", "初试身手", "完成第一个任务") to (totalCompletions >= 1),
                    Triple("🔥", "一周之星", "连续打卡 7 天") to (longest >= 7),
                    Triple("🌟", "月度达人", "连续打卡 30 天") to (longest >= 30),
                    Triple("💪", "高效一天", "单日完成 10 个任务") to (events.any { it.count >= 10 }),
                    Triple("🏅", "百事达人", "累计完成 100 个任务") to (totalCompletions >= 100)
                )
                badges.forEach { (badge, unlocked) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            badge.first,
                            style = MaterialTheme.typography.headlineSmall,
                            modifier = if (!unlocked) Modifier.alpha(0.35f) else Modifier
                        )
                        Column(Modifier.padding(start = 12.dp)) {
                            Text(
                                badge.second,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (unlocked) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Text(
                                badge.third,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!unlocked) {
                            Icon(
                                Icons.Rounded.Lock,
                                contentDescription = "未解锁",
                                modifier = Modifier.padding(start = 8.dp).size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Icon(
                                Icons.Rounded.EmojiEvents,
                                contentDescription = "已解锁",
                                modifier = Modifier.padding(start = 8.dp).size(18.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun HeatmapCard(events: List<CompletionEvent>, today: LocalDate) {
    val counts = events.associate { it.date to it.count }
    val start = today.minusDays((today.dayOfWeek.value - 1).toLong()).minusWeeks(11)
    val weeks = (0 until 12).map { week ->
        (0 until 7).map { day ->
            val date = start.plusDays((week * 7 + day).toLong())
            counts[date.toString()] ?: 0
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("完成热力图", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                weeks.forEach { week ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        week.forEach { count ->
                            val color = when {
                                count <= 0 -> MaterialTheme.colorScheme.surfaceVariant
                                count <= 2 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                count <= 5 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                else -> MaterialTheme.colorScheme.primary
                            }
                            Box(
                                Modifier
                                    .size(16.dp)
                                    .background(color, RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
            }
            Text(
                "最近 12 周",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}
