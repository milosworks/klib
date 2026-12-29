package xyz.milosworks.ktest.item

import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResultHolder
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level

abstract class UsableItem(properties: Properties) : Item(properties) {
    abstract fun onUse(level: Level, stack: ItemStack)

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResultHolder<ItemStack> {
        val stack = player.getItemInHand(hand)
        onUse(level, stack)
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide)
    }
}
