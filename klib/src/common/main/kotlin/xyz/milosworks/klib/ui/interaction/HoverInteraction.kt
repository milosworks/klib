package xyz.milosworks.klib.ui.interaction

/** The pointer goes over a widget. [hoverable][xyz.milosworks.klib.ui.modifiers.input.hoverable] reports it. */
interface HoverInteraction : Interaction {
    /** The pointer entered the widget. */
    class Enter : HoverInteraction

    /** The pointer that entered with [enter] left the widget. */
    class Exit(val enter: Enter) : HoverInteraction
}
