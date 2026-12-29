package xyz.milosworks.ktest.init

import net.minecraft.core.registries.Registries
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockBehaviour
import xyz.milosworks.klib.registry.RegistryHelper
import xyz.milosworks.klib.registry.block
import xyz.milosworks.klib.util.*
import xyz.milosworks.ktest.KTest
import xyz.milosworks.ktest.block.TestBlock

object TBlocks : RegistryHelper<Block>(KTest.MOD, Registries.BLOCK) {
    val TEST by block("test", TItems) { TestBlock(BlockBehaviour.Properties.of().setId(it)) }
}