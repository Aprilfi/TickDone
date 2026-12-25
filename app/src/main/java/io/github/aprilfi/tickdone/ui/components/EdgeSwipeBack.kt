package io.github.aprilfi.tickdone.ui.components

import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

fun isThreeButtonNav(context: Context): Boolean =
    Settings.Secure.getInt(context.contentResolver, "navigation_mode", 2) == 0

@Composable
fun EdgeSwipeBack(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val enabled = remember(context) { isThreeButtonNav(context) }
    val density = LocalDensity.current
    val edgePx = with(density) { 28.dp.toPx() }
    val thresholdPx = with(density) { 72.dp.toPx() }

    Box(
        modifier = modifier.pointerInput(enabled) {
            if (!enabled) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                if (down.position.x > edgePx) return@awaitEachGesture
                down.consume()
                var total = 0f
                var done = false
                while (!done) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id }
                    if (change == null) break
                    if (change.changedToUpIgnoreConsumed()) break
                    total += change.position.x - change.previousPosition.x
                    change.consume()
                    if (total > thresholdPx) {
                        onBack()
                        done = true
                    }
                }
            }
        }
    ) {
        content()
    }
}
