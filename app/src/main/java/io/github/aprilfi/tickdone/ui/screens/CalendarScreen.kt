package io.github.aprilfi.tickdone.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aprilfi.tickdone.MainViewModel
import io.github.aprilfi.tickdone.data.model.Task
import io.github.aprilfi.tickdone.data.model.TaskWithDetails
import io.github.aprilfi.tickdone.ui.components.AddTaskSheet
import io.github.aprilfi.tickdone.ui.components.EmptyState
import io.github.aprilfi.tickdone.ui.components.SwipeableTaskCard
import io.github.aprilfi.tickdone.util.HolidayData
import io.github.aprilfi.tickdone.util.formatShortDate
import io.github.aprilfi.tickdone.util.isOverdue
import io.github.aprilfi.tickdone.ui.theme.PriorityColor
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val LegalGreen = Color(0xFF3BA55D)
private val LegalGreenDark = Color(0xFF2E7D46)

@Composable
fun CalendarScreen(
    vm: MainViewModel,
    onToggle: (Task) -> Unit,
    onTaskClick: (TaskWithDetails) -> Unit,
    onTaskActions: (TaskWithDetails) -> Unit
) {
    val tasks by vm.allTasks.collectAsStateWithLifecycle()
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var showAdd by remember { mutableStateOf(false) }
    var addDate by remember { mutableStateOf(LocalDate.now()) }
    val zone = ZoneId.systemDefault()
    val now = System.currentTimeMillis()
    val scope = rememberCoroutineScope()

    val months = remember {
        val current = YearMonth.now()
        (-12..12).map { current.plusMonths(it.toLong()) }
    }
    val pagerState = rememberPagerState(initialPage = 12, pageCount = { months.size })
    val displayedMonth = months[pagerState.currentPage]
    val monthTitle = displayedMonth.format(DateTimeFormatter.ofPattern("yyyy年M月", Locale.CHINA))
    val currentWeeks = weeksOf(displayedMonth)

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Text(
            text = "日历",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .combinedClickable(onClick = {
                    selectedDate = LocalDate.now()
                    scope.launch { pagerState.animateScrollToPage(12) }
                }),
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

        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val cellWidth = maxWidth / 7
            val pagerHeight = 26.dp + cellWidth * 1.0526f * currentWeeks
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth().height(pagerHeight)
            ) { page ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    MonthGrid(
                        month = months[page],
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
            }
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
    val totalWeeks = weeksOf(month)
    Column {
        Row(
            Modifier.fillMaxWidth().height(22.dp).padding(bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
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
        for (week in 0 until totalWeeks) {
            Row(Modifier.fillMaxWidth()) {
                for (dow in 0..6) {
                    val idx = week * 7 + dow - offset
                    val date = if (idx in 0 until month.lengthOfMonth()) month.atDay(idx + 1) else null
                    Box(Modifier.weight(1f).aspectRatio(0.95f).padding(1.dp)) {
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
                                holidayName = HolidayData.primaryName(date),
                                isLegalDay = HolidayData.isLegalDay(date),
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

private fun weeksOf(month: YearMonth): Int =
    (month.atDay(1).dayOfWeek.value - 1 + month.lengthOfMonth() + 6) / 7

@Composable
private fun DayCell(
    date: LocalDate,
    isToday: Boolean,
    isSelected: Boolean,
    overdueCount: Int,
    openCount: Int,
    holidayName: String?,
    isLegalDay: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val circleColor = when {
        isSelected && isLegalDay -> LegalGreenDark
        isSelected -> MaterialTheme.colorScheme.primary
        isLegalDay -> LegalGreen
        else -> Color.Transparent
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(color = circleColor, shape = CircleShape)
                    .then(
                        if (isToday && !isSelected && !isLegalDay) {
                            Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${date.dayOfMonth}",
                    fontSize = 14.sp,
                    color = when {
                        circleColor != Color.Transparent -> Color.White
                        isToday -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
            }
            Text(
                text = holidayName ?: "",
                style = androidx.compose.ui.text.TextStyle(
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (isLegalDay) LegalGreen else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (openCount > 0) {
                Box(
                    modifier = Modifier.size(width = 11.dp, height = 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                        repeat(minOf(openCount, 3)) { i ->
                            Box(
                                Modifier
                                    .size(3.dp)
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
    val holidayNames = HolidayData.holidaysOfDay(date).map { it.name }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(top = 0.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        item {
            Column {
                Text(
                    text = if (date == LocalDate.now()) {
                        "今天 · ${formatShortDate(date.atStartOfDay(zone).toInstant().toEpochMilli())}"
                    } else {
                        formatShortDate(date.atStartOfDay(zone).toInstant().toEpochMilli())
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (holidayNames.isNotEmpty()) {
                    Text(
                        text = "🎉 " + holidayNames.joinToString(" · "),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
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
