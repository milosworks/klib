package xyz.milosworks.ktest.ui

import xyz.milosworks.klib.KLib
import xyz.milosworks.klib.ui.composables.theme.TextureStates
import xyz.milosworks.klib.ui.theme.CustomPainter
import xyz.milosworks.klib.ui.theme.DrawableComposableTheme
import xyz.milosworks.klib.ui.theme.DrawableThemeRegistry
import xyz.milosworks.klib.ui.theme.ThemeData
import xyz.milosworks.klib.ui.theme.ThemeVariants
import xyz.milosworks.klib.ui.util.KColor
import xyz.milosworks.ktest.KTest
import xyz.milosworks.ktest.ui.bedrock.BedrockRoles
import xyz.milosworks.ktest.ui.bedrock.bedrockScrollbarTheme
import xyz.milosworks.ktest.ui.bedrock.bedrockSurface

private val klibTheme = ThemeData(ThemeVariants.DEFAULT, "java", KColor.DARK_GRAY, KColor.WHITE, KLib.ID)

/** They are created only once, because `paint` is called several times per frame. */
private val buttonIdle = CustomPainter { bedrockSurface(BedrockRoles.BUTTON) }
private val buttonHovered = CustomPainter { bedrockSurface(BedrockRoles.BUTTON_HOVERED) }

private val buttonPressed = CustomPainter { bedrockSurface(BedrockRoles.BUTTON_PRESSED, press = 1) }
private val buttonDisabled = CustomPainter { bedrockSurface(BedrockRoles.BUTTON_DISABLED) }

/**
 * The theme of klib's [Button][xyz.milosworks.klib.ui.composables.input.Button] in the testmod, drawn with
 * code.
 */
private val drawnButton = DrawableComposableTheme(
    fallback = { klibTheme.getComposableTheme("button") },
) { stateName, _ ->
    when (stateName) {
        TextureStates.DEFAULT -> buttonIdle
        TextureStates.HOVERED -> buttonHovered
        TextureStates.CLICKED, TextureStates.CLICKED_AND_HOVERED -> buttonPressed
        TextureStates.DISABLED -> buttonDisabled
        else -> null
    }
}

/** Registers the themes of the testmod that are drawn with code. It is called when the client starts. */
fun registerDrawnThemes() {
    DrawableThemeRegistry.register(KTest.ID, type = "java", composable = "button", theme = drawnButton)
    DrawableThemeRegistry.register(KTest.ID, type = "java", composable = "scrollbar", theme = bedrockScrollbarTheme())
}
