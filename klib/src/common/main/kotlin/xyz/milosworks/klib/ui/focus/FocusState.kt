package xyz.milosworks.klib.ui.focus

/** Whether a widget has the focus. [Modifier.onFocusChanged][onFocusChanged] gives it. */
interface FocusState {
    /** Whether the widget itself has the focus. */
    val isFocused: Boolean

    /** Whether the widget, or one inside it, has the focus. */
    val hasFocus: Boolean

    /** Always `false`. It is here because Compose has it. */
    val isCaptured: Boolean
}

internal enum class FocusStateImpl : FocusState {
    /** The widget has the focus. */
    Active {
        override val isFocused = true
        override val hasFocus = true
    },

    /** A widget inside it has the focus. */
    ActiveParent {
        override val isFocused = false
        override val hasFocus = true
    },

    /** Neither the widget nor the ones inside it have the focus. */
    Inactive {
        override val isFocused = false
        override val hasFocus = false
    };

    override val isCaptured = false
}
