package xyz.milosworks.klib.ui.layout.primitive

/** A size in pixels of the GUI. It is the same as an [Int], there is no density. */
typealias Dp = Int

/** The same number. It only lets you write `16.dp`, like in Compose. */
inline val Int.dp: Int get() = this
