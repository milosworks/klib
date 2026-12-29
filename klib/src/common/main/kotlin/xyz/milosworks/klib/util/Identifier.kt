package xyz.milosworks.klib.util

import dev.architectury.platform.Mod
import xyz.milosworks.klib.KLib

/** Creates a [Identifier] with this string as the namespace. `"mymod"["my_item"]` is `mymod:my_item`. */
operator fun String.get(path: String): Identifier = Identifier.fromNamespaceAndPath(this, path)

/**
 * Creates a [Identifier] with the id of this [Mod] as the namespace. `MyMod.MOD["my_item"]` is
 * `mymod:my_item`.
 */
operator fun Mod.get(path: String): Identifier = Identifier.fromNamespaceAndPath(modId, path)

/** Creates a [Identifier] with [KLib.ID] as the namespace. `KLib["main"]` is `klib:main`. */
operator fun KLib.get(path: String): Identifier = Identifier.fromNamespaceAndPath(ID, path)

/** Adds `/` and [path] at the end. `KLib["java"] / "button"` is `klib:java/button`. */
operator fun Identifier.div(path: String): Identifier = withSuffix("/$path")

/**
 * Adds `/` and the path of [path] at the end. The namespace of [path] is not used, so
 * `KLib["java"] / "mymod"["button"]` is `klib:java/button`.
 */
operator fun Identifier.div(path: Identifier): Identifier = withSuffix("/${path.path}")

/**
 * Adds this string and `/` at the start of the path of [path], which keeps its namespace.
 * `"block" / "mymod"["lamp"]` is `mymod:block/lamp`.
 */
operator fun String.div(path: Identifier): Identifier = path.withPrefix("$this/")
