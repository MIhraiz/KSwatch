package io.github.mihraiz.kswatch

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.TextFieldColors
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * E5 (option B): every public style class is a plain immutable class with a hand-written `copy`.
 * A property left out of `equals` or `copy` makes one of these tests fail.
 */
class StyleClassesTest {

    private val slideBar = SlideBarStyle(
        thumbColor = Color.White, thumbRadius = 6.dp, height = 22.dp, shape = CircleShape,
        borderColor = Color.Gray, borderWidth = 1.dp,
    )
    private val swatchRow = SwatchRowStyle(
        size = 32.dp, shape = CircleShape, spacing = 2.dp, borderColor = Color.Gray, borderWidth = 1.dp,
        labelTextStyle = TextStyle(fontSize = 12.sp),
    )
    private val hexText = TextStyle(fontSize = 14.sp)
    private val otherSlideBar = slideBar.copy(height = 30.dp)
    private val otherSwatchRow = swatchRow.copy(size = 40.dp)
    private val otherText = TextStyle(fontSize = 20.sp)
    private val hexField = HexFieldStyle(shape = CircleShape, colors = textFieldColors(Color.Gray))
    private val otherHexField = hexField.copy(colors = textFieldColors(Color.Blue))

    /** One style class: a base, its getters, and one copy per getter with only that property changed. */
    private class Case<T : Any>(
        val name: String,
        val base: T,
        val rebuild: () -> T,
        val getters: List<(T) -> Any?>,
        val variants: List<T>,
    )

    private val cases: List<Case<out Any>> = listOf(
        Case(
            "SlideBarStyle", slideBar, { slideBar.copy() },
            listOf<(SlideBarStyle) -> Any?>(
                { it.thumbColor }, { it.thumbRadius }, { it.height }, { it.shape }, { it.borderColor },
                { it.borderWidth },
            ),
            listOf(
                slideBar.copy(thumbColor = Color.Red), slideBar.copy(thumbRadius = 9.dp),
                slideBar.copy(height = 30.dp), slideBar.copy(shape = RoundedCornerShape(2.dp)),
                slideBar.copy(borderColor = Color.Blue), slideBar.copy(borderWidth = 3.dp),
            ),
        ),
        Case(
            "SwatchRowStyle", swatchRow, { swatchRow.copy() },
            listOf<(SwatchRowStyle) -> Any?>(
                { it.size }, { it.shape }, { it.spacing }, { it.borderColor }, { it.borderWidth },
                { it.labelTextStyle },
            ),
            listOf(
                swatchRow.copy(size = 40.dp), swatchRow.copy(shape = RoundedCornerShape(2.dp)),
                swatchRow.copy(spacing = 5.dp), swatchRow.copy(borderColor = Color.Blue),
                swatchRow.copy(borderWidth = 3.dp), swatchRow.copy(labelTextStyle = otherText),
            ),
        ),
        Case(
            "HexFieldStyle", hexField, { hexField.copy(colors = textFieldColors(Color.Gray)) },
            listOf<(HexFieldStyle) -> Any?>({ it.shape }, { it.colors }),
            listOf(hexField.copy(shape = RoundedCornerShape(2.dp)), otherHexField),
        ),
        classic(),
        circle(),
        ring(),
        simpleRing(),
    )

    private fun classic(): Case<ClassicColorPickerStyle> {
        val base = ClassicColorPickerStyle(
            pickerSize = 200.dp, pickerShape = CircleShape, selectorColor = Color.White,
            slideBar = slideBar, swatchRow = swatchRow, hexTextStyle = hexText, hexField = hexField,
        )
        return Case(
            "ClassicColorPickerStyle", base, { base.copy() },
            listOf<(ClassicColorPickerStyle) -> Any?>(
                { it.pickerSize }, { it.pickerShape }, { it.selectorColor }, { it.slideBar },
                { it.swatchRow }, { it.hexTextStyle }, { it.hexField },
            ),
            listOf(
                base.copy(pickerSize = 240.dp), base.copy(pickerShape = RoundedCornerShape(2.dp)),
                base.copy(selectorColor = Color.Red), base.copy(slideBar = otherSlideBar),
                base.copy(swatchRow = otherSwatchRow), base.copy(hexTextStyle = otherText),
                base.copy(hexField = otherHexField),
            ),
        )
    }

    private fun circle(): Case<CircleColorPickerStyle> {
        val base = CircleColorPickerStyle(
            pickerSize = 200.dp, selectorColor = Color.White, slideBar = slideBar, swatchRow = swatchRow,
            hexTextStyle = hexText, hexField = hexField,
        )
        return Case(
            "CircleColorPickerStyle", base, { base.copy() },
            listOf<(CircleColorPickerStyle) -> Any?>(
                { it.pickerSize }, { it.selectorColor }, { it.slideBar }, { it.swatchRow }, { it.hexTextStyle }, { it.hexField },
            ),
            listOf(
                base.copy(pickerSize = 240.dp), base.copy(selectorColor = Color.Red),
                base.copy(slideBar = otherSlideBar), base.copy(swatchRow = otherSwatchRow),
                base.copy(hexTextStyle = otherText),
                base.copy(hexField = otherHexField),
            ),
        )
    }

    private fun ring(): Case<RingColorPickerStyle> {
        val base = RingColorPickerStyle(
            pickerSize = 200.dp, ringWidth = 20.dp, previewRadius = 40.dp, selectorColor = Color.White,
            slideBar = slideBar, swatchRow = swatchRow, hexTextStyle = hexText, hexField = hexField,
        )
        return Case(
            "RingColorPickerStyle", base, { base.copy() },
            listOf<(RingColorPickerStyle) -> Any?>(
                { it.pickerSize }, { it.ringWidth }, { it.previewRadius }, { it.selectorColor },
                { it.slideBar }, { it.swatchRow }, { it.hexTextStyle }, { it.hexField },
            ),
            listOf(
                base.copy(pickerSize = 240.dp), base.copy(ringWidth = 30.dp), base.copy(previewRadius = 50.dp),
                base.copy(selectorColor = Color.Red), base.copy(slideBar = otherSlideBar),
                base.copy(swatchRow = otherSwatchRow), base.copy(hexTextStyle = otherText),
                base.copy(hexField = otherHexField),
            ),
        )
    }

    private fun simpleRing(): Case<SimpleRingColorPickerStyle> {
        val base = SimpleRingColorPickerStyle(
            pickerSize = 200.dp, colorWidth = 20.dp, swatchRow = swatchRow, hexTextStyle = hexText, hexField = hexField,
        )
        return Case(
            "SimpleRingColorPickerStyle", base, { base.copy() },
            listOf<(SimpleRingColorPickerStyle) -> Any?>(
                { it.pickerSize }, { it.colorWidth }, { it.swatchRow }, { it.hexTextStyle }, { it.hexField },
            ),
            listOf(
                base.copy(pickerSize = 240.dp), base.copy(colorWidth = 30.dp),
                base.copy(swatchRow = otherSwatchRow), base.copy(hexTextStyle = otherText),
                base.copy(hexField = otherHexField),
            ),
        )
    }

    /** Fails if a property is left out of `equals`: a style change would then not redraw. */
    @Test
    fun equalsAndHashCodeCoverEveryProperty() {
        for (case in cases) checkEquality(case)
    }

    private fun <T : Any> checkEquality(case: Case<T>) {
        assertEquals(case.getters.size, case.variants.size, "${case.name}: one variant per property")
        val twin = case.rebuild()
        assertEquals(case.base, twin, case.name)
        assertEquals(case.base.hashCode(), twin.hashCode(), "${case.name} hashCode")
        for ((i, variant) in case.variants.withIndex()) {
            assertNotEquals(case.base, variant, "${case.name}: property #$i is not part of equals")
            assertNotEquals(variant, case.base, "${case.name}: property #$i is not part of equals")
        }
    }

    /** Fails on a swapped or forgotten argument in a hand-written `copy`. */
    @Test
    fun copyChangesOnlyTheNamedProperty() {
        for (case in cases) checkCopy(case)
    }

    private fun <T : Any> checkCopy(case: Case<T>) {
        for ((i, variant) in case.variants.withIndex()) {
            for ((j, getter) in case.getters.withIndex()) {
                if (i == j) {
                    assertNotEquals(getter(case.base), getter(variant), "${case.name}: copy ignored property #$i")
                } else {
                    assertEquals(getter(case.base), getter(variant), "${case.name}: copy #$i changed property #$j")
                }
            }
        }
    }

    @Test
    fun toStringNamesTheClass() {
        for (case in cases) {
            val text = case.base.toString()
            assertTrue(text.startsWith("${case.name}("), text)
            assertTrue(text.endsWith(")"), text)
        }
        assertTrue(slideBar.toString().contains("height=22"), slideBar.toString())
    }
}

/** Every color set to [color]; the factories of Material need a composition. */
private fun textFieldColors(color: Color) = TextFieldColors(
    focusedTextColor = color,
    unfocusedTextColor = color,
    disabledTextColor = color,
    errorTextColor = color,
    focusedContainerColor = color,
    unfocusedContainerColor = color,
    disabledContainerColor = color,
    errorContainerColor = color,
    cursorColor = color,
    errorCursorColor = color,
    textSelectionColors = TextSelectionColors(color, color),
    focusedIndicatorColor = color,
    unfocusedIndicatorColor = color,
    disabledIndicatorColor = color,
    errorIndicatorColor = color,
    focusedLeadingIconColor = color,
    unfocusedLeadingIconColor = color,
    disabledLeadingIconColor = color,
    errorLeadingIconColor = color,
    focusedTrailingIconColor = color,
    unfocusedTrailingIconColor = color,
    disabledTrailingIconColor = color,
    errorTrailingIconColor = color,
    focusedLabelColor = color,
    unfocusedLabelColor = color,
    disabledLabelColor = color,
    errorLabelColor = color,
    focusedPlaceholderColor = color,
    unfocusedPlaceholderColor = color,
    disabledPlaceholderColor = color,
    errorPlaceholderColor = color,
    focusedSupportingTextColor = color,
    unfocusedSupportingTextColor = color,
    disabledSupportingTextColor = color,
    errorSupportingTextColor = color,
    focusedPrefixColor = color,
    unfocusedPrefixColor = color,
    disabledPrefixColor = color,
    errorPrefixColor = color,
    focusedSuffixColor = color,
    unfocusedSuffixColor = color,
    disabledSuffixColor = color,
    errorSuffixColor = color,
)
