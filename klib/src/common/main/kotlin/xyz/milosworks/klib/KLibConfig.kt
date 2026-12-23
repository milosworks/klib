package xyz.milosworks.klib

import dev.architectury.platform.Platform
import net.minecraft.network.chat.Component
import xyz.milosworks.klib.config.ClientConfig
import xyz.milosworks.klib.ui.theme.ThemeData

internal object KLibConfig : ClientConfig(KLib.ID) {
    var debugMode by boolean(Platform.isDevelopmentEnvironment())

    override val theme: ThemeData get() = bedrockTheme

    override val description: Component? get() = null
}
