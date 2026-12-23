package xyz.milosworks.klib.ui.modifiers.input

import androidx.compose.runtime.Stable
import org.lwjgl.glfw.GLFW
import xyz.milosworks.klib.ui.layout.LayoutNode
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.util.minecraftClient

/** A shape for the cursor. See [pointerHoverIcon]. */
@JvmInline
value class PointerIcon private constructor(internal val shape: Int) {
    companion object {
        /** The normal arrow. */
        val Default = PointerIcon(0)

        /** The crosshair, for precise positioning. */
        val Crosshair = PointerIcon(GLFW.GLFW_CROSSHAIR_CURSOR)

        /** The I-beam, for editable text. */
        val Text = PointerIcon(GLFW.GLFW_IBEAM_CURSOR)

        /** The pointing hand, for anything clickable. */
        val Hand = PointerIcon(GLFW.GLFW_HAND_CURSOR)
    }
}

internal object PointerIcons {
    private val handles = mutableMapOf<Int, Long>()

    /** The node that changed the cursor. */
    private var owner: Any? = null

    /** The cursor [apply] was called with. [applied] is the one on the screen. */
    @Volatile
    private var requested = PointerIcon.Default
    private var applied = PointerIcon.Default

    @Volatile
    private var flushScheduled = false

    /** Shows [icon], and remembers that [node] is the one that changed the cursor. */
    fun claim(node: Any, icon: PointerIcon) {
        owner = node
        apply(icon)
    }

    /** Goes back to the arrow, unless another node already changed the cursor. */
    fun release(node: Any) {
        if (owner !== node) return
        owner = null
        apply(PointerIcon.Default)
    }

    /** Changes the cursor to [icon] on the render thread, whatever thread this is called from. */
    fun apply(icon: PointerIcon) {
        if (icon == PointerIcon.Default) owner = null
        requested = icon

        if (flushScheduled) return
        flushScheduled = true
        // GLFW cursors only work on the render thread
        minecraftClient.execute(::flush)
    }

    private fun flush() {
        flushScheduled = false
        val icon = requested
        if (icon == applied) return
        applied = icon

        val handle = if (icon.shape == 0) 0L
        else handles.getOrPut(icon.shape) { GLFW.glfwCreateStandardCursor(icon.shape) }
        GLFW.glfwSetCursor(minecraftClient.window.window, handle)
    }
}

/** Marks the nodes with a [pointerHoverIcon], to take their cursor away if they are removed. */
internal data class PointerHoverIconModifier(
    val icon: PointerIcon,
) : Modifier.Element<PointerHoverIconModifier> {
    override fun mergeWith(other: PointerHoverIconModifier): PointerHoverIconModifier = other
}

/**
 * Shows [icon] while the cursor is over this composable.
 *
 * ### Example
 * ```kotlin
 * Text(
 *     Component.literal("Open"),
 *     modifier = Modifier.pointerHoverIcon(PointerIcon.Hand).clickable { open() },
 * )
 * ```
 */
@Stable
fun Modifier.pointerHoverIcon(icon: PointerIcon): Modifier = this
    .then(PointerHoverIconModifier(icon))
    .onPointerEvent<LayoutNode>(PointerEventType.Enter) { node, _ -> PointerIcons.claim(node, icon) }
    .onPointerEvent<LayoutNode>(PointerEventType.Exit) { node, _ -> PointerIcons.release(node) }
