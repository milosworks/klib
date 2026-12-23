package xyz.milosworks.klib.compat

import mezz.jei.api.IModPlugin
import mezz.jei.api.JeiPlugin
import mezz.jei.api.gui.handlers.IGuiContainerHandler
import mezz.jei.api.registration.IGuiHandlerRegistration
import net.minecraft.client.renderer.Rect2i
import net.minecraft.resources.ResourceLocation
import xyz.milosworks.klib.KLib
import xyz.milosworks.klib.ui.base.ComposeContainerScreen
import xyz.milosworks.klib.util.get

/** Tells JEI what its item list has to leave free around a [ComposeContainerScreen]. */
@JeiPlugin
class KLibJeiPlugin : IModPlugin {
    override fun getPluginUid(): ResourceLocation = KLib["recipe_viewer_exclusions"]

    override fun registerGuiHandlers(registration: IGuiHandlerRegistration) {
        registration.addGenericGuiContainerHandler(ComposeContainerScreen::class.java, ExclusionHandler)
    }

    private object ExclusionHandler : IGuiContainerHandler<ComposeContainerScreen<*, *>> {
        override fun getGuiExtraAreas(screen: ComposeContainerScreen<*, *>): List<Rect2i> =
            screen.recipeViewerExclusions.map { Rect2i(it.minX, it.minY, it.width, it.height) }
    }
}
