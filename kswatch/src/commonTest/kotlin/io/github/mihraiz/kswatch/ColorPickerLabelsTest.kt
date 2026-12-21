package io.github.mihraiz.kswatch

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class ColorPickerLabelsTest {

    /** A14: fails if `equals` is missing (pickers would recompose on every parent recomposition). */
    @Test
    fun labelsEquality() {
        val a = ColorPickerDefaults.labels()
        val b = ColorPickerDefaults.labels()
        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
        assertNotEquals(a, a.copy(hue = "x"))
        assertEquals(a.copy(hue = "x"), b.copy(hue = "x"))
        assertNotEquals(a, a.copy(hexField = "x"))
        assertNotEquals(a, a.copy(hexPlaceholder = "x"))
        assertNotEquals(a, a.copy(hexError = "x"))
        assertNotEquals(a, a.copy(describeColor = { "named" }))
    }

    @Test
    fun defaultsAreEnglish() {
        val labels = ColorPickerDefaults.labels()
        assertEquals("Increase Hue", labels.increase(labels.hue))
        assertEquals("Decrease Opacity", labels.decrease(labels.alpha))
        assertEquals("#ff2e8b57", labels.describeColor(Color(0xff2e8b57)))
    }
}
