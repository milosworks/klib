package xyz.milosworks.ktest.neoforge

import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent
import xyz.milosworks.ktest.init.TMenus
import xyz.milosworks.ktest.ui.UIScreen

fun IEventBus.addScreens() = addListener<RegisterMenuScreensEvent> {
    it.register(TMenus.UI, ::UIScreen)
}
