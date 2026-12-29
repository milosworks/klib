package xyz.milosworks.klib.ui.composables.containers

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import net.minecraft.network.chat.Component
import xyz.milosworks.klib.ui.base.UINode
import xyz.milosworks.klib.ui.composables.basic.Text
import xyz.milosworks.klib.ui.composables.basic.Texture
import xyz.milosworks.klib.ui.composables.theme.WidgetState
import xyz.milosworks.klib.ui.interaction.MutableInteractionSource
import xyz.milosworks.klib.ui.interaction.collectIsHoveredAsState
import xyz.milosworks.klib.ui.interaction.collectIsPressedAsState
import xyz.milosworks.klib.ui.layout.Layout
import xyz.milosworks.klib.ui.layout.containers.Box
import xyz.milosworks.klib.ui.layout.containers.BoxMeasurePolicy
import xyz.milosworks.klib.ui.layout.containers.Column
import xyz.milosworks.klib.ui.layout.containers.Row
import xyz.milosworks.klib.ui.layout.measure.Renderer
import xyz.milosworks.klib.ui.layout.primitive.Alignment
import xyz.milosworks.klib.ui.layout.primitive.Arrangement
import xyz.milosworks.klib.ui.layout.primitive.dp
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.debug
import xyz.milosworks.klib.ui.modifiers.input.PointerIcon
import xyz.milosworks.klib.ui.modifiers.input.clickable
import xyz.milosworks.klib.ui.modifiers.input.hoverable
import xyz.milosworks.klib.ui.modifiers.input.pointerHoverIcon
import xyz.milosworks.klib.ui.modifiers.layout.fillMaxWidth
import xyz.milosworks.klib.ui.modifiers.layout.sizeIn
import xyz.milosworks.klib.ui.modifiers.position.offset
import xyz.milosworks.klib.ui.modifiers.position.padding.padding
import xyz.milosworks.klib.ui.modifiers.position.zIndex
import xyz.milosworks.klib.ui.theme.LocalTheme
import xyz.milosworks.klib.ui.theme.ThemeVariants
import xyz.milosworks.klib.ui.theme.minSize
import xyz.milosworks.klib.ui.util.extensions.drawPainter
import xyz.milosworks.klib.ui.util.extensions.invoke
import xyz.milosworks.klib.util.GuiGraphicsExtractor
import xyz.milosworks.klib.util.Identifier

/** The looks for tabs that klib has. */
object TabTextures {
    /** Like the tabs of the creative inventory. */
    const val GAME = "tab_game"
    /** Like the tabs of the Create World screen. */
    const val MENU = "tab_menu"
}

private const val SELECTED_ELEVATION_PX = 2
private const val DEFAULT_ICON_SPACING = 4
private const val DEFAULT_CONTENT_SPACING = 6
private const val DEFAULT_CONTENT_WIDTH = 9 * 18

/**
 * A row of tabs, with the content of the selected one below.
 *
 * @param state Which tab is selected. Create it with [rememberTabContainerState] to read or change it from
 *   outside.
 * @param onTabSelected Called when a tab is clicked, even if it was already selected.
 * @param scrollable Lets the tabs scroll when they don't fit.
 * @param elevateSelected See [Tab].
 * @param tabTexture Name of the theme to draw the tabs with. See [TabTextures].
 */
@Composable
fun TabContainer(
    tabs: List<TabSpec>,
    state: TabContainerState = rememberTabContainerState(tabs),
    modifier: Modifier = Modifier,
    onTabSelected: (TabSpec) -> Unit = {},
    tabSpacing: Int = 2,
    scrollable: Boolean = true,
    scrollState: ScrollableState? = null,
    contentSpacing: Int = DEFAULT_CONTENT_SPACING,
    elevateSelected: Boolean = false,
    tabTexture: String = TabTextures.GAME,
) {
    state.ensureSelection(tabs)

    if (tabs.isEmpty()) {
        if (scrollable) {
            Scrollable(
                direction = ScrollDirection.HORIZONTAL,
                modifier = modifier,
                state = scrollState ?: rememberScrollableState(),
            ) {}
        }
        return
    }

    val rowContent: @Composable (Modifier) -> Unit = { rowModifier ->
        Row(
            modifier = rowModifier,
            horizontalArrangement = Arrangement.spacedBy(tabSpacing.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            tabs.forEach { tab ->
                Tab(
                    spec = tab,
                    selected = state.isSelected(tab.id),
                    texture = tabTexture,
                    elevateSelected = elevateSelected,
                    onClick = {
                        if (!tab.enabled) return@Tab
                        state.select(tab.id)
                        onTabSelected(tab)
                    },
                )
            }
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(contentSpacing.dp),
    ) {
        if (scrollable) {
            Scrollable(
                direction = ScrollDirection.HORIZONTAL,
                state = scrollState ?: rememberScrollableState(),
            ) {
                rowContent(Modifier.padding(horizontal = 4, vertical = 2))
            }
        } else {
            rowContent(Modifier)
        }

        state.selectedTab(tabs)?.content?.let { content ->
            content()
        }
    }
}

/**
 * A [TabContainer] that declares its tabs in [builder].
 *
 * ### Example
 * ```kotlin
 * TabContainer {
 *     tab("one", Component.literal("One")) {
 *         Text(Component.literal("First tab"))
 *     }
 *     tab("two", Component.literal("Two")) {
 *         Text(Component.literal("Second tab"))
 *     }
 * }
 * ```
 *
 * @param contentWrapper Wraps the content of every tab, for example to put it in a [Panel].
 */
@Composable
fun TabContainer(
    modifier: Modifier = Modifier,
    state: TabContainerState? = null,
    onTabSelected: (TabSpec) -> Unit = {},
    tabSpacing: Int = 2,
    scrollable: Boolean = true,
    scrollState: ScrollableState? = null,
    contentSpacing: Int = DEFAULT_CONTENT_SPACING,
    contentWrapper: @Composable ((@Composable (() -> Unit)) -> Unit)? = null,
    tabTexture: String = TabTextures.GAME,
    builder: TabContainerScope.() -> Unit,
) {
    val scope = remember { TabContainerScope() }
    scope.contentWrapper = contentWrapper ?: { content -> content() }
    scope.reset()
    scope.builder()
    val tabs = scope.build()
    val resolvedState = state ?: rememberTabContainerState(tabs)

    TabContainer(
        tabs = tabs,
        state = resolvedState,
        modifier = modifier,
        onTabSelected = onTabSelected,
        tabSpacing = tabSpacing,
        scrollable = scrollable,
        scrollState = scrollState,
        contentSpacing = contentSpacing,
        tabTexture = tabTexture,
    )
}

/**
 * A [TabContainer] with the content of the tabs in a [Panel], joined to the selected tab.
 *
 * @param contentWrapper Wraps the content of every tab, instead of the [Panel].
 * @param builder Declares the tabs. See [TabContainerScope].
 */
@Composable
fun TabPanel(
    modifier: Modifier = Modifier,
    state: TabContainerState? = null,
    onTabSelected: (TabSpec) -> Unit = {},
    tabSpacing: Int = 2,
    scrollable: Boolean = true,
    scrollState: ScrollableState? = null,
    contentWrapper: @Composable ((@Composable (() -> Unit)) -> Unit)? = null,
    builder: TabContainerScope.() -> Unit,
) {
    val scope = remember { TabContainerScope() }
    scope.contentWrapper = contentWrapper ?: { content ->
        Panel(modifier = Modifier.offset(y = -12).fillMaxWidth()) {
            content()
        }
    }
    scope.reset()
    scope.builder()
    val tabs = scope.build()
    val resolvedState = state ?: rememberTabContainerState(tabs)

    TabContainer(
        tabs = tabs,
        state = resolvedState,
        modifier = modifier,
        onTabSelected = onTabSelected,
        tabSpacing = tabSpacing,
        scrollable = scrollable,
        scrollState = scrollState,
        tabTexture = TabTextures.GAME,
        elevateSelected = true,
    )
}

/** Restricts the [TabContainerScope.tab] DSL to its own receiver scope. */
@DslMarker
annotation class TabContainerDsl

/** Where the tabs of a [TabContainer] or a [TabPanel] are declared. */
@TabContainerDsl
class TabContainerScope internal constructor(
    // set again on every composition bc this scope lives longer than one
    internal var contentWrapper: @Composable (@Composable () -> Unit) -> Unit = { it() },
) {
    private val specs = mutableListOf<TabSpec>()

    /**
     * Adds a tab.
     *
     * @param id Identifies the tab in [TabContainerState], so it can't be repeated.
     */
    fun tab(
        id: String,
        title: Component,
        icon: TabIcon? = null,
        enabled: Boolean = true,
        content: @Composable (() -> Unit),
    ) {
        specs += TabSpec(
            id = id,
            title = title,
            icon = icon,
            enabled = enabled,
            content = { contentWrapper(content) },
        )
    }

    /** Adds a tab from a [TabSpec], without wrapping its content. */
    fun tab(spec: TabSpec) {
        specs += spec
    }

    internal fun reset() = specs.clear()

    internal fun build(): List<TabSpec> = specs.toList()
}

/**
 * A tab of a [TabContainer].
 *
 * @property id Identifies the tab in [TabContainerState], so it can't be repeated.
 */
data class TabSpec(
    val id: String,
    val title: Component,
    val icon: TabIcon? = null,
    val enabled: Boolean = true,
    val content: @Composable (() -> Unit),
)

/**
 * The icon of a tab. The part of the file to draw is chosen like in [Texture].
 *
 * @property displayWidth Width it is drawn with, the same as the part of the file by default.
 * @property displayHeight Height it is drawn with, the same as the part of the file by default.
 */
data class TabIcon(
    val texture: Identifier,
    val uOffset: Float = 0f,
    val vOffset: Float = 0f,
    val regionWidth: Int = 28,
    val regionHeight: Int = 32,
    val textureWidth: Int = 256,
    val textureHeight: Int = 256,
    val displayWidth: Int = regionWidth,
    val displayHeight: Int = regionHeight,
)

/** Which tab of a [TabContainer] is selected. Create it with [rememberTabContainerState]. */
@Stable
class TabContainerState internal constructor(initialSelectedId: String?) {
    private var selectedId by mutableStateOf(initialSelectedId)

    /** The id of the selected tab, or `null` if there is none. */
    val selectedTabId: String? get() = selectedId

    /** Whether [tabId] is the currently selected tab. */
    fun isSelected(tabId: String): Boolean = selectedId == tabId

    /** Selects the tab with the given [tabId]. */
    fun select(tabId: String) {
        selectedId = tabId
    }

    /**
     * Selects another tab if the current one is disabled or not in [tabs]. It picks the first one that is
     * enabled, or the first one if none are.
     */
    fun ensureSelection(tabs: List<TabSpec>) {
        if (tabs.isEmpty()) {
            selectedId = null
            return
        }
        val current = selectedId
        val active = current?.let { id -> tabs.firstOrNull { it.id == id && it.enabled } }
        if (active != null) return
        selectedId = tabs.firstOrNull { it.enabled }?.id ?: tabs.first().id
    }

    /** The index of the selected tab within [tabs], or -1 if none is selected. */
    fun selectedIndex(tabs: List<TabSpec>): Int =
        tabs.indexOfFirst { it.id == selectedId }

    /** The [TabSpec] currently selected within [tabs], or `null` if none is selected. */
    fun selectedTab(tabs: List<TabSpec>): TabSpec? =
        tabs.firstOrNull { it.id == selectedId }
}

/** Creates and remembers a [TabContainerState], initially selecting [initialSelectedId]. */
@Composable
fun rememberTabContainerState(
    tabs: List<TabSpec>,
    initialSelectedId: String? = tabs.firstOrNull { it.enabled }?.id,
): TabContainerState = remember(initialSelectedId) { TabContainerState(initialSelectedId) }

/**
 * A single tab. [TabContainer] and [TabPanel] already draw theirs, so it is only needed to arrange tabs on
 * your own.
 *
 * @param elevateSelected Draws the tab over the others when it is selected. When `false` it moves up a bit.
 */
@Composable
fun Tab(
    spec: TabSpec,
    selected: Boolean,
    modifier: Modifier = Modifier,
    elevateSelected: Boolean = false,
    enabled: Boolean = spec.enabled,
    texture: String = TabTextures.GAME,
    variant: String = ThemeVariants.DEFAULT,
    iconSpacing: Int = DEFAULT_ICON_SPACING,
    interactionSource: MutableInteractionSource? = null,
    onClick: (TabSpec) -> Unit,
) {
    val theme = LocalTheme.current
    val composableTheme = theme.getComposableTheme(texture)
    val measurePolicy = remember { BoxMeasurePolicy(Alignment.CenterStart) }

    val source = interactionSource ?: remember { MutableInteractionSource() }
    val isHovered by source.collectIsHoveredAsState()
    val isPressed by source.collectIsPressedAsState()

    Box(
        modifier = Modifier
            .debug("Enabled: $enabled")
            .clickable(source, enabled) { onClick(spec) }
            .hoverable(source, enabled)
            .then(if (enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier)
            // zIndex only sorts siblings so it has to be on the outer one
            .then(modifier.zIndex(if (selected && elevateSelected) 1f else 0f)),
        contentAlignment = Alignment.Center,
    ) {
        val stateKey = WidgetState.resolve(
            composableTheme, variant,
            WidgetState.clicked(selected || isPressed), WidgetState.hovered(isHovered),
            enabled = enabled,
        )
        val painter = composableTheme.getPainter(stateKey, variant)
        val offsetModifier = Modifier
            .offset(x = 0, y = if (selected && !elevateSelected) -SELECTED_ELEVATION_PX else 0)
            .padding(horizontal = 10, vertical = 6)

        Layout(
            name = "Tab",
            measurePolicy = measurePolicy,
            renderer = object : Renderer {
                override fun render(
                    node: UINode,
                    x: Int,
                    y: Int,
                    guiGraphics: GuiGraphicsExtractor,
                    mouseX: Int,
                    mouseY: Int,
                    partialTick: Float,
                ) = guiGraphics {
                    node.renderState = stateKey
                    drawPainter(painter, x, y, node.width, node.height)
                }
            },
            modifier = painter.minSize().then(offsetModifier),
        ) {
            Row(
                modifier = Modifier,
                horizontalArrangement = Arrangement.spacedBy(iconSpacing.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                spec.icon?.let { icon ->
                    Texture(
                        loc = icon.texture,
                        uOffset = icon.uOffset,
                        vOffset = icon.vOffset,
                        u = icon.regionWidth,
                        v = icon.regionHeight,
                        textureWidth = icon.textureWidth,
                        textureHeight = icon.textureHeight,
                        modifier = Modifier.sizeIn(
                            minWidth = icon.displayWidth,
                            minHeight = icon.displayHeight,
                        ),
                    )
                }
                Text(
                    text = spec.title,
                    color = if (selected) theme.darkTextColor else theme.lightTextColor,
                    dropShadow = !selected
                )
            }
        }
    }
}
