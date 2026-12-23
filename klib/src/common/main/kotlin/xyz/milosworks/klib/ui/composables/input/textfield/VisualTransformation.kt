package xyz.milosworks.klib.ui.composables.input.textfield

import androidx.compose.runtime.Immutable

/**
 * Changes how a text field's text is drawn, leaving its value alone.
 *
 * **Note:** [filter] has to return as many characters as it is given, because the cursor and the
 * selection hold the same positions in both texts.
 */
@Immutable
fun interface VisualTransformation {
    /** Returns the text to draw in place of [text]. */
    fun filter(text: String): String

    companion object {
        /** Draws the text as it is. */
        val None = VisualTransformation { it }
    }
}

/**
 * Draws every character as [mask], for passwords.
 *
 * The field also stops copying and cutting, so the text cannot leave it through the clipboard.
 *
 * @property mask The character drawn for each one typed.
 */
@Immutable
data class PasswordVisualTransformation(val mask: Char = '*') : VisualTransformation {
    override fun filter(text: String): String = mask.toString().repeat(text.length)
}
