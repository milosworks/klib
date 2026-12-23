package xyz.milosworks.klib.compat

import dev.emi.emi.api.EmiEntrypoint
import dev.emi.emi.api.EmiPlugin
import dev.emi.emi.api.EmiRegistry
import dev.emi.emi.api.widget.Bounds
import xyz.milosworks.klib.ui.base.ComposeContainerScreen
import xyz.milosworks.klib.ui.layout.primitive.IntRect

/** Tells EMI where a [ComposeContainerScreen] is and what its item list has to leave free. */
@EmiEntrypoint
class KLibEmiPlugin : EmiPlugin {
    override fun register(registry: EmiRegistry) {
        registry.addGenericScreenBoundsProvider { screen ->
            (screen as? ComposeContainerScreen<*, *>)?.takeIf { it.showsRecipeViewer }?.contentBounds?.toBounds()
        }
        registry.addGenericExclusionArea { screen, occupied ->
            (screen as? ComposeContainerScreen<*, *>)?.recipeViewerExclusions?.forEach { occupied.accept(it.toBounds()) }
        }
    }

    private fun IntRect.toBounds(): Bounds = Bounds(minX, minY, width, height)
}
