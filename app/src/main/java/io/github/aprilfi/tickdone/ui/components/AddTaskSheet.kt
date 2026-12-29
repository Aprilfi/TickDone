package io.github.aprilfi.tickdone.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.aprilfi.tickdone.MainViewModel
import io.github.aprilfi.tickdone.data.model.Task
import io.github.aprilfi.tickdone.util.QuickParser
import io.github.aprilfi.tickdone.util.dateOf
import io.github.aprilfi.tickdone.util.formatShortDate
import io.github.aprilfi.tickdone.util.startOfDay
import java.time.LocalDate
import java.time.ZoneOffset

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

    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var dueAt by remember { mutableStateOf(initialDueAt ?: todayStartMillis) }
    var hasTime by remember { mutableStateOf(false) }
    var quadrant by remember { mutableIntStateOf(Task.QUADRANT_UNCLASSIFIED) }
    var tagNames by remember { mutableStateOf<List<String>>(emptyList()) }
    var reminderOffset by remember { mutableStateOf<Int?>(null) }
    var repeatRule by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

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
                placeholder = { Text("准备做什么？") }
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

            DateCapsuleRow(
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
                        reminderOffset,
                        tagNames,
                        notes,
                        repeatRule,
                        false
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
            initialSelectedDateMillis = dueAt?.let {
                dateOf(it).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            } ?: System.currentTimeMillis()
        )
        LaunchedEffect(state.selectedDateMillis) {
            state.selectedDateMillis?.let { picked ->
                if (dateOf(picked) != dateOf(dueAt ?: picked)) {
                    dueAt = startOfDay(picked)
                    hasTime = false
                    showDatePicker = false
                }
            }
        }
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {},
            dismissButton = {}
        ) {
            DatePicker(
                state = state,
                showModeToggle = false,
                title = null,
                headline = null
            )
        }
    }
}

@Composable
private fun DateCapsuleRow(
    dueAt: Long?,
    today: LocalDate,
    onToday: () -> Unit,
    onTomorrow: () -> Unit,
    onPick: () -> Unit
) {
    val dueDate = dueAt?.let { dateOf(it) }
    val isToday = dueDate == today
    val isTomorrow = dueDate == today.plusDays(1)
    val customLabel = if (isToday || isTomorrow) {
        "选择日期"
    } else {
        dueAt?.let { formatShortDate(it) } ?: "选择日期"
    }

    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilterChip(
            selected = isToday,
            onClick = onToday,
            label = { Text("今天") }
        )
        FilterChip(
            selected = isTomorrow,
            onClick = onTomorrow,
            label = { Text("明天") }
        )
        FilterChip(
            selected = !isToday && !isTomorrow,
            onClick = onPick,
            label = { Text(customLabel) }
        )
    }
}
