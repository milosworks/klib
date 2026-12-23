package xyz.milosworks.klib.ui.interaction

import xyz.milosworks.klib.ui.layout.primitive.IntCoordinates

/** A widget is pressed. [clickable][xyz.milosworks.klib.ui.modifiers.input.clickable] reports it. */
interface PressInteraction : Interaction {
    /**
     * The widget was pressed, and it has not been released yet.
     *
     * @property pressPosition Where the pointer was, in pixels of the screen.
     */
    class Press(val pressPosition: IntCoordinates) : PressInteraction

    /** The press that began with [press] ended on the widget, so it was a click. */
    class Release(val press: Press) : PressInteraction

    /**
     * The press that began with [press] was not a click. It ended outside the widget, or the widget was
     * disabled or removed.
     */
    class Cancel(val press: Press) : PressInteraction
}
