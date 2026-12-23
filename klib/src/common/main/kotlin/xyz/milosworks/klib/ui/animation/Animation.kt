package xyz.milosworks.klib.ui.animation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** The curve of an animation, which is how fast it goes at each moment. The ones of klib are in [Easings]. */
fun interface Easing {
    /**
     * Returns how much of the animation is done, from the [fraction] of its time that has passed. Both go from `0f` to
     * `1f`, but the result can go over it for a moment, like in [Easings.OutBack].
     */
    fun transform(fraction: Float): Float
}

/** The curves of klib. To use another one, create your own [Easing]. */
object Easings {
    /** Always goes at the same speed. */
    val Linear = Easing { it }

    /** Starts fast and slows down until it stops. It is the default one of [AnimationSpec]. */
    val OutCubic = Easing { t ->
        val inv = 1f - t
        1f - inv * inv * inv
    }

    /** Like [OutCubic], but it goes a bit further than the end and then comes back. */
    val OutBack = Easing { t ->
        val c1 = 1.70158f
        val c3 = c1 + 1f
        val shifted = t - 1f
        1f + c3 * shifted * shifted * shifted + c1 * shifted * shifted
    }
}

/**
 * How an animation moves.
 *
 * @param durationMillis How long it takes. With `0` there is no animation.
 * @param easing How fast it goes at each moment.
 */
data class AnimationSpec(
    val durationMillis: Duration = 220.milliseconds,
    val easing: Easing = Easings.OutCubic,
)

/**
 * Returns a value that moves to [targetValue] each time it changes. The first value is not animated.
 *
 * If [targetValue] changes in the middle of an animation, the next one starts from where the value is, and
 * [finishedListener] is not called for the one that didn't end. If you read the value while drawing, for example in a
 * [DrawModifier][xyz.milosworks.klib.ui.modifiers.core.DrawModifier], it moves without recomposing on every frame.
 *
 * ### Example
 * ```kotlin
 * val offset by animateFloatAsState(if (open) 8f else 0f) { if (!open) onClosed() }
 * ```
 *
 * @param finishedListener Called with [targetValue] when the animation ends.
 */
@Composable
fun animateFloatAsState(
    targetValue: Float,
    animationSpec: AnimationSpec = AnimationSpec(),
    finishedListener: ((Float) -> Unit)? = null,
): State<Float> {
    val state = remember { mutableFloatStateOf(targetValue) }
    var value by state
    val currentListener by rememberUpdatedState(finishedListener)

    LaunchedEffect(targetValue, animationSpec) {
        val start = value
        val delta = targetValue - start
        if (delta == 0f) return@LaunchedEffect

        val duration = animationSpec.durationMillis
        if (duration <= 0.milliseconds) {
            value = targetValue
            currentListener?.invoke(targetValue)
            return@LaunchedEffect
        }

        val startTime = withFrameNanos { it }
        var frameTime = startTime
        do {
            val elapsedNanos = frameTime - startTime
            val rawProgress = (elapsedNanos / duration.inWholeNanoseconds.toFloat()).coerceIn(0f, 1f)
            val eased = animationSpec.easing.transform(rawProgress)
            value = start + delta * eased
            frameTime = withFrameNanos { it }
        } while (rawProgress < 1f)

        value = targetValue
        currentListener?.invoke(targetValue)
    }

    return state
}

/**
 * The same as [animateFloatAsState], but with whole numbers. It only changes when the rounded number is a different
 * one. Numbers over 16,777,216 are not exact, because inside it uses a [Float].
 *
 * @param finishedListener Called with [targetValue] when the animation ends.
 */
@Composable
fun animateIntAsState(
    targetValue: Int,
    animationSpec: AnimationSpec = AnimationSpec(),
    finishedListener: ((Int) -> Unit)? = null,
): State<Int> {
    val animated = animateFloatAsState(targetValue.toFloat(), animationSpec) {
        finishedListener?.invoke(it.roundToInt())
    }

    return remember { derivedStateOf { animated.value.roundToInt() } }
}
