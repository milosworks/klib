package xyz.milosworks.klib.ui.modifiers.appearance

import androidx.compose.runtime.Stable
import xyz.milosworks.klib.ui.modifiers.core.ContentDrawScope
import xyz.milosworks.klib.ui.modifiers.core.DrawModifier
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.util.extensions.scissor

/** Hides what is drawn outside of the composable. See [clipToBounds]. */
data object ClipToBoundsModifier : Modifier.Element<ClipToBoundsModifier>, DrawModifier {
    override fun ContentDrawScope.draw() =
        guiGraphics.scissor(x, y, x + width, y + height) { drawContent() }

    override fun mergeWith(other: ClipToBoundsModifier): ClipToBoundsModifier = other
}

/** Hides what the composable and everything inside it draw outside of its bounds. */
@Stable
fun Modifier.clipToBounds(): Modifier = this then ClipToBoundsModifier
