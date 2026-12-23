package xyz.milosworks.klib.util

/**
 * Converts this string to `snake_case`. Both `maxItems` and `Max Items` become `max_items`. Each uppercase letter
 * starts a word, so `hideURLs` becomes `hide_u_r_ls`.
 *
 * [NBTHolder][xyz.milosworks.klib.serialization.NBTHolder] and [ClientConfig][xyz.milosworks.klib.config.ClientConfig]
 * use it to get the key of a property from its name.
 */
fun String.toSnakeCase() =
    split(" ")
        .joinToString("") { word ->
            word.replaceFirstChar { it.titlecase() }
        }
        .replace(humps, "_").lowercase()

private val humps = "(?<=.)(?=\\p{Upper})".toRegex()
