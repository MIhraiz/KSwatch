package io.github.mihraiz.kswatch

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.mihraiz.kswatch.ext.SelectorRadius
import io.github.mihraiz.kswatch.ext.toHsv
import io.github.mihraiz.kswatch.helper.PickerTestTags
import io.github.mihraiz.kswatch.helper.pointOnCircle
import io.github.mihraiz.kswatch.helper.ringCoordsOf
import io.github.mihraiz.kswatch.pickers.RingColorPicker
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class RingColorPickerTest {

    @Composable
    private fun magentaStyle() = ColorPickerDefaults.ringStyle(
        selectorColor = Color.Magenta,
        slideBar = ColorPickerDefaults.slideBarStyle(thumbColor = Color.Magenta),
    )

    private fun PixelMap.selectorIsAt(hue: Float, ringWidthPx: Float, selectorRadius: Float): Boolean {
        val center = Offset(width / 2f, height / 2f)
        val at = pointOnCircle(center, width / 2f - ringWidthPx / 2f, hue) + Offset(selectorRadius, 0f)
        return pixelIs(at.x, at.y, Color.Magenta)
    }

    @Test
    fun selectorSitsOnRingAtHueAngle() = runComposeUiTest {
        val seed = Color(0xff9370db)
        val state = ColorPickerState(seed)
        setContent { MaterialTheme { RingColorPicker(state = state, style = magentaStyle()) } }
        waitForIdle()
        val c = ringCoordsOf(seed)
        val r = with(density) { SelectorRadius.toPx() }
        val ringWidth = with(density) { 10.dp.toPx() }
        val canvas = onNodeWithTag(PickerTestTags.Canvas).pixels()
        assertTrue(canvas.selectorIsAt(c.hue, ringWidth, r))
        canvas.assertPixel(canvas.width / 2f, canvas.height / 2f, seed)
    }

    @Test
    fun barsSeedToSaturationValueAlpha() = runComposeUiTest {
        val seed = Color(0x809370db)
        val state = ColorPickerState(seed)
        setContent { MaterialTheme { RingColorPicker(state = state, style = magentaStyle()) } }
        waitForIdle()
        val c = ringCoordsOf(seed)
        assertTrue(onNodeWithTag(PickerTestTags.LightnessBar).pixels().hasBarThumbAt(c.lightness))
        assertTrue(onNodeWithTag(PickerTestTags.DarknessBar).pixels().hasBarThumbAt(c.darkness))
        assertTrue(onNodeWithTag(PickerTestTags.AlphaBar).pixels().hasBarThumbAt(c.alpha))
    }

    @Test
    fun ringDragChangesOnlyHue() = runComposeUiTest {
        val seed = Color(0xff9370db)
        val state = ColorPickerState(seed)
        setContent { MaterialTheme { RingColorPicker(state = state) } }
        waitForIdle()
        onNodeWithTag(PickerTestTags.Canvas).performTouchInput {
            dragTo(center + Offset(95f, 0f), center + Offset(0f, 95f))
        }
        waitForIdle()
        val hsv = state.color.toHsv()
        val old = seed.toHsv()
        assertTrue(abs(hsv.hue - 90f) <= 3f, "hue ${hsv.hue}")
        assertTrue(abs(hsv.saturation - old.saturation) <= 0.02f, "saturation ${hsv.saturation}")
        assertTrue(abs(hsv.value - old.value) <= 0.02f, "value ${hsv.value}")
    }

    @Test
    fun externalWriteRepositions() = runComposeUiTest {
        val state = ColorPickerState(Color(0xff9370db))
        setContent { MaterialTheme { RingColorPicker(state = state, style = magentaStyle()) } }
        waitForIdle()
        val old = ringCoordsOf(state.color)
        val next = Color(0x80123456)
        state.color = next
        waitForIdle()
        val c = ringCoordsOf(next)
        val r = with(density) { SelectorRadius.toPx() }
        val ringWidth = with(density) { 10.dp.toPx() }
        val canvas = onNodeWithTag(PickerTestTags.Canvas).pixels()
        assertTrue(canvas.selectorIsAt(c.hue, ringWidth, r))
        assertFalse(canvas.selectorIsAt(old.hue, ringWidth, r))
        assertTrue(onNodeWithTag(PickerTestTags.LightnessBar).pixels().hasBarThumbAt(c.lightness))
        assertTrue(onNodeWithTag(PickerTestTags.DarknessBar).pixels().hasBarThumbAt(c.darkness))
        assertTrue(onNodeWithTag(PickerTestTags.AlphaBar).pixels().hasBarThumbAt(c.alpha))
    }

    @Test
    fun hidesBarsWhenToggledOff() = runComposeUiTest {
        setContent {
            MaterialTheme {
                RingColorPicker(showLightnessBar = false, showDarknessBar = false, showAlphaBar = false)
            }
        }
        waitForIdle()
        onNodeWithTag(PickerTestTags.LightnessBar).assertDoesNotExist()
        onNodeWithTag(PickerTestTags.DarknessBar).assertDoesNotExist()
        onNodeWithTag(PickerTestTags.AlphaBar).assertDoesNotExist()
    }
}
