package xyz.milosworks.klib.ui.composables.data

import androidx.compose.runtime.*
import kotlinx.serialization.Serializable
import xyz.milosworks.klib.ui.base.ComposeContainerMenu
import xyz.milosworks.klib.ui.base.LocalContainerMenu
import xyz.milosworks.klib.ui.base.UINode
import xyz.milosworks.klib.ui.composables.containers.Scrollable
import xyz.milosworks.klib.ui.composables.theme.TextureStates
import xyz.milosworks.klib.ui.layer.LocalLayerDepth
import xyz.milosworks.klib.ui.layout.Layout
import xyz.milosworks.klib.ui.layout.containers.Box
import xyz.milosworks.klib.ui.layout.containers.Column
import xyz.milosworks.klib.ui.layout.containers.Row
import xyz.milosworks.klib.ui.layout.measure.MeasureResult
import xyz.milosworks.klib.ui.layout.measure.Renderer
import xyz.milosworks.klib.ui.layout.primitive.IntCoordinates
import xyz.milosworks.klib.ui.layout.primitive.IntRect
import xyz.milosworks.klib.ui.layout.primitive.IntSize
import xyz.milosworks.klib.ui.layout.primitive.Size
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.layout.onGloballyPositioned
import xyz.milosworks.klib.ui.modifiers.layout.sizeIn
import xyz.milosworks.klib.ui.modifiers.position.padding.padding
import xyz.milosworks.klib.ui.theme.LocalTheme
import xyz.milosworks.klib.ui.theme.ThemeVariants
import xyz.milosworks.klib.ui.util.extensions.drawPainter
import xyz.milosworks.klib.util.GuiGraphicsExtractor

/** Where a group of slots is and how big it is. [Slots] fills it in. */
@Serializable
data class SlotGroup(
    var pos: IntCoordinates = IntCoordinates(0, 0),
    var size: IntSize = IntSize(0, 0),
    var enabled: Boolean = true,
    var layerDepth: Int = 0,
    var slots: MutableSet<IntCoordinates> = mutableSetOf(),
    var clip: IntRect? = null,
)

/** Every slot group of a screen. The screen sends it to the server, so both have the same slots. */
@Serializable
data class SlotData(
    val groups: MutableMap<String, SlotGroup> = mutableMapOf(),
    /** The inventory of the player. It is disabled until there is a [PlayerSlots] on the screen. */
    val playerGroup: SlotGroup = SlotGroup(size = IntSize(9, 3), enabled = false),
) {
    /** The position of every slot of the enabled groups, without the ones of [playerGroup]. */
    val slots: Set<IntCoordinates> get() = groups.values.filter { it.enabled }.flatMap { it.slots }.toSet()
}

/** Provides the [SlotData] to all composables within a [xyz.milosworks.klib.ui.base.ComposeContainerScreen]. */
val LocalSlotData = compositionLocalOf { SlotData() }

/** Provides the current [SlotGroup] to [Slot] composables inside a [Slots] container. */
val LocalSlotGroup = compositionLocalOf { SlotGroup() }

/**
 * The visible area of a [Scrollable], used to hide the slots scrolled out of it. It is not Compose state,
 * so [bounds] has to be read again every time the slots move.
 */
class SlotClipSource(private val parent: SlotClipSource? = null) {
    private var origin: IntCoordinates = IntCoordinates(0, 0)
    private var size: Size = Size(0, 0)
    private var own: IntRect? = null

    /** The visible area, also clipped by the [Scrollable]s around it. Empty when nothing is visible. */
    val bounds: IntRect?
        get() {
            val self = own ?: return parent?.bounds
            val outer = parent?.bounds ?: return self
            return self.intersect(outer) ?: IntRect.EMPTY
        }

    fun updateOrigin(newOrigin: IntCoordinates) {
        origin = newOrigin
        recompute()
    }

    fun updateSize(newSize: Size) {
        size = newSize
        recompute()
    }

    private fun recompute() {
        own = if (size.width <= 0 || size.height <= 0) null else IntRect.fromPositionAndSize(origin, size)
    }
}

/** The visible area of the closest [Scrollable], or `null` outside of one. */
val LocalSlotClipBounds = compositionLocalOf<SlotClipSource?> { null }

/**
 * A group of slots of the menu.
 *
 * ### Example
 * ```kotlin
 * // in the menu
 * handler("inventory", tile.items)
 *
 * // in the screen
 * Slots("inventory", width = 9, height = 3)
 * ```
 *
 * @param id The same one passed to `handler` in the menu.
 * @param width How many slots there are in a row.
 * @param height How many rows there are.
 * @param content Draws the slots, in a grid by default. The menu always puts the items in that grid, so it
 *   needs a [Slot] in each place of it.
 */
@Composable
fun Slots(
    id: String,
    width: Int = 1,
    height: Int = 1,
    content: @Composable () -> Unit = {
        Column {
            repeat(height) {
                Row {
                    repeat(width) {
                        Slot()
                    }
                }
            }
        }
    },
): SlotGroup {
    val layerDepth = LocalLayerDepth.current
    val clipSource = LocalSlotClipBounds.current
    val group = remember(id) { SlotGroup(size = IntSize(width = width, height = height)) }
    group.size = IntSize(width = width, height = height)
    group.layerDepth = layerDepth
    val data = LocalSlotData.current
    data.groups[id] = group
    group.clip = clipSource?.bounds

    val menu = LocalContainerMenu.current
    DisposableEffect(data, id, group) {
        data.groups[id] = group
        group.enabled = true
        onDispose {
            group.enabled = false
            // there are no slots left to do this on their own
            menu.updateSlotData(data)
        }
    }

    group.slots.clear()

    Box(
        modifier = Modifier.onGloballyPositioned { coords ->
            group.pos = coords
            group.layerDepth = layerDepth
            // read again here bc it moves while scrolling
            group.clip = clipSource?.bounds
            data.groups[id] = group
        }
    ) {
        CompositionLocalProvider(LocalSlotGroup provides group) {
            content()
        }
    }
    return group
}

/**
 * A slot of a [Slots] group. It only draws the background, the item is drawn by the screen.
 *
 * @param texture Name of the theme to draw it with.
 */
@Composable
fun Slot(texture: String = "slot", modifier: Modifier = Modifier) {
    val data = LocalSlotData.current
    val group = LocalSlotGroup.current
    val menu = LocalContainerMenu.current
    val theme = LocalTheme.current
    val composableTheme = theme.getComposableTheme(texture)
    val painter = composableTheme.getPainter(TextureStates.DEFAULT, ThemeVariants.DEFAULT)
    var lastPos by remember { mutableStateOf(IntCoordinates(0, 0)) }
    Layout(
        name = "Slot",
        measurePolicy = { _, _, constraints ->
            MeasureResult(constraints.minWidth, constraints.minHeight) {}
        },
        renderer = object : Renderer {
            override fun render(
                node: UINode, x: Int, y: Int,
                guiGraphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float,
            ) {
                guiGraphics.drawPainter(painter, x, y, node.width, node.height)

                super.render(node, x, y, guiGraphics, mouseX, mouseY, partialTick)
            }
        },
        modifier = Modifier
            .sizeIn(minWidth = 18, minHeight = 18)
            .onGloballyPositioned { pos ->
                if (pos == lastPos) return@onGloballyPositioned
                if (group.slots.contains(lastPos))
                    group.slots.remove(lastPos)
                group.slots.add(pos)
                lastPos = pos
                tryUpdateMenu(data, menu)
            }
            .then(modifier),
    )
}

/**
 * The slots of the inventory and the hotbar of the player.
 * [ContainerPanel][xyz.milosworks.klib.ui.composables.containers.ContainerPanel] already has them.
 */
@Composable
fun PlayerSlots() {
    val data = LocalSlotData.current
    val layerDepth = LocalLayerDepth.current
    val clipSource = LocalSlotClipBounds.current
    data.playerGroup.layerDepth = layerDepth
    data.playerGroup.clip = clipSource?.bounds

    val menu = LocalContainerMenu.current
    DisposableEffect(data) {
        data.playerGroup.enabled = true
        onDispose {
            data.playerGroup.enabled = false
            menu.updateSlotData(data)
        }
    }

    data.playerGroup.slots.clear()

    Box(
        modifier = Modifier.onGloballyPositioned { coords ->
            data.playerGroup.pos = coords
            data.playerGroup.layerDepth = layerDepth
            data.playerGroup.clip = clipSource?.bounds
        }
    ) {
        Column {
            repeat(3) {
                Row {
                    repeat(9) {
                        PlayerSlot()
                    }
                }
            }
            Row(modifier = Modifier.padding(top = 4)) {
                repeat(9) { PlayerSlot() }
            }
        }
    }
}

/** A slot of [PlayerSlots]. */
@Composable
private fun PlayerSlot(texture: String = "slot", modifier: Modifier = Modifier) {
    val data = LocalSlotData.current
    val menu = LocalContainerMenu.current
    val theme = LocalTheme.current
    val composableTheme = theme.getComposableTheme(texture)
    val painter = composableTheme.getPainter(TextureStates.DEFAULT, ThemeVariants.DEFAULT)
    var lastPos by remember { mutableStateOf(IntCoordinates(0, 0)) }
    Layout(
        name = "PlayerSlot",
        measurePolicy = { _, _, constraints ->
            MeasureResult(constraints.minWidth, constraints.minHeight) {}
        },
        renderer = object : Renderer {
            override fun render(
                node: UINode, x: Int, y: Int,
                guiGraphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float,
            ) {
                guiGraphics.drawPainter(painter, x, y, node.width, node.height)

                super.render(node, x, y, guiGraphics, mouseX, mouseY, partialTick)
            }
        },
        modifier = modifier
            .sizeIn(minWidth = 18, minHeight = 18)
            .onGloballyPositioned { pos ->
                if (pos == lastPos) return@onGloballyPositioned
                if (data.playerGroup.slots.contains(lastPos))
                    data.playerGroup.slots.remove(lastPos)
                data.playerGroup.slots.add(pos)
                lastPos = pos
                tryUpdateMenu(data, menu)
            },
    )
}

/** Sends the slots to the menu once all of them have a position. */
private fun tryUpdateMenu(data: SlotData, menu: ComposeContainerMenu<*, *>) {
    // disposed groups stay in the map but with no slots
    val namedGroupsFull = data.groups.values
        .filter { it.enabled }
        .all { g -> g.slots.size >= g.size.width * g.size.height }
    val playerGroupFull = !data.playerGroup.enabled || data.playerGroup.slots.size >= 36
    if (namedGroupsFull && playerGroupFull) {
        menu.updateSlotData(data)
    }
}
