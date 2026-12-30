package io.github.aprilfi.tickdone.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aprilfi.tickdone.MainViewModel
import io.github.aprilfi.tickdone.data.model.Countdown
import io.github.aprilfi.tickdone.data.model.Task
import io.github.aprilfi.tickdone.data.model.TaskWithDetails
import io.github.aprilfi.tickdone.ui.components.AddTaskSheet
import io.github.aprilfi.tickdone.ui.components.EmptyState
import io.github.aprilfi.tickdone.ui.components.SwipeableTaskCard
import io.github.aprilfi.tickdone.ui.theme.Accent
import io.github.aprilfi.tickdone.util.HolidayData
import io.github.aprilfi.tickdone.util.CountdownUtil
import io.github.aprilfi.tickdone.util.Lunar
import io.github.aprilfi.tickdone.util.Quadrants
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val LegalGreen = Color(0xFF3BA55D)
private val GridLine = Color(0xFFE4E2DE)
private val AdjacentText = Color(0xFFC9C5BE)

@Composable
fun CalendarScreen(
    vm: MainViewModel,
    onToggle: (Task) -> Unit,
    onTaskClick: (TaskWithDetails) -> Unit,
    onTaskActions: (TaskWithDetails) -> Unit
) {
    val tasks by vm.allTasks.collectAsStateWithLifecycle()
    val countdowns by vm.countdowns.collectAsStateWithLifecycle()
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var dayPage by remember { mutableStateOf<LocalDate?>(null) }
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

    fun select(date: LocalDate) {
        selectedDate = date
        val target = months.indexOf(YearMonth.from(date))
        if (target >= 0 && target != pagerState.currentPage) {
            scope.launch { pagerState.animateScrollToPage(target) }
        }
    }

    BackHandler(enabled = dayPage != null) { dayPage = null }

    val currentPage = dayPage
    if (currentPage != null) {
        DayTasksPage(
            date = currentPage,
            tasks = tasks,
            now = now,
            onBack = { dayPage = null },
            onToggle = onToggle,
            onTaskClick = onTaskClick,
            onTaskActions = onTaskActions,
            onAdd = {
                addDate = currentPage
                showAdd = true
            }
        )
    } else {
        Column(Modifier.fillMaxSize()) {
            Text(
                text = "日程概览",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 2.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 6.dp)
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
                    text = "长按日期查看当天任务",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "  今天",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            WeekdayHeader()

            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .drawBehind {
                        drawLine(GridLine, Offset(0f, 0f), Offset(size.width, 0f), 1f)
                        drawLine(GridLine, Offset(0f, 0f), Offset(0f, size.height), 1f)
                    }
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    MonthGrid(
                        month = months[page],
                        selected = selectedDate,
                        tasks = tasks,
                        countdowns = countdowns,
                        now = now,
                        onSelect = { selectedDate = it },
                        onJump = { select(it) },
                        onLongPress = {
                            select(it)
                            dayPage = it
                        }
                    )
                }
            }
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
private fun WeekdayHeader() {
    Row(
        Modifier
            .fillMaxWidth()
            .height(24.dp)
            .drawBehind {
                drawLine(GridLine, Offset(0f, size.height), Offset(size.width, size.height), 1f)
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日").forEachIndexed { index, label ->
            Text(
                text = label,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .drawBehind {
                        if (index < 6) {
                            drawLine(
                                GridLine,
                                Offset(size.width, 0f),
                                Offset(size.width, size.height),
                                1f
                            )
                        }
                    },
                textAlign = TextAlign.Center,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = Accent.EvaRed
            )
        }
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    selected: LocalDate,
    tasks: List<TaskWithDetails>,
    countdowns: List<Countdown>,
    now: Long,
    onSelect: (LocalDate) -> Unit,
    onJump: (LocalDate) -> Unit,
    onLongPress: (LocalDate) -> Unit
) {
    val zone = ZoneId.systemDefault()
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val cells = cellsOf(month)
    Column(Modifier.fillMaxSize()) {
        cells.chunked(7).forEach { week ->
            Row(Modifier.weight(1f).fillMaxWidth()) {
                week.forEachIndexed { index, cell ->
                    val isLastCol = index == 6
                    DayCell(
                        cell = cell,
                        isToday = cell.date == today,
                        isSelected = cell.date == selected,
                        cellCountdowns = if (cell.adjacent) emptyList() else countdowns.filter {
                            CountdownUtil.nextOccurrence(it, today) == cell.date
                        },
                        cellTasks = if (cell.adjacent) emptyList() else tasks.filter {
                            !it.task.completed && it.task.dueAt != null &&
                                Instant.ofEpochMilli(it.task.dueAt!!).atZone(zone).toLocalDate() == cell.date
                        }.sortedBy { it.task.dueAt },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        showRightLine = !isLastCol,
                        onClick = { if (cell.adjacent) onJump(cell.date) else onSelect(cell.date) },
                        onLongClick = { onLongPress(cell.date) }
                    )
                }
            }
        }
    }
}

private data class GridCell(val date: LocalDate, val adjacent: Boolean)

private fun cellsOf(month: YearMonth): List<GridCell> {
    val lead = month.atDay(1).dayOfWeek.value - 1
    val prev = month.minusMonths(1)
    val list = mutableListOf<GridCell>()
    for (i in 0 until lead) {
        list.add(GridCell(prev.atDay(prev.lengthOfMonth() - lead + 1 + i), true))
    }
    for (d in 1..month.lengthOfMonth()) list.add(GridCell(month.atDay(d), false))
    val next = month.plusMonths(1)
    var d = 1
    while (list.size < 42) {
        list.add(GridCell(next.atDay(d), true))
        d++
    }
    return list
}

@Composable
private fun DayCell(
    cell: GridCell,
    isToday: Boolean,
    isSelected: Boolean,
    cellCountdowns: List<Countdown>,
    cellTasks: List<TaskWithDetails>,
    modifier: Modifier = Modifier,
    showRightLine: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val holidayName = HolidayData.primaryName(cell.date)
    val isLegal = HolidayData.isLegalDay(cell.date)
    Box(
        modifier = modifier
            .drawBehind {
                if (showRightLine) {
                    drawLine(GridLine, Offset(size.width, 0f), Offset(size.width, size.height), 1f)
                }
                drawLine(GridLine, Offset(0f, size.height), Offset(size.width, size.height), 1f)
            }
            .then(
                if (isSelected) Modifier.border(1.dp, Accent.EvaRed) else Modifier
            )
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(3.dp)
    ) {
        if (cellCountdowns.isNotEmpty()) {
            Icon(
                Icons.Rounded.Cake,
                contentDescription = null,
                tint = Accent.EvaRed,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 2.dp, start = 2.dp)
                    .size(13.dp)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(start = 3.dp, end = 3.dp, top = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${cell.date.dayOfMonth}",
                    fontSize = 11.sp,
                    lineHeight = 12.sp,
                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                    style = androidx.compose.ui.text.TextStyle(
                        platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                    ),
                    color = when {
                        isSelected -> Accent.QingLan
                        cell.adjacent -> AdjacentText
                        isToday -> Accent.EvaRed
                        else -> Color(0xFF333333)
                    }
                )
                Text(
                    text = holidayName ?: Lunar.dayLabel(cell.date),
                    fontSize = 8.sp,
                    lineHeight = 9.sp,
                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = androidx.compose.ui.text.TextStyle(
                        platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                    ),
                    color = when {
                        isSelected -> Accent.QingLan
                        cell.adjacent -> AdjacentText
                        isLegal -> LegalGreen
                        else -> Color(0xFF9A948B)
                    }
                )
            }

            if (cellTasks.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 1.dp),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    cellTasks.take(3).forEach { details ->
                        val color = Quadrants.color(details.task.quadrant)
                            .takeIf { it != Color.Transparent } ?: Color(0xFF4C8DD8)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .background(color, RoundedCornerShape(3.dp))
                                .padding(horizontal = 3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = details.task.title,
                                fontSize = 8.sp,
                                lineHeight = 9.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = Color.White,
                                style = androidx.compose.ui.text.TextStyle(
                                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(
                                        includeFontPadding = false
                                    )
                                )
                            )
                        }
                    }
                }
            }
        }

        if (isLegal) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 2.dp)
                    .size(13.dp)
                    .background(LegalGreen, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "休",
                    fontSize = 7.sp,
                    lineHeight = 8.sp,
                    color = Color.White,
                    style = androidx.compose.ui.text.TextStyle(
                        platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                    )
                )
            }
        }

    }
}

@Composable
private fun DayTasksPage(
    date: LocalDate,
    tasks: List<TaskWithDetails>,
    now: Long,
    onBack: () -> Unit,
    onToggle: (Task) -> Unit,
    onTaskClick: (TaskWithDetails) -> Unit,
    onTaskActions: (TaskWithDetails) -> Unit,
    onAdd: () -> Unit
) {
    val zone = ZoneId.systemDefault()
    val dayTasks = tasks.filter {
        it.task.dueAt != null &&
            Instant.ofEpochMilli(it.task.dueAt!!).atZone(zone).toLocalDate() == date
    }.sortedWith(compareBy({ it.task.completed }, { it.task.dueAt }))
    val holidayNames = HolidayData.holidaysOfDay(date).map { it.name }
    val weekday = date.format(DateTimeFormatter.ofPattern("EEEE", Locale.CHINA))

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "返回",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column {
                    Text(
                        text = "${date.monthValue}月${date.dayOfMonth}日 $weekday",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (holidayNames.isNotEmpty()) {
                        Text(
                            text = "🎉 " + holidayNames.joinToString(" · "),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (dayTasks.isEmpty()) {
                    item { EmptyState("这一天没有任务，点右下角按钮新建") }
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
        FloatingActionButton(
            onClick = onAdd,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
            containerColor = Accent.EvaRed,
            contentColor = Color.White
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "新建任务")
        }
    }
}
