package xyz.milosworks.ktest.networking

import kotlinx.serialization.Contextual
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.ComponentSerialization
import xyz.milosworks.klib.serialization.kSerializer

typealias SComponent = @Contextual Component

val ComponentSerializer = ComponentSerialization.CODEC.kSerializer