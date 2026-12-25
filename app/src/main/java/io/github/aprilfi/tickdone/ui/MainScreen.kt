package io.github.aprilfi.tickdone.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aprilfi.tickdone.MainViewModel
import io.github.aprilfi.tickdone.ui.components.AddTaskSheet
import io.github.aprilfi.tickdone.ui.components.TaskDetailSheet
import io.github.aprilfi.tickdone.ui.screens.CalendarPlaceholder
import io.github.aprilfi.tickdone.ui.screens.ListDetailScreen
import io.github.aprilfi.tickdone.ui.screens.ListsScreen
import io.github.aprilfi.tickdone.ui.screens.SettingsPlaceholder
import io.github.aprilfi.tickdone.ui.screens.TodayScreen

private data class TabSpec(val label: String, val icon: ImageVector)

private val tabs = listOf(
    TabSpec("今天", Icons.Rounded.WbSunny),
    TabSpec("清单", Icons.Rounded.Checklist),
    TabSpec("日历", Icons.Rounded.CalendarMonth),
    TabSpec("设置", Icons.Rounded.Settings)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(vm: MainViewModel) {
    var tabIndex by rememberSaveable { mutableIntStateOf(0) }
    var openListId by rememberSaveable { mutableStateOf<Long?>(null) }
    var detailTaskId by remember { mutableStateOf<Long?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    var addTargetListId by remember { mutableStateOf(-1L) }

    val lists by vm.lists.collectAsStateWithLifecycle()
    val openTasks by vm.openTasks.collectAsStateWithLifecycle()
    val inboxId = lists.firstOrNull { it.isInbox }?.id ?: -1L

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                tonalElevation = 0.dp
            ) {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = tabIndex == index,
                        onClick = {
                            tabIndex = index
                            openListId = null
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (tabIndex) {
                0 -> TodayScreen(
                    tasks = openTasks,
                    onToggle = { vm.toggleCompleted(it) },
                    onTaskClick = { detailTaskId = it.task.id },
                    onAdd = {
                        addTargetListId = inboxId
                        showAdd = true
                    }
                )
                1 -> {
                    val current = openListId
                    if (current == null) {
                        ListsScreen(
                            lists = lists,
                            tasks = openTasks,
                            onOpen = { openListId = it },
                            onAddList = { vm.addList(it) },
                            onRenameList = { list, name -> vm.renameList(list, name) },
                            onDeleteList = { vm.deleteList(it) }
                        )
                    } else {
                        ListDetailScreen(
                            vm = vm,
                            listId = current,
                            lists = lists,
                            onBack = { openListId = null },
                            onTaskClick = { detailTaskId = it.task.id }
                        )
                    }
                }
                2 -> CalendarPlaceholder()
                3 -> SettingsPlaceholder()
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
}
