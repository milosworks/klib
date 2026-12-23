package xyz.milosworks.klib.ui.composables.theme

/** The names of the states a theme can have. */
object TextureStates {
    /** The default idle state used when no other state applies. */
    const val DEFAULT = "default"

    /** Used when the composable is disabled and cannot be interacted with. */
    const val DISABLED = "disabled"

    /** Used when the mouse cursor is hovering over the composable. */
    const val HOVERED = "hovered"

    /** Used when the composable is pressed, checked, selected, dragged or focused. */
    const val CLICKED = "clicked"

    /** Used when the composable is [CLICKED] and [HOVERED] at the same time. */
    const val CLICKED_AND_HOVERED = "clicked_and_hovered"
}
