package xyz.milosworks.klib.ui.composables.containers

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import xyz.milosworks.klib.ui.base.LocalContainerScreen
import xyz.milosworks.klib.ui.composables.data.PlayerSlots
import xyz.milosworks.klib.ui.layout.containers.Box
import xyz.milosworks.klib.ui.layout.containers.Column
import xyz.milosworks.klib.ui.layout.primitive.offset
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.layout.onGloballyPositioned
import xyz.milosworks.klib.ui.modifiers.layout.width
import xyz.milosworks.klib.ui.modifiers.position.offset
import xyz.milosworks.klib.ui.modifiers.position.padding.padding

private const val DEFAULT_CONTENT_WIDTH = 9 * 18

/**
 * A [Panel] for screens with slots, with [content] above the inventory of the player. It also moves the
 * titles of the screen and the inventory to where they go.
 *
 * @param contentWidth Width inside the borders, 9 slots by default. With `null` it is as wide as [content].
 * @param showPlayerInventory Whether the inventory and the hotbar are there. Without them shift click has
 *   nowhere to move items.
 * @param titleSpacing Space above [content] for the title of the screen. Use `0` if it has none.
 * @param inventorySpacing Space between [content] and the inventory, where its title goes.
 */
@Composable
fun ContainerPanel(
    contentWidth: Int? = DEFAULT_CONTENT_WIDTH,
    modifier: Modifier = Modifier,
    showPlayerInventory: Boolean = true,
    titleSpacing: Int = 10,
    inventorySpacing: Int = 14,
    content: @Composable () -> Unit,
) {
    val screen = LocalContainerScreen.current

    Panel(contentWidth = contentWidth, modifier = modifier) {
        Column {
            Box(
                modifier = Modifier
                    .padding(top = titleSpacing)
                    .onGloballyPositioned { coords ->
                        screen.titleLabelPos = coords.takeIf { titleSpacing > 0 }
                    }
            ) {
                content()
            }
            if (showPlayerInventory) {
                DisposableEffect(screen) {
                    onDispose { screen.inventoryLabelPos = null }
                }
                Box(
                    modifier = Modifier
                        .padding(top = inventorySpacing)
                        .onGloballyPositioned { coords ->
                            screen.inventoryLabelPos = coords + offset(x = 1, y = 3)
                        }
                ) {
                    PlayerSlots()
                }
            }
        }
    }
}

/**
 * A [ContainerPanel] with tabs.
 *
 * @param contentWidth Width inside the borders, 9 slots by default. With `null` it is as wide as the
 *   selected tab.
 * @param showPlayerInventory See [ContainerPanel].
 * @param titleSpacing See [ContainerPanel].
 * @param builder Declares the tabs. See [TabContainerScope].
 */
@Composable
fun TabContainerPanel(
    contentWidth: Int? = DEFAULT_CONTENT_WIDTH,
    modifier: Modifier = Modifier,
    showPlayerInventory: Boolean = true,
    titleSpacing: Int = 10,
    builder: TabContainerScope.() -> Unit
) {
    TabPanel(
        modifier = if (contentWidth != null) modifier.width(contentWidth + 16) else modifier,
        contentWrapper = { content ->
            ContainerPanel(
                contentWidth = contentWidth,
                modifier = Modifier.offset(y = -12),
                showPlayerInventory = showPlayerInventory,
                titleSpacing = titleSpacing,
                content = content,
            )
        },
        builder = builder
    )
}
