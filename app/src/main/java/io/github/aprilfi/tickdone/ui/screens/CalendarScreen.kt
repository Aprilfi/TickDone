package io.github.aprilfi.tickdone.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aprilfi.tickdone.MainViewModel
import io.github.aprilfi.tickdone.data.model.Task
import io.github.aprilfi.tickdone.data.model.TaskWithDetails
import io.github.aprilfi.tickdone.ui.components.AddTaskSheet
import io.github.aprilfi.tickdone.ui.components.EmptyState
import io.github.aprilfi.tickdone.ui.components.SwipeableTaskCard
import io.github.aprilfi.tickdone.ui.theme.PriorityColor
import io.github.aprilfi.tickdone.util.formatShortDate
import io.github.aprilfi.tickdone.util.isOverdue
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

@Composable
fun CalendarScreen(
    vm: MainViewModel,
    onToggle: (Task) -> Unit,
    onTaskClick: (TaskWithDetails) -> Unit,
    onTaskActions: (TaskWithDetails) -> Unit
) {
    val tasks by vm.allTasks.collectAsStateWithLifecycle()
    var displayedMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var showAdd by remember { mutableStateOf(false) }
    var addDate by remember { mutableStateOf(LocalDate.now()) }
    val zone = ZoneId.systemDefault()
    val now = System.currentTimeMillis()
    val monthTitle = displayedMonth.format(DateTimeFormatter.ofPattern("yyyy年M月", Locale.CHINA))

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Text(
            text = "日历",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 24.dp, bottom = 4.dp)
        )

        var dragAccum by remember { mutableStateOf(0f) }
        Column(
            Modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragAccum = 0f },
                        onDragEnd = {
                            if (abs(dragAccum) > 220f) {
                                displayedMonth = displayedMonth.plusMonths(if (dragAccum > 0) -1 else 1)
                            }
                        },
                        onDragCancel = { dragAccum = 0f },
                        onHorizontalDrag = { change, amount ->
                            change.consume()
                            dragAccum += amount
                        }
                    )
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .combinedClickable(onClick = { displayedMonth = YearMonth.now() }),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = monthTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "今天",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            MonthGrid(
                month = displayedMonth,
                selected = selectedDate,
                tasks = tasks,
                now = now,
                onSelect = { selectedDate = it },
                onLongPress = {
                    addDate = it
                    showAdd = true
                }
            )
        }

        DayAgenda(
            date = selectedDate,
            tasks = tasks,
            now = now,
            onToggle = onToggle,
            onTaskClick = onTaskClick,
            onTaskActions = onTaskActions,
            modifier = Modifier.weight(1f)
        )
    }

    if (showAdd) {
        AddTaskSheet(
            vm = vm,
            targetListId = -1L,
            initialDueAt = addDate.atStartOfDay(zone).toInstant().toEpochMilli(),
            onDismiss = { showAdd = false }
        )
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    selected: LocalDate,
    tasks: List<TaskWithDetails>,
    now: Long,
    onSelect: (LocalDate) -> Unit,
    onLongPress: (LocalDate) -> Unit
) {
    val zone = ZoneId.systemDefault()
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val offset = month.atDay(1).dayOfWeek.value - 1
    Column {
        Row(Modifier.fillMaxWidth()) {
            listOf("一", "二", "三", "四", "五", "六", "日").forEach { label ->
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        for (week in 0..5) {
            Row(Modifier.fillMaxWidth()) {
                for (dow in 0..6) {
                    val idx = week * 7 + dow - offset
                    val date = if (idx in 0 until month.lengthOfMonth()) month.atDay(idx + 1) else null
                    Box(Modifier.weight(1f).aspectRatio(1.05f).padding(2.dp)) {
                        if (date != null) {
                            DayCell(
                                date = date,
                                isToday = date == today,
                                isSelected = date == selected,
                                overdueCount = tasks.count {
                                    !it.task.completed && it.task.dueAt != null &&
                                        Instant.ofEpochMilli(it.task.dueAt!!).atZone(zone).toLocalDate() == date &&
                                        isOverdue(it.task, now)
                                },
                                openCount = tasks.count {
                                    !it.task.completed && it.task.dueAt != null &&
                                        Instant.ofEpochMilli(it.task.dueAt!!).atZone(zone).toLocalDate() == date
                                },
                                onClick = { onSelect(date) },
                                onLongClick = { onLongPress(date) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    isToday: Boolean,
    isSelected: Boolean,
    overdueCount: Int,
    openCount: Int,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val bg = when {
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surface
    }
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg, shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Box(
                modifier = Modifier
                    .size(if (isToday) 22.dp else 20.dp)
                    .background(
                        if (isToday) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent,
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${date.dayOfMonth}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isToday) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                repeat(minOf(openCount, 3)) { i ->
                    Box(
                        Modifier
                            .size(4.dp)
                            .background(
                                if (i < overdueCount) PriorityColor.High else MaterialTheme.colorScheme.primary,
                                CircleShape
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun DayAgenda(
    date: LocalDate,
    tasks: List<TaskWithDetails>,
    now: Long,
    onToggle: (Task) -> Unit,
    onTaskClick: (TaskWithDetails) -> Unit,
    onTaskActions: (TaskWithDetails) -> Unit,
    modifier: Modifier = Modifier
) {
    val zone = ZoneId.systemDefault()
    val dayTasks = tasks.filter {
        it.task.dueAt != null &&
            Instant.ofEpochMilli(it.task.dueAt!!).atZone(zone).toLocalDate() == date
    }.sortedWith(compareBy({ it.task.completed }, { it.task.dueAt }))

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = if (date == LocalDate.now()) {
                    "今天 · ${formatShortDate(date.atStartOfDay(zone).toInstant().toEpochMilli())}"
                } else {
                    formatShortDate(date.atStartOfDay(zone).toInstant().toEpochMilli())
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (dayTasks.isEmpty()) {
            item { EmptyState("这一天没有任务，长按日期格可快速新建") }
        }
        items(dayTasks, key = { it.task.id }) { details ->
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
