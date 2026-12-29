package xyz.milosworks.klib.config

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import dev.architectury.platform.Platform
import net.minecraft.client.gui.screens.Screen
import net.minecraft.locale.Language
import net.minecraft.network.chat.CommonComponents
import net.minecraft.network.chat.Component
import xyz.milosworks.klib.ui.base.ComposeScreen
import xyz.milosworks.klib.ui.base.LocalScreenSize
import xyz.milosworks.klib.ui.composables.basic.HorizontalDivider
import xyz.milosworks.klib.ui.composables.basic.Text
import xyz.milosworks.klib.ui.composables.containers.Panel
import xyz.milosworks.klib.ui.composables.containers.Scrollable
import xyz.milosworks.klib.ui.composables.input.Button
import xyz.milosworks.klib.ui.composables.input.Switch
import xyz.milosworks.klib.ui.composables.input.textfield.TextField
import xyz.milosworks.klib.ui.layout.containers.Box
import xyz.milosworks.klib.ui.layout.containers.Column
import xyz.milosworks.klib.ui.layout.containers.Row
import xyz.milosworks.klib.ui.layout.primitive.Alignment
import xyz.milosworks.klib.ui.layout.primitive.Arrangement
import xyz.milosworks.klib.ui.layout.primitive.dp
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.layout.sizeIn
import xyz.milosworks.klib.ui.modifiers.layout.width
import xyz.milosworks.klib.ui.theme.LocalTheme
import xyz.milosworks.klib.ui.theme.Theme
import xyz.milosworks.klib.ui.util.KColor
import xyz.milosworks.klib.util.*

private const val CONTENT_WIDTH = 260
private const val CONTROL_WIDTH = 90
private const val ROW_GAP = 8
private const val LABEL_WIDTH = CONTENT_WIDTH - CONTROL_WIDTH - ROW_GAP
private const val BUTTON_GAP = 4
private const val BUTTON_WIDTH = (CONTENT_WIDTH - BUTTON_GAP) / 2
private const val CHROME_HEIGHT = 96
private const val MIN_LIST_HEIGHT = 60
private const val DESCRIPTION_ALPHA = 170
private const val DESCRIPTION_SCALE = 0.85f
private val TEXT_COLOR = KColor.ofRgb(0xE0E0E0)

internal class ConfigScreen(private val config: ClientConfig, private val parent: Screen) : ComposeScreen(
    Component.translatableWithFallback("config.${config.modId}.title", Platform.getMod(config.modId).name),
) {
    private val drafts = config.options.map { mutableStateOf(it.draft()) }
    private val theme = config.theme
    private val colors = config.colors
    private val description = config.description
    private var started = false

    override fun init() {
        super.init()
        if (started) return
        started = true
        start { Content() }
    }

    override fun onClose() {
        minecraft!!.setScreen(parent)
    }

    private fun commit() {
        config.options.forEachIndexed { index, option -> option.commit(drafts[index].value) }
        config.save()
    }

    @Composable
    private fun Content() {
        if (theme != null) Theme(theme) { Body() } else Theme { Body() }
    }

    @Composable
    private fun Body() {
        val descriptionHeight = description?.let {
            font.split(it, (CONTENT_WIDTH / DESCRIPTION_SCALE).toInt()).size * font.lineHeight + 6
        } ?: 0
        val listHeight = (LocalScreenSize.current.height - CHROME_HEIGHT - descriptionHeight)
            .coerceAtLeast(MIN_LIST_HEIGHT)
        val colors = currentColors()

        Panel(contentWidth = CONTENT_WIDTH) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title, color = colors.title, dropShadow = false)
                description?.let {
                    Text(
                        it,
                        color = colors.description,
                        dropShadow = false,
                        fontScale = DESCRIPTION_SCALE,
                        modifier = Modifier.width(CONTENT_WIDTH),
                    )
                }
                HorizontalDivider(modifier = Modifier.width(CONTENT_WIDTH))

                Scrollable(modifier = Modifier.width(CONTENT_WIDTH).sizeIn(maxHeight = listHeight)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        config.options.forEachIndexed { index, option -> OptionRow(option, drafts[index], colors) }
                    }
                }

                HorizontalDivider(modifier = Modifier.width(CONTENT_WIDTH))
                Row(horizontalArrangement = Arrangement.spacedBy(BUTTON_GAP.dp)) {
                    Button(onClick = ::onClose, modifier = Modifier.width(BUTTON_WIDTH)) {
                        Text(CommonComponents.GUI_CANCEL, dropShadow = false)
                    }
                    Button(
                        onClick = { commit(); onClose() },
                        enabled = config.options.indices.all { config.options[it].isValid(drafts[it].value) },
                        modifier = Modifier.width(BUTTON_WIDTH),
                    ) {
                        Text(CommonComponents.GUI_DONE, dropShadow = false)
                    }
                }
            }
        }
    }

    @Composable
    private fun currentColors(): ConfigColors {
        val text = LocalTheme.current.surfaceTextColor
        return colors ?: ConfigColors(text, text, text.copy(alpha = DESCRIPTION_ALPHA))
    }

    @Composable
    private fun OptionRow(option: ConfigOption<*>, draft: MutableState<Any>, colors: ConfigColors) {
        val key = "config.${config.modId}.${option.key}"

        Row(horizontalArrangement = Arrangement.spacedBy(ROW_GAP.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.width(LABEL_WIDTH), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(Component.translatableWithFallback(key, option.key), color = colors.label, dropShadow = false)
                if (Language.getInstance().has("$key.description")) {
                    Text(
                        Component.translatable("$key.description"),
                        color = colors.description,
                        dropShadow = false,
                        fontScale = DESCRIPTION_SCALE,
                    )
                }
            }
            Box(modifier = Modifier.width(CONTROL_WIDTH), contentAlignment = Alignment.CenterEnd) {
                Control(option, draft, key)
            }
        }
    }

    @Composable
    private fun Control(option: ConfigOption<*>, draft: MutableState<Any>, key: String) {
        when (option) {
            is BooleanOption -> Switch(checked = draft.value as Boolean, onCheckedChange = { draft.value = it })
            is IntOption, is DoubleOption, is StringOption -> TextField(
                value = draft.value as String,
                onValueChange = { draft.value = it },
                modifier = Modifier.width(CONTROL_WIDTH),
                textColor = if (option.isValid(draft.value)) TEXT_COLOR else KColor.RED,
            )
            is EnumOption<*> -> {
                val ordinal = draft.value as Int
                val name = option.constants[ordinal].name
                Button(
                    onClick = { draft.value = (ordinal + 1) % option.constants.size },
                    modifier = Modifier.width(CONTROL_WIDTH),
                ) {
                    Text(Component.translatableWithFallback("$key.${name.lowercase()}", name), dropShadow = false)
                }
            }
        }
    }

    companion object {
        fun register(config: ClientConfig) {
            registerConfigScreen(Platform.getMod(config.modId)) { parent -> ConfigScreen(config, parent) }
        }
    }
}

private fun ConfigOption<*>.draft(): Any = when (this) {
    is BooleanOption -> value
    is EnumOption<*> -> value.ordinal
    is IntOption, is DoubleOption, is StringOption -> value.toString()
}

private fun ConfigOption<*>.commit(draft: Any) {
    when (this) {
        is BooleanOption -> value = draft as Boolean
        is IntOption -> (draft as String).trim().toIntOrNull()?.let { value = it }
        is DoubleOption -> (draft as String).trim().toDoubleOrNull()?.let { value = it }
        is StringOption -> value = draft as String
        is EnumOption<*> -> select(draft as Int)
    }
}

private fun ConfigOption<*>.isValid(draft: Any): Boolean = when (this) {
    is IntOption -> (draft as String).trim().toIntOrNull() != null
    is DoubleOption -> (draft as String).trim().toDoubleOrNull()?.isFinite() == true
    is BooleanOption, is StringOption, is EnumOption<*> -> true
}
