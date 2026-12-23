package xyz.milosworks.klib.ui.layout.primitive

/** The axis a gesture or a layout runs along. */
enum class Orientation {
    Vertical,
    Horizontal;

    /** Picks whichever of [horizontal] and [vertical] matches this axis. */
    fun choose(horizontal: Double, vertical: Double): Double =
        if (this == Vertical) vertical else horizontal
}
