package io.github.aprilfi.tickdone.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.content.ContextCompat
import io.github.aprilfi.tickdone.MainViewModel
import io.github.aprilfi.tickdone.data.model.Task
import io.github.aprilfi.tickdone.ui.theme.Accent
import io.github.aprilfi.tickdone.util.Quadrants
import io.github.aprilfi.tickdone.util.QuickParser
import io.github.aprilfi.tickdone.util.Lunar
import io.github.aprilfi.tickdone.util.currentMinutesOfDay
import io.github.aprilfi.tickdone.util.dateOf
import io.github.aprilfi.tickdone.util.formatShortDate
import io.github.aprilfi.tickdone.util.startOfDay
import io.github.aprilfi.tickdone.data.sync.SystemCalendarSync
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

private val SegmentTrack = Color(0xFFEFECE6)
private val ToolCircle = Color(0xFFECEAE4)
private val TextMuted = Color(0xFF6F6A62)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTaskSheet(
    vm: MainViewModel,
    targetListId: Long,
    onDismiss: () -> Unit,
    initialDueAt: Long? = null,
    editTask: Task? = null,
    initialTags: List<String> = emptyList(),
    initialReminderOffset: Int? = null
) {
    val today = remember { LocalDate.now() }
    val todayStartMillis = remember { startOfDay(System.currentTimeMillis()) }
    val tomorrowStartMillis = remember { todayStartMillis + 86_400_000L }
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 320.dp.toPx() }
    val sheetTopY = remember { mutableFloatStateOf(0f) }
    val dragStartTopY = remember { mutableFloatStateOf(0f) }
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { target ->
            if (target == SheetValue.Hidden) {
                val start = if (dragStartTopY.floatValue <= 0f) {
                    sheetTopY.floatValue
                } else {
                    dragStartTopY.floatValue
                }
                val dragged = (sheetTopY.floatValue - start).coerceAtLeast(0f)
                dragged <= 0f || dragged > dismissThresholdPx
            } else {
                true
            }
        }
    )

    val titleFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { titleFocus.requestFocus() }

    var title by remember(editTask?.id) { mutableStateOf(editTask?.title ?: "") }
    var notes by remember(editTask?.id) { mutableStateOf(editTask?.notes ?: "") }
    var dueAt by remember(editTask?.id) {
        mutableStateOf(if (editTask != null) editTask.dueAt else (initialDueAt ?: todayStartMillis))
    }
    var hasTime by remember(editTask?.id) { mutableStateOf(editTask?.hasTime ?: false) }
    var quadrant by remember(editTask?.id) { mutableIntStateOf(editTask?.quadrant ?: Quadrants.NOT_IMPORTANT_NOT_URGENT) }
    var tagNames by remember(editTask?.id) { mutableStateOf(initialTags) }
    var reminderOffset by remember(editTask?.id) {
        mutableStateOf(initialReminderOffset ?: editTask?.calendarOffsetMinutes)
    }
    var appReminderOn by remember(editTask?.id) { mutableStateOf(initialReminderOffset != null) }
    var calendarReminderOn by remember(editTask?.id) {
        mutableStateOf(editTask?.calendarReminder == true)
    }
    var repeatRule by remember(editTask?.id) { mutableStateOf(editTask?.repeatRule) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var showRepeat by remember { mutableStateOf(true) }
    var showDatePicker by remember { mutableStateOf(false) }
    var selectedListId by remember(editTask?.id) { mutableStateOf(editTask?.listId ?: targetListId) }
    var listMenuOpen by remember { mutableStateOf(false) }
    val lists by vm.lists.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var pendingReminder by remember { mutableStateOf<Triple<Int, Boolean, Boolean>?>(null) }
    val calendarPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        pendingReminder?.let { (offset, appOn, _) ->
            reminderOffset = offset
            appReminderOn = appOn
            calendarReminderOn = granted
            pendingReminder = null
        }
    }

    val submit = {
        val cleanedTitle = QuickParser.parse(title).title
        val editing = editTask
        val reminderActive = (appReminderOn || calendarReminderOn) && reminderOffset != null
        val activeOffset = if (appReminderOn || calendarReminderOn) reminderOffset else null
        val due = dueAt
        val triggerPast = reminderActive && due != null && (
            if (hasTime) due - reminderOffset!! * 60_000L
            else due + reminderOffset!! * 60_000L
            ) <= System.currentTimeMillis()
        if (triggerPast) {
            Toast.makeText(context, "提醒时间已过，请调整提醒时间", Toast.LENGTH_SHORT).show()
        } else {
            if (editing != null) {
                vm.applyTaskEdit(
                    editing,
                    cleanedTitle,
                    notes,
                    dueAt,
                    hasTime,
                    quadrant,
                    repeatRule,
                    if (appReminderOn) reminderOffset else null,
                    if (calendarReminderOn) reminderOffset else null,
                    tagNames,
                    selectedListId
                )
            } else {
                vm.addTaskWithTagNames(
                    selectedListId,
                    cleanedTitle,
                    dueAt,
                    hasTime,
                    quadrant,
                    activeOffset,
                    tagNames,
                    notes,
                    repeatRule,
                    false,
                    calendarReminder = calendarReminderOn
                )
            }
            onDismiss()
        }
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
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .onGloballyPositioned { sheetTopY.floatValue = it.positionInWindow().y }
        ) {
            val sheetHeight = maxHeight - statusBarsTop - 82.dp
            Box(Modifier.fillMaxWidth().height(sheetHeight)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(sheetHeight)
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                dragStartTopY.floatValue = sheetTopY.floatValue
                                var change = down
                                while (true) {
                                    if (!change.pressed) break
                                    val event = awaitPointerEvent()
                                    change = event.changes.firstOrNull { it.id == down.id } ?: break
                                }
                            }
                        }
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(top = 4.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val current = lists.firstOrNull { it.id == selectedListId }
                        ?: lists.firstOrNull { it.isInbox }
                    Box {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFFF0EFEC), RoundedCornerShape(50))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { listMenuOpen = true }
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                if (current?.isInbox == true || current == null) "未分类" else current.name,
                                fontSize = 12.sp,
                                color = Color(0xFF4A4742),
                                maxLines = 1
                            )
                            Icon(
                                Icons.Rounded.ArrowDropDown,
                                contentDescription = null,
                                tint = Color(0xFF4A4742),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = listMenuOpen,
                            onDismissRequest = { listMenuOpen = false },
                            containerColor = Color.White,
                            shadowElevation = 8.dp,
                            border = BorderStroke(1.dp, Color(0xFFE5E2DC))
                        ) {
                            lists.forEach { l ->
                                DropdownMenuItem(
                                    text = { Text(l.name) },
                                    onClick = {
                                        selectedListId = l.id
                                        listMenuOpen = false
                                    }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        if (editTask != null) "保存" else "添加",
                        color = if (title.isNotBlank()) Accent.EvaRed else Accent.EvaRed.copy(alpha = 0.35f),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                enabled = title.isNotBlank()
                            ) { submit() }
                            .padding(horizontal = 12.dp)
                    )
                }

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
                    focusRequester = titleFocus,
                    bottomLine = false
                )

                PlainField(
                    value = notes,
                    onValueChange = { notes = it },
                    placeholder = "添加描述",
                    singleLine = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .background(Color.White, RoundedCornerShape(12.dp)),
                    textStyle = TextStyle(fontSize = 13.sp, lineHeight = 18.sp)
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

                Box(Modifier.padding(top = 6.dp)) {
                    Rule()
                }

                if (showRepeat) {
                    RepeatSelector(repeatRule) { repeatRule = it }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val displayOffset = reminderOffset ?: editTask?.calendarOffsetMinutes
                    if (displayOffset == null) {
                        CircleToolButton(onClick = { showReminderDialog = true }) {
                            Icon(
                                Icons.Rounded.Alarm,
                                contentDescription = "提醒",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Accent.EvaRed.copy(alpha = 0.12f), RoundedCornerShape(50))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { showReminderDialog = true }
                                .padding(start = 10.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Alarm,
                                contentDescription = "提醒",
                                modifier = Modifier.size(16.dp),
                                tint = Accent.EvaRed
                            )
                            Text(
                                reminderTimeText(displayOffset, hasTime, dueAt),
                                fontSize = 12.sp,
                                color = Accent.EvaRed
                            )
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEFEFED), CircleShape)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        reminderOffset = null
                                        appReminderOn = false
                                        calendarReminderOn = false
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "清除提醒",
                                    modifier = Modifier.size(8.dp),
                                    tint = Color(0xFF8A857D)
                                )
                            }
                        }
                    }
                    CircleToolButton(onClick = { showRepeat = !showRepeat }) {
                        Icon(
                            Icons.Rounded.Loop,
                            contentDescription = "重复",
                        modifier = Modifier.size(16.dp),
                            tint = if (showRepeat) Accent.EvaRed else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.weight(1f))
                }
            }
            }
        }
    }

    if (showReminderDialog) {
        val storedOffset = reminderOffset ?: editTask?.calendarOffsetMinutes
        val initialMinutes = when {
            storedOffset != null && hasTime ->
                (minutesOfDay(dueAt!!) - storedOffset + 1440) % 1440
            storedOffset != null -> storedOffset
            else -> currentMinutesOfDay()
        }
        ReminderTimeDialog(
            initialMinutes = initialMinutes,
            initialAppOn = true,
            initialCalendarOn = calendarReminderOn,
            onConfirm = { minutes, appOn, calendarOn, _, _ ->
                val effectiveOffset = if (!appOn && !calendarOn) {
                    null
                } else if (hasTime) {
                    maxOf(0, minutesOfDay(dueAt!!) - minutes)
                } else {
                    minutes
                }
                if (calendarOn && !SystemCalendarSync.hasPermission(context)) {
                    pendingReminder = Triple(effectiveOffset ?: 540, appOn, true)
                    calendarPermLauncher.launch(Manifest.permission.WRITE_CALENDAR)
                } else {
                    reminderOffset = effectiveOffset
                    appReminderOn = appOn && effectiveOffset != null
                    calendarReminderOn = calendarOn && effectiveOffset != null
                    if (effectiveOffset == null) {
                        appReminderOn = false
                        calendarReminderOn = false
                    }
                }
                showReminderDialog = false
            },
            onDismiss = { showReminderDialog = false }
        )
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

private fun minutesOfDay(millis: Long): Int {
    val time = java.time.Instant.ofEpochMilli(millis)
        .atZone(java.time.ZoneId.systemDefault()).toLocalTime()
    return time.hour * 60 + time.minute
}

private fun reminderTimeText(offset: Int, hasTime: Boolean, dueAt: Long?): String =
    if (hasTime) {
        val m = (minutesOfDay(dueAt!!) - offset + 1440) % 1440
        "%02d:%02d".format(m / 60, m % 60)
    } else {
        "%02d:%02d".format(offset / 60, offset % 60)
    }

@Composable
fun PlainField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    bottomLine: Boolean = false,
    textStyle: TextStyle = TextStyle(fontSize = 15.sp, lineHeight = 20.sp),
    focusRequester: FocusRequester? = null
) {
    Box(modifier) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxSize()
                .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier),
            singleLine = singleLine,
            textStyle = textStyle.copy(color = Color(0xFF1A1A1C)),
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
                            fontSize = textStyle.fontSize,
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
fun DateSegmentBar(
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
            .fillMaxWidth(0.8f)
            .background(SegmentTrack, RoundedCornerShape(50))
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Segment("今天", isToday, Modifier.weight(1f), onClick = onToday)
        Segment("明天", isTomorrow, Modifier.weight(1f), onClick = onTomorrow)
        Segment(
            customLabel,
            !isToday && !isTomorrow,
            Modifier.weight(1.6f),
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
fun PriorityBar(
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(SegmentTrack, RoundedCornerShape(50))
            .padding(2.dp),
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
                    .padding(vertical = 3.dp, horizontal = 2.dp),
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
fun CircleToolButton(
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(24.dp)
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
fun Rule() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Color(0xFFF0EFEC))
    )
}

@Composable
fun CompactDatePicker(selectedMillis: Long, onPick: (Long) -> Unit) {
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
                .width(320.dp)
                .pointerInput(shown) {
                    var total = 0f
                    var switched = false
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            total = 0f
                            switched = false
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            total += dragAmount
                            if (!switched) {
                                val threshold = 32.dp.toPx()
                                if (total > threshold) {
                                    shown = shown.minusMonths(1)
                                    switched = true
                                    total = 0f
                                } else if (total < -threshold) {
                                    shown = shown.plusMonths(1)
                                    switched = true
                                    total = 0f
                                }
                            }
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
                            week.forEach { cell ->
                                DayCell(
                                    cell = cell,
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

private data class CalendarCell(val day: Int, val adjacent: Boolean)

private fun cellsFor(month: YearMonth): List<CalendarCell> {
    val lead = month.atDay(1).dayOfWeek.value - 1
    val prev = month.minusMonths(1)
    val list = mutableListOf<CalendarCell>()
    for (i in 0 until lead) {
        list.add(CalendarCell(prev.lengthOfMonth() - lead + 1 + i, true))
    }
    for (d in 1..month.lengthOfMonth()) list.add(CalendarCell(d, false))
    var next = 1
    while (list.size < 42) {
        list.add(CalendarCell(next, true))
        next++
    }
    return list
}

@Composable
private fun DayCell(
    cell: CalendarCell,
    month: YearMonth,
    selectedDate: LocalDate,
    today: LocalDate,
    modifier: Modifier,
    onPick: (Long) -> Unit
) {
    val zone = ZoneId.systemDefault()
    Box(
        modifier
            .height(46.dp),
        contentAlignment = Alignment.Center
    ) {
        if (cell.adjacent) {
            Text(
                "${cell.day}",
                fontSize = 13.sp,
                color = Color(0xFFC9C5BE)
            )
        } else {
            val date = month.atDay(cell.day)
            val isSelected = date == selectedDate
            val isToday = date == today
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (isSelected) Accent.QingLan else Color.Transparent,
                        RoundedCornerShape(8.dp)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        onPick(date.atStartOfDay(zone).toInstant().toEpochMilli())
                    }
                    .padding(horizontal = 5.dp, vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "${cell.day}",
                    fontSize = 13.sp,
                    lineHeight = 15.sp,
                    color = when {
                        isSelected -> Color.White
                        isToday -> Accent.EvaRed
                        else -> Color(0xFF333333)
                    }
                )
                Text(
                    Lunar.dayLabel(date),
                    fontSize = 9.sp,
                    lineHeight = 11.sp,
                    maxLines = 1,
                    color = if (isSelected) Color.White.copy(alpha = 0.85f) else Color(0xFF9A948B)
                )
            }
        }
    }
}
