package io.github.aprilfi.tickdone.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

enum class CalendarMode { MONTH, WEEK, AGENDA }

@Composable
fun CalendarScreen(
    vm: MainViewModel,
    onToggle: (Task) -> Unit,
    onTaskClick: (TaskWithDetails) -> Unit,
    onTaskActions: (TaskWithDetails) -> Unit
) {
    val tasks by vm.allTasks.collectAsStateWithLifecycle()
    var mode by rememberSaveable { mutableStateOf(CalendarMode.MONTH) }
    var displayedMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var showAdd by remember { mutableStateOf(false) }
    var addDate by remember { mutableStateOf(LocalDate.now()) }
    val zone = ZoneId.systemDefault()
    val now = System.currentTimeMillis()
    val monthTitle = displayedMonth.format(DateTimeFormatter.ofPattern("yyyy年M月", Locale.CHINA))

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "日历",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            CalendarMode.entries.forEach { m ->
                FilterChip(
                    selected = mode == m,
                    onClick = { mode = m },
                    label = {
                        Text(
                            when (m) {
                                CalendarMode.MONTH -> "月"
                                CalendarMode.WEEK -> "周"
                                CalendarMode.AGENDA -> "日程"
                            }
                        )
                    }
                )
            }
        }

        when (mode) {
            CalendarMode.MONTH -> {
                MonthHeader(monthTitle, onPrev = { displayedMonth = displayedMonth.minusMonths(1) }, onNext = { displayedMonth = displayedMonth.plusMonths(1) })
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
            CalendarMode.WEEK -> {
                WeekStrip(
                    anchor = selectedDate,
                    selected = selectedDate,
                    tasks = tasks,
                    now = now,
                    onSelect = { selectedDate = it }
                )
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
            CalendarMode.AGENDA -> AgendaList(
                tasks = tasks,
                now = now,
                onToggle = onToggle,
                onTaskClick = onTaskClick,
                onTaskActions = onTaskActions
            )
        }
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
private fun MonthHeader(title: String, onPrev: () -> Unit, onNext: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Text("‹ 上月", modifier = Modifier.combinedClickable(onClick = onPrev).padding(8.dp), color = MaterialTheme.colorScheme.primary)
        Text("下月 ›", modifier = Modifier.combinedClickable(onClick = onNext).padding(8.dp), color = MaterialTheme.colorScheme.primary)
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
private fun WeekStrip(
    anchor: LocalDate,
    selected: LocalDate,
    tasks: List<TaskWithDetails>,
    now: Long,
    onSelect: (LocalDate) -> Unit
) {
    val zone = ZoneId.systemDefault()
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val monday = anchor.minusDays((anchor.dayOfWeek.value - 1).toLong())
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        (0..6).forEach { offset ->
            val date = monday.plusDays(offset.toLong())
            Box(Modifier.weight(1f).padding(2.dp)) {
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
                    onLongClick = { onSelect(date) }
                )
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
                text = if (date == LocalDate.now()) "今天 · ${formatShortDate(date.atStartOfDay(zone).toInstant().toEpochMilli())}" else formatShortDate(date.atStartOfDay(zone).toInstant().toEpochMilli()),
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

@Composable
private fun AgendaList(
    tasks: List<TaskWithDetails>,
    now: Long,
    onToggle: (Task) -> Unit,
    onTaskClick: (TaskWithDetails) -> Unit,
    onTaskActions: (TaskWithDetails) -> Unit
) {
    val zone = ZoneId.systemDefault()
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val open = tasks.filter { !it.task.completed && it.task.dueAt != null }
        .sortedBy { it.task.dueAt }

    LazyColumn(
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val overdue = open.filter { (it.task.dueAt ?: 0L) < today.atStartOfDay(zone).toInstant().toEpochMilli() }
        if (overdue.isNotEmpty()) {
            item {
                Text("已逾期", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = PriorityColor.High)
            }
            items(overdue, key = { it.task.id }) { details ->
                SwipeableTaskCard(details, now, { onToggle(details.task) }, { onTaskClick(details) }, { onTaskActions(details) })
            }
        }
        (0..13).forEach { offset ->
            val date = today.plusDays(offset.toLong())
            val dayTasks = open.filter {
                Instant.ofEpochMilli(it.task.dueAt!!).atZone(zone).toLocalDate() == date
            }
            if (dayTasks.isNotEmpty()) {
                item {
                    val label = when (offset) {
                        0 -> "今天"
                        1 -> "明天"
                        else -> formatShortDate(date.atStartOfDay(zone).toInstant().toEpochMilli())
                    }
                    Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                items(dayTasks, key = { it.task.id }) { details ->
                    SwipeableTaskCard(details, now, { onToggle(details.task) }, { onTaskClick(details) }, { onTaskActions(details) })
                }
            }
        }
        if (open.isEmpty()) {
            item { EmptyState("最近两周没有带日期的任务") }
        }
    }
}
