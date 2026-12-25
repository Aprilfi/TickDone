package io.github.aprilfi.tickdone.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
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
import io.github.aprilfi.tickdone.ui.theme.PriorityColor
import io.github.aprilfi.tickdone.util.QuickParser
import io.github.aprilfi.tickdone.util.formatShortDate
import io.github.aprilfi.tickdone.util.formatTime
import io.github.aprilfi.tickdone.util.startOfDay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTaskSheet(
    vm: MainViewModel,
    targetListId: Long,
    onDismiss: () -> Unit,
    initialDueAt: Long? = null
) {
    var title by remember { mutableStateOf("") }
    var dueAt by remember { mutableStateOf(initialDueAt) }
    var hasTime by remember { mutableStateOf(false) }
    var priority by remember { mutableIntStateOf(Task.PRIORITY_NONE) }
    var tagNames by remember { mutableStateOf<List<String>>(emptyList()) }
    var showDatePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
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
                    if (parsed.priority != Task.PRIORITY_NONE) {
                        priority = parsed.priority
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
                                if (hasTime) {
                                    "${formatShortDate(due)} ${formatTime(due)}"
                                } else {
                                    formatShortDate(due)
                                }
                            )
                        },
                        trailingIcon = {
                            Icon(Icons.Rounded.Close, contentDescription = "清除", modifier = Modifier.size(14.dp))
                        }
                    )
                }
                if (priority != Task.PRIORITY_NONE) {
                    InputChip(
                        selected = true,
                        onClick = { priority = Task.PRIORITY_NONE },
                        label = {
                            Text(
                                when (priority) {
                                    Task.PRIORITY_LOW -> "低优先级"
                                    Task.PRIORITY_MEDIUM -> "中优先级"
                                    else -> "高优先级"
                                }
                            )
                        },
                        trailingIcon = {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "清除",
                                modifier = Modifier.size(14.dp),
                                tint = PriorityColor.of(priority)
                            )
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
                    TextButton(onClick = { dueAt = null; hasTime = false }) { Text("清除") }
                }
            }
            PrioritySelector(priority) { priority = it }
            Button(
                onClick = {
                    val cleanedTitle = QuickParser.parse(title).title
                    vm.addTaskWithTagNames(
                        targetListId,
                        cleanedTitle,
                        dueAt,
                        hasTime,
                        priority,
                        if (dueAt != null) 0 else null,
                        tagNames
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
                    state.selectedDateMillis?.let {
                        dueAt = startOfDay(it)
                        hasTime = false
                    }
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
}
