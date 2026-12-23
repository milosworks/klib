package xyz.milosworks.klib.ui.layout.primitive

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

/** A size in pixels, `0` by default. It is a different type from [IntSize]. */
@Immutable
@Serializable
data class Size(
    val width: Int = 0,
    val height: Int = 0
)
