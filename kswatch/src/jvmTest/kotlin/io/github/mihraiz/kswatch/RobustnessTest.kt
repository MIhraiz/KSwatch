package io.github.mihraiz.kswatch

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.mihraiz.kswatch.ext.checkerboardPath
import io.github.mihraiz.kswatch.ext.transparentBackground
import io.github.mihraiz.kswatch.helper.PickerTestTags
import io.github.mihraiz.kswatch.pickers.ClassicColorPicker
import io.github.mihraiz.kswatch.pickers.RingColorPicker
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class RobustnessTest {

    @Test
    fun zeroSizeCheckerboardDoesNotCrash() = runComposeUiTest {
        setContent { Box(Modifier.size(0.dp).transparentBackground()) }
        waitForIdle()
    }

    @Test
    fun zeroSizeSwatchDoesNotCrash() = runComposeUiTest {
        setContent {
            MaterialTheme {
                ClassicColorPicker(
                    palette = listOf(Color.Red),
                    style = ColorPickerDefaults.classicStyle(
                        swatchRow = ColorPickerDefaults.swatchRowStyle(size = 0.dp),
                    ),
                )
            }
        }
        waitForIdle()
    }

    /** Characterization: a non-positive box count draws a plain white background. */
    @Test
    fun nonPositiveBoxCountDrawsWhite() = runComposeUiTest {
        setContent {
            Box(Modifier.size(16.dp).transparentBackground(0).testTag("zero"))
            Box(Modifier.size(16.dp).transparentBackground(-1).testTag("negative"))
        }
        waitForIdle()
        onNodeWithTag("zero").pixels().assertPixel(2f, 2f, Color.White)
        onNodeWithTag("negative").pixels().assertPixel(2f, 2f, Color.White)
    }

    @Test
    fun checkerboardColumnsAreCapped() {
        val right = checkerboardPath(Size(100000f, 1f), 10).getBounds().right
        assertTrue(right <= 512 * 0.1f + 0.001f, "bounds right was $right")
    }

    @Test
    fun smallRingKeepsTheRingVisible() = runComposeUiTest {
        val seed = Color(0xff2e8b57)
        setContent {
            MaterialTheme {
                RingColorPicker(
                    state = ColorPickerState(seed),
                    showLightnessBar = false, showDarknessBar = false, showAlphaBar = false,
                    showPreview = false,
                    style = ColorPickerDefaults.ringStyle(pickerSize = 120.dp),
                )
            }
        }
        waitForIdle()
        val canvas = onNodeWithTag(PickerTestTags.Canvas).pixels()
        val d = with(density) { 1.dp.toPx() }
        assertFalse(canvas.pixelIs(60 * d, 5 * d, seed), "ring at 12 o'clock hidden by preview")
        assertFalse(canvas.pixelIs(5 * d, 60 * d, seed), "ring at 9 o'clock hidden by preview")
        assertTrue(canvas.pixelIs(60 * d, 60 * d, seed), "preview missing at the center")
    }

    /** Characterization: a preview radius that fits is not clamped. */
    @Test
    fun defaultPreviewRadiusIsUnchanged() = runComposeUiTest {
        val seed = Color(0xff2e8b57)
        setContent {
            MaterialTheme {
                RingColorPicker(
                    state = ColorPickerState(seed),
                    showLightnessBar = false, showDarknessBar = false, showAlphaBar = false,
                    showPreview = false,
                )
            }
        }
        waitForIdle()
        val canvas = onNodeWithTag(PickerTestTags.Canvas).pixels()
        val d = with(density) { 1.dp.toPx() }
        assertTrue(canvas.pixelIs((100 + 78) * d, 100 * d, seed), "inside the default preview")
        assertFalse(canvas.pixelIs((100 + 83) * d, 100 * d, seed), "outside the default preview")
    }

    @Test
    fun thumbLargerThanBarIsNotClipped() = runComposeUiTest {
        setContent {
            MaterialTheme {
                ClassicColorPicker(
                    modifier = Modifier.testTag("root"),
                    state = ColorPickerState(Color.Red),
                    style = ColorPickerDefaults.classicStyle(
                        slideBar = ColorPickerDefaults.slideBarStyle(
                            height = 8.dp, thumbRadius = 10.dp, thumbColor = Color.Magenta,
                        ),
                    ),
                )
            }
        }
        waitForIdle()
        val bounds = onNodeWithTag(PickerTestTags.AlphaBar).getUnclippedBoundsInRoot()
        val root = onNodeWithTag("root").pixels()
        val x = with(density) { (bounds.right - 4.dp).toPx() }
        val y = with(density) { bounds.top.toPx() } - 2f
        assertTrue(root.pixelIs(x, y, Color.Magenta), "thumb clipped above the bar at ($x, $y)")
    }
}
