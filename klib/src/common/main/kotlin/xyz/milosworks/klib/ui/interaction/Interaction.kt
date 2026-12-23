package xyz.milosworks.klib.ui.interaction

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

/**
 * Something that the player does to a widget: a [PressInteraction], a [HoverInteraction], a
 * [FocusInteraction] or a [DragInteraction].
 */
interface Interaction

/**
 * What the player is doing to a widget. Pass it to the widget, and read it anywhere else with
 * [collectIsPressedAsState], [collectIsHoveredAsState], [collectIsFocusedAsState] or
 * [collectIsDraggedAsState].
 *
 * ### Example
 * ```kotlin
 * val source = remember { MutableInteractionSource() }
 * val hovered by source.collectIsHoveredAsState()
 *
 * Button(onClick = {}, interactionSource = source) { Text(Component.literal("Hover me")) }
 * Text(Component.literal(if (hovered) "!" else ""))
 * ```
 */
@Stable
interface InteractionSource {
    /**
     * Each [Interaction] when it happens. The ones from before it is collected are lost. To know if a widget is
     * pressed or hovered, the functions like [collectIsHoveredAsState] are easier.
     */
    val interactions: Flow<Interaction>
}

/**
 * An [InteractionSource] that a widget can report to. Create it inside `remember`, or each recomposition
 * starts with a new one.
 */
@Stable
interface MutableInteractionSource : InteractionSource {
    /** Reports [interaction]. It only waits when whoever collects [interactions] is too far behind. */
    suspend fun emit(interaction: Interaction)

    /**
     * Reports [interaction] without waiting. It returns `false` when whoever collects [interactions] is too far
     * behind, and then they don't get it.
     */
    fun tryEmit(interaction: Interaction): Boolean
}

/** Returns a new [MutableInteractionSource]. */
fun MutableInteractionSource(): MutableInteractionSource = SnapshotInteractionSource()

/** Counts the interactions in Compose state, so whoever reads them recomposes. */
internal class SnapshotInteractionSource : MutableInteractionSource {
    internal var pressCount by mutableStateOf(0)
    internal var hoverCount by mutableStateOf(0)
    internal var focusCount by mutableStateOf(0)
    internal var dragCount by mutableStateOf(0)

    private var sharedFlow: MutableSharedFlow<Interaction>? = null

    override val interactions: Flow<Interaction>
        get() = sharedFlow ?: MutableSharedFlow<Interaction>(extraBufferCapacity = INTERACTION_BUFFER)
            .also { sharedFlow = it }

    override suspend fun emit(interaction: Interaction) {
        record(interaction)
        sharedFlow?.emit(interaction)
    }

    override fun tryEmit(interaction: Interaction): Boolean {
        record(interaction)
        return sharedFlow?.tryEmit(interaction) ?: true
    }

    private fun record(interaction: Interaction) {
        when (interaction) {
            is PressInteraction.Press -> pressCount++
            is PressInteraction.Release, is PressInteraction.Cancel -> pressCount = dec(pressCount)
            is HoverInteraction.Enter -> hoverCount++
            is HoverInteraction.Exit -> hoverCount = dec(hoverCount)
            is FocusInteraction.Focus -> focusCount++
            is FocusInteraction.Unfocus -> focusCount = dec(focusCount)
            is DragInteraction.Start -> dragCount++
            is DragInteraction.Stop, is DragInteraction.Cancel -> dragCount = dec(dragCount)
        }
    }

    // the end can arrive without its start if the widget was removed in the middle
    private fun dec(count: Int) = (count - 1).coerceAtLeast(0)

    private companion object {
        const val INTERACTION_BUFFER = 16
    }
}
