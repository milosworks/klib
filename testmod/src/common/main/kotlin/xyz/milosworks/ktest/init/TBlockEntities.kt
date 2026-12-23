package xyz.milosworks.ktest.init

import net.minecraft.core.registries.Registries
import net.minecraft.world.level.block.entity.BlockEntityType
import xyz.milosworks.klib.registry.RegistryHelper
import xyz.milosworks.ktest.KTest
import xyz.milosworks.ktest.block.TestBlockEntity

object TBlockEntities : RegistryHelper<BlockEntityType<*>>(KTest.MOD, Registries.BLOCK_ENTITY_TYPE) {
    val TEST: BlockEntityType<TestBlockEntity> by register("test") { ->
        BlockEntityType.Builder.of(::TestBlockEntity, TBlocks.TEST).build(null)
    }
}
