package xyz.milosworks.ktest.ui

import net.minecraft.network.chat.Component

/**
 * The sections of [UIScreen]. You choose one with [SectionPicker].
 *
 * @property hasSlots Whether the section has slots. If it does, the player inventory is shown too.
 */
enum class UISection(
    val title: Component,
    val subtitle: Component,
    val hasSlots: Boolean = false,
) {
    LAYOUT(
        title = Component.literal("Layout + Styling"),
        subtitle = Component.literal("Row, Column, Box, Panel, Divider, Spacer, margins and borders"),
    ),
    INPUTS(
        title = Component.literal("Input Controls"),
        subtitle = Component.literal("Button, Checkbox, Switch, Slider, Radio, TextField, ColorPicker"),
    ),
    BEDROCK(
        title = Component.literal("Bedrock-Style Widgets"),
        subtitle = Component.literal("Flat, ReScreen-style Button/Toggle/Checkbox/TextField built from modifiers"),
    ),
    INDICATORS(
        title = Component.literal("Indicators"),
        subtitle = Component.literal("ProgressBar, EnergyBar, FluidTank and Icon, driven by synced state"),
    ),
    RENDERABLES(
        title = Component.literal("Blocks, Items + Textures"),
        subtitle = Component.literal("Block, Item and Texture composables"),
    ),
    SCROLLING(
        title = Component.literal("Scrolling + Collapsible"),
        subtitle = Component.literal("Scrollable viewport and collapsible sections"),
    ),
    TABS(
        title = Component.literal("Tabs"),
        subtitle = Component.literal("Nested TabPanel inside the screen"),
    ),
    LAYERS(
        title = Component.literal("Layers + Dialogs"),
        subtitle = Component.literal("Modal layers, confirm/alert/prompt/choice dialogs"),
        hasSlots = true,
    ),
    POINTER(
        title = Component.literal("Pointer + Key Events"),
        subtitle = Component.literal("Hover, click, drag, scroll and z-index hit testing"),
    ),
    INTERACTION(
        title = Component.literal("Interaction + Focus"),
        subtitle = Component.literal("Shared InteractionSource, Tab focus traversal, drag capture"),
    ),
    SLOTS(
        title = Component.literal("Slots + Inventory"),
        subtitle = Component.literal("Container slots, scrolled slot clipping, player inventory"),
        hasSlots = true,
    ),
    ;

    /** The id of the slots of this section in [UIMenu]. */
    val slotGroup: String get() = "inventory_${name.lowercase()}"
}
