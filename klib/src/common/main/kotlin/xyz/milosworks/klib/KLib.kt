package xyz.milosworks.klib

import com.mojang.logging.LogUtils
import dev.architectury.event.events.client.ClientPlayerEvent
import dev.architectury.platform.Mod
import dev.architectury.platform.Platform
import dev.architectury.registry.ReloadListenerRegistry
import net.minecraft.server.packs.PackType
import org.slf4j.Logger
import xyz.milosworks.klib.networking.KNetworkChannel
import xyz.milosworks.klib.ui.blockentity.BlockEntityStateManager
import xyz.milosworks.klib.ui.hud.HudHost
import xyz.milosworks.klib.ui.theme.ThemeManifestResourceListener
import xyz.milosworks.klib.ui.theme.ThemeResourceListener
import xyz.milosworks.klib.util.get

object KLib {
    const val ID = "klib"

    @JvmField
    val LOGGER: Logger = LogUtils.getLogger()

    val MOD: Mod = Platform.getMod(ID)

    fun init() {
        KNetworkChannel.init()
        BlockEntityStateManager.init()
    }

    fun initClient() {
        registerBedrockTheme()
        KLibConfig.init()
    }

    fun initClientListeners() {
        ReloadListenerRegistry.register(PackType.CLIENT_RESOURCES, ThemeManifestResourceListener(), KLib["theme_manifest"])
        ReloadListenerRegistry.register(PackType.CLIENT_RESOURCES, ThemeResourceListener(), KLib["theme"])
        ClientPlayerEvent.CLIENT_PLAYER_QUIT.register { HudHost.close() }
    }
}