package xyz.milosworks.klib.util

/** A [Map.Entry] whose [key] and [value] can be changed. */
data class MutableEntry<K, V>(
    override var key: K,
    override var value: V
) : Map.Entry<K, V>

/** Converts a [Pair] into a [MutableEntry]. */
fun <K, V> Pair<K, V>.toMutableEntry(): MutableEntry<K, V> = MutableEntry(first, second)

/** Copies a [Map.Entry] into a [MutableEntry]. Changing the copy doesn't change the map. */
fun <K, V> Map.Entry<K, V>.toMutableEntry(): MutableEntry<K, V> = MutableEntry(key, value)
