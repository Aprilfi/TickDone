package io.github.aprilfi.tickdone.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.aprilfi.tickdone.MainViewModel
import io.github.aprilfi.tickdone.data.model.Task
import io.github.aprilfi.tickdone.util.QuickParser
import io.github.aprilfi.tickdone.util.formatShortDate
import io.github.aprilfi.tickdone.util.formatTime
import io.github.aprilfi.tickdone.util.startOfDay
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTaskSheet(
    vm: MainViewModel,
    targetListId: Long,
    onDismiss: () -> Unit,
    initialDueAt: Long? = null
) {
    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var dueAt by remember { mutableStateOf(initialDueAt) }
    var hasTime by remember { mutableStateOf(false) }
    var quadrant by remember { mutableIntStateOf(Task.QUADRANT_UNCLASSIFIED) }
    var tagNames by remember { mutableStateOf<List<String>>(emptyList()) }
    var reminderOffset by remember { mutableStateOf<Int?>(null) }
    var continuous by remember { mutableStateOf(false) }
    var repeatRule by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "新建任务",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            TextField(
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
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("准备做什么？支持：明天下午3点 开会 #工作") }
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                dueAt?.let { due ->
                    InputChip(
                        selected = true,
                        onClick = { dueAt = null; hasTime = false },
                        label = {
                            Text(
                                if (hasTime) "${formatShortDate(due)} ${formatTime(due)}"
                                else formatShortDate(due)
                            )
                        },
                        trailingIcon = {
                            Icon(Icons.Rounded.Close, contentDescription = "清除", modifier = Modifier.size(14.dp))
                        }
                    )
                }
                tagNames.forEach { name ->
                    InputChip(
                        selected = true,
                        onClick = { tagNames = tagNames - name },
                        label = { Text("#$name") },
                        trailingIcon = {
                            Icon(Icons.Rounded.Close, contentDescription = "清除", modifier = Modifier.size(14.dp))
                        }
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { showDatePicker = true }) {
                    Icon(Icons.Rounded.Event, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(dueAt?.let { formatShortDate(it) } ?: "添加日期")
                }
                if (dueAt != null) {
                    Text("具体时间", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 12.dp))
                    Switch(checked = hasTime, onCheckedChange = { hasTime = it })
                    if (hasTime) {
                        TextButton(onClick = { showTimePicker = true }) {
                            Text(dueAt?.let { formatTime(it) } ?: "选时间")
                        }
                    }
                }
            }

            if (dueAt != null) {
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("持续提醒", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = continuous, onCheckedChange = { continuous = it })
                }
            }

            SectionTitle("重复")
            RepeatSelector(repeatRule) { repeatRule = it }

            SectionTitle("四象限")
            QuadrantSelector(quadrant) { quadrant = it }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("备注") },
                minLines = 2
            )

            Button(
                onClick = {
                    val cleanedTitle = QuickParser.parse(title).title
                    vm.addTaskWithTagNames(
                        targetListId,
                        cleanedTitle,
                        dueAt,
                        hasTime,
                        quadrant,
                        if (dueAt != null) (reminderOffset ?: 0) else null,
                        tagNames,
                        notes,
                        repeatRule,
                        continuous
                    )
                    onDismiss()
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("添加")
            }
        }
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = dueAt ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { dueAt = startOfDay(it) }
                    showDatePicker = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("取消") }
            }
        ) {
            DatePicker(state = state, showModeToggle = false)
        }
    }

    if (showTimePicker && dueAt != null) {
        val initial = remember {
            val zdt = Instant.ofEpochMilli(dueAt!!).atZone(ZoneId.systemDefault())
            zdt.hour to zdt.minute
        }
        val timeState = rememberTimePickerState(
            initialHour = initial.first,
            initialMinute = initial.second,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val zdt = Instant.ofEpochMilli(dueAt!!).atZone(ZoneId.systemDefault())
                        .withHour(timeState.hour).withMinute(timeState.minute)
                    dueAt = zdt.toInstant().toEpochMilli()
                    hasTime = true
                    showTimePicker = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("取消") }
            },
            text = { TimePicker(state = timeState) }
        )
    }
}
