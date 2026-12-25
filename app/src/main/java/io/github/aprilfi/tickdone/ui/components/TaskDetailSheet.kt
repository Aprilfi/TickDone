package io.github.aprilfi.tickdone.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aprilfi.tickdone.MainViewModel
import io.github.aprilfi.tickdone.data.model.Task
import io.github.aprilfi.tickdone.util.formatShortDate
import io.github.aprilfi.tickdone.util.formatTime
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailSheet(
    vm: MainViewModel,
    taskId: Long,
    onDismiss: () -> Unit
) {
    val details by vm.taskFor(taskId).collectAsStateWithLifecycle()
    val task = details?.task
    if (task == null) return

    val allTags by vm.tags.collectAsStateWithLifecycle()
    var title by remember(task.id) { mutableStateOf(task.title) }
    var notes by remember(task.id) { mutableStateOf(task.notes) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var newTagName by remember { mutableStateOf("") }
    var newSubtask by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) vm.setReminder(task, 0)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextField(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("任务名称") },
                    textStyle = MaterialTheme.typography.titleLarge,
                    singleLine = true
                )
                IconButton(onClick = { vm.quickSave(task, title, notes) }) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = "保存",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            SectionTitle("日期")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Event,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(task.dueAt?.let { formatShortDate(it) } ?: "添加日期")
                    }
                }
                if (task.dueAt != null) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("具体时间", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = task.hasTime,
                            onCheckedChange = { vm.setDue(task, task.dueAt, it) }
                        )
                        if (task.hasTime) {
                            TextButton(onClick = { showTimePicker = true }) {
                                Text(formatTime(task.dueAt))
                            }
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { vm.setDue(task, null, false) }) {
                        Icon(Icons.Rounded.Close, contentDescription = "清除日期")
                    }
                }
            }

            if (task.dueAt != null) {
                SectionTitle("提醒")
                val options: List<Pair<Int?, String>> = if (task.hasTime) {
                    listOf(
                        null to "不提醒",
                        0 to "准时",
                        10 to "提前 10 分钟",
                        30 to "提前 30 分钟",
                        60 to "提前 1 小时",
                        1440 to "提前 1 天"
                    )
                } else {
                    listOf(null to "不提醒", 0 to "当天 9:00")
                }
                val current = details?.reminders?.firstOrNull()?.offsetMinutes
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    options.forEach { (offset, label) ->
                        FilterChip(
                            selected = current == offset,
                            onClick = {
                                if (offset == null) {
                                    vm.setReminder(task, null)
                                } else {
                                    val needPermission = Build.VERSION.SDK_INT >= 33 &&
                                        ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS
                                        ) != PackageManager.PERMISSION_GRANTED
                                    if (needPermission) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        vm.setReminder(task, offset)
                                    }
                                }
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }

            SectionTitle("重复")
            RepeatSelector(task.repeatRule) { vm.setRepeat(task, it) }
            if (task.dueAt != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("持续提醒", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = task.continuousReminder, onCheckedChange = { vm.setContinuous(task, it) })
                }
            }

            SectionTitle("四象限")
            QuadrantSelector(task.quadrant) { vm.setQuadrant(task, it) }

            SectionTitle("标签")
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                allTags.forEach { tag ->
                    val selected = details?.tags?.any { it.id == tag.id } == true
                    FilterChip(
                        selected = selected,
                        onClick = {
                            val currentIds = details?.tags?.map { it.id } ?: emptyList()
                            val newIds = if (selected) {
                                currentIds.filter { it != tag.id }
                            } else {
                                currentIds + tag.id
                            }
                            vm.setTaskTags(task, newIds)
                        },
                        label = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(Color(tag.colorArgb), CircleShape)
                                )
                                Text(tag.name)
                            }
                        }
                    )
                }
                OutlinedTextField(
                    value = newTagName,
                    onValueChange = { newTagName = it },
                    singleLine = true,
                    modifier = Modifier.width(140.dp),
                    placeholder = { Text("新建标签") },
                    trailingIcon = {
                        IconButton(onClick = {
                            if (newTagName.isNotBlank()) {
                                vm.addTag(newTagName.trim())
                                newTagName = ""
                            }
                        }) {
                            Icon(Icons.Rounded.Add, contentDescription = "新建标签")
                        }
                    }
                )
            }

            SectionTitle("子任务")
            details?.subtasks?.forEach { st ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = st.completed, onCheckedChange = { vm.toggleSubtask(st) })
                    Text(
                        text = st.title,
                        modifier = Modifier.weight(1f),
                        textDecoration = if (st.completed) TextDecoration.LineThrough else null,
                        color = if (st.completed) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                    IconButton(onClick = { vm.deleteSubtask(st.id) }) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "删除",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newSubtask,
                    onValueChange = { newSubtask = it },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("添加子任务") },
                    trailingIcon = {
                        IconButton(onClick = {
                            if (newSubtask.isNotBlank()) {
                                vm.addSubtask(
                                    task.id,
                                    newSubtask.trim(),
                                    details?.subtasks?.size ?: 0
                                )
                                newSubtask = ""
                            }
                        }) {
                            Icon(Icons.Rounded.Add, contentDescription = "添加子任务")
                        }
                    }
                )
            }

            SectionTitle("备注")
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("补充说明…") },
                minLines = 2
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                TextButton(onClick = { confirmDelete = true }) {
                    Icon(
                        Icons.Rounded.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("删除任务", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = task.dueAt ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { vm.setDue(task, it, task.hasTime) }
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

    if (showTimePicker && task.dueAt != null) {
        val initial = remember(task.id) {
            val zdt = Instant.ofEpochMilli(task.dueAt!!).atZone(ZoneId.systemDefault())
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
                    vm.setTime(task, timeState.hour, timeState.minute)
                    showTimePicker = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("取消") }
            },
            text = {
                TimePicker(state = timeState)
            }
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("删除任务") },
            text = { Text("删除后无法恢复，确定吗？") },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteTask(task)
                    confirmDelete = false
                    onDismiss()
                }) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("取消") }
            }
        )
    }

    BackHandler { onDismiss() }
}
