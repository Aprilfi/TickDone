package io.github.aprilfi.tickdone.ui.screens

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aprilfi.tickdone.MainViewModel
import io.github.aprilfi.tickdone.data.model.Task
import io.github.aprilfi.tickdone.data.model.TaskList
import io.github.aprilfi.tickdone.data.model.TaskWithDetails
import io.github.aprilfi.tickdone.ui.components.AddTaskSheet
import io.github.aprilfi.tickdone.ui.components.EmptyState
import io.github.aprilfi.tickdone.ui.components.SwipeableTaskCard
import io.github.aprilfi.tickdone.ui.components.TaskCard
import androidx.activity.compose.BackHandler
import kotlin.math.roundToInt

private enum class ListMode { NORMAL, SELECT, SORT }

@Composable
fun ListDetailScreen(
    vm: MainViewModel,
    listId: Long,
    lists: List<TaskList>,
    onBack: () -> Unit,
    onToggle: (Task) -> Unit,
    onDeleteWithUndo: (Task) -> Unit,
    onTaskClick: (TaskWithDetails) -> Unit,
    onTaskActions: (TaskWithDetails) -> Unit
) {
    val tasks by vm.tasksFor(listId).collectAsStateWithLifecycle()
    val list = lists.firstOrNull { it.id == listId }
    var showCompleted by rememberSaveable { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }
    var mode by remember { mutableStateOf(ListMode.NORMAL) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var menuExpanded by remember { mutableStateOf(false) }
    var showMoveDialog by remember { mutableStateOf(false) }
    var sortItems by remember { mutableStateOf<List<TaskWithDetails>>(emptyList()) }
    var dragIndex by remember { mutableStateOf(-1) }
    var dragOffset by remember { mutableStateOf(0f) }
    val now = remember { System.currentTimeMillis() }
    val density = LocalDensity.current
    val rowStepPx = with(density) { 100.dp.toPx() }

    val visible = if (showCompleted) tasks else tasks.filter { !it.task.completed }

    LaunchedEffect(mode, visible) {
        if (mode == ListMode.SORT) sortItems = visible
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                }
                Text(
                    text = list?.name ?: "清单",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (mode == ListMode.NORMAL) {
                    TextButton(onClick = { showCompleted = !showCompleted }) {
                        Text(if (showCompleted) "隐藏已完成" else "显示已完成")
                    }
                }
                if (mode != ListMode.NORMAL) {
                    TextButton(onClick = {
                        mode = ListMode.NORMAL
                        selectedIds = emptySet()
                    }) { Text("完成") }
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "更多")
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text("选择任务") },
                            onClick = {
                                menuExpanded = false
                                mode = ListMode.SELECT
                                selectedIds = emptySet()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("排序（长按拖动）") },
                            onClick = {
                                menuExpanded = false
                                mode = ListMode.SORT
                            }
                        )
                    }
                }
            }

            when (mode) {
                ListMode.NORMAL -> {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (visible.isEmpty()) {
                            item { EmptyState("这个清单还没有任务，点右下角 + 添加") }
                        }
                        itemsIndexed(visible, key = { _, d -> d.task.id }) { _, details ->
                            SwipeableTaskCard(
                                details = details,
                                now = now,
                                onToggle = { onToggle(details.task) },
                                onClick = { onTaskClick(details) },
                                onLeftActions = { onTaskActions(details) },
                                onLongPress = {
                                    mode = ListMode.SELECT
                                    selectedIds = setOf(details.task.id)
                                }
                            )
                        }
                    }
                }
                ListMode.SELECT -> {
                    Column(Modifier.fillMaxSize()) {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            itemsIndexed(visible, key = { _, d -> d.task.id }) { _, details ->
                                TaskCard(
                                    details = details,
                                    now = now,
                                    onToggle = { onToggle(details.task) },
                                    onClick = {
                                        selectedIds = if (details.task.id in selectedIds) {
                                            selectedIds - details.task.id
                                        } else {
                                            selectedIds + details.task.id
                                        }
                                    },
                                    selectionMode = true,
                                    selected = details.task.id in selectedIds,
                                    onSelect = {
                                        selectedIds = if (details.task.id in selectedIds) {
                                            selectedIds - details.task.id
                                        } else {
                                            selectedIds + details.task.id
                                        }
                                    }
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TextButton(onClick = { selectedIds = visible.map { it.task.id }.toSet() }) { Text("全选") }
                                TextButton(
                                    enabled = selectedIds.isNotEmpty(),
                                    onClick = {
                                        visible.filter { it.task.id in selectedIds }.forEach { vm.batchComplete(listOf(it.task)) }
                                        mode = ListMode.NORMAL
                                        selectedIds = emptySet()
                                    }
                                ) { Text("完成") }
                                TextButton(
                                    enabled = selectedIds.isNotEmpty(),
                                    onClick = { showMoveDialog = true }
                                ) {
                                    Icon(Icons.Rounded.DriveFileMove, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("移动")
                                }
                                TextButton(
                                    enabled = selectedIds.isNotEmpty(),
                                    onClick = {
                                        visible.filter { it.task.id in selectedIds }.forEach { onDeleteWithUndo(it.task) }
                                        mode = ListMode.NORMAL
                                        selectedIds = emptySet()
                                    }
                                ) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                    Text("删除", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
                ListMode.SORT -> {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(sortItems, key = { _, d -> d.task.id }) { index, details ->
                            val isDragging = dragIndex == index
                            Box(
                                Modifier
                                    .zIndex(if (isDragging) 1f else 0f)
                                    .offset {
                                        IntOffset(0, if (isDragging) dragOffset.roundToInt() else 0)
                                    }
                                    .pointerInput(sortItems) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                dragIndex = index
                                                dragOffset = 0f
                                            },
                                            onDragCancel = {
                                                dragIndex = -1
                                                dragOffset = 0f
                                            },
                                            onDragEnd = {
                                                vm.reorderTasks(sortItems.map { it.task.id })
                                                dragIndex = -1
                                                dragOffset = 0f
                                            },
                                            onDrag = { change, amount ->
                                                change.consume()
                                                dragOffset += amount.y
                                                val shift = (dragOffset / rowStepPx).roundToInt()
                                                val target = (index + shift).coerceIn(0, sortItems.lastIndex)
                                                if (target != index) {
                                                    sortItems = sortItems.toMutableList().apply {
                                                        add(target, removeAt(index))
                                                    }
                                                    dragIndex = target
                                                    dragOffset -= shift * rowStepPx
                                                }
                                            }
                                        )
                                    }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.DragIndicator,
                                        contentDescription = "拖动排序",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    TaskCard(
                                        details = details,
                                        now = now,
                                        onToggle = { onToggle(details.task) },
                                        onClick = { onTaskClick(details) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        if (mode == ListMode.NORMAL) {
            FloatingActionButton(
                onClick = { showAdd = true },
                modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
                containerColor = io.github.aprilfi.tickdone.ui.theme.Accent.EvaRed,
                contentColor = androidx.compose.ui.graphics.Color.White
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "新建任务")
            }
        }
        }

    if (showMoveDialog) {
        val targets = lists.filter { it.id != listId }
        var targetId by remember { mutableStateOf(targets.firstOrNull()?.id) }
        AlertDialog(
            onDismissRequest = { showMoveDialog = false },
            title = { Text("移动到清单") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    targets.forEach { list ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(onClick = { targetId = list.id })
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = targetId == list.id, onClick = { targetId = list.id })
                            Text(list.name, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    targetId?.let { target ->
                        visible.filter { it.task.id in selectedIds }.forEach { vm.moveTask(it.task, target) }
                    }
                    showMoveDialog = false
                    mode = ListMode.NORMAL
                    selectedIds = emptySet()
                }) { Text("移动") }
            },
            dismissButton = {
                TextButton(onClick = { showMoveDialog = false }) { Text("取消") }
            }
        )
    }

    if (showAdd) {
        AddTaskSheet(vm = vm, targetListId = listId, onDismiss = { showAdd = false })
    }
    BackHandler(onBack = onBack)
}
