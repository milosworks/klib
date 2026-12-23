package xyz.milosworks.klib.ui.composables.containers

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.mojang.math.Axis
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.Style
import xyz.milosworks.klib.ui.animation.AnimationSpec
import xyz.milosworks.klib.ui.animation.Easings
import xyz.milosworks.klib.ui.animation.animateFloatAsState
import xyz.milosworks.klib.ui.base.UINode
import xyz.milosworks.klib.ui.composables.basic.Text
import xyz.milosworks.klib.ui.layout.Layout
import xyz.milosworks.klib.ui.layout.containers.Box
import xyz.milosworks.klib.ui.layout.containers.Column
import xyz.milosworks.klib.ui.layout.containers.Row
import xyz.milosworks.klib.ui.layout.measure.MeasureResult
import xyz.milosworks.klib.ui.layout.measure.Renderer
import xyz.milosworks.klib.ui.layout.primitive.Alignment
import xyz.milosworks.klib.ui.layout.primitive.Arrangement
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.input.clickable
import xyz.milosworks.klib.ui.modifiers.position.padding.padding
import xyz.milosworks.klib.ui.util.KColor
import xyz.milosworks.klib.ui.util.extensions.invoke
import xyz.milosworks.klib.ui.util.extensions.pose
import xyz.milosworks.klib.util.minecraftClient
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

private const val COLLAPSIBLE_VISIBILITY_EPSILON = 0.01f
private const val GUIDE_INSET = 5

/**
 * A section that opens and closes when its title is clicked.
 *
 * ### Example
 * ```kotlin
 * Collapsible(title = Component.literal("Advanced Settings")) {
 *     Text(Component.literal("Option A"))
 * }
 * ```
 *
 * @param onToggled Called when it opens or closes, with `true` when it opens.
 */
@Composable
fun Collapsible(
    title: Component,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = false,
    onToggled: (isExpanded: Boolean) -> Unit = {},
    content: @Composable () -> Unit,
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val expandProgress by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = AnimationSpec(durationMillis = 220.milliseconds, easing = Easings.OutCubic),
    )

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4)) {
        Row(
            modifier = Modifier.clickable {
                expanded = !expanded
                onToggled(expanded)
            },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5),
        ) {
            CollapsibleArrow(isExpanded = expanded)
            Text(text = title.copy().withStyle(Style.EMPTY.withUnderlined(true)))
        }

        if (expanded || expandProgress > COLLAPSIBLE_VISIBILITY_EPSILON) {
            Layout(
                name = "CollapsibleContent",
                measurePolicy = { _, measurables, constraints ->
                    if (measurables.isEmpty()) return@Layout MeasureResult(0, 0) {}

                    val placeable = measurables.first().measure(
                        constraints.copy(minHeight = 0, maxHeight = Int.MAX_VALUE),
                    )
                    val visibleHeight = (placeable.height * expandProgress)
                        .roundToInt()
                        .coerceAtLeast(0)

                    MeasureResult(placeable.width, visibleHeight) {
                        placeable.placeAt(0, 0)
                    }
                },
                renderer = object : Renderer {
                    override fun render(
                        node: UINode,
                        x: Int,
                        y: Int,
                        guiGraphics: GuiGraphics,
                        mouseX: Int,
                        mouseY: Int,
                        partialTick: Float,
                    ) = guiGraphics {
                        enableScissor(x, y, x + node.width, y + node.height)
                        val guideX = x + GUIDE_INSET
                        fill(guideX, y, guideX + 1, y + node.height, KColor.GRAY.argb)
                    }

                    override fun renderAfterChildren(
                        node: UINode,
                        x: Int,
                        y: Int,
                        guiGraphics: GuiGraphics,
                        mouseX: Int,
                        mouseY: Int,
                        partialTick: Float,
                    ) = guiGraphics {
                        disableScissor()
                    }
                },
            ) {
                Box(modifier = Modifier.padding(left = GUIDE_INSET + 6)) {
                    content()
                }
            }
        }
    }
}

/** The arrow next to the title, it turns when the section opens. */
@Composable
private fun CollapsibleArrow(isExpanded: Boolean) {
    val rotation by animateFloatAsState(
        targetValue = if (isExpanded) 90f else 0f,
        animationSpec = AnimationSpec(durationMillis = 260.milliseconds, easing = Easings.OutBack),
    )

    Layout(
        name = "CollapsibleArrow",
        measurePolicy = { _, _, _ -> MeasureResult(8, 8) {} },
        renderer = object : Renderer {
            override fun render(
                node: UINode,
                x: Int,
                y: Int,
                guiGraphics: GuiGraphics,
                mouseX: Int,
                mouseY: Int,
                partialTick: Float,
            ) = guiGraphics {
                pose {
                    translate(x + node.width / 2f, y + node.height / 2f, 0f)
                    mulPose(Axis.ZP.rotationDegrees(rotation))
                    translate(-(x + node.width / 2f), -(y + node.height / 2f), 0f)
                    drawString(minecraftClient.font, ">", x + 1, y, KColor.WHITE.argb)
                }
            }
        },
    )
}
