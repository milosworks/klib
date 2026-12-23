package xyz.milosworks.klib.ui.composables.input.textfield

import androidx.compose.runtime.Immutable
import kotlin.math.max
import kotlin.math.min

/**
 * What is selected in a text field, or where the cursor is when [start] and [end] are the same. [end] is
 * the side with the cursor, so it is lower than [start] when the text was selected backwards. Use [min] and
 * [max] to get them in order.
 */
@Immutable
data class TextRange(val start: Int, val end: Int = start) {
    /** Whether nothing is selected. */
    val isCollapsed: Boolean get() = start == end

    /** How many characters are selected. */
    val length: Int get() = max(start, end) - min(start, end)

    /** Where the selection starts. */
    val min: Int get() = minOf(start, end)

    /** Where the selection ends. The character at this position is not part of it. */
    val max: Int get() = maxOf(start, end)

    companion object {
        /** The cursor at the start of the text. */
        val Zero = TextRange(0)
    }

    override fun toString(): String = "TextRange(start=$start, end=$end)"
}

/**
 * The text of a [TextField] and what is selected in it.
 *
 * @property selection The cursor is at the end of the text by default.
 * @property composition klib does not use it.
 */
@Immutable
data class TextFieldValue(
    val text: String = "",
    val selection: TextRange = TextRange(text.length),
    val composition: TextRange? = null,
) {
    /** The text that is selected, empty if there is none. */
    val selectedText: String get() = text.substring(selection.min, selection.max)

    override fun toString(): String =
        "TextFieldValue(text='$text', selection=$selection, composition=$composition)"
}
