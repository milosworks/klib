package xyz.milosworks.ktest.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import net.minecraft.network.chat.Component
import xyz.milosworks.klib.ui.base.ComposeScreen
import xyz.milosworks.klib.ui.composables.basic.HorizontalDivider
import xyz.milosworks.klib.ui.composables.basic.Text
import xyz.milosworks.klib.ui.composables.containers.Panel
import xyz.milosworks.klib.ui.composables.containers.Scrollable
import xyz.milosworks.klib.ui.composables.input.Button
import xyz.milosworks.klib.ui.composables.input.Switch
import xyz.milosworks.klib.ui.layer.LocalLayerManager
import xyz.milosworks.klib.ui.layer.ProvideLayerContext
import xyz.milosworks.klib.ui.layout.containers.Column
import xyz.milosworks.klib.ui.layout.containers.Row
import xyz.milosworks.klib.ui.layout.primitive.Alignment
import xyz.milosworks.klib.ui.layout.primitive.Arrangement
import xyz.milosworks.klib.ui.layout.primitive.dp
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.layout.size
import xyz.milosworks.klib.ui.theme.LocalTheme
import xyz.milosworks.klib.ui.theme.Theme
import xyz.milosworks.klib.ui.theme.ThemeData
import xyz.milosworks.klib.ui.util.KColor
import xyz.milosworks.klib.KLib
import xyz.milosworks.ktest.KTest

/**
 * The screen that [TestItem][xyz.milosworks.ktest.item.TestItem] opens. It has no menu and no slots, to test that the
 * composables and the dialogs also work in a [ComposeScreen]. [UIScreen] is the one with a menu.
 *
 * @param uses How many times the item was used.
 */
class ItemScreen(private val uses: Int) : ComposeScreen(Component.literal("Test Item Screen")) {

    init {
        start { Content() }
    }

    @Composable
    private fun Content() {
        var dark by remember { mutableStateOf(false) }
        var drawn by remember { mutableStateOf(false) }

        val mode = if (dark) "dark" else "default"

        // inside Theme so the AlertDialog gets the same mode
        Theme(
            mode = mode,
            namespace = if (drawn) KTest.ID else KLib.ID,
            fallback = if (drawn) ThemeData(mode, "java", KColor.DARK_GRAY, KColor.WHITE, KLib.ID) else null,
        ) {
            ProvideLayerContext {
                val layers = LocalLayerManager.current

                Panel(modifier = Modifier.size(220, 190)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = Component.literal("Test Item Compose Screen"),
                            color = LocalTheme.current.surfaceTextColor,
                            dropShadow = false,
                        )
                        Text(
                            text = Component.literal("Opened $uses time(s) - counter lives in item NBT"),
                            color = LocalTheme.current.surfaceTextColor,
                            dropShadow = false,
                            fontScale = 0.85f,
                        )
                        HorizontalDivider()

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Switch(checked = dark, onCheckedChange = { dark = it })
                            Text(
                                Component.literal(if (dark) "Dark theme" else "Default theme"),
                                color = LocalTheme.current.surfaceTextColor,
                                dropShadow = false,
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Switch(checked = drawn, onCheckedChange = { drawn = it })
                            Text(
                                Component.literal(if (drawn) "Hand-drawn button" else "Textured button"),
                                color = LocalTheme.current.surfaceTextColor,
                                dropShadow = false,
                            )
                        }

                        Button(onClick = {
                            layers.alertDialog(
                                title = Component.literal("Standalone screen"),
                                message = Component.literal("Dialogs work outside container screens too."),
                            )
                        }) {
                            Text(Component.literal("Open AlertDialog"), dropShadow = false)
                        }

                        Scrollable(modifier = Modifier.size(204, 60)) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                repeat(30) { index ->
                                    Text(
                                        Component.literal("Row ${index + 1}"),
                                        color = LocalTheme.current.surfaceTextColor,
                                        dropShadow = false,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
