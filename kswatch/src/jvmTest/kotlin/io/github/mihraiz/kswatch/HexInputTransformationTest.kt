package io.github.mihraiz.kswatch

import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.text.TextRange
import io.github.mihraiz.kswatch.helper.HexInputTransformation
import kotlin.test.Test
import kotlin.test.assertEquals

/** Applies edits the way a text field does: the change first, then the transformation on the same buffer. */
class HexInputTransformationTest {

    private fun edited(
        text: String = "",
        selection: TextRange = TextRange(text.length),
        change: TextFieldBuffer.() -> Unit,
    ): TextFieldState = TextFieldState(text, selection).apply {
        edit {
            change()
            with(HexInputTransformation) { transformInput() }
        }
    }

    private fun entered(text: String) = edited { append(text) }.text.toString()

    @Test
    fun onlyHexDigitsAreKept() {
        assertEquals("80aBcD", entered("#80aBcD"))
        assertEquals("abcdef", entered("xabc defg"))
        assertEquals("2e8b57", entered("  #2e8b57\n"))
        assertEquals("1234", entered("##12#34"))
        assertEquals("", entered("١٢٣ ghz"))
        assertEquals("", entered("#"))
    }

    @Test
    fun theNinthDigitIsRejectedAtTheEnd() {
        val state = edited("ff2e8b57") { append("1") }
        assertEquals("ff2e8b57", state.text.toString())
        assertEquals(TextRange(8), state.selection)
    }

    @Test
    fun theNinthDigitIsRejectedInTheMiddle() {
        val state = edited("ff2e8b57", TextRange(3)) {
            replace(3, 3, "1")
            placeCursorBeforeCharAt(4)
        }
        assertEquals("ff2e8b57", state.text.toString())
        assertEquals(TextRange(3), state.selection)
    }

    @Test
    fun anOverLongPasteIsRejectedAsAWhole() {
        assertEquals("12", edited("12") { append("3456789") }.text.toString())
        assertEquals("", entered("#112233445"))
        // Characters that are dropped do not count.
        assertEquals("12345678", edited("12") { append("#34-56 78") }.text.toString())
    }

    @Test
    fun aSelectionCanBeReplacedAtFullLength() {
        val state = edited("ff2e8b57", TextRange(2, 8)) { replace(2, 8, "123456") }
        assertEquals("ff123456", state.text.toString())
        assertEquals("abcdef", edited("ff2e8b57", TextRange(0, 8)) { replace(0, 8, "#abcdef") }.text.toString())
        assertEquals("ff2e8b57", edited("ff2e8b57", TextRange(2, 4)) { replace(2, 4, "123") }.text.toString())
    }

    @Test
    fun theCursorStaysBehindTheSameDigit() {
        val state = edited {
            append("1z2z3")
            selection = TextRange(2, 4)
        }
        assertEquals("123", state.text.toString())
        assertEquals(TextRange(1, 2), state.selection)
    }
}
