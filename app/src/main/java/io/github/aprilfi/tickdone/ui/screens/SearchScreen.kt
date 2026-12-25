package io.github.aprilfi.tickdone.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aprilfi.tickdone.MainViewModel
import io.github.aprilfi.tickdone.data.model.Tag
import io.github.aprilfi.tickdone.data.model.Task
import io.github.aprilfi.tickdone.data.model.TaskList
import io.github.aprilfi.tickdone.data.model.TaskWithDetails
import io.github.aprilfi.tickdone.ui.components.EmptyState
import io.github.aprilfi.tickdone.ui.components.SwipeableTaskCard
import io.github.aprilfi.tickdone.ui.components.EdgeSwipeBack
import io.github.aprilfi.tickdone.util.isOverdue
import io.github.aprilfi.tickdone.util.Quadrants
import java.time.Instant
import java.time.ZoneId

@Composable
fun SearchScreen(
    vm: MainViewModel,
    lists: List<TaskList>,
    tags: List<Tag>,
    onToggle: (Task) -> Unit,
    onTaskClick: (TaskWithDetails) -> Unit,
    onTaskActions: (TaskWithDetails) -> Unit,
    onBack: () -> Unit
) {
    val all by vm.allTasks.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var listFilter by remember { mutableStateOf<Long?>(null) }
    var tagFilter by remember { mutableStateOf<Long?>(null) }
    var quadrantFilter by remember { mutableStateOf<Int?>(null) }
    var dateFilter by remember { mutableStateOf(0) }
    val now = remember { System.currentTimeMillis() }

    val results = remember(all, query, listFilter, tagFilter, quadrantFilter, dateFilter) {
        val q = query.trim()
        val zone = ZoneId.systemDefault()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        all.filter { d ->
            val textMatch = q.isEmpty() ||
                d.task.title.contains(q, ignoreCase = true) ||
                d.task.notes.contains(q, ignoreCase = true) ||
                d.tags.any { it.name.contains(q, ignoreCase = true) } ||
                d.subtasks.any { it.title.contains(q, ignoreCase = true) }
            val listMatch = listFilter == null || d.task.listId == listFilter
            val tagMatch = tagFilter == null || d.tags.any { it.id == tagFilter }
            val quadrantMatch = quadrantFilter == null || d.task.quadrant == quadrantFilter
            val dateMatch = when (dateFilter) {
                0 -> true
                1 -> isOverdue(d.task, now)
                2 -> d.task.dueAt != null &&
                    Instant.ofEpochMilli(d.task.dueAt!!).atZone(zone).toLocalDate() == today
                else -> d.task.dueAt != null &&
                    Instant.ofEpochMilli(d.task.dueAt!!).atZone(zone).toLocalDate()
                        .isBefore(today.plusDays(7)) &&
                    Instant.ofEpochMilli(d.task.dueAt!!).atZone(zone).toLocalDate() >= today
            }
            textMatch && listMatch && tagMatch && quadrantMatch && dateMatch
        }
    }

    EdgeSwipeBack(onBack = onBack) {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("搜索标题、备注、标签、子任务") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "清空")
                        }
                    }
                }
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(selected = listFilter == null, onClick = { listFilter = null }, label = { Text("全部清单") })
            lists.forEach { list ->
                FilterChip(selected = listFilter == list.id, onClick = { listFilter = list.id }, label = { Text(list.name) })
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(selected = tagFilter == null, onClick = { tagFilter = null }, label = { Text("全部标签") })
            tags.forEach { tag ->
                FilterChip(selected = tagFilter == tag.id, onClick = { tagFilter = tag.id }, label = { Text(tag.name) })
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(selected = quadrantFilter == null, onClick = { quadrantFilter = null }, label = { Text("全部象限") })
            listOf(
                Quadrants.IMPORTANT_URGENT,
                Quadrants.IMPORTANT_NOT_URGENT,
                Quadrants.NOT_IMPORTANT_URGENT,
                Quadrants.NOT_IMPORTANT_NOT_URGENT,
                Quadrants.UNCLASSIFIED
            ).forEach { value ->
                FilterChip(
                    selected = quadrantFilter == value,
                    onClick = { quadrantFilter = value },
                    label = { Text(Quadrants.label(value)) }
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("全部日期" to 0, "已逾期" to 1, "今天" to 2, "未来7天" to 3).forEach { (label, value) ->
                FilterChip(selected = dateFilter == value, onClick = { dateFilter = value }, label = { Text(label) })
            }
        }
        if (results.isEmpty()) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "没有匹配的任务",
                    modifier = Modifier.padding(top = 48.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(results, key = { it.task.id }) { details ->
                    SwipeableTaskCard(
                        details = details,
                        now = now,
                        onToggle = { onToggle(details.task) },
                        onClick = { onTaskClick(details) },
                        onLeftActions = { onTaskActions(details) }
                    )
                }
            }
        }
        }
    }
}
