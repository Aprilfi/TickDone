package io.github.aprilfi.tickdone.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aprilfi.tickdone.MainViewModel
import io.github.aprilfi.tickdone.data.model.TaskList
import io.github.aprilfi.tickdone.data.model.TaskWithDetails
import io.github.aprilfi.tickdone.ui.components.AddTaskSheet
import io.github.aprilfi.tickdone.ui.components.EmptyState
import io.github.aprilfi.tickdone.ui.components.TaskCard

@Composable
fun ListDetailScreen(
    vm: MainViewModel,
    listId: Long,
    lists: List<TaskList>,
    onBack: () -> Unit,
    onTaskClick: (TaskWithDetails) -> Unit
) {
    val tasks by vm.tasksFor(listId).collectAsStateWithLifecycle()
    val list = lists.firstOrNull { it.id == listId }
    var showCompleted by rememberSaveable { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }
    val now = remember { System.currentTimeMillis() }
    val visible = if (showCompleted) tasks else tasks.filter { !it.task.completed }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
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
                    TextButton(onClick = { showCompleted = !showCompleted }) {
                        Text(if (showCompleted) "隐藏已完成" else "显示已完成")
                    }
                }
            }
            if (visible.isEmpty()) {
                item { EmptyState("这个清单还没有任务，点右下角 + 添加") }
            }
            items(visible, key = { it.task.id }) { details ->
                TaskCard(
                    details = details,
                    now = now,
                    onToggle = { vm.toggleCompleted(details.task) },
                    onClick = { onTaskClick(details) }
                )
            }
        }
        FloatingActionButton(
            onClick = { showAdd = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "新建任务")
        }
    }

    if (showAdd) {
        AddTaskSheet(vm = vm, targetListId = listId, onDismiss = { showAdd = false })
    }
}
