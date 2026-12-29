package xyz.milosworks.klib.util

import net.minecraft.client.KeyMapping
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.Screen
import net.minecraft.resources.ResourceKey
import net.minecraft.server.level.ServerChunkCache
import net.minecraft.world.entity.Entity
import net.minecraft.world.item.Item
import net.minecraft.network.protocol.Packet
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockBehaviour
import xyz.milosworks.klib.ui.modifiers.input.KeyInput

typealias Identifier = net.minecraft.resources.ResourceLocation

typealias GuiGraphicsExtractor = net.minecraft.client.gui.GuiGraphics

typealias Util = net.minecraft.Util

/** The registries of a world, to read and write what is in them. */
typealias RegistryProvider = net.minecraft.core.HolderLookup.Provider

fun ResourceKey<*>.identifier(): Identifier = location()

fun BlockBehaviour.Properties.setId(@Suppress("UNUSED_PARAMETER") key: ResourceKey<Block>): BlockBehaviour.Properties = this

fun Item.Properties.setId(@Suppress("UNUSED_PARAMETER") key: ResourceKey<Item>): Item.Properties = this

/** Does nothing, the item of a block already has the name of the block. */
fun Item.Properties.useBlockDescriptionPrefix(): Item.Properties = this

@Suppress("UnusedReceiverParameter")
fun Minecraft.hasShiftDown(): Boolean = Screen.hasShiftDown()

@Suppress("UnusedReceiverParameter")
fun Minecraft.hasControlDown(): Boolean = Screen.hasControlDown()

fun KeyMapping.matches(key: KeyInput): Boolean = matches(key.key(), key.scancode())

fun ServerChunkCache.sendToTrackingPlayers(entity: Entity, packet: Packet<*>) = broadcast(entity, packet)

fun ServerChunkCache.sendToTrackingPlayersAndSelf(entity: Entity, packet: Packet<*>) = broadcastAndSend(entity, packet)

internal fun isAllowedInChat(codePoint: Int): Boolean =
    net.minecraft.util.StringUtil.isAllowedChatCharacter(codePoint.toChar())
