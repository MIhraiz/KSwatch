package io.github.mihraiz.kswatch

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import io.github.mihraiz.kswatch.ext.SelectorOutlineWidth
import io.github.mihraiz.kswatch.ext.SelectorRadius
import io.github.mihraiz.kswatch.ext.SelectorRingWidth
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ColorPickerDefaultsTest {

    @Test
    fun defaultDimensionsAreOnTheTwoGrid() = runComposeUiTest {
        val dimensions = mutableMapOf<String, Dp>()
        setContent {
            MaterialTheme {
                fun slideBar(prefix: String, style: SlideBarStyle) {
                    dimensions["$prefix.thumbRadius"] = style.thumbRadius
                    dimensions["$prefix.height"] = style.height
                    dimensions["$prefix.borderWidth"] = style.borderWidth
                }

                fun swatchRow(prefix: String, style: SwatchRowStyle) {
                    dimensions["$prefix.size"] = style.size
                    dimensions["$prefix.spacing"] = style.spacing
                    dimensions["$prefix.borderWidth"] = style.borderWidth
                }

                val classic = ColorPickerDefaults.classicStyle()
                dimensions["classic.pickerSize"] = classic.pickerSize
                slideBar("classic.slideBar", classic.slideBar)
                swatchRow("classic.swatchRow", classic.swatchRow)
                val circle = ColorPickerDefaults.circleStyle()
                dimensions["circle.pickerSize"] = circle.pickerSize
                slideBar("circle.slideBar", circle.slideBar)
                val ring = ColorPickerDefaults.ringStyle()
                dimensions["ring.pickerSize"] = ring.pickerSize
                dimensions["ring.ringWidth"] = ring.ringWidth
                dimensions["ring.previewRadius"] = ring.previewRadius
                slideBar("ring.slideBar", ring.slideBar)
                val simpleRing = ColorPickerDefaults.simpleRingStyle()
                dimensions["simpleRing.pickerSize"] = simpleRing.pickerSize
                dimensions["simpleRing.colorWidth"] = simpleRing.colorWidth
                swatchRow("simpleRing.swatchRow", simpleRing.swatchRow)
            }
        }
        waitForIdle()
        dimensions["selector.radius"] = SelectorRadius
        dimensions["selector.ring"] = SelectorRingWidth
        dimensions["selector.outline"] = SelectorOutlineWidth
        assertTrue(dimensions.size > 20)
        for ((name, dp) in dimensions) {
            assertTrue(dp.value == 1f || dp.value % 2f == 0f, "$name is $dp")
        }
    }

    private class Captured(val slideBarBorder: Color, val swatchBorder: Color, val label: TextStyle, val expectedLabel: TextStyle)

    private fun capture(scheme: ColorScheme): Captured {
        var captured: Captured? = null
        runComposeUiTest {
            setContent {
                MaterialTheme(colorScheme = scheme) {
                    captured = Captured(
                        ColorPickerDefaults.slideBarStyle().borderColor,
                        ColorPickerDefaults.swatchRowStyle().borderColor,
                        ColorPickerDefaults.swatchRowStyle().labelTextStyle,
                        MaterialTheme.typography.labelMedium,
                    )
                }
            }
            waitForIdle()
        }
        return captured!!
    }

    @Test
    fun defaultsFollowMaterialTheme() {
        for (scheme in listOf(darkColorScheme(), lightColorScheme())) {
            val c = capture(scheme)
            assertEquals(scheme.outlineVariant, c.slideBarBorder)
            assertEquals(scheme.outlineVariant, c.swatchBorder)
            assertEquals(c.expectedLabel, c.label)
        }
    }
}
