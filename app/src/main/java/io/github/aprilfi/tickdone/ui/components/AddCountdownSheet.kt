package io.github.aprilfi.tickdone.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.aprilfi.tickdone.MainViewModel
import io.github.aprilfi.tickdone.data.model.Countdown
import io.github.aprilfi.tickdone.util.CountdownUtil
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCountdownSheet(
    vm: MainViewModel,
    initialType: Int,
    existing: Countdown? = null,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var type by remember { mutableIntStateOf(initialType) }
    var isLunar by remember { mutableStateOf(existing?.isLunar ?: false) }
    var year by remember { mutableStateOf(existing?.year ?: LocalDate.now().year) }
    var month by remember { mutableStateOf(existing?.month ?: LocalDate.now().monthValue) }
    var day by remember { mutableStateOf(existing?.day ?: LocalDate.now().dayOfMonth) }
    var isLeapMonth by remember { mutableStateOf(existing?.isLeapMonth ?: false) }
    var ignoreYear by remember { mutableStateOf(existing?.year == null || initialType != Countdown.TYPE_COUNTDOWN) }
    var reminderEnabled by remember { mutableStateOf(existing?.reminderEnabled ?: true) }
    var advance by remember { mutableIntStateOf(existing?.advanceMinutes ?: 0) }
    var repeatYearly by remember { mutableStateOf(existing?.repeatYearly ?: initialType != Countdown.TYPE_COUNTDOWN) }
    var showDatePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                (if (existing == null) "新建" else "编辑") + CountdownUtil.typeLabel(type),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("名称") },
                singleLine = true
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0, 1, 2, 3).forEach { t ->
                    FilterChip(
                        selected = type == t,
                        onClick = { type = t },
                        label = { Text(CountdownUtil.typeLabel(t)) }
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("农历", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = isLunar, onCheckedChange = { isLunar = it })
            }

            if (isLunar) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("闰月", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isLeapMonth, onCheckedChange = { isLeapMonth = it })
                }
                StepperRow("年", year, 1900, 2100) { year = it }
                StepperRow("月", month, 1, 12) { month = it }
                StepperRow("日", day, 1, 30) { day = it }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${year}年${month}月${day}日", style = MaterialTheme.typography.bodyLarge)
                    TextButton(onClick = { showDatePicker = true }) { Text("选择") }
                }
            }

            if (type != Countdown.TYPE_COUNTDOWN) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("忽略年份（每年）", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = ignoreYear, onCheckedChange = { ignoreYear = it })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = repeatYearly, onClick = { repeatYearly = true }, label = { Text("每年重复") })
                    FilterChip(selected = !repeatYearly, onClick = { repeatYearly = false }, label = { Text("仅一次") })
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("提醒（当天 9:00）", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
            }
            if (reminderEnabled) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "当天", 1 to "提前 1 天", 3 to "提前 3 天", 7 to "提前 7 天").forEach { (days, label) ->
                        FilterChip(
                            selected = advance == days * 1440,
                            onClick = { advance = days * 1440 },
                            label = { Text(label) }
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val c = Countdown(
                        id = existing?.id ?: 0L,
                        name = name.trim(),
                        type = type,
                        isLunar = isLunar,
                        year = if (ignoreYear && type != Countdown.TYPE_COUNTDOWN) null else year,
                        month = month,
                        day = day,
                        isLeapMonth = isLeapMonth,
                        reminderEnabled = reminderEnabled,
                        advanceMinutes = advance,
                        repeatYearly = if (type == Countdown.TYPE_COUNTDOWN) false else repeatYearly
                    )
                    if (existing == null) vm.addCountdown(c) else vm.updateCountdown(c)
                    onDismiss()
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (existing == null) "添加" else "保存")
            }

            if (existing != null) {
                TextButton(
                    onClick = {
                        vm.deleteCountdown(existing.id)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = LocalDate.of(year, month.coerceIn(1, 12), day.coerceIn(1, 28))
                .atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        val d = java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                        year = d.year
                        month = d.monthValue
                        day = d.dayOfMonth
                    }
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
}

@Composable
private fun StepperRow(label: String, value: Int, min: Int, max: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        TextButton(onClick = { if (value > min) onChange(value - 1) }) { Text("−") }
        Text("$value", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        TextButton(onClick = { if (value < max) onChange(value + 1) }) { Text("＋") }
    }
}
