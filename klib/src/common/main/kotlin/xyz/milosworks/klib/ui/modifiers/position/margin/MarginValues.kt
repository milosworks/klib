package xyz.milosworks.klib.ui.modifiers.position.margin

import xyz.milosworks.klib.ui.layout.primitive.IntCoordinates

/** How much space a [MarginModifier] leaves on each side, in pixels. */
data class MarginValues(
    val left: Int = 0,
    val right: Int = 0,
    val top: Int = 0,
    val bottom: Int = 0,
) {
    /** Returns the left and the top one as a position. */
    fun getOffset(): IntCoordinates = IntCoordinates(left, top)

    operator fun plus(other: MarginValues): MarginValues = MarginValues(
        left + other.left, right + other.right, top + other.top, bottom + other.bottom,
    )
}
