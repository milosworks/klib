package xyz.milosworks.klib.ui.layout.primitive

import kotlinx.serialization.Serializable

/**
 * A position in pixels.
 *
 * @property pair [x] and [y] in a single number.
 */
@JvmInline
@Serializable
value class IntCoordinates(val pair: Long) {
    val x get() = (pair shr 32).toInt()
    val y get() = pair.toInt()

    operator fun component1() = x
    operator fun component2() = y

    constructor(x: Int, y: Int) : this((x.toLong() shl 32) or (y.toLong() and 0xFFFFFFFFL))

    override fun toString(): String = "($x, $y)"

    operator fun plus(other: IntCoordinates) = IntCoordinates(x + other.x, y + other.y)
    operator fun minus(other: IntCoordinates) = IntCoordinates(x - other.x, y - other.y)
}

/** How much something moves, in pixels. */
typealias IntOffset = IntCoordinates

/**
 * A size in pixels.
 *
 * @property pair [width] and [height] in a single number.
 */
@JvmInline
@Serializable
value class IntSize(val pair: Long) {
    val width get() = (pair shr 32).toInt()
    val height get() = pair.toInt()

    operator fun component1() = width
    operator fun component2() = height

    constructor(width: Int, height: Int) : this((width.toLong() shl 32) or (height.toLong() and 0xFFFFFFFFL))

    override fun toString(): String = "($width, $height)"
}

/** Creates an [IntCoordinates] at the given [x], [y] position. */
fun pos(x: Int, y: Int) = IntCoordinates(x, y)

/** Creates an [IntOffset] with the given [x], [y] displacement, defaulting to zero. */
fun offset(x: Int = 0, y: Int = 0) = IntOffset(x, y)

/** Creates an [IntSize] with the given [width] and [height]. */
fun size(width: Int, height: Int) = IntSize(width, height)
