package io.github.aprilfi.tickdone.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import io.github.aprilfi.tickdone.MainViewModel
import io.github.aprilfi.tickdone.data.sync.SystemCalendarSync
import io.github.aprilfi.tickdone.data.model.Countdown
import io.github.aprilfi.tickdone.ui.theme.Accent
import io.github.aprilfi.tickdone.util.CountdownUtil
import io.github.aprilfi.tickdone.util.currentMinutesOfDay
import io.github.aprilfi.tickdone.util.startOfDay
import java.time.LocalDate
import java.time.ZoneId

private val SegmentTrack = Color(0xFFEFECE6)
private val TextMuted = Color(0xFF6F6A62)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCountdownSheet(
    vm: MainViewModel,
    initialType: Int,
    existing: Countdown? = null,
    onDismiss: () -> Unit
) {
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
    var name by remember(existing?.id) { mutableStateOf(existing?.name ?: "") }
    var type by remember(existing?.id) { mutableIntStateOf(existing?.type ?: initialType) }
    var isLunar by remember(existing?.id) { mutableStateOf(existing?.isLunar ?: false) }
    var year by remember(existing?.id) { mutableStateOf(existing?.year ?: LocalDate.now().year) }
    var month by remember(existing?.id) { mutableStateOf(existing?.month ?: LocalDate.now().monthValue) }
    var day by remember(existing?.id) { mutableStateOf(existing?.day ?: LocalDate.now().dayOfMonth) }
    var isLeapMonth by remember(existing?.id) { mutableStateOf(existing?.isLeapMonth ?: false) }
    var reminderEnabled by remember(existing?.id) { mutableStateOf(existing?.reminderEnabled ?: false) }
    var calendarReminderOn by remember(existing?.id) {
        mutableStateOf(existing?.calendarReminder == true)
    }
    var advance by remember(existing?.id) { mutableIntStateOf(existing?.advanceMinutes ?: 0) }
    var reminderTimeMinutes by remember(existing?.id) {
        mutableIntStateOf(existing?.reminderTimeMinutes ?: currentMinutesOfDay())
    }
    var repeatYearly by remember(existing?.id) {
        mutableStateOf(existing?.repeatYearly ?: initialType != Countdown.TYPE_COUNTDOWN)
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var pendingReminder by remember { mutableStateOf<Triple<Int, Boolean, Boolean>?>(null) }
    val calendarPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        pendingReminder?.let { (minutes, appOn, _) ->
            reminderEnabled = appOn
            calendarReminderOn = granted
            reminderTimeMinutes = minutes
            pendingReminder = null
        }
    }
    val nameFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { nameFocus.requestFocus() }

    val submit = {
        val c = Countdown(
            id = existing?.id ?: 0L,
            name = name.trim(),
            type = type,
            isLunar = isLunar,
            year = if (repeatYearly && type != Countdown.TYPE_COUNTDOWN) null else year,
            month = month,
            day = day,
            isLeapMonth = isLeapMonth,
            reminderEnabled = reminderEnabled,
            advanceMinutes = advance,
            reminderTimeMinutes = reminderTimeMinutes,
            repeatYearly = if (type == Countdown.TYPE_COUNTDOWN) false else repeatYearly
        )
        val occurrence = CountdownUtil.nextOccurrence(c)
        val triggerMillis = occurrence?.atTime(reminderTimeMinutes / 60, reminderTimeMinutes % 60)
            ?.atZone(ZoneId.systemDefault())?.toInstant()?.toEpochMilli()
            ?.minus(advance * 60_000L)
        val triggerPast = (reminderEnabled || calendarReminderOn) && triggerMillis != null &&
            triggerMillis <= System.currentTimeMillis()
        if (triggerPast) {
            Toast.makeText(context, "提醒时间已过，请调整提醒时间", Toast.LENGTH_SHORT).show()
        } else {
            if (existing == null) {
                vm.addCountdown(c, calendarReminder = calendarReminderOn)
            } else {
                vm.updateCountdown(c, calendarReminder = calendarReminderOn)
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
                    .padding(top = 4.dp)
                    .padding(bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(Modifier.weight(1f))
                Text(
                    if (existing == null) "添加" else "保存",
                    color = if (name.isNotBlank()) Accent.EvaRed else Accent.EvaRed.copy(alpha = 0.35f),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            enabled = name.isNotBlank()
                        ) { submit() }
                        .padding(horizontal = 12.dp)
                )
            }

            PlainField(
                value = name,
                onValueChange = { name = it },
                placeholder = "名称",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                focusRequester = nameFocus
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SegmentTrack, RoundedCornerShape(50))
                    .padding(2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    Countdown.TYPE_FESTIVAL,
                    Countdown.TYPE_BIRTHDAY,
                    Countdown.TYPE_COUNTDOWN,
                    Countdown.TYPE_ANNIVERSARY
                ).forEach { t ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (type == t) Accent.EvaRed else Color.Transparent,
                                RoundedCornerShape(50)
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { type = t }
                            .padding(vertical = 3.dp, horizontal = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            CountdownUtil.typeLabel(t),
                            color = if (type == t) Color.White else TextMuted,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(SegmentTrack, RoundedCornerShape(50))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { showDatePicker = true }
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = TextMuted
                    )
                    Text(
                        "${year}年${month}月${day}日",
                        fontSize = 12.sp,
                        color = Color(0xFF4A4742)
                    )
                }
                Spacer(Modifier.weight(1f))
                if (type != Countdown.TYPE_COUNTDOWN) {
                    Row(
                        modifier = Modifier
                            .background(SegmentTrack, RoundedCornerShape(50))
                            .padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RepeatToggle("每年重复", repeatYearly) { repeatYearly = true }
                        RepeatToggle("仅一次", !repeatYearly) { repeatYearly = false }
                    }
                }
            }

            Rule()

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!reminderEnabled && !calendarReminderOn) {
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
                            "%02d:%02d".format(reminderTimeMinutes / 60, reminderTimeMinutes % 60),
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
                                    reminderEnabled = false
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
                Spacer(Modifier.weight(1f))
            }
            if (reminderEnabled) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0 to "当天", 1 to "提前 1 天", 3 to "提前 3 天", 7 to "提前 7 天")
                        .forEach { (days, label) ->
                            FilterChip(
                                selected = advance == days * 1440,
                                onClick = { advance = days * 1440 },
                                label = { Text(label, fontSize = 11.sp) }
                            )
                        }
                }
            }

            if (existing != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    TextButton(onClick = {
                        vm.deleteCountdown(existing.id)
                        onDismiss()
                    }) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("删除", color = MaterialTheme.colorScheme.error, fontSize = 14.sp)
                    }
                }
            }
            }
        }
    }

    if (showReminderDialog) {
        ReminderTimeDialog(
            initialMinutes = reminderTimeMinutes,
            initialAppOn = true,
            initialCalendarOn = calendarReminderOn,
            onConfirm = { minutes, appOn, calendarOn, _, _ ->
                if (calendarOn && !SystemCalendarSync.hasPermission(context)) {
                    pendingReminder = Triple(minutes, appOn, true)
                    calendarPermLauncher.launch(Manifest.permission.WRITE_CALENDAR)
                } else {
                    reminderEnabled = appOn
                    calendarReminderOn = calendarOn
                    reminderTimeMinutes = minutes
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
            CompactDatePicker(
                selectedMillis = startOfDay(
                    LocalDate.of(year, month.coerceIn(1, 12), day.coerceIn(1, 28))
                        .atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                )
            ) { picked ->
                val d = java.time.Instant.ofEpochMilli(picked)
                    .atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                year = d.year
                month = d.monthValue
                day = d.dayOfMonth
                showDatePicker = false
            }
        }
    }
}

@Composable
private fun RepeatToggle(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) Accent.EvaRed else Color.Transparent, RoundedCornerShape(50))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            fontSize = 11.sp,
            color = if (selected) Color.White else TextMuted
        )
    }
}

@Composable
private fun Stepper(label: String, value: Int, min: Int, max: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 13.sp, color = TextMuted)
        TextButton(onClick = { if (value > min) onChange(value - 1) }) { Text("−", fontSize = 14.sp) }
        Text("$value", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        TextButton(onClick = { if (value < max) onChange(value + 1) }) { Text("＋", fontSize = 14.sp) }
    }
}
