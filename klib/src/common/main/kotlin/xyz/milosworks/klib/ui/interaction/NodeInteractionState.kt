package xyz.milosworks.klib.ui.interaction

/**
 * The press, hover, focus and drag in progress on a node. It is kept in the node because modifiers are
 * created again on every recomposition. Each node has only one, so use `clickable` once per node.
 */
internal class NodeInteractionState {
    /** The press that has not ended, or `null` if there is none. */
    var press: OngoingInteraction<PressInteraction.Press>? = null

    /** When [press] began, in milliseconds. It is used to know if it was a long click. */
    var pressTime: Long = 0L

    /** When the last click ended, in milliseconds. It is used to know if the next one is a double click. */
    var lastClickTime: Long = 0L

    /** Set while the pointer is over the node, `null` if it is not. */
    var hover: OngoingInteraction<HoverInteraction.Enter>? = null

    /** Set while the node has the focus, `null` if it does not. */
    var focus: OngoingInteraction<FocusInteraction.Focus>? = null

    /** The drag that has not ended, or `null` if there is none. */
    var drag: OngoingInteraction<DragInteraction.Start>? = null

    /** Whether the node was pressed, so moving the pointer starts a drag. */
    var dragArmed: Boolean = false

    /** Ends the press and the drag without a click. */
    fun cancelPress() {
        press?.let { it.end(PressInteraction.Cancel(it.start)) }
        press = null
        drag?.let { it.end(DragInteraction.Cancel(it.start)) }
        drag = null
        dragArmed = false
    }

    /** Ends everything. It is called when the node is removed. */
    fun cancelAll() {
        cancelPress()
        hover?.let { it.end(HoverInteraction.Exit(it.start)) }
        hover = null
        focus?.let { it.end(FocusInteraction.Unfocus(it.start)) }
        focus = null
        pressTime = 0L
        lastClickTime = 0L
    }
}

internal class OngoingInteraction<T : Interaction>(val start: T, private val source: MutableInteractionSource?) {
    init {
        source?.tryEmit(start)
    }

    fun end(interaction: Interaction) {
        source?.tryEmit(interaction)
    }
}
