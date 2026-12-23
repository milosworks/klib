package xyz.milosworks.klib.ui.modifiers.position.padding

import xyz.milosworks.klib.ui.layout.primitive.IntCoordinates

/** How much space a [PaddingModifier] leaves on each side, in pixels. */
data class PaddingValues(
    val left: Int = 0,
    val right: Int = 0,
    val top: Int = 0,
    val bottom: Int = 0,
) {
    /** Returns the left and the top one as a position. */
    fun getOffset(): IntCoordinates = IntCoordinates(left, top)

    operator fun plus(other: PaddingValues): PaddingValues = PaddingValues(
        left + other.left, right + other.right, top + other.top, bottom + other.bottom,
    )
}
