package xyz.milosworks.ktest

import com.mojang.serialization.MapCodec
import dev.architectury.registry.menu.ExtendedMenuProvider
import dev.architectury.registry.menu.MenuRegistry
import net.minecraft.core.BlockPos
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.MenuType
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.BaseEntityBlock
import xyz.milosworks.ktest.block.TestBlock

/** Opens a menu that is told which block it is for. */
interface BlockMenuProvider : ExtendedMenuProvider {
    val menuPos: BlockPos

    override fun saveExtraData(buf: FriendlyByteBuf) {
        buf.writeBlockPos(menuPos)
    }
}

fun ServerPlayer.openBlockMenu(provider: BlockMenuProvider) = MenuRegistry.openExtendedMenu(this, provider)

fun <T : AbstractContainerMenu> blockMenuType(create: (Int, Inventory, BlockPos) -> T): MenuType<T> =
    MenuRegistry.ofExtended { id, inventory, buf -> create(id, inventory, buf.readBlockPos()) }

abstract class TestBlockBase(props: Properties) : BaseEntityBlock(props) {
    override fun codec(): MapCodec<out BaseEntityBlock> = CODEC

    companion object {
        val CODEC: MapCodec<TestBlock> = simpleCodec(::TestBlock)
    }
}

fun createPig(level: Level): Entity? = EntityType.PIG.createIn(level)
