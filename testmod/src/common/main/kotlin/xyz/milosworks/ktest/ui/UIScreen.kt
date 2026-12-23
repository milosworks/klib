package xyz.milosworks.ktest.ui

import androidx.compose.runtime.*
import net.minecraft.network.chat.Component
import net.minecraft.world.entity.player.Inventory
import xyz.milosworks.klib.ui.base.ComposeContainerScreen
import xyz.milosworks.klib.ui.base.LocalScreenSize
import xyz.milosworks.klib.ui.blockentity.observeProperty
import xyz.milosworks.klib.ui.composables.basic.HorizontalDivider
import xyz.milosworks.klib.ui.composables.basic.Text
import xyz.milosworks.klib.ui.composables.containers.ContainerPanel
import xyz.milosworks.klib.ui.composables.containers.Scrollable
import xyz.milosworks.klib.ui.layer.ProvideLayerContext
import xyz.milosworks.klib.ui.layout.containers.Column
import xyz.milosworks.klib.ui.layout.primitive.Arrangement
import xyz.milosworks.klib.ui.layout.primitive.dp
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.layout.sizeIn
import xyz.milosworks.klib.ui.modifiers.layout.width
import xyz.milosworks.klib.ui.theme.LocalTheme
import xyz.milosworks.klib.ui.theme.Theme
import xyz.milosworks.ktest.block.TestBlockEntity
import xyz.milosworks.ktest.ui.sections.*

/** The height that a section can't use, because of the dropdown, the subtitle, the line and the edges. */
private const val CHROME_HEIGHT = 72

/** The height of the player inventory. It is only taken from the sections that show it. */
private const val INVENTORY_HEIGHT = 84

/** The least height a section has, even when the window is very small. */
private const val MIN_SECTION_HEIGHT = 100

/** The screen of the testmod, it shows one [UISection] at a time. Each section is in its own file in `ui/sections`. */
class UIScreen(menu: UIMenu, inventory: Inventory, title: Component) :
    ComposeContainerScreen<UIMenu, TestBlockEntity>(menu, inventory, title) {

    init {
        start { Content() }
    }

    @Composable
    private fun Content() {
        var section by remember { mutableStateOf(UISection.LAYOUT) }
        var synced by observeProperty("test", "")
        val text = synced ?: ""

        val chrome = CHROME_HEIGHT + if (section.hasSlots) INVENTORY_HEIGHT else 0
        val sectionHeight = (LocalScreenSize.current.height - chrome).coerceAtLeast(MIN_SECTION_HEIGHT)

        Theme {
            ProvideLayerContext {
                ContainerPanel(
                    contentWidth = CONTENT_WIDTH,
                    showPlayerInventory = section.hasSlots,
                    titleSpacing = 0,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SectionPicker(section) { section = it }

                        Text(
                            text = section.subtitle,
                            color = LocalTheme.current.darkTextColor,
                            dropShadow = false,
                            fontScale = 0.85f,
                            modifier = Modifier.width(CONTENT_WIDTH),
                        )
                        HorizontalDivider(modifier = Modifier.width(CONTENT_WIDTH))

                        Scrollable(
                            modifier = Modifier.width(CONTENT_WIDTH).sizeIn(maxHeight = sectionHeight),
                        ) {
                            when (section) {
                                UISection.LAYOUT -> LayoutSection(text)
                                UISection.INPUTS -> InputsSection(text) { synced = it }
                                UISection.BEDROCK -> BedrockSection()
                                UISection.INDICATORS -> IndicatorsSection()
                                UISection.RENDERABLES -> RenderablesSection()
                                UISection.SCROLLING -> ScrollingSection()
                                UISection.TABS -> TabsSection()
                                UISection.LAYERS -> LayersSection(text) { synced = it }
                                UISection.POINTER -> PointerSection()
                                UISection.INTERACTION -> InteractionSection()
                                UISection.SLOTS -> SlotsSection()
                            }
                        }
                    }
                }
            }
        }
    }
}
