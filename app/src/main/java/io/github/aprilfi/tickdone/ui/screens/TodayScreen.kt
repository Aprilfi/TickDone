package io.github.aprilfi.tickdone.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.aprilfi.tickdone.data.model.TaskWithDetails
import io.github.aprilfi.tickdone.ui.components.EmptyState
import io.github.aprilfi.tickdone.ui.components.TaskCard
import io.github.aprilfi.tickdone.ui.theme.PriorityColor
import io.github.aprilfi.tickdone.util.groupToday
import io.github.aprilfi.tickdone.util.todayTitle

@Composable
fun TodayScreen(
    tasks: List<TaskWithDetails>,
    onToggle: (io.github.aprilfi.tickdone.data.model.Task) -> Unit,
    onTaskClick: (TaskWithDetails) -> Unit,
    onAdd: () -> Unit
) {
    val now = remember { System.currentTimeMillis() }
    val groups = remember(tasks) { groupToday(tasks, now) }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Column(Modifier.padding(top = 8.dp, bottom = 4.dp)) {
                    Text(
                        text = "今天",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = todayTitle(now),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (groups.isEmpty) {
                item { EmptyState("今天没有待办，享受轻松的一天 ☕") }
            }
            if (groups.overdue.isNotEmpty()) {
                item {
                    Text(
                        text = "已逾期",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = PriorityColor.High,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                items(groups.overdue, key = { it.task.id }) { details ->
                    TaskCard(
                        details = details,
                        now = now,
                        onToggle = { onToggle(details.task) },
                        onClick = { onTaskClick(details) }
                    )
                }
            }
            if (groups.today.isNotEmpty()) {
                item {
                    Text(
                        text = "今天",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                items(groups.today, key = { it.task.id }) { details ->
                    TaskCard(
                        details = details,
                        now = now,
                        onToggle = { onToggle(details.task) },
                        onClick = { onTaskClick(details) }
                    )
                }
            }
        }
        FloatingActionButton(
            onClick = onAdd,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "新建任务")
        }
    }
}
