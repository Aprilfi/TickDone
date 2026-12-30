package io.github.aprilfi.tickdone.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aprilfi.tickdone.util.Recurrence
import io.github.aprilfi.tickdone.util.RecurrenceCodec

@Composable
fun RepeatSelector(current: String?, onChange: (String?) -> Unit) {
    val decoded = remember(current) { RecurrenceCodec.decode(current) }
    val currentType = decoded?.type ?: "none"
    var weekdays by remember(decoded) { mutableStateOf(decoded?.weekdays ?: emptySet()) }
    var monthDays by remember(decoded) { mutableStateOf(decoded?.monthDays ?: emptySet()) }
    var interval by remember(decoded) { mutableIntStateOf(decoded?.intervalDays ?: 1) }
    var showWeekdayDialog by remember { mutableStateOf(false) }
    var showMonthDialog by remember { mutableStateOf(false) }
    var showEveryDialog by remember { mutableStateOf(false) }

    val options = listOf(
        "none" to "不重复",
        "daily" to "每天",
        "workdays" to "工作日",
        "weekly" to "每周",
        "monthly" to "每月",
        "yearly" to "每年",
        "every" to "自定义"
    )

    Column {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { (key, label) ->
                FilterChip(
                    selected = currentType == key,
                    onClick = {
                        when (key) {
                            "none" -> onChange(null)
                            "weekly" -> showWeekdayDialog = true
                            "monthly" -> showMonthDialog = true
                            "every" -> showEveryDialog = true
                            else -> onChange(key)
                        }
                    },
                    label = { Text(label, fontSize = 11.sp) }
                )
            }
        }
    }

    if (showWeekdayDialog) {
        AlertDialog(
            onDismissRequest = { showWeekdayDialog = false },
            title = { Text("选择星期") },
            text = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1 to "一", 2 to "二", 3 to "三", 4 to "四", 5 to "五", 6 to "六", 7 to "日").forEach { (value, label) ->
                        FilterChip(
                            selected = value in weekdays,
                            onClick = {
                                weekdays = if (value in weekdays) weekdays - value else weekdays + value
                            },
                            label = { Text(label) }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onChange(if (weekdays.isEmpty()) null else RecurrenceCodec.encode(Recurrence("weekly", weekdays = weekdays)))
                    showWeekdayDialog = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showWeekdayDialog = false }) { Text("取消") }
            }
        )
    }

    if (showMonthDialog) {
        AlertDialog(
            onDismissRequest = { showMonthDialog = false },
            title = { Text("选择日期（几号）") },
            text = {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..31).forEach { day ->
                        FilterChip(
                            selected = day in monthDays,
                            onClick = {
                                monthDays = if (day in monthDays) monthDays - day else monthDays + day
                            },
                            label = { Text("$day") }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onChange(if (monthDays.isEmpty()) null else RecurrenceCodec.encode(Recurrence("monthly", monthDays = monthDays)))
                    showMonthDialog = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showMonthDialog = false }) { Text("取消") }
            }
        )
    }

    if (showEveryDialog) {
        AlertDialog(
            onDismissRequest = { showEveryDialog = false },
            title = { Text("自定义间隔") },
            text = {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    TextButton(onClick = { if (interval > 1) interval-- }) { Text("−") }
                    Text("每 $interval 天", modifier = Modifier.padding(horizontal = 12.dp))
                    TextButton(onClick = { interval++ }) { Text("＋") }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onChange(RecurrenceCodec.encode(Recurrence("every", intervalDays = interval)))
                    showEveryDialog = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showEveryDialog = false }) { Text("取消") }
            }
        )
    }
}
