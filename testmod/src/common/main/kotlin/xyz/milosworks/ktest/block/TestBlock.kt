package xyz.milosworks.ktest.block

import io.netty.buffer.Unpooled
import net.minecraft.core.BlockPos
import net.minecraft.core.component.DataComponents
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Items
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.RenderShape
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityTicker
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.BlockHitResult
import xyz.milosworks.klib.util.Identifier
import xyz.milosworks.ktest.BlockMenuProvider
import xyz.milosworks.ktest.TestBlockBase
import xyz.milosworks.ktest.init.TBlockEntities
import xyz.milosworks.ktest.init.TChannels.CHANNEL
import xyz.milosworks.ktest.networking.TPackets
import xyz.milosworks.ktest.openBlockMenu

class TestBlock(props: Properties) : TestBlockBase(props) {
    override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity? =
        TBlockEntities.TEST.create(pos, state)

    override fun getRenderShape(state: BlockState): RenderShape = RenderShape.MODEL

    override fun useWithoutItem(
        state: BlockState,
        level: Level,
        pos: BlockPos,
        player: Player,
        hitResult: BlockHitResult
    ): InteractionResult {
        val data = TPackets.Uwu(
            player.scoreboardName,
            Int.MAX_VALUE,
            FriendlyByteBuf(Unpooled.buffer()).apply { writeUUID(player.uuid) },
            Identifier.parse("minecraft:diamond_block"),
            Component.translatable("tooltips.klib_test.uwu"),
            pos,
            Items.DIAMOND_SWORD.defaultInstance.apply { set(DataComponents.DAMAGE, 50) }.copyWithCount(1),
        )

        if (level.isClientSide) {
            CHANNEL.toServer(data)
        }

        if (player is ServerPlayer) {
            val be = level.getBlockEntity(pos)
            if (be is BlockMenuProvider) player.openBlockMenu(be)
        }

        return InteractionResult.SUCCESS
    }

    override fun <T : BlockEntity> getTicker(
        level: Level,
        state: BlockState,
        type: BlockEntityType<T>
    ): BlockEntityTicker<T>? = createTickerHelper(type, TBlockEntities.TEST, TestBlockEntity::tick)
}
