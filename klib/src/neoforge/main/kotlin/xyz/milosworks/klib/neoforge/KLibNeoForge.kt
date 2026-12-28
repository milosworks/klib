package xyz.milosworks.klib.neoforge

import dev.nyon.klf.MOD_BUS
import net.neoforged.fml.common.Mod
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent
import net.neoforged.fml.event.lifecycle.FMLConstructModEvent
import net.neoforged.fml.loading.FMLEnvironment
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent
import net.neoforged.neoforge.common.NeoForge
import xyz.milosworks.klib.KLib

@Mod(KLib.ID)
object KLibNeoForge {
    init {
        MOD_BUS.addListener<FMLConstructModEvent> {
            KLib.init()
        }
        MOD_BUS.addListener<FMLClientSetupEvent> {
            KLib.initClient()
        }
        MOD_BUS.addListener<RegisterClientReloadListenersEvent> {
            KLib.initClientListeners()
        }
        if (FMLEnvironment.dist.isClient) {
            MOD_BUS.addListener<RegisterGuiLayersEvent>(::registerHudLayers)
            NeoForge.EVENT_BUS.addListener<RenderGuiLayerEvent.Pre>(::hideVanillaHud)
        }
    }
}