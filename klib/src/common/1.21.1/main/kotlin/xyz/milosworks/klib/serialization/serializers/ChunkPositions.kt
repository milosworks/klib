package xyz.milosworks.klib.serialization.serializers

import net.minecraft.world.level.ChunkPos

internal fun ChunkPos.packed(): Long = toLong()

internal fun chunkPosOf(packed: Long): ChunkPos = ChunkPos(packed)
