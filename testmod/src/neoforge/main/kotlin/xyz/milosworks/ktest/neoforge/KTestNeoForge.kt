package xyz.milosworks.ktest.neoforge

import dev.nyon.klf.MOD_BUS
import net.neoforged.fml.common.Mod
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent
import net.neoforged.fml.event.lifecycle.FMLConstructModEvent
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent
import xyz.milosworks.ktest.KTest
import xyz.milosworks.ktest.init.TMenus
import xyz.milosworks.ktest.ui.UIScreen

@Mod(KTest.ID)
object KTestNeoForge {
    init {
        MOD_BUS.addListener<FMLConstructModEvent> {
            KTest.init()
        }
        MOD_BUS.addListener<FMLClientSetupEvent> {
            KTest.initClient()
        }
        MOD_BUS.addListener<RegisterMenuScreensEvent> {
            it.register(TMenus.UI, ::UIScreen)
        }
    }
}