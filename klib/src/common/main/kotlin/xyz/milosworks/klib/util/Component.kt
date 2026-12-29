@file:Suppress("unused")
@file:OptIn(ExperimentalContracts::class)

package xyz.milosworks.klib.util

import net.minecraft.network.chat.*
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import java.util.UUID
import kotlin.contracts.ExperimentalContracts
import kotlin.contracts.InvocationKind
import kotlin.contracts.contract

@DslMarker
annotation class ComponentBuilderDsl

/** Adds texts and styles to a [Component]. [buildComponent] creates it. */
@ComponentBuilderDsl
class ComponentBuilder @PublishedApi internal constructor(private val component: MutableComponent = Component.empty()) {
    fun build(): Component {
        return component
    }

    /** Adds [text]. In [block] you can give it a style, or add more texts that have the same one. */
    fun text(text: String, block: ComponentBuilder.() -> Unit = {}) {
        component.append(ComponentBuilder(Component.literal(text)).apply(block).build())
    }

    /**
     * Adds the translation of [key]. In [block] you can give it a style, or add more texts that have the same one.
     *
     * @param args What goes in the `%s` of the translation.
     */
    fun translate(key: String, vararg args: Any, block: ComponentBuilder.() -> Unit = {}) {
        component.append(ComponentBuilder(Component.translatable(key, *args)).apply(block).build())
    }

    /** Adds [style] to the one this text has. It is also the one of the texts inside it, unless they change it. */
    fun style(style: Style) {
        component.withStyle(style)
    }

    /** Changes the style of this text. It is also the one of the texts inside it, unless they change it. */
    fun style(block: StyleBuilder.() -> Unit) {
        component.withStyle(StyleBuilder(component.style).apply(block).build())
    }
}

/**
 * Changes a [Style]. Use it with [ComponentBuilder.style], or create one with [buildStyle]. What you don't change, or
 * set to `null`, is taken from the text that has this one inside.
 */
@ComponentBuilderDsl
class StyleBuilder @PublishedApi internal constructor(private var style: Style = Style.EMPTY) {
    fun build(): Style {
        return style
    }

    var color: TextColor?
        get() = style.color
        set(color) {
            style = style.withColor(color)
        }

    var bold: Boolean?
        get() = style.isBold
        set(bold) {
            style = style.withBold(bold)
        }

    var italic: Boolean?
        get() = style.isItalic
        set(italic) {
            style = style.withItalic(italic)
        }

    var underlined: Boolean?
        get() = style.isUnderlined
        set(underlined) {
            style = style.withUnderlined(underlined)
        }

    var strikethrough: Boolean?
        get() = style.isStrikethrough
        set(strikethrough) {
            style = style.withStrikethrough(strikethrough)
        }

    var obfuscated: Boolean?
        get() = style.isObfuscated
        set(obfuscated) {
            style = style.withObfuscated(obfuscated)
        }

    var clickEvent: ClickEvent?
        get() = style.clickEvent
        set(clickEvent) {
            style = style.withClickEvent(clickEvent)
        }

    /** What happens when the text is clicked. See [ClickEventBuilder]. */
    fun clickEvent(block: ClickEventBuilder.() -> Unit) {
        clickEvent = ClickEventBuilder().apply(block).build()
    }

    var hoverEvent: HoverEvent?
        get() = style.hoverEvent
        set(hoverEvent) {
            style = style.withHoverEvent(hoverEvent)
        }

    /** What is shown when the mouse is over the text. See [HoverEventBuilder]. */
    fun hoverEvent(block: HoverEventBuilder.() -> Unit) {
        hoverEvent = HoverEventBuilder().apply(block).build()
    }

    /** What is written in the chat when the text is clicked with Shift. */
    var insertion: String?
        get() = style.insertion
        set(insertion) {
            style = style.withInsertion(insertion)
        }

    var font: FontDescription?
        get() = style.font
        set(font) {
            style = style.withFont(font)
        }
}

/**
 * What happens when a text is clicked. Call one of its functions. If you call several, only the last one is used, and
 * if you call none, it throws.
 */
@ComponentBuilderDsl
class ClickEventBuilder @PublishedApi internal constructor() {
    private lateinit var event: ClickEvent

    fun build(): ClickEvent {
        return event
    }

    /** Opens a web page. If [value] is not a valid address, it throws. */
    fun openUrl(value: String) {
        event = openUrlEvent(value)
    }

    /**
     * Opens a file of the computer. It only works in texts made on the client, because the ones that a server sends
     * can't have it.
     */
    fun openFile(value: String) {
        event = openFileEvent(value)
    }

    /** Runs a command as the player. [value] has to start with `/`. */
    fun runCommand(value: String) {
        event = runCommandEvent(value)
    }

    /** Writes [value] in the chat without sending it. What was written there is replaced. */
    fun suggestCommand(value: String) {
        event = suggestCommandEvent(value)
    }

    /** Goes to a page. It only works in books. */
    fun changePage(page: Int) {
        event = changePageEvent(page)
    }

    fun copyToClipboard(value: String) {
        event = copyToClipboardEvent(value)
    }
}

/**
 * What is shown when the mouse is over a text. Call one of its functions. If you call several, only the last one is
 * used, and if you call none, it throws.
 */
@ComponentBuilderDsl
class HoverEventBuilder @PublishedApi internal constructor() {
    private lateinit var event: HoverEvent

    fun build(): HoverEvent {
        return event
    }

    fun text(block: ComponentBuilder.() -> Unit) {
        event = showTextEvent(buildComponent(block))
    }

    /** Shows the tooltip of [stack], which can't be empty. */
    fun item(stack: ItemStack) {
        event = showItemEvent(stack)
    }

    /**
     * Shows the name, the type and the [uuid] of an entity. Only players with the advanced tooltips on (F3+H) see it.
     *
     * @param name The name of the entity. If it is `null`, the one of [block] is used.
     */
    fun entity(type: EntityType<*>, uuid: UUID, name: Component? = null, block: (ComponentBuilder.() -> Unit)? = null) {
        val shown = name ?: block?.let { ComponentBuilder().apply(it).build() }
        event = showEntityEvent(type, uuid, shown)
    }
}

/** Returns a copy of this text with what [builderAction] adds. `name { text("!") }` is the name with a `!` after it. */
inline operator fun Component.invoke(
    builderAction: ComponentBuilder.() -> Unit
): Component {
    return ComponentBuilder(copy()).apply(builderAction).build()
}

/** Sends a message to the chat of this player. See [buildComponent]. */
inline fun Player.sendSystemMessage(
    builderAction: ComponentBuilder.() -> Unit
) {
    contract { callsInPlace(builderAction, InvocationKind.EXACTLY_ONCE) }
    sendSystemMessage(buildComponent(builderAction))
}

/**
 * Creates a [Component] with several texts, each one with its own style.
 *
 * ### Example
 * ```kotlin
 * val message = buildComponent {
 *     text("Click ")
 *     text("here") {
 *         style {
 *             bold = true
 *             color = TextColor.fromLegacyFormat(ChatFormatting.GREEN)
 *             clickEvent { suggestCommand("/home") }
 *             hoverEvent { text { text("Go home") } }
 *         }
 *     }
 *     text(" to go home")
 * }
 * ```
 */
inline fun buildComponent(
    builderAction: ComponentBuilder.() -> Unit
): Component {
    contract { callsInPlace(builderAction, InvocationKind.EXACTLY_ONCE) }
    return ComponentBuilder().apply(builderAction).build()
}

/** Creates a [Style]. See [buildComponent] for how to use it in a text. */
inline fun buildStyle(
    builderAction: StyleBuilder.() -> Unit
): Style {
    contract { callsInPlace(builderAction, InvocationKind.EXACTLY_ONCE) }
    return StyleBuilder().apply(builderAction).build()
}
