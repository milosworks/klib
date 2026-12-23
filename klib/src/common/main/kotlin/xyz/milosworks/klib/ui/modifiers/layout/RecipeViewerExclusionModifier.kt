package xyz.milosworks.klib.ui.modifiers.layout

import xyz.milosworks.klib.ui.modifiers.core.Modifier

/** Marks the composables JEI and EMI leave free. See [recipeViewerExclusion]. */
data object RecipeViewerExclusionModifier : Modifier.Element<RecipeViewerExclusionModifier> {
    override fun mergeWith(other: RecipeViewerExclusionModifier): RecipeViewerExclusionModifier = other
}

/**
 * Keeps JEI and EMI from drawing their items over this composable. They already leave the area of the
 * screen free, so it is only for what is outside of it, like tabs on a side.
 */
fun Modifier.recipeViewerExclusion(): Modifier = this then RecipeViewerExclusionModifier
