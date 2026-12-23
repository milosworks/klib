package xyz.milosworks.ktest.ui.sections

import androidx.compose.runtime.Composable
import net.minecraft.network.chat.Component
import xyz.milosworks.klib.ui.composables.basic.Text
import xyz.milosworks.klib.ui.composables.containers.Scrollable
import xyz.milosworks.klib.ui.composables.data.Slots
import xyz.milosworks.klib.ui.layout.containers.Column
import xyz.milosworks.klib.ui.layout.primitive.Arrangement
import xyz.milosworks.klib.ui.layout.primitive.dp
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.layout.sizeIn
import xyz.milosworks.klib.ui.modifiers.layout.width
import xyz.milosworks.ktest.block.TestBlockEntity
import xyz.milosworks.ktest.ui.CONTENT_WIDTH
import xyz.milosworks.ktest.ui.UISection

/**
 * The slots of [TestBlockEntity] in a [Scrollable] where one row doesn't fit, to test that a slot that is not visible
 * is not drawn and can't be clicked.
 */
@Composable
internal fun SlotsSection() {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            Component.literal("Scroll the grid: slots clipped out of the viewport stop rendering and stop being clickable."),
            dropShadow = false,
            fontScale = 0.85f,
        )
        // two rows of a three row grid so you can see the clipping
        Scrollable(modifier = Modifier.width(CONTENT_WIDTH).sizeIn(maxHeight = 2 * 18)) {
            Slots(
                UISection.SLOTS.slotGroup,
                TestBlockEntity.SLOT_COLUMNS,
                TestBlockEntity.SLOT_ROWS,
            )
        }
    }
}
