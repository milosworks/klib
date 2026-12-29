package xyz.milosworks.klib.ui.util.extensions

import com.mojang.blaze3d.vertex.VertexConsumer
import org.joml.Matrix4f

/** The same as the one in Minecraft, but with [Int] coordinates. */
fun VertexConsumer.addVertex(matrix: Matrix4f, x: Int, y: Int, z: Int): VertexConsumer =
    addVertex(matrix, x.toFloat(), y.toFloat(), z.toFloat())
