package xyz.milosworks.klib.config

import dev.architectury.platform.Mod
import net.minecraft.client.gui.screens.Screen

internal fun registerConfigScreen(mod: Mod, screen: (parent: Screen) -> Screen) =
    mod.registerConfigurationScreen { parent -> screen(parent) }
