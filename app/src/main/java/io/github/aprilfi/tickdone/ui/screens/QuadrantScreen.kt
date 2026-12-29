package io.github.aprilfi.tickdone.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aprilfi.tickdone.MainViewModel
import io.github.aprilfi.tickdone.data.model.Task
import io.github.aprilfi.tickdone.data.model.TaskWithDetails
import io.github.aprilfi.tickdone.ui.components.EmptyState
import io.github.aprilfi.tickdone.ui.components.SwipeableTaskCard
import io.github.aprilfi.tickdone.ui.components.TaskCard
import io.github.aprilfi.tickdone.util.Quadrants

@Composable
fun QuadrantScreen(
    vm: MainViewModel,
    onToggle: (Task) -> Unit,
    onDeleteWithUndo: (Task) -> Unit,
    onTaskClick: (TaskWithDetails) -> Unit,
    onTaskActions: (TaskWithDetails) -> Unit,
    onAdd: () -> Unit
) {
    var openQuadrant by rememberSaveable { mutableStateOf<Int?>(null) }
    val current = openQuadrant
    if (current != null) {
        QuadrantListScreen(
            vm = vm,
            quadrant = current,
            onToggle = onToggle,
            onDeleteWithUndo = onDeleteWithUndo,
            onTaskClick = onTaskClick,
            onTaskActions = onTaskActions,
            onBack = { openQuadrant = null }
        )
    } else {
        QuadrantGrid(vm = vm, onOpen = { openQuadrant = it }, onTaskClick = onTaskClick, onAdd = onAdd)
    }
}

@Composable
private fun QuadrantGrid(
    vm: MainViewModel,
    onOpen: (Int) -> Unit,
    onTaskClick: (TaskWithDetails) -> Unit,
    onAdd: () -> Unit
) {
    val tasks by vm.allTasks.collectAsStateWithLifecycle()
    var showCompleted by rememberSaveable { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "四象限",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { showCompleted = !showCompleted }) {
                Text(if (showCompleted) "隐藏已完成" else "显示已完成")
            }
        }

        Column(
            Modifier.fillMaxWidth().weight(1f).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuadrantCell(
                    quadrant = Quadrants.IMPORTANT_URGENT,
                    tasks = tasks.filter { it.task.quadrant == Quadrants.IMPORTANT_URGENT && (showCompleted || !it.task.completed) },
                    showCompleted = showCompleted,
                    modifier = Modifier.weight(1f),
                    onOpen = { onOpen(Quadrants.IMPORTANT_URGENT) },
                    onTaskClick = onTaskClick
                )
                QuadrantCell(
                    quadrant = Quadrants.NOT_IMPORTANT_URGENT,
                    tasks = tasks.filter { it.task.quadrant == Quadrants.NOT_IMPORTANT_URGENT && (showCompleted || !it.task.completed) },
                    showCompleted = showCompleted,
                    modifier = Modifier.weight(1f),
                    onOpen = { onOpen(Quadrants.NOT_IMPORTANT_URGENT) },
                    onTaskClick = onTaskClick
                )
            }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuadrantCell(
                    quadrant = Quadrants.IMPORTANT_NOT_URGENT,
                    tasks = tasks.filter { it.task.quadrant == Quadrants.IMPORTANT_NOT_URGENT && (showCompleted || !it.task.completed) },
                    showCompleted = showCompleted,
                    modifier = Modifier.weight(1f),
                    onOpen = { onOpen(Quadrants.IMPORTANT_NOT_URGENT) },
                    onTaskClick = onTaskClick
                )
                QuadrantCell(
                    quadrant = Quadrants.NOT_IMPORTANT_NOT_URGENT,
                    tasks = tasks.filter { it.task.quadrant == Quadrants.NOT_IMPORTANT_NOT_URGENT && (showCompleted || !it.task.completed) },
                    showCompleted = showCompleted,
                    modifier = Modifier.weight(1f),
                    onOpen = { onOpen(Quadrants.NOT_IMPORTANT_NOT_URGENT) },
                    onTaskClick = onTaskClick
                )
            }
        }
        }
        FloatingActionButton(
            onClick = onAdd,
            modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 12.dp),
            containerColor = io.github.aprilfi.tickdone.ui.theme.Accent.EvaRed,
            contentColor = androidx.compose.ui.graphics.Color.White
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "新建任务")
        }
    }
}

@Composable
private fun QuadrantCell(
    quadrant: Int,
    tasks: List<TaskWithDetails>,
    showCompleted: Boolean,
    modifier: Modifier = Modifier,
    onOpen: () -> Unit,
    onTaskClick: (TaskWithDetails) -> Unit
) {
    val color = Quadrants.color(quadrant)
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(10.dp).background(color, CircleShape))
                Text(
                    Quadrants.label(quadrant),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = color,
                    modifier = Modifier.padding(start = 8.dp).weight(1f)
                )
                Text(
                    "${tasks.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = color
                )
            }
            if (tasks.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "暂无任务",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(tasks, key = { it.task.id }) { d ->
                        Text(
                            d.task.title,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textDecoration = if (d.task.completed) TextDecoration.LineThrough else null,
                            color = if (d.task.completed) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onTaskClick(d) }
                                .padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuadrantListScreen(
    vm: MainViewModel,
    quadrant: Int,
    onToggle: (Task) -> Unit,
    onDeleteWithUndo: (Task) -> Unit,
    onTaskClick: (TaskWithDetails) -> Unit,
    onTaskActions: (TaskWithDetails) -> Unit,
    onBack: () -> Unit
) {
    val tasks by vm.allTasks.collectAsStateWithLifecycle()
    val visible = tasks.filter { it.task.quadrant == quadrant }
    val now = remember { System.currentTimeMillis() }
    var selecting by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
            }
            Box(
                Modifier
                    .size(10.dp)
                    .background(Quadrants.color(quadrant), CircleShape)
            )
            Text(
                Quadrants.label(quadrant),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f).padding(start = 10.dp)
            )
            TextButton(onClick = {
                selecting = !selecting
                selectedIds = emptySet()
            }) { Text(if (selecting) "完成" else "选择") }
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (visible.isEmpty()) {
                item { EmptyState("这个象限还没有任务") }
            }
            items(visible, key = { it.task.id }) { details ->
                if (selecting) {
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
                } else {
                    SwipeableTaskCard(
                        details = details,
                        now = now,
                        onToggle = { onToggle(details.task) },
                        onClick = { onTaskClick(details) },
                        onLeftActions = { onTaskActions(details) },
                        onLongPress = {
                            selecting = true
                            selectedIds = setOf(details.task.id)
                        }
                    )
                }
            }
        }
        if (selecting) {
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
                            selecting = false
                        }
                    ) { Text("完成") }
                    TextButton(
                        enabled = selectedIds.isNotEmpty(),
                        onClick = {
                            visible.filter { it.task.id in selectedIds }.forEach { onDeleteWithUndo(it.task) }
                            selecting = false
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
    BackHandler(onBack = onBack)
}
