package xyz.milosworks.klib.util

import net.minecraft.network.chat.ClickEvent
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.HoverEvent
import net.minecraft.world.entity.EntityType
import net.minecraft.world.item.ItemStack
import java.util.UUID

typealias FontDescription = net.minecraft.resources.ResourceLocation

internal fun openUrlEvent(url: String) = ClickEvent(ClickEvent.Action.OPEN_URL, url)
internal fun openFileEvent(path: String) = ClickEvent(ClickEvent.Action.OPEN_FILE, path)
internal fun runCommandEvent(command: String) = ClickEvent(ClickEvent.Action.RUN_COMMAND, command)
internal fun suggestCommandEvent(command: String) = ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, command)
internal fun changePageEvent(page: Int) = ClickEvent(ClickEvent.Action.CHANGE_PAGE, page.toString())
internal fun copyToClipboardEvent(text: String) = ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, text)

internal fun showTextEvent(text: Component) = HoverEvent(HoverEvent.Action.SHOW_TEXT, text)
internal fun showItemEvent(stack: ItemStack) = HoverEvent(HoverEvent.Action.SHOW_ITEM, HoverEvent.ItemStackInfo(stack))
internal fun showEntityEvent(type: EntityType<*>, uuid: UUID, name: Component?) =
    HoverEvent(HoverEvent.Action.SHOW_ENTITY, HoverEvent.EntityTooltipInfo(type, uuid, name))
