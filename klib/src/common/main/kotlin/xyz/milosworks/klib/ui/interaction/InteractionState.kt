package xyz.milosworks.klib.ui.interaction

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember

/** Whether a widget with this source is pressed. */
@Composable
fun InteractionSource.collectIsPressedAsState(): State<Boolean> = collectIsActiveAsState(
    count = { it.pressCount },
    isStart = { it is PressInteraction.Press },
    isEnd = { it is PressInteraction.Release || it is PressInteraction.Cancel },
)

/** Whether the pointer is over a widget with this source. */
@Composable
fun InteractionSource.collectIsHoveredAsState(): State<Boolean> = collectIsActiveAsState(
    count = { it.hoverCount },
    isStart = { it is HoverInteraction.Enter },
    isEnd = { it is HoverInteraction.Exit },
)

/** Whether a widget with this source has the focus. */
@Composable
fun InteractionSource.collectIsFocusedAsState(): State<Boolean> = collectIsActiveAsState(
    count = { it.focusCount },
    isStart = { it is FocusInteraction.Focus },
    isEnd = { it is FocusInteraction.Unfocus },
)

/** Whether a widget with this source is being dragged. */
@Composable
fun InteractionSource.collectIsDraggedAsState(): State<Boolean> = collectIsActiveAsState(
    count = { it.dragCount },
    isStart = { it is DragInteraction.Start },
    isEnd = { it is DragInteraction.Stop || it is DragInteraction.Cancel },
)

/**
 * Whether more interactions have started than ended. klib's own source already has the [count]. For any
 * other one, they are counted from [InteractionSource.interactions].
 */
@Composable
private fun InteractionSource.collectIsActiveAsState(
    count: (SnapshotInteractionSource) -> Int,
    isStart: (Interaction) -> Boolean,
    isEnd: (Interaction) -> Boolean,
): State<Boolean> {
    val source = this
    val collected = remember(source) { mutableStateOf(0) }

    LaunchedEffect(source) {
        if (source is SnapshotInteractionSource) return@LaunchedEffect
        source.interactions.collect { interaction ->
            if (isStart(interaction)) collected.value++
            else if (isEnd(interaction)) collected.value = (collected.value - 1).coerceAtLeast(0)
        }
    }

    return remember(source) {
        derivedStateOf {
            if (source is SnapshotInteractionSource) count(source) > 0 else collected.value > 0
        }
    }
}
