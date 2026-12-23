package xyz.milosworks.klib.ui.focus

/**
 * Where [FocusManager.moveFocus] goes. It follows the order of the composables and not their position on
 * the screen, so [Left] and [Up] are the same as [Previous], and [Right] and [Down] the same as [Next].
 */
@JvmInline
value class FocusDirection private constructor(private val value: Int) {

    override fun toString(): String = when (value) {
        1 -> "Next"
        2 -> "Previous"
        3 -> "Left"
        4 -> "Right"
        5 -> "Up"
        6 -> "Down"
        else -> "Invalid"
    }

    internal val isForward: Boolean get() = value == 1 || value == 4 || value == 6

    companion object {
        /** To the next widget. */
        val Next = FocusDirection(1)

        /** To the previous widget. */
        val Previous = FocusDirection(2)

        /** The same as [Previous]. */
        val Left = FocusDirection(3)

        /** The same as [Next]. */
        val Right = FocusDirection(4)

        /** The same as [Previous]. */
        val Up = FocusDirection(5)

        /** The same as [Next]. */
        val Down = FocusDirection(6)
    }
}
