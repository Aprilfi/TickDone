package io.github.aprilfi.tickdone.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aprilfi.tickdone.MainViewModel
import io.github.aprilfi.tickdone.data.model.Task
import io.github.aprilfi.tickdone.ui.theme.Accent
import io.github.aprilfi.tickdone.ui.components.AddTaskSheet
import io.github.aprilfi.tickdone.ui.components.TaskActionsSheet
import io.github.aprilfi.tickdone.ui.components.TaskDetailSheet
import io.github.aprilfi.tickdone.ui.screens.CalendarScreen
import io.github.aprilfi.tickdone.ui.screens.ListDetailScreen
import io.github.aprilfi.tickdone.ui.screens.ListsScreen
import io.github.aprilfi.tickdone.ui.screens.SearchScreen
import io.github.aprilfi.tickdone.ui.screens.SettingsScreen
import io.github.aprilfi.tickdone.ui.screens.SmartListScreen
import io.github.aprilfi.tickdone.ui.screens.AchievementsScreen
import io.github.aprilfi.tickdone.ui.screens.CountdownScreen
import io.github.aprilfi.tickdone.ui.screens.QuadrantScreen
import kotlinx.coroutines.launch

private data class TabSpec(val label: String, val icon: ImageVector)

private val tabs = listOf(
    TabSpec("今天", Icons.Rounded.WbSunny),
    TabSpec("清单", Icons.Rounded.Checklist),
    TabSpec("日历", Icons.Rounded.CalendarMonth),
    TabSpec("四象限", Icons.Rounded.GridView),
    TabSpec("纪念日", Icons.Rounded.Cake)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    vm: MainViewModel,
    quickAddRequested: Boolean,
    onQuickAddConsumed: () -> Unit
) {
    var tabIndex by rememberSaveable { mutableIntStateOf(0) }
    var openListId by rememberSaveable { mutableStateOf<Long?>(null) }
    var detailTaskId by remember { mutableStateOf<Long?>(null) }
    var actionsTaskId by remember { mutableStateOf<Long?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    var addTargetListId by remember { mutableStateOf(-1L) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var achievementsOpen by rememberSaveable { mutableStateOf(false) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }

    val lists by vm.lists.collectAsStateWithLifecycle()
    val tags by vm.tags.collectAsStateWithLifecycle()
    val allTasks by vm.allTasks.collectAsStateWithLifecycle()
    val inboxId = lists.firstOrNull { it.isInbox }?.id ?: -1L
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val toggleWithUndo: (Task) -> Unit = { task ->
        snackbarHostState.currentSnackbarData?.dismiss()
        vm.toggleCompleted(task)
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = if (task.completed) "已取消完成" else "已完成",
                actionLabel = "撤销",
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) vm.setCompleted(task, task.completed)
        }
    }
    val deleteWithUndo: (Task) -> Unit = { task ->
        snackbarHostState.currentSnackbarData?.dismiss()
        vm.deleteTaskWithUndo(task)
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = "已删除「${task.title}」",
                actionLabel = "撤销",
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) vm.undoDelete()
        }
    }

    if (quickAddRequested) {
        addTargetListId = inboxId
        showAdd = true
        onQuickAddConsumed()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Surface(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 3.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            data.visuals.message,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        data.visuals.actionLabel?.let { label ->
                            TextButton(onClick = { data.performAction() }) {
                                Text(label, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (!searchOpen) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                    modifier = Modifier.height(64.dp)
                ) {
                    tabs.forEachIndexed { index, tab ->
                        NavigationBarItem(
                            selected = tabIndex == index,
                            onClick = {
                                tabIndex = index
                                openListId = null
                                settingsOpen = false
                                achievementsOpen = false
                                searchOpen = false
                                detailTaskId = null
                                actionsTaskId = null
                                showAdd = false
                            },
                            icon = {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (tabIndex == index) Accent.EvaRed else Color.Transparent
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        tab.icon,
                                        contentDescription = tab.label,
                                        tint = if (tabIndex == index) Color.White else LocalContentColor.current,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            },
                            label = null,
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = Color.Transparent
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            if (settingsOpen) {
                SettingsScreen(
                    vm = vm,
                    onBack = { settingsOpen = false }
                )
            } else if (achievementsOpen) {
                AchievementsScreen(vm = vm, onBack = { achievementsOpen = false })
            } else if (searchOpen) {
                SearchScreen(
                    vm = vm,
                    lists = lists,
                    tags = tags,
                    onToggle = toggleWithUndo,
                    onTaskClick = { detailTaskId = it.task.id },
                    onTaskActions = { actionsTaskId = it.task.id },
                    onBack = { searchOpen = false }
                )
            } else {
                when (tabIndex) {
                    0 -> SmartListScreen(
                        vm = vm,
                        onToggle = toggleWithUndo,
                        onTaskClick = { detailTaskId = it.task.id },
                        onTaskActions = { actionsTaskId = it.task.id },
                        onAdd = {
                            addTargetListId = inboxId
                            showAdd = true
                        },
                        onFlameClick = { achievementsOpen = true },
                        onSettingsClick = { settingsOpen = true }
                    )
                    1 -> {
                        val current = openListId
                        if (current == null) {
                            ListsScreen(
                                lists = lists,
                                tasks = allTasks,
                                onOpen = { openListId = it },
                                onAddList = { vm.addList(it) },
                                onRenameList = { list, name -> vm.renameList(list, name) },
                                onDeleteList = { vm.deleteList(it) },
                                onSearch = { searchOpen = true }
                            )
                        } else {
                            ListDetailScreen(
                                vm = vm,
                                listId = current,
                                lists = lists,
                                onBack = { openListId = null },
                                onToggle = toggleWithUndo,
                                onDeleteWithUndo = deleteWithUndo,
                                onTaskClick = { detailTaskId = it.task.id },
                                onTaskActions = { actionsTaskId = it.task.id }
                            )
                        }
                    }
                    2 -> CalendarScreen(
                        vm = vm,
                        onToggle = toggleWithUndo,
                        onTaskClick = { detailTaskId = it.task.id },
                        onTaskActions = { actionsTaskId = it.task.id }
                    )
                    3 -> QuadrantScreen(
                        vm = vm,
                        onToggle = toggleWithUndo,
                        onDeleteWithUndo = deleteWithUndo,
                        onTaskClick = { detailTaskId = it.task.id },
                        onTaskActions = { actionsTaskId = it.task.id },
                        onAdd = {
                            addTargetListId = inboxId
                            showAdd = true
                        }
                    )
                    4 -> CountdownScreen(vm = vm)
                }
            }
        }
    }

    if (showAdd) {
        AddTaskSheet(
            vm = vm,
            targetListId = addTargetListId,
            onDismiss = { showAdd = false }
        )
    }
    detailTaskId?.let { id ->
        TaskDetailSheet(vm = vm, taskId = id, onDismiss = { detailTaskId = null })
    }
    actionsTaskId?.let { id ->
        val details = allTasks.firstOrNull { it.task.id == id }
        if (details != null) {
            TaskActionsSheet(
                vm = vm,
                task = details.task,
                lists = lists,
                onDismiss = { actionsTaskId = null }
            )
        }
    }
}
