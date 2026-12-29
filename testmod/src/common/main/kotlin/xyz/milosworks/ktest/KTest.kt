package xyz.milosworks.ktest

import com.mojang.logging.LogUtils
import dev.architectury.platform.Mod
import dev.architectury.platform.Platform
import org.slf4j.Logger
import xyz.milosworks.klib.KLib
import xyz.milosworks.klib.util.Identifier
import xyz.milosworks.ktest.block.registerItemHolders
import xyz.milosworks.ktest.init.*
import xyz.milosworks.ktest.ui.registerDrawnThemes
import xyz.milosworks.ktest.ui.registerTestHuds

object KTest {
    const val ID = "${KLib.ID}_test"

    val MOD: Mod = Platform.getMod(ID)

    val LOGGER: Logger = LogUtils.getLogger()

    fun init() {
        // TBlocks adds its items to TItems so it has to go first
        TBlocks.init()
        TItems.init()
        TBlockEntities.init()
        TChannels.init()
        TCreativeTabs.init()
        TMenus.init()

        registerItemHolders()
    }

    fun initClient() {
        registerDrawnThemes()
        registerTestHuds()
    }

    operator fun get(path: String): Identifier =
        Identifier.fromNamespaceAndPath(ID, path)
}