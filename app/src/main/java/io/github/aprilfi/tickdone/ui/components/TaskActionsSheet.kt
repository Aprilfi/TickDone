package io.github.aprilfi.tickdone.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.aprilfi.tickdone.MainViewModel
import io.github.aprilfi.tickdone.data.model.Task
import io.github.aprilfi.tickdone.data.model.TaskList
import io.github.aprilfi.tickdone.util.Quadrants

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskActionsSheet(
    vm: MainViewModel,
    task: Task,
    lists: List<TaskList>,
    onDismiss: () -> Unit
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var showMoveDialog by remember { mutableStateOf(false) }
    var showQuadrantDialog by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var pendingDate by remember { mutableStateOf<Long?>(null) }
    var showScopeDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp)
        ) {
            ActionRow(Icons.Rounded.CalendarMonth, "改期") {
                showDatePicker = true
            }
            ActionRow(Icons.Rounded.DriveFileMove, "移动到清单") {
                showMoveDialog = true
            }
            ActionRow(Icons.Rounded.PushPin, if (task.sortOrder < 0) "取消置顶" else "置顶") {
                vm.togglePinned(task)
                onDismiss()
            }
            ActionRow(Icons.Rounded.GridView, "设置象限") {
                showQuadrantDialog = true
            }
            ActionRow(Icons.Rounded.Delete, "删除任务", tint = MaterialTheme.colorScheme.error) {
                confirmDelete = true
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
                    state.selectedDateMillis?.let {
                        if (task.repeatRule != null) {
                            pendingDate = it
                            showScopeDialog = true
                        } else {
                            vm.setDue(task, it, task.hasTime)
                        }
                    }
                    showDatePicker = false
                    if (task.repeatRule == null) onDismiss()
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("取消") }
            }
        ) {
            DatePicker(state = state, showModeToggle = false)
        }
    }

    if (showScopeDialog) {
        AlertDialog(
            onDismissRequest = { showScopeDialog = false },
            title = { Text("修改重复任务") },
            text = { Text("这个日期改动要应用到哪些任务？") },
            confirmButton = {
                TextButton(onClick = {
                    pendingDate?.let { vm.setDueWithScope(task, it, task.hasTime, onlyThis = false) }
                    showScopeDialog = false
                    pendingDate = null
                    onDismiss()
                }) { Text("本次及以后") }
            },
            dismissButton = {
                TextButton(onClick = {
                    pendingDate?.let { vm.setDueWithScope(task, it, task.hasTime, onlyThis = true) }
                    showScopeDialog = false
                    pendingDate = null
                    onDismiss()
                }) { Text("仅本次") }
            }
        )
    }

    if (showMoveDialog) {
        val targets = lists.filter { it.id != task.listId }
        var selected by remember { mutableStateOf(targets.firstOrNull()?.id) }
        AlertDialog(
            onDismissRequest = { showMoveDialog = false },
            title = { Text("移动到清单") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    targets.forEach { list ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selected = list.id }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selected == list.id,
                                onClick = { selected = list.id }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(list.name)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    selected?.let { vm.moveTask(task, it) }
                    showMoveDialog = false
                    onDismiss()
                }) { Text("移动") }
            },
            dismissButton = {
                TextButton(onClick = { showMoveDialog = false }) { Text("取消") }
            }
        )
    }

    if (showQuadrantDialog) {
        var selected by remember { mutableStateOf(task.quadrant) }
        AlertDialog(
            onDismissRequest = { showQuadrantDialog = false },
            title = { Text("设置象限") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    (listOf(Quadrants.IMPORTANT_URGENT, Quadrants.IMPORTANT_NOT_URGENT, Quadrants.NOT_IMPORTANT_URGENT, Quadrants.NOT_IMPORTANT_NOT_URGENT, Quadrants.UNCLASSIFIED)).forEach { q ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selected = q }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selected == q, onClick = { selected = q })
                            Spacer(Modifier.width(8.dp))
                            Text(Quadrants.label(q))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.setQuadrant(task, selected)
                    showQuadrantDialog = false
                    onDismiss()
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showQuadrantDialog = false }) { Text("取消") }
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
}

@Composable
private fun ActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = tint)
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = tint)
    }
}
