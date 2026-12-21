package io.github.mihraiz.kswatch

import androidx.compose.ui.graphics.Color
import io.github.mihraiz.kswatch.helper.parseHexColor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HexInputTest {

    private val current = Color(0x80ffffff)

    @Test
    fun eightDigitsCarryTheirAlpha() {
        assertEquals(Color(0x402e8b57), parseHexColor("402e8b57", current))
        assertEquals(Color(0x402e8b57), parseHexColor("402E8B57", current))
        assertEquals(Color(0xffffffff), parseHexColor("FFffFFff", current))
        assertEquals(Color(0x00000000), parseHexColor("00000000", current))
    }

    @Test
    fun sixDigitsKeepTheCurrentAlpha() {
        assertEquals(Color(0x802e8b57), parseHexColor("2e8b57", current))
        assertEquals(Color(0x802e8b57), parseHexColor("2E8B57", current))
        assertEquals(Color(0x002e8b57), parseHexColor("2e8b57", Color.Transparent))
    }

    @Test
    fun anythingElseIsInvalid() {
        val invalid = listOf(
            "", "1", "123", "12345", "1234567", "123456789", "#123456", "12#3456", "12345g", "-12345", "+123456",
            " 123456", "١٢٣٤٥٦",
        )
        for (text in invalid) assertNull(parseHexColor(text, current), "\"$text\"")
    }
}
