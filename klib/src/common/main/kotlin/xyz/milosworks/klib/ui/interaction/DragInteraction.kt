package xyz.milosworks.klib.ui.interaction

/** A widget is dragged. [draggable][xyz.milosworks.klib.ui.modifiers.input.draggable] reports it. */
interface DragInteraction : Interaction {
    /** The drag started. */
    class Start : DragInteraction

    /** The drag that began with [start] ended. */
    class Stop(val start: Start) : DragInteraction

    /** The drag that began with [start] was cancelled, for example because the widget was removed. */
    class Cancel(val start: Start) : DragInteraction
}
