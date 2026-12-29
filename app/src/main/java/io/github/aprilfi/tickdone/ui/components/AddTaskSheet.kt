package io.github.aprilfi.tickdone.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.aprilfi.tickdone.MainViewModel
import io.github.aprilfi.tickdone.data.model.Task
import io.github.aprilfi.tickdone.ui.theme.Accent
import io.github.aprilfi.tickdone.util.Quadrants
import io.github.aprilfi.tickdone.util.QuickParser
import io.github.aprilfi.tickdone.util.dateOf
import io.github.aprilfi.tickdone.util.formatShortDate
import io.github.aprilfi.tickdone.util.startOfDay
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

private val SegmentTrack = Color(0xFFEFECE6)
private val ToolCircle = Color(0xFFECEAE4)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTaskSheet(
    vm: MainViewModel,
    targetListId: Long,
    onDismiss: () -> Unit,
    initialDueAt: Long? = null
) {
    val today = remember { LocalDate.now() }
    val todayStartMillis = remember { startOfDay(System.currentTimeMillis()) }
    val tomorrowStartMillis = remember { todayStartMillis + 86_400_000L }
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 320.dp.toPx() }
    val stateHolder = remember { arrayOfNulls<SheetState>(1) }
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { target ->
            if (target == SheetValue.Hidden) {
                val st = stateHolder[0]
                if (st == null) return@rememberModalBottomSheetState true
                val offset = st.requireOffset()
                offset == 0f || offset > dismissThresholdPx
            } else {
                true
            }
        }
    )
    stateHolder[0] = sheetState

    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var dueAt by remember { mutableStateOf(initialDueAt ?: todayStartMillis) }
    var hasTime by remember { mutableStateOf(false) }
    var quadrant by remember { mutableIntStateOf(Task.QUADRANT_UNCLASSIFIED) }
    var tagNames by remember { mutableStateOf<List<String>>(emptyList()) }
    var reminderOffset by remember { mutableStateOf<Int?>(null) }
    var repeatRule by remember { mutableStateOf<String?>(null) }
    var showReminder by remember { mutableStateOf(false) }
    var showRepeat by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    val submit = {
        val cleanedTitle = QuickParser.parse(title).title
        vm.addTaskWithTagNames(
            targetListId,
            cleanedTitle,
            dueAt,
            hasTime,
            quadrant,
            reminderOffset,
            tagNames,
            notes,
            repeatRule,
            false
        )
        onDismiss()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 6.dp, bottom = 2.dp)
                    .width(32.dp)
                    .height(3.dp)
                    .background(Color(0xFFD8D5CF), RoundedCornerShape(2.dp))
            )
        }
    ) {
        val statusBarsTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val sheetHeight = maxHeight - statusBarsTop - 82.dp
            Box(Modifier.fillMaxWidth().height(sheetHeight)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(sheetHeight)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(top = 44.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                PlainField(
                    value = title,
                    onValueChange = { new ->
                        title = new
                        val parsed = QuickParser.parse(new)
                        if (parsed.dueAt != null) {
                            dueAt = parsed.dueAt
                            hasTime = parsed.hasTime
                        }
                        tagNames = parsed.tags
                    },
                    placeholder = "准备做什么？",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(Color.White, RoundedCornerShape(12.dp)),
                    bottomLine = false
                )

                PlainField(
                    value = notes,
                    onValueChange = { notes = it },
                    placeholder = "添加描述",
                    singleLine = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                        .background(Color.White, RoundedCornerShape(12.dp)),
                    bottomLine = true
                )

                if (tagNames.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        tagNames.forEach { name ->
                            InputChip(
                                selected = true,
                                onClick = { tagNames = tagNames - name },
                                label = { Text("#$name") },
                                trailingIcon = {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "清除",
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            )
                        }
                    }
                }

                DateSegmentBar(
                    dueAt = dueAt,
                    today = today,
                    onToday = {
                        dueAt = todayStartMillis
                        hasTime = false
                    },
                    onTomorrow = {
                        dueAt = tomorrowStartMillis
                        hasTime = false
                    },
                    onPick = { showDatePicker = true }
                )

                PriorityBar(
                    selected = quadrant,
                    onSelect = { quadrant = it },
                    modifier = Modifier.padding(top = 10.dp)
                )

                if (showReminder) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val options: List<Pair<Int?, String>> = if (hasTime) {
                            listOf(
                                null to "不提醒", 0 to "准时", 10 to "提前 10 分钟",
                                30 to "提前 30 分钟", 60 to "提前 1 小时", 1440 to "提前 1 天"
                            )
                        } else {
                            listOf(null to "不提醒", 0 to "当天 9:00")
                        }
                        options.forEach { (offset, label) ->
                            FilterChip(
                                selected = reminderOffset == offset,
                                onClick = { reminderOffset = offset },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                if (showRepeat) {
                    RepeatSelector(repeatRule) { repeatRule = it }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircleToolButton(onClick = { showReminder = !showReminder }) {
                        Icon(
                            Icons.Rounded.Alarm,
                            contentDescription = "提醒",
                            modifier = Modifier.size(20.dp),
                            tint = if (showReminder) Accent.EvaRed else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    CircleToolButton(onClick = { showRepeat = !showRepeat }) {
                        Icon(
                            Icons.Rounded.Loop,
                            contentDescription = "重复",
                            modifier = Modifier.size(20.dp),
                            tint = if (showRepeat) Accent.EvaRed else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.weight(1f))
                }
            }
                Text(
                    "添加",
                    color = if (title.isNotBlank()) Accent.EvaRed else Accent.EvaRed.copy(alpha = 0.35f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 8.dp, end = 20.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            enabled = title.isNotBlank()
                        ) { submit() }
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }
    }

    if (showDatePicker) {
        Dialog(
            onDismissRequest = { showDatePicker = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            CompactDatePicker(selectedMillis = dueAt ?: todayStartMillis) { pickedMillis ->
                dueAt = pickedMillis
                hasTime = false
                showDatePicker = false
            }
        }
    }
}

@Composable
private fun PlainField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    bottomLine: Boolean = false
) {
    Box(modifier) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxSize(),
            singleLine = singleLine,
            textStyle = TextStyle(
                fontSize = 15.sp,
                lineHeight = 20.sp,
                color = Color(0xFF1A1A1C)
            ),
            cursorBrush = SolidColor(Accent.EvaRed),
            decorationBox = { innerTextField ->
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart
                ) {
                    if (value.isEmpty()) {
                        Text(
                            placeholder,
                            fontSize = 15.sp,
                            color = Color(0xFF9A948B)
                        )
                    }
                    innerTextField()
                }
            }
        )
        if (bottomLine) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(1.dp)
                    .background(Color(0xFFE0DED9))
            )
        }
    }
}

@Composable
private fun DateSegmentBar(
    dueAt: Long?,
    today: LocalDate,
    onToday: () -> Unit,
    onTomorrow: () -> Unit,
    onPick: () -> Unit
) {
    val dueDate = dueAt?.let { dateOf(it) }
    val isToday = dueDate == today
    val isTomorrow = dueDate == today.plusDays(1)
    val customLabel = if (isToday || isTomorrow) "选择日期" else dueAt?.let { formatShortDate(it) } ?: "选择日期"

    Row(
        modifier = Modifier
            .fillMaxWidth(0.66f)
            .background(SegmentTrack, RoundedCornerShape(50))
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Segment("今天", isToday, Modifier.weight(1f), onClick = onToday)
        Segment("明天", isTomorrow, Modifier.weight(1f), onClick = onTomorrow)
        Segment(
            customLabel,
            !isToday && !isTomorrow,
            Modifier.weight(1f),
            onClick = onPick,
            expandIndicator = true
        )
    }
}

@Composable
private fun Segment(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    expandIndicator: Boolean = false
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Accent.EvaRed else Color.Transparent, RoundedCornerShape(50))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 3.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                label,
                color = if (selected) Color.White else Color(0xFF6B675F),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (expandIndicator) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .background(
                            if (selected) Color.White.copy(alpha = 0.28f) else Color(0xFFD8D3CA),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = if (selected) Color.White else Color(0xFF6B675F),
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PriorityBar(
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(SegmentTrack, RoundedCornerShape(50))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        listOf(
            Quadrants.IMPORTANT_URGENT,
            Quadrants.IMPORTANT_NOT_URGENT,
            Quadrants.NOT_IMPORTANT_URGENT,
            Quadrants.NOT_IMPORTANT_NOT_URGENT
        ).forEach { quadrant ->
            val color = Quadrants.color(quadrant)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (selected == quadrant) color else Color.Transparent,
                        RoundedCornerShape(50)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelect(quadrant) }
                    .padding(vertical = 4.dp, horizontal = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    Quadrants.label(quadrant),
                    color = if (selected == quadrant) Color.White else color,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CircleToolButton(
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .background(ToolCircle, CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun CompactDatePicker(selectedMillis: Long, onPick: (Long) -> Unit) {
    val zone = remember { ZoneId.systemDefault() }
    val today = remember { LocalDate.now() }
    val selectedDate = dateOf(selectedMillis)
    var shown by remember { mutableStateOf(YearMonth.from(selectedDate)) }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 6.dp
    ) {
        Column(
            Modifier
                .width(300.dp)
                .pointerInput(shown) {
                    var total = 0f
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (total > 90.dp.toPx()) {
                                shown = shown.minusMonths(1)
                            } else if (total < -90.dp.toPx()) {
                                shown = shown.plusMonths(1)
                            }
                            total = 0f
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            total += dragAmount
                            change.consume()
                        }
                    )
                }
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            AnimatedContent(
                targetState = shown,
                transitionSpec = {
                    if (targetState > initialState) {
                        (slideInHorizontally { it } + fadeIn()) togetherWith
                            (slideOutHorizontally { -it } + fadeOut())
                    } else {
                        (slideInHorizontally { -it } + fadeIn()) togetherWith
                            (slideOutHorizontally { it } + fadeOut())
                    }
                }
            ) { month ->
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { shown = month.minusMonths(1) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ChevronLeft,
                                contentDescription = "上个月",
                                tint = Color(0xFF6B675F),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            "${month.year}年${month.monthValue}月",
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF1A1A1C)
                        )
                        IconButton(
                            onClick = { shown = month.plusMonths(1) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ChevronRight,
                                contentDescription = "下个月",
                                tint = Color(0xFF6B675F),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Row {
                        listOf("一", "二", "三", "四", "五", "六", "日").forEach { label ->
                            Text(
                                label,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(vertical = 4.dp),
                                textAlign = TextAlign.Center,
                                fontSize = 11.sp,
                                color = Color(0xFF9A948B)
                            )
                        }
                    }
                    cellsFor(month).chunked(7).forEach { week ->
                        Row {
                            week.forEach { day ->
                                DayCell(
                                    day = day,
                                    month = month,
                                    selectedDate = selectedDate,
                                    today = today,
                                    modifier = Modifier.weight(1f),
                                    onPick = onPick
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun cellsFor(month: YearMonth): List<Int?> {
    val lead = month.atDay(1).dayOfWeek.value - 1
    return buildList {
        repeat(lead) { add(null) }
        for (d in 1..month.lengthOfMonth()) add(d)
        while (size % 7 != 0) add(null)
    }
}

@Composable
private fun DayCell(
    day: Int?,
    month: YearMonth,
    selectedDate: LocalDate,
    today: LocalDate,
    modifier: Modifier,
    onPick: (Long) -> Unit
) {
    val zone = ZoneId.systemDefault()
    Box(
        modifier
            .height(38.dp),
        contentAlignment = Alignment.Center
    ) {
        if (day != null) {
            val date = month.atDay(day)
            val isSelected = date == selectedDate
            val isToday = date == today
            Box(
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) Accent.QingLan else Color.Transparent)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        onPick(date.atStartOfDay(zone).toInstant().toEpochMilli())
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "$day",
                    fontSize = 13.sp,
                    color = when {
                        isSelected -> Color.White
                        isToday -> Accent.EvaRed
                        else -> Color(0xFF333333)
                    }
                )
            }
        }
    }
}
