package xyz.milosworks.ktest

import dev.architectury.registry.menu.MenuRegistry
import net.minecraft.core.BlockPos
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EntityType
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockState
import xyz.milosworks.klib.util.noValue
import xyz.milosworks.ktest.init.TMenus
import xyz.milosworks.ktest.ui.UIScreen

fun <T : BlockEntity> blockEntityType(block: Block, create: (BlockPos, BlockState) -> T): BlockEntityType<T> =
    BlockEntityType.Builder.of(create, block).build(noValue())

fun <T : Entity> EntityType<T>.createIn(level: Level): T? = create(level)

fun registerScreens() = MenuRegistry.registerScreenFactory(TMenus.UI, ::UIScreen)
