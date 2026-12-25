package io.github.aprilfi.tickdone.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aprilfi.tickdone.MainViewModel
import io.github.aprilfi.tickdone.data.model.Countdown
import io.github.aprilfi.tickdone.ui.components.AddCountdownSheet
import io.github.aprilfi.tickdone.ui.components.EmptyState
import io.github.aprilfi.tickdone.util.CountdownUtil
import java.time.LocalDate

@Composable
fun CountdownScreen(vm: MainViewModel) {
    val list by vm.countdowns.collectAsStateWithLifecycle()
    var showTypeSheet by remember { mutableStateOf(false) }
    var addType by remember { mutableStateOf<Int?>(null) }
    var editTarget by remember { mutableStateOf<Countdown?>(null) }
    val today = remember { LocalDate.now() }

    val upcoming = list
        .map { it to CountdownUtil.nextOccurrence(it, today) }
        .sortedBy { it.second }
    val nearest = upcoming.firstOrNull { it.second != null }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    "倒数纪念日",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
            if (nearest != null && nearest.second != null) {
                item {
                    val c = nearest.first
                    val days = CountdownUtil.daysUntil(c, today) ?: 0L
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { editTarget = c },
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(Modifier.padding(18.dp)) {
                            Text(
                                CountdownUtil.typeLabel(c.type),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                c.name,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                            Text(
                                if (days > 0) "还剩 $days 天" else if (days == 0L) "就是今天 🎉" else "已过 ${-days} 天",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                            Text(
                                CountdownUtil.lunarLabel(c),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            }
            if (list.isEmpty()) {
                item { EmptyState("还没有纪念日，点右下角 + 添加") }
            }
            items(upcoming, key = { it.first.id }) { (c, next) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { editTarget = c }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (c.type == Countdown.TYPE_BIRTHDAY) Icons.Rounded.Cake else Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(c.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${CountdownUtil.typeLabel(c.type)} · ${CountdownUtil.lunarLabel(c)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    val days = next?.let { CountdownUtil.daysUntil(c, today) }
                    Text(
                        when {
                            days == null -> ""
                            days > 0 -> "还剩 $days 天"
                            days == 0L -> "今天 🎉"
                            else -> "已过 ${-days} 天"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        FloatingActionButton(
            onClick = { showTypeSheet = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "添加纪念日")
        }
    }

    if (showTypeSheet) {
        TypeSheet(onPick = {
            addType = it
            showTypeSheet = false
        }, onDismiss = { showTypeSheet = false })
    }
    addType?.let { type ->
        AddCountdownSheet(vm = vm, initialType = type, onDismiss = { addType = null })
    }
    editTarget?.let { c ->
        AddCountdownSheet(
            vm = vm,
            initialType = c.type,
            existing = c,
            onDismiss = { editTarget = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TypeSheet(onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 32.dp)) {
            Text(
                "选择类型",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            listOf(
                Countdown.TYPE_FESTIVAL,
                Countdown.TYPE_BIRTHDAY,
                Countdown.TYPE_COUNTDOWN,
                Countdown.TYPE_ANNIVERSARY
            ).forEach { type ->
                Text(
                    CountdownUtil.typeLabel(type),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPick(type) }
                        .padding(vertical = 16.dp)
                )
            }
        }
    }
}
