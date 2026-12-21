package io.github.mihraiz.kswatch

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import io.github.mihraiz.kswatch.ext.toHex
import io.github.mihraiz.kswatch.helper.HexInputTransformation
import io.github.mihraiz.kswatch.helper.TypedChange
import io.github.mihraiz.kswatch.helper.parseHexColor
import kotlinx.coroutines.delay

/** How long invalid text is left alone after the last edit before it counts as an error. */
private const val ErrorDelayMillis = 1_000L

/**
 * State of a picker's hex code field, handed to the `hexField` slot of every picker.
 *
 * Pass its properties to any text field that takes a [TextFieldState], for example the Material 3
 * `OutlinedTextField`, or use the built-in [ColorPickerDefaults.HexField]. The picker does the rest for
 * every field in the slot: it applies a complete code to the color as it is typed, shows colors picked
 * elsewhere, runs the picker's callbacks, and shows the current color again when the focus leaves the slot.
 */
@Stable
public class HexFieldState internal constructor(
    private val colorState: ColorPickerState,
    private val typedChange: TypedChange,
) {
    // The color and the text that belong together. Any other color comes from outside the field, any
    // other text from an edit. Plain state: never read in composition.
    private var syncedColor: Color = colorState.color
    private var syncedText: String = syncedColor.toHex()

    private var errorText: String? by mutableStateOf(null)

    /** Whether the focus is in the slot. */
    internal var hasFocus: Boolean = false
    internal var onColorChanged: ((Color) -> Unit)? = null
    internal var onColorChangeFinished: () -> Unit = {}

    /**
     * The hex digits of the code, without the leading `#`: `aarrggbb` after a color change, and the
     * user's own text while they type. Draw the `#` as a fixed prefix of the field.
     */
    public val textFieldState: TextFieldState = TextFieldState(syncedText)

    /** Keeps the text to hex digits, at most eight. Pass it to the text field. */
    public val inputTransformation: InputTransformation = HexInputTransformation

    /** Keyboard for typing a code. Pass it to the text field. */
    public val keyboardOptions: KeyboardOptions = KeyboardOptions(
        capitalization = KeyboardCapitalization.None,
        autoCorrectEnabled = false,
        keyboardType = KeyboardType.Ascii,
        imeAction = ImeAction.Done,
    )

    /**
     * Handles Enter and the keyboard's Done action: shows the current color again and ends the change.
     * Pass it to a single-line text field.
     */
    public val onKeyboardAction: KeyboardActionHandler = KeyboardActionHandler { performDefaultAction ->
        finish()
        performDefaultAction()
    }

    /**
     * Whether to show an error: true when the text is not a complete code and was not edited for a second.
     * Any edit sets it back to false.
     */
    public val isError: Boolean by derivedStateOf { errorText?.contentEquals(textFieldState.text) == true }

    /** Brings text and color in step after either changed. Does nothing when they already are. */
    internal fun sync() {
        val color = colorState.color
        val text = textFieldState.text.toString()
        if (color != syncedColor) {
            show(color)
        } else if (text != syncedText) {
            syncedText = text
            val typed = parseHexColor(text, color) ?: return
            // Compared as the field shows them, so typing the displayed code keeps a color of another color space.
            if (typed.toArgb() == color.toArgb()) return
            syncedColor = typed
            colorState.color = typed
            typedChange.pending = true
            onColorChanged?.invoke(typed)
            // Set by the app, a paste button for example: no focus will leave to end the change.
            if (!hasFocus) finish()
        }
    }

    /** Ends typing: shows the current color and reports the end of a typed change once. */
    internal fun finish() {
        sync()
        show(colorState.color)
        if (typedChange.pending) onColorChangeFinished() // Clears the flag, see TypedChange.
    }

    /** Turns invalid text into an error after a pause. Cancel and call again when the text changes. */
    internal suspend fun awaitError() {
        errorText = null
        val text = textFieldState.text.toString()
        if (parseHexColor(text, colorState.color) != null) return
        delay(ErrorDelayMillis)
        errorText = text
    }

    private fun show(color: Color) {
        syncedColor = color
        syncedText = color.toHex()
        if (!syncedText.contentEquals(textFieldState.text)) {
            textFieldState.setTextAndPlaceCursorAtEnd(syncedText)
        }
        // Undo must not bring back text that was replaced.
        textFieldState.undoState.clearHistory()
    }
}
