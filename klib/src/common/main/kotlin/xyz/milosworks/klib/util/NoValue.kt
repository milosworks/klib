package xyz.milosworks.klib.util

/**
 * A `null` for a Java parameter that accepts one but looks non-null from Kotlin.
 *
 * Common code hits this because Cloche's Minecraft stubs leave out `@Nullable`. Never pass it to
 * Kotlin code, which trusts [T] not to be `null`.
 *
 * ### Example
 * ```kotlin
 * level.playSound(noValue<Player>(), pos, sound, SoundSource.BLOCKS, 1f, 1f)
 * ```
 */
@Suppress("UNCHECKED_CAST")
fun <T> noValue(): T = null as T
