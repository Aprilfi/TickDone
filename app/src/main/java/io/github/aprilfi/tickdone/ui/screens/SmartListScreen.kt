package io.github.aprilfi.tickdone.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aprilfi.tickdone.MainViewModel
import io.github.aprilfi.tickdone.data.model.Task
import io.github.aprilfi.tickdone.data.model.TaskWithDetails
import io.github.aprilfi.tickdone.ui.components.EmptyState
import io.github.aprilfi.tickdone.ui.components.SwipeableTaskCard
import io.github.aprilfi.tickdone.ui.theme.PriorityColor
import io.github.aprilfi.tickdone.util.SmartListType
import io.github.aprilfi.tickdone.util.buildSmartList
import io.github.aprilfi.tickdone.util.todayTitle
import io.github.aprilfi.tickdone.ui.theme.Accent

private val typeTitles = mapOf(
    SmartListType.TODAY to "今天",
    SmartListType.TOMORROW to "明天",
    SmartListType.NEXT_7_DAYS to "最近7天",
    SmartListType.COMPLETED to "已完成",
    SmartListType.ALL to "全部"
)

@Composable
fun SmartListScreen(
    vm: MainViewModel,
    onToggle: (Task) -> Unit,
    onTaskClick: (TaskWithDetails) -> Unit,
    onTaskActions: (TaskWithDetails) -> Unit,
    onAdd: () -> Unit,
    onFlameClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {}
) {
    val tasks by vm.allTasks.collectAsStateWithLifecycle()
    var typeIndex by rememberSaveable { mutableIntStateOf(0) }
    val type = SmartListType.entries[typeIndex]
    val now = remember { System.currentTimeMillis() }
    val sections = remember(tasks, typeIndex) { buildSmartList(tasks, type, now) }
    val allEmpty = sections.all { it.tasks.isEmpty() }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Box(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                    Text(
                        text = if (type == SmartListType.TODAY) {
                            todayTitle(now)
                        } else if (type == SmartListType.NEXT_7_DAYS) {
                            "今天起 7 天"
                        } else {
                            "按日期分组展示"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.align(Alignment.Center)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = typeTitles.getValue(type),
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "🔥",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier
                                .clickable(onClick = onFlameClick)
                                .padding(8.dp)
                        )
                        IconButton(onClick = onSettingsClick) {
                            Icon(
                                Icons.Rounded.Settings,
                                contentDescription = "设置",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            item {
                androidx.compose.foundation.layout.Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SmartListType.entries.forEachIndexed { index, t ->
                        FilterChip(
                            selected = typeIndex == index,
                            onClick = { typeIndex = index },
                            label = { Text(typeTitles.getValue(t)) }
                        )
                    }
                }
            }
            if (allEmpty) {
                item { EmptyState("这里没有任务") }
            }
            sections.forEach { section ->
                if (section.tasks.isNotEmpty()) {
                    item {
                        Text(
                            text = section.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (section.title == "已逾期") {
                                PriorityColor.High
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    items(section.tasks, key = { it.task.id }) { details ->
                        SwipeableTaskCard(
                            details = details,
                            now = now,
                            onToggle = { onToggle(details.task) },
                            onClick = { onTaskClick(details) },
                            onLeftActions = { onTaskActions(details) }
                        )
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = onAdd,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
            containerColor = Accent.EvaRed,
            contentColor = androidx.compose.ui.graphics.Color.White
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "新建任务")
        }
    }
}
