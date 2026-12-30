package io.github.aprilfi.tickdone.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.aprilfi.tickdone.ui.theme.Accent
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.roundToInt

private val WechatGreen = Color(0xFF07C160)
private val RulerInk = Color(0xFF6E9BA0)
private val DividerGray = Color(0xFFEFEFED)

@Composable
fun ReminderTimeDialog(
    initialMinutes: Int,
    initialAppOn: Boolean = true,
    initialCalendarOn: Boolean = true,
    onConfirm: (
        minutes: Int,
        appOn: Boolean,
        calendarOn: Boolean,
        wechatOn: Boolean,
        emailOn: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var minutes by remember {
        mutableIntStateOf(((initialMinutes + 1440) % 1440 + 15) / 30 * 30 % 1440)
    }
    var appOn by remember { mutableStateOf(initialAppOn) }
    var calendarOn by remember { mutableStateOf(initialCalendarOn) }
    var wechatOn by remember { mutableStateOf(false) }
    var emailOn by remember { mutableStateOf(false) }

    val screenWidthDp = LocalConfiguration.current.screenWidthDp

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false,
            dismissOnBackPress = true
        )
    ) {
        Surface(
            modifier = Modifier
                .width((screenWidthDp * 0.88f).dp)
                .height((LocalConfiguration.current.screenHeightDp * 0.75f).dp)
                .offset(y = (-20).dp),
            shape = RoundedCornerShape(12.dp),
            color = Color.White,
            shadowElevation = 10.dp
        ) {
            Column(Modifier.fillMaxWidth()) {
                SwitchRow(
                    icon = {
                        Icon(
                            Icons.Rounded.Notifications,
                            contentDescription = null,
                            tint = Accent.QingLan,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    label = "应用提醒",
                    checked = appOn,
                    onChange = { appOn = it }
                )
                Box(Modifier.fillMaxWidth().height(1.dp).background(DividerGray))
                SwitchRow(
                    icon = {
                        Icon(
                            Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = Accent.EvaRed,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    label = "日历提醒",
                    checked = calendarOn,
                    onChange = { calendarOn = it }
                )
                Box(Modifier.fillMaxWidth().height(1.dp).background(DividerGray))
                SwitchRow(
                    icon = {
                        Icon(
                            Icons.Rounded.Chat,
                            contentDescription = null,
                            tint = WechatGreen,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    label = "微信消息提醒",
                    note = "（暂不支持）",
                    enabled = false,
                    checked = wechatOn,
                    onChange = { wechatOn = it }
                )
                Box(Modifier.fillMaxWidth().height(1.dp).background(DividerGray))
                SwitchRow(
                    icon = {
                        Icon(
                            Icons.Rounded.Email,
                            contentDescription = null,
                            tint = Color(0xFF5B8DEF),
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    label = "邮件提醒",
                    note = "（暂不支持）",
                    enabled = false,
                    checked = emailOn,
                    onChange = { emailOn = it }
                )
                Box(Modifier.fillMaxWidth().height(1.dp).background(DividerGray))

                RulerPicker(
                    modifier = Modifier.weight(1f),
                    minutes = minutes,
                    onMinutesChange = { minutes = it }
                )

                Box(Modifier.fillMaxWidth().height(1.dp).background(DividerGray))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "取消",
                            tint = Accent.EvaRed,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "拖动选择时间",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Accent.EvaRed
                        )
                        Text(
                            "上下点击，进行5分钟精细调节",
                            fontSize = 10.sp,
                            color = Color(0xFF999999)
                        )
                    }
                    IconButton(
                        onClick = { onConfirm(minutes, appOn, calendarOn, wechatOn, emailOn) }
                    ) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = "确认",
                            tint = Accent.EvaRed,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RulerPicker(
    modifier: Modifier = Modifier,
    minutes: Int,
    onMinutesChange: (Int) -> Unit
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val rawVal = remember { mutableFloatStateOf(minutes.toFloat()) }
    var settleJob by remember { mutableStateOf<Job?>(null) }
    val latestMinutes by rememberUpdatedState(minutes)

    fun clamp(v: Float): Float = v.coerceIn(0f, 1439f)
    val overMax = 120f

    fun rounded30(v: Float): Int = (round(v / 30f).toInt() * 30).coerceIn(0, 1410)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.White)
            .clipToBounds()
    ) {
        val hPx = with(density) { maxHeight.toPx() }
        val barHalfPx = with(density) { 17.dp.toPx() }
        val edgeInsetPx = with(density) { 18.dp.toPx() }
        val usableH = hPx - edgeInsetPx * 2f
        fun rubber(v: Float): Float = if (v < 0f) {
            v.coerceIn(-60f, 0f) * 0.3f
        } else if (v > 1439f) {
            1439f + (v - 1439f).coerceIn(0f, 60f) * 0.3f
        } else {
            v
        }
        val current = rubber(rawVal.floatValue)
        val display = minutes
        val selectedHour = display / 60

        Box(
            Modifier
                .matchParentSize()
                .draggable(
                    state = rememberDraggableState { delta ->
                        settleJob?.cancel()
                        val raw = (rawVal.floatValue + delta / hPx * 1440f)
                            .coerceIn(-overMax, 1439f + overMax)
                        rawVal.floatValue = raw
                        onMinutesChange(rounded30(clamp(raw)))
                    },
                    orientation = Orientation.Vertical,
                    onDragStopped = { velocity ->
                        settleJob = scope.launch {
                            val start = rawVal.floatValue
                            val projected = if (abs(velocity) > 240f) {
                                start + velocity / hPx * 1440f * 0.18f
                            } else {
                                start
                            }
                            val target = rounded30(projected).toFloat()
                            animate(
                                initialValue = start,
                                targetValue = target,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            ) { value, _ ->
                                rawVal.floatValue = value
                            }
                            rawVal.floatValue = target
                            onMinutesChange(target.toInt())
                        }
                    }
                )
                .pointerInput(Unit) {
                    detectTapGestures { tap ->
                        settleJob?.cancel()
                        val new = if (tap.y < size.height / 2f) {
                            (latestMinutes - 5 + 1440) % 1440
                        } else {
                            (latestMinutes + 5) % 1440
                        }
                        rawVal.floatValue = new.toFloat()
                        onMinutesChange(new)
                    }
                }
        ) {
            // 刻度尺：0 固定在容器顶部，24 固定在容器底部
            for (hour in 0..24) {
                val yPx = hour / 24f * hPx
                val dist = minOf(abs(hour - selectedHour), 24 - abs(hour - selectedHour))
                val isSelected = hour == selectedHour % 24
                val proximity = (1f - dist / 3f).coerceIn(0f, 1f)
                val scale = 0.7f + 0.45f * proximity
                Row(
                    modifier = Modifier
                        .offset { IntOffset(0, (yPx - 11.dp.toPx()).roundToInt()) }
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            alpha = 0.85f + 0.15f * proximity
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        }
                        .padding(start = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .width(16.dp)
                            .height(if (isSelected) 3.dp else 2.dp)
                            .background(
                                if (isSelected) Accent.EvaRed
                                else RulerInk.copy(alpha = 0.7f)
                            )
                    )
                    Text(
                        "$hour",
                        fontSize = if (isSelected) 13.sp else 11.sp,
                        color = if (isSelected) Accent.EvaRed else RulerInk,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
                if (hour < 24) {
                    val distHalf = minOf(
                        abs(hour + 0.5f - selectedHour),
                        24 - abs(hour + 0.5f - selectedHour)
                    )
                    val proxH = (1f - distHalf / 3f).coerceIn(0f, 1f)
                    Box(
                        Modifier
                            .offset {
                                IntOffset(0, ((hour + 0.5f) / 24f * hPx).roundToInt())
                            }
                            .graphicsLayer {
                                scaleX = 0.55f + 0.45f * proxH
                                alpha = 0.45f + 0.4f * proxH
                                transformOrigin = TransformOrigin(0f, 0.5f)
                            }
                            .padding(start = 6.dp)
                            .width(7.dp)
                            .height(1.2.dp)
                            .background(RulerInk.copy(alpha = 0.6f))
                    )
                }
            }

            // 中横条：随选中时间在容器高度范围内上下移动
            val barY =
                (edgeInsetPx + current / 1440f * usableH - barHalfPx).roundToInt()
            Box(
                Modifier
                    .offset { IntOffset(0, barY) }
                    .fillMaxWidth()
                    .height(34.dp)
                    .background(Accent.EvaRed.copy(alpha = 0.10f)),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = "%02d:%02d".format(display / 60, display % 60),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Accent.EvaRed,
                    modifier = Modifier.align(Alignment.Center).padding(start = 28.dp)
                )
            }

            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(18.dp)
                    .background(Brush.verticalGradient(listOf(Color.White, Color.Transparent)))
            )
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(18.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.White)))
            )
        }
    }
}

@Composable
private fun SwitchRow(
    icon: @Composable () -> Unit,
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    note: String? = null,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon()
        Text(
            label,
            fontSize = 13.sp,
            color = Color(0xFF333333),
            modifier = Modifier.padding(start = 8.dp)
        )
        if (note != null) {
            Text(
                note,
                fontSize = 10.sp,
                color = Color(0xFF999999),
                modifier = Modifier.padding(start = 2.dp)
            )
        }
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier.height(38.dp),
            contentAlignment = Alignment.Center
        ) {
            Switch(
                checked = checked,
                onCheckedChange = onChange,
                enabled = enabled,
                modifier = Modifier.scale(0.8f),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Accent.EvaRed,
                    checkedTrackColor = Accent.EvaRed.copy(alpha = 0.35f),
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = Color(0xFFD9D9D9),
                    uncheckedBorderColor = Color.Transparent,
                    disabledCheckedThumbColor = Color(0xFFC9C9C9),
                    disabledCheckedTrackColor = Color(0xFFEDEDED),
                    disabledUncheckedThumbColor = Color(0xFFC9C9C9),
                    disabledUncheckedTrackColor = Color(0xFFEDEDED),
                    disabledUncheckedBorderColor = Color.Transparent
                )
            )
        }
    }
}
