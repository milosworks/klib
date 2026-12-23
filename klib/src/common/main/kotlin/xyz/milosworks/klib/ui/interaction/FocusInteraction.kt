package xyz.milosworks.klib.ui.interaction

/** A widget gets or loses the focus. [focusable][xyz.milosworks.klib.ui.focus.focusable] reports it. */
interface FocusInteraction : Interaction {
    /** The widget got the focus. */
    class Focus : FocusInteraction

    /** The widget lost the focus that it got with [focus]. */
    class Unfocus(val focus: Focus) : FocusInteraction
}
