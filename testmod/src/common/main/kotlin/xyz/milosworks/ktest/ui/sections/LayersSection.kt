package xyz.milosworks.ktest.ui.sections

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import net.minecraft.network.chat.Component
import xyz.milosworks.klib.ui.composables.basic.Text
import xyz.milosworks.klib.ui.composables.containers.Panel
import xyz.milosworks.klib.ui.composables.containers.Scrollable
import xyz.milosworks.klib.ui.composables.containers.Surface
import xyz.milosworks.klib.ui.composables.data.Slots
import xyz.milosworks.klib.ui.composables.input.Button
import xyz.milosworks.klib.ui.composables.modal.ModalChoice
import xyz.milosworks.klib.ui.layer.LocalLayerManager
import xyz.milosworks.klib.ui.layout.containers.Column
import xyz.milosworks.klib.ui.layout.containers.Row
import xyz.milosworks.klib.ui.layout.primitive.Arrangement
import xyz.milosworks.klib.ui.layout.primitive.dp
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.layout.size
import xyz.milosworks.klib.ui.modifiers.layout.sizeIn
import xyz.milosworks.klib.ui.modifiers.layout.width
import xyz.milosworks.ktest.block.TestBlockEntity
import xyz.milosworks.ktest.ui.UISection

/** A modal over the slots of the screen, to test that they don't show through it, and the four dialogs of klib. */
@Composable
internal fun LayersSection(text: String, onTextChanged: (String) -> Unit) {
    val layers = LocalLayerManager.current
    var choice by remember { mutableStateOf("none") }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(Component.literal("Synced: ${text.ifEmpty { "<empty>" }}"), dropShadow = false)
        Text(Component.literal("Choice result: $choice"), dropShadow = false)
        Slots(UISection.LAYERS.slotGroup, TestBlockEntity.SLOT_COLUMNS, TestBlockEntity.SLOT_ROWS)

        Button(onClick = {
            layers.modal(dismissOnClickOutside = false) {
                // no height bc a fixed one would hide the button
                Panel(modifier = Modifier.width(196)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(Component.literal("Modal over slots"), dropShadow = false)
                        Text(
                            Component.literal("This must render above the base screen's slots."),
                            dropShadow = false,
                            fontScale = 0.85f,
                        )
                        Scrollable(modifier = Modifier.width(180).sizeIn(maxHeight = 96)) {
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                repeat(12) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                                        repeat(9) {
                                            Surface(texture = "slot", modifier = Modifier.size(18)) {}
                                        }
                                    }
                                }
                            }
                        }
                        Button(onClick = { dismiss() }, modifier = Modifier.width(80)) {
                            Text(Component.literal("Close"), dropShadow = false)
                        }
                    }
                }
            }
        }) {
            Text(Component.literal("Modal + slot clipping"), dropShadow = false)
        }

        Button(onClick = {
            layers.confirmDialog(
                title = Component.literal("Confirm"),
                onConfirm = { onTextChanged("Confirmed") },
                onCancel = { onTextChanged("Cancelled") },
            ) {
                Text(Component.literal("Writes to the synced property."), dropShadow = false)
            }
        }) {
            Text(Component.literal("ConfirmDialog"), dropShadow = false)
        }

        Button(onClick = {
            layers.alertDialog(
                title = Component.literal("Heads up"),
                message = Component.literal("This is the AlertDialog primitive."),
            )
        }) {
            Text(Component.literal("AlertDialog"), dropShadow = false)
        }

        Button(onClick = {
            layers.promptDialog(
                title = Component.literal("Rename synced value"),
                initialValue = text,
                validator = { it.isNotBlank() },
                onConfirm = { onTextChanged(it) },
            )
        }) {
            Text(Component.literal("PromptDialog"), dropShadow = false)
        }

        Button(onClick = {
            layers.choiceDialog(
                title = Component.literal("Pick a mode"),
                message = Component.literal("Choose an option below."),
                choices = listOf(
                    ModalChoice("easy", Component.literal("Easy")),
                    ModalChoice("hard", Component.literal("Hard")),
                    ModalChoice("locked", Component.literal("Locked"), enabled = false),
                ),
                onSelected = { choice = it },
            )
        }) {
            Text(Component.literal("ChoiceDialog"), dropShadow = false)
        }
    }
}
