package io.github.aprilfi.tickdone.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.aprilfi.tickdone.data.model.TaskWithDetails

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeableTaskCard(
    details: TaskWithDetails,
    now: Long,
    onToggle: () -> Unit,
    onClick: () -> Unit,
    onLeftActions: () -> Unit,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onSelect: (() -> Unit)? = null,
    onLongPress: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    onToggle()
                    false
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    onLeftActions()
                    false
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )
    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        backgroundContent = {
            val color = when (dismissState.dismissDirection) {
                SwipeToDismissBoxValue.StartToEnd ->
                    MaterialTheme.colorScheme.primaryContainer
                SwipeToDismissBoxValue.EndToStart ->
                    MaterialTheme.colorScheme.errorContainer
                SwipeToDismissBoxValue.Settled -> Color.Transparent
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(color, RoundedCornerShape(16.dp))
            )
        },
        enableDismissFromStartToEnd = !selectionMode,
        enableDismissFromEndToStart = !selectionMode
    ) {
        TaskCard(
            details = details,
            now = now,
            onToggle = onToggle,
            onClick = onClick,
            selectionMode = selectionMode,
            selected = selected,
            onSelect = onSelect,
            onLongPress = onLongPress
        )
    }
}
