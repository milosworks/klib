package xyz.milosworks.klib.ui.composables.basic

import androidx.compose.runtime.Composable
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.layout.size
import xyz.milosworks.klib.ui.util.KColor
import net.minecraft.resources.ResourceLocation

/**
 * A [Texture] with a fixed size, for icons. The part of the file to draw is chosen like in [Texture].
 * Without [u] and [v] it is as big as [size].
 *
 * @param size Width and height of the icon, in pixels.
 */
@Composable
fun Icon(
    texture: ResourceLocation,
    size: Int = 16,
    uOffset: Float = 0f,
    vOffset: Float = 0f,
    u: Int = size,
    v: Int = size,
    textureWidth: Int = 256,
    textureHeight: Int = 256,
    modifier: Modifier = Modifier,
    tint: KColor = KColor.WHITE,
) {
    Texture(
        loc = texture,
        uOffset = uOffset,
        vOffset = vOffset,
        u = u,
        v = v,
        textureWidth = textureWidth,
        textureHeight = textureHeight,
        modifier = Modifier.size(size, size).then(modifier),
        tint = tint,
    )
}
