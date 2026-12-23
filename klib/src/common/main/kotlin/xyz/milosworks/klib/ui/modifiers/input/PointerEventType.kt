package xyz.milosworks.klib.ui.modifiers.input

/** What the pointer did. */
@JvmInline
value class PointerEventType private constructor(internal val value: Int) {

    override fun toString(): String = when (value) {
        1 -> "Press"
        2 -> "Release"
        3 -> "Move"
        4 -> "Enter"
        5 -> "Exit"
        6 -> "Scroll"
        7 -> "Drag"
        else -> "Unknown"
    }

    companion object {
        /** klib never sends it. */
        val Unknown = PointerEventType(0)

        /** A mouse button went down. */
        val Press = PointerEventType(1)

        /** A mouse button came up. */
        val Release = PointerEventType(2)

        /** The pointer moved, with or without a button held. */
        val Move = PointerEventType(3)

        /** The pointer entered the composable. */
        val Enter = PointerEventType(4)

        /** The pointer left the composable. */
        val Exit = PointerEventType(5)

        /** The mouse wheel turned. */
        val Scroll = PointerEventType(6)

        /** The pointer moved with a button held. */
        val Drag = PointerEventType(7)
    }
}

/**
 * When a handler gets an event, compared to the ones of its parents and its children. Every event goes
 * through the three, in this order. [PointerEventType.Enter] and [PointerEventType.Exit] don't use them.
 */
enum class PointerEventPass {
    /** From parents to children, before [Main]. For a parent that needs the event first. */
    Initial,

    /** From children to parents. The default one. */
    Main,

    /** From parents to children, after [Main]. To know if something used the event. */
    Final,
}
