package xyz.milosworks.ktest.ui.bedrock

import androidx.compose.runtime.*
import net.minecraft.network.chat.Component
import xyz.milosworks.klib.ui.animation.AnimationSpec
import xyz.milosworks.klib.ui.animation.Easings
import xyz.milosworks.klib.ui.animation.animateIntAsState
import xyz.milosworks.klib.ui.composables.basic.Text
import xyz.milosworks.klib.ui.interaction.MutableInteractionSource
import xyz.milosworks.klib.ui.interaction.collectIsHoveredAsState
import xyz.milosworks.klib.ui.interaction.collectIsPressedAsState
import xyz.milosworks.klib.ui.layout.containers.Box
import xyz.milosworks.klib.ui.layout.containers.Column
import xyz.milosworks.klib.ui.layout.containers.Row
import xyz.milosworks.klib.ui.layout.primitive.Alignment
import xyz.milosworks.klib.ui.layout.primitive.Arrangement
import xyz.milosworks.klib.ui.layout.primitive.Size
import xyz.milosworks.klib.ui.layout.primitive.dp
import xyz.milosworks.klib.ui.modifiers.appearance.background
import xyz.milosworks.klib.ui.modifiers.core.ContentDrawScope
import xyz.milosworks.klib.ui.modifiers.core.DrawModifier
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.input.PointerIcon
import xyz.milosworks.klib.ui.modifiers.input.clickable
import xyz.milosworks.klib.ui.modifiers.input.hoverable
import xyz.milosworks.klib.ui.modifiers.input.pointerHoverIcon
import xyz.milosworks.klib.ui.modifiers.layout.onSizeChanged
import xyz.milosworks.klib.ui.modifiers.layout.size
import xyz.milosworks.klib.ui.modifiers.layout.sizeIn
import xyz.milosworks.klib.ui.modifiers.position.offset
import xyz.milosworks.klib.ui.modifiers.position.padding.PaddingValues
import xyz.milosworks.klib.ui.modifiers.position.padding.padding
import xyz.milosworks.klib.ui.modifiers.position.zIndex
import xyz.milosworks.klib.ui.theme.CustomPainter
import xyz.milosworks.klib.ui.theme.DrawableComposableTheme
import xyz.milosworks.klib.ui.util.KColor
import xyz.milosworks.klib.ui.util.extensions.invoke
import xyz.milosworks.klib.ui.util.extensions.pose
import xyz.milosworks.ktest.ui.bedrock.BedrockButtonDefaults.ShadowThickness
import xyz.milosworks.ktest.ui.bedrock.BedrockColors.FieldInner
import kotlin.time.Duration.Companion.milliseconds

/**
 * The colors of OreUI, the interface of Minecraft Bedrock, in its dark mode. The normal ones and the ones for when the
 * mouse is over are the ones of the game. The pressed ones are made up, and they are as much darker as the ones of the
 * mouse are lighter. The green, the white and the gray of the texts come from images of its light mode.
 */
private object BedrockColors {
    val Screen = KColor.ofRgb(0x313233)

    /** The line around everything, of 1 pixel. */
    val Border = KColor.ofRgb(0x1E1E1F)

    /** The line at the bottom, between the surface and the border. */
    val Shadow = KColor.ofRgb(0x313233)

    val InnerBorder = KColor.ofRgb(0x6E6E6F)
    val InnerBorderHover = KColor.ofRgb(0x949294)
    val InnerBorderPressed = KColor.ofRgb(0x484A4A)

    val Surface = KColor.ofRgb(0x48494A)
    val SurfaceHover = KColor.ofRgb(0x58585A)
    val SurfacePressed = KColor.ofRgb(0x38393A)

    val DisabledSurface = KColor.ofRgb(0xd0d1d4)
    val DisabledBorder = KColor.ofRgb(0x8c8d90)
    val DisabledShadow = KColor.ofRgb(0xb1b2b5)

    /** The border inside a text field. */
    val FieldInner = KColor.ofRgb(0x232324)

    /** The background of [BedrockToggle] when it is off, and of the entries of [BedrockDropdown]. */
    val Sunken = KColor.ofRgb(0x1F2021)

    val Accent = KColor.ofRgb(0x3C8527)
    val AccentHover = KColor.ofRgb(0x4F9E32)
    val AccentPressed = KColor.ofRgb(0x2E6A1E)

    val Focus = KColor.ofRgb(0xFFFFFF)
    val Text = KColor.ofRgb(0xFFFFFF)
    val TextMuted = KColor.ofRgb(0x8C8D90)

    val Transparent = KColor(0, 0, 0, 0)
}

/**
 * Free space on each side of a control, for its focus ring. It is always there, so a control has the same size with
 * the ring and without it.
 */
private const val FOCUS_ROOM = 1

/**
 * Draws the raised surface of OreUI: a border, another one inside it, the face, and a shadow
 * along the bottom.
 *
 * @property shadowThickness Height of the shadow in pixels.
 * @property press Pixels the face sinks. The shadow loses the same amount, so the bottom stays still.
 * @property focusRing Color of the ring around the surface, `null` for none.
 * @property room Free space on each side, for the ring.
 */
private data class BedrockSurfaceModifier(
    val surface: Int,
    val innerBorder: Int,
    val shadow: Int,
    val border: Int,
    val shadowThickness: Int,
    val press: Int,
    val focusRing: Int?,
    val room: Int,
) : Modifier.Element<BedrockSurfaceModifier>, DrawModifier {
    override fun mergeWith(other: BedrockSurfaceModifier): BedrockSurfaceModifier = other

    override fun ContentDrawScope.draw() {
        val l = x + room
        val r = x + width - room
        val t = y + room + press
        val b = y + height - room
        val band = (shadowThickness - press).coerceIn(0, (b - t - 4).coerceAtLeast(0))

        focusRing?.let { guiGraphics.fill(l - 1, t - 1, r + 1, b + 1, it) }

        guiGraphics.fill(l, t, r, b, border)
        guiGraphics.fill(l + 1, t + 1, r - 1, b - 1, innerBorder)
        guiGraphics.fill(l + 2, t + 2, r - 2, b - 2 - band, surface)
        if (band > 0) guiGraphics.fill(l + 1, b - 1 - band, r - 1, b - 1, shadow)

        // only the label moves, the click area stays
        guiGraphics.pose {
            translate(0f, press.toFloat(), 0f)
            drawContent()
        }
    }
}

private fun Modifier.bedrockSurface(
    surface: KColor,
    innerBorder: KColor = BedrockColors.InnerBorder,
    shadow: KColor = BedrockColors.Shadow,
    border: KColor = BedrockColors.Border,
    shadowThickness: Int = 2,
    press: Int = 0,
    focused: Boolean = false,
    room: Int = FOCUS_ROOM,
): Modifier = this then BedrockSurfaceModifier(
    surface.argb, innerBorder.argb, shadow.argb, border.argb, shadowThickness, press,
    if (focused) BedrockColors.Focus.argb else null,
    room,
)

/** Draws a [color] rectangle [amount] pixels inside the edge. It is the mark of [BedrockCheckbox]. */
private data class InsetFillModifier(val color: Int, val amount: Int) : Modifier.Element<InsetFillModifier>, DrawModifier {
    override fun mergeWith(other: InsetFillModifier): InsetFillModifier = other

    override fun ContentDrawScope.draw() {
        drawContent()
        guiGraphics.fill(x + amount, y + amount, x + width - amount, y + height - amount, color)
    }
}

private fun Modifier.insetFill(color: KColor, amount: Int): Modifier = this then InsetFillModifier(color.argb, amount)

/** The sizes of [BedrockButton]. */
object BedrockButtonDefaults {
    /** Leaves room for the borders and the shadow, so the text is centered on the face. */
    val ContentPadding = PaddingValues(left = 8, right = 8, top = 2, bottom = 4)

    const val ShadowThickness = 2

    /**
     * How many pixels the face goes down when it is pressed. The shadow gets shorter by the same amount, so with the
     * value of [ShadowThickness] it disappears.
     */
    const val Press = 1

    /** The button is 18 pixels tall, plus [FOCUS_ROOM] above and below. */
    const val Height = 18 + FOCUS_ROOM * 2
}

/**
 * OreUI's button. The face sinks into the shadow while it is pressed.
 *
 * @param focused Draws a white ring around it.
 */
@Composable
internal fun BedrockButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    focused: Boolean = false,
    contentPadding: PaddingValues = BedrockButtonDefaults.ContentPadding,
    content: @Composable () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val pressed by source.collectIsPressedAsState()

    Box(
        modifier = Modifier
            .sizeIn(minWidth = 26, minHeight = BedrockButtonDefaults.Height)
            .clickable(source, enabled, onClick)
            .hoverable(source, enabled)
            .then(if (enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier)
            .then(modifier)
            .bedrockSurface(
                surface = when {
                    !enabled -> BedrockColors.DisabledSurface
                    pressed -> BedrockColors.SurfacePressed
                    hovered -> BedrockColors.SurfaceHover
                    else -> BedrockColors.Surface
                },
                innerBorder = when {
                    !enabled -> BedrockColors.DisabledSurface
                    pressed -> BedrockColors.InnerBorderPressed
                    hovered -> BedrockColors.InnerBorderHover
                    else -> BedrockColors.InnerBorder
                },
                shadow = when {
                    !enabled -> BedrockColors.DisabledShadow
                    else -> BedrockColors.Shadow
                },
                border = when {
                    !enabled -> BedrockColors.DisabledBorder
                    else -> BedrockColors.Border
                },
                shadowThickness = BedrockButtonDefaults.ShadowThickness,
                press = if (enabled && pressed) BedrockButtonDefaults.Press else 0,
                focused = focused,
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** A [BedrockButton] with a text. */
@Composable
internal fun BedrockButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    focused: Boolean = false,
) = BedrockButton(onClick, modifier, enabled, focused) {
    Text(
        Component.literal(text),
        color = if (enabled) BedrockColors.Text else BedrockColors.TextMuted,
        dropShadow = false,
    )
}

/** The sizes of [BedrockCheckbox]. */
object BedrockCheckboxDefaults {
    const val Size = 14
    const val MarkInset = 3
}

/**
 * OreUI's checkbox, with its label on the side. The box always has the same size.
 *
 * @param focused Draws a white ring around the box.
 */
@Composable
internal fun BedrockCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String? = null,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    focused: Boolean = false,
) {
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val pressed by source.collectIsPressedAsState()

    Row(
        modifier = Modifier
            .clickable(source, enabled) { onCheckedChange(!checked) }
            .hoverable(source, enabled)
            .then(if (enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier)
            .then(modifier),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(BedrockCheckboxDefaults.Size)
                .bedrockSurface(
                    surface = when {
                        !enabled -> BedrockColors.DisabledSurface
                        checked && pressed -> BedrockColors.AccentPressed
                        checked && hovered -> BedrockColors.AccentHover
                        checked -> BedrockColors.Accent
                        pressed -> BedrockColors.SurfacePressed
                        hovered -> BedrockColors.SurfaceHover
                        else -> BedrockColors.Surface
                    },
                    shadowThickness = 2,
                    focused = focused,
                )
                .then(
                    if (checked) Modifier.insetFill(
                        if (enabled) BedrockColors.Text else BedrockColors.TextMuted,
                        BedrockCheckboxDefaults.MarkInset,
                    ) else Modifier,
                ),
        ) {}
        label?.let {
            Text(
                Component.literal(it),
                color = if (enabled) BedrockColors.Text else BedrockColors.TextMuted,
                dropShadow = false,
            )
        }
    }
}

/** The sizes of [BedrockToggle]. */
object BedrockToggleDefaults {
    const val Width = 34
    const val Height = 18
}

/**
 * OreUI's switch. The half without the thumb shows an `I` when it is on and an `O` when it is off.
 *
 * @param focused Draws a white ring around the thumb.
 */
@Composable
internal fun BedrockToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    focused: Boolean = false,
) {
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val pressed by source.collectIsPressedAsState()

    var trackSize by remember {
        mutableStateOf(Size(BedrockToggleDefaults.Width, BedrockToggleDefaults.Height))
    }
    val half = (trackSize.width / 2).coerceAtLeast(8)
    val thumbOffset by animateIntAsState(
        targetValue = if (checked) trackSize.width - half else 0,
        animationSpec = AnimationSpec(durationMillis = 120.milliseconds, easing = Easings.OutCubic),
    )

    Box(
        modifier = Modifier
            .sizeIn(minWidth = BedrockToggleDefaults.Width, minHeight = BedrockToggleDefaults.Height)
            .clickable(source, enabled) { onCheckedChange(!checked) }
            .hoverable(source, enabled)
            .then(if (enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier)
            .then(modifier)
            .bedrockSurface(
                surface = if (checked && enabled) BedrockColors.Accent else BedrockColors.Sunken,
                innerBorder = if (checked && enabled) BedrockColors.Accent else BedrockColors.Sunken,
                shadowThickness = 0,
            )
            .onSizeChanged { trackSize = it },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .size(half, trackSize.height - 2)
                .offset(x = if (checked) 1 else trackSize.width - half - 1),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                Component.literal(if (checked) "I" else "O"),
                color = if (enabled) BedrockColors.Text else BedrockColors.TextMuted,
                dropShadow = false,
            )
        }

        Box(
            modifier = Modifier
                .size(half, trackSize.height)
                .offset(x = thumbOffset)
                .bedrockSurface(
                    surface = when {
                        !enabled -> BedrockColors.DisabledSurface
                        pressed -> BedrockColors.SurfacePressed
                        hovered -> BedrockColors.SurfaceHover
                        else -> BedrockColors.Surface
                    },
                    shadowThickness = 2,
                    focused = focused,
                ),
        ) {}
    }
}

/** The sizes of [BedrockTab]. */
object BedrockTabDefaults {
    val ContentPadding = PaddingValues(left = 10, right = 10, top = 4, bottom = 3)
    const val Indicator = 2
}

/**
 * A tab of OreUI. The selected one has a line under its text and no shadow, so it looks joined to what is below. Put
 * the tabs in a `Row` with no space between them.
 */
@Composable
internal fun BedrockTab(
    text: String,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val pressed by source.collectIsPressedAsState()

    Box(
        modifier = Modifier
            .sizeIn(minWidth = 40, minHeight = 20)
            .clickable(source, enabled, onSelect)
            .hoverable(source, enabled)
            .then(if (enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier)
            .then(modifier)
            .bedrockSurface(
                surface = when {
                    !enabled -> BedrockColors.DisabledSurface
                    selected -> BedrockColors.Screen
                    pressed -> BedrockColors.SurfacePressed
                    hovered -> BedrockColors.SurfaceHover
                    else -> BedrockColors.Surface
                },
                innerBorder = if (selected) BedrockColors.Screen else BedrockColors.InnerBorder,
                shadowThickness = if (selected) 0 else 2,
                room = 0,
            )
            .padding(BedrockTabDefaults.ContentPadding),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                Component.literal(text),
                color = if (enabled) BedrockColors.Text else BedrockColors.TextMuted,
                dropShadow = false,
            )
            Box(
                modifier = Modifier
                    .size(text.length * 6, BedrockTabDefaults.Indicator)
                    .background(if (selected) BedrockColors.Text else BedrockColors.Transparent),
            ) {}
        }
    }
}

/** The sizes of [BedrockTextField] and [BedrockDropdown]. */
object BedrockTextFieldDefaults {
    val ContentPadding = PaddingValues(left = 5, right = 5, top = 4, bottom = 4)

    /** Taller than a button, which is 18 pixels. */
    const val Height = 24 + FOCUS_ROOM * 2
}

/**
 * The text field of OreUI. It is only the drawing, you can't write in it.
 *
 * @param label Shown above the field.
 * @param description Shown below the field, in gray.
 * @param placeholder Shown in gray when [value] is empty.
 * @param focused Draws a white ring around it.
 */
@Composable
internal fun BedrockTextField(
    value: String,
    label: String? = null,
    description: String? = null,
    placeholder: String = "",
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    focused: Boolean = false,
) {
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val showingPlaceholder = value.isEmpty()

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        label?.let {
            Text(Component.literal(it), color = BedrockColors.Text, dropShadow = false)
        }
        Box(
            modifier = Modifier
                .sizeIn(minWidth = 80, minHeight = BedrockTextFieldDefaults.Height)
                .hoverable(source, enabled)
                .then(modifier)
                .bedrockSurface(
                    surface = if (enabled) BedrockColors.Screen else BedrockColors.DisabledSurface,
                    innerBorder = if (enabled) BedrockColors.FieldInner else BedrockColors.DisabledSurface,
                    border = if (hovered && enabled) BedrockColors.InnerBorderHover else BedrockColors.Border,
                    shadowThickness = 0,
                    focused = focused,
                )
                .padding(BedrockTextFieldDefaults.ContentPadding),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                Component.literal(if (showingPlaceholder) placeholder else value),
                color = if (enabled && !showingPlaceholder) BedrockColors.Text else BedrockColors.TextMuted,
                dropShadow = false,
            )
        }
        description?.let {
            Text(Component.literal(it), color = BedrockColors.TextMuted, dropShadow = false, fontScale = 0.85f)
        }
    }
}

/**
 * OreUI's dropdown. Clicking it shows [entries] below, and picking one closes it.
 *
 * @param selected Index of the entry that is selected.
 * @param onSelected Called with the index of the entry that was picked.
 * @param focused Draws a white ring around it.
 */
@Composable
internal fun BedrockDropdown(
    entries: List<String>,
    selected: Int,
    onSelected: (Int) -> Unit,
    label: String? = null,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    focused: Boolean = false,
) {
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val pressed by source.collectIsPressedAsState()
    var expanded by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        label?.let {
            Text(Component.literal(it), color = BedrockColors.Text, dropShadow = false)
        }

        Box(
            modifier = Modifier
                .sizeIn(minWidth = 90, minHeight = BedrockTextFieldDefaults.Height)
                .clickable(source, enabled) { expanded = !expanded }
                .hoverable(source, enabled)
                .then(if (enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier)
                .then(modifier)
                .bedrockSurface(
                    surface = when {
                        !enabled -> BedrockColors.DisabledSurface
                        pressed -> BedrockColors.SurfacePressed
                        hovered -> BedrockColors.SurfaceHover
                        else -> BedrockColors.Surface
                    },
                    shadowThickness = 2,
                    press = if (enabled && pressed) BedrockButtonDefaults.Press else 0,
                    focused = focused,
                )
                .padding(BedrockTextFieldDefaults.ContentPadding),
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.sizeIn(minWidth = 80),
            ) {
                Text(
                    Component.literal(entries.getOrElse(selected) { "" }),
                    color = if (enabled) BedrockColors.Text else BedrockColors.TextMuted,
                    dropShadow = false,
                )
                Text(
                    Component.literal(if (expanded) "^" else "v"),
                    color = if (enabled) BedrockColors.Text else BedrockColors.TextMuted,
                    dropShadow = false,
                )
            }
        }

        if (expanded && enabled) {
            Column(modifier = Modifier.zIndex(50f)) {
                entries.forEachIndexed { index, entry ->
                    BedrockDropdownEntry(
                        text = entry,
                        selected = index == selected,
                        onClick = {
                            onSelected(index)
                            expanded = false
                        },
                        modifier = modifier,
                    )
                }
            }
        }
    }
}

@Composable
private fun BedrockDropdownEntry(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()

    Box(
        modifier = Modifier
            .sizeIn(minWidth = 90, minHeight = 20)
            .clickable(source, onClick = onClick)
            .hoverable(source)
            .pointerHoverIcon(PointerIcon.Hand)
            .then(modifier)
            .bedrockSurface(
                surface = if (hovered) BedrockColors.SurfaceHover else BedrockColors.Sunken,
                innerBorder = if (hovered) BedrockColors.SurfaceHover else BedrockColors.Sunken,
                shadowThickness = 0,
            )
            .padding(BedrockTextFieldDefaults.ContentPadding),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            Component.literal(text),
            color = if (selected) BedrockColors.Accent else BedrockColors.Text,
            dropShadow = false,
        )
    }
}

/**
 * The thumb of a scrollbar drawn with code. Register it and pass its name to
 * [Scrollable][xyz.milosworks.klib.ui.composables.containers.Scrollable] as `scrollbarTexture`. The width
 * of `intrinsicSize` is how thick the thumb is.
 */
fun bedrockScrollbarTheme(): DrawableComposableTheme {
    val thumb = CustomPainter(intrinsicSize = Size(width = 6, height = 0)) {
        guiGraphics {
            fill(x, y, x + width, y + height, BedrockColors.Border.argb)
            fill(x + 1, y + 1, x + width - 1, y + height - 1, BedrockColors.SurfaceHover.argb)
        }
    }
    return DrawableComposableTheme { _, _ -> thumb }
}
