package io.github.mihraiz.kswatch

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.mihraiz.kswatch.ext.SelectorRadius
import io.github.mihraiz.kswatch.helper.CircleCoords
import io.github.mihraiz.kswatch.helper.PickerTestTags
import io.github.mihraiz.kswatch.helper.circleCoordsOf
import io.github.mihraiz.kswatch.helper.pointOnCircle
import io.github.mihraiz.kswatch.helper.toColor
import io.github.mihraiz.kswatch.pickers.CircleColorPicker
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class CircleColorPickerTest {

    private val seed = Color(0xff2e8b57)

    @Composable
    private fun magentaStyle() = ColorPickerDefaults.circleStyle(
        selectorColor = Color.Magenta,
        slideBar = ColorPickerDefaults.slideBarStyle(thumbColor = Color.Magenta),
    )

    private fun androidx.compose.ui.graphics.PixelMap.selectorIsAt(c: CircleCoords, selectorRadius: Float): Boolean {
        val center = Offset(width / 2f, height / 2f)
        val at = pointOnCircle(center, (1f - c.radiusProgress) * (width / 2f), c.hue) + Offset(selectorRadius, 0f)
        return pixelIs(at.x, at.y, Color.Magenta)
    }

    private fun opensPositioned(lightCenter: Boolean) = runComposeUiTest {
        val state = ColorPickerState(seed)
        setContent {
            MaterialTheme { CircleColorPicker(state = state, lightCenter = lightCenter, style = magentaStyle()) }
        }
        waitForIdle()
        val c = circleCoordsOf(seed, lightCenter)
        val r = with(density) { SelectorRadius.toPx() }
        assertTrue(onNodeWithTag(PickerTestTags.Canvas).pixels().selectorIsAt(c, r))
        assertTrue(onNodeWithTag(PickerTestTags.BrightnessBar).pixels().hasBarThumbAt(c.bar))
        assertTrue(onNodeWithTag(PickerTestTags.AlphaBar).pixels().hasBarThumbAt(1f))
    }

    @Test
    fun opensPositionedLightCenter() = opensPositioned(true)

    @Test
    fun opensPositionedDarkCenter() = opensPositioned(false)

    private fun externalWriteRepositions(lightCenter: Boolean) = runComposeUiTest {
        val state = ColorPickerState(seed)
        setContent {
            MaterialTheme { CircleColorPicker(state = state, lightCenter = lightCenter, style = magentaStyle()) }
        }
        waitForIdle()
        val old = circleCoordsOf(seed, lightCenter)
        val next = Color(0x80123456)
        state.color = next
        waitForIdle()
        val c = circleCoordsOf(next, lightCenter)
        val r = with(density) { SelectorRadius.toPx() }
        val canvas = onNodeWithTag(PickerTestTags.Canvas).pixels()
        assertTrue(canvas.selectorIsAt(c, r))
        assertFalse(canvas.selectorIsAt(old, r))
        assertTrue(onNodeWithTag(PickerTestTags.BrightnessBar).pixels().hasBarThumbAt(c.bar))
        assertTrue(onNodeWithTag(PickerTestTags.AlphaBar).pixels().hasBarThumbAt(0x80 / 255f))
    }

    @Test
    fun externalWriteRepositionsLightCenter() = externalWriteRepositions(true)

    @Test
    fun externalWriteRepositionsDarkCenter() = externalWriteRepositions(false)

    @Test
    fun dragSetsColor() = runComposeUiTest {
        val state = ColorPickerState(seed)
        setContent { MaterialTheme { CircleColorPicker(state = state) } }
        waitForIdle()
        val bar = circleCoordsOf(seed, true).bar
        onNodeWithTag(PickerTestTags.Canvas).performTouchInput {
            dragTo(center + Offset(0f, -60f), center + Offset(0.5f * (width / 2f), 0f))
        }
        waitForIdle()
        assertColorNear(CircleCoords(0f, 0.5f, bar, 1f).toColor(true), state.color)
    }

    @Test
    fun togglingLightCenterKeepsColor() = runComposeUiTest {
        val state = ColorPickerState(seed)
        var lightCenter by mutableStateOf(true)
        setContent {
            MaterialTheme { CircleColorPicker(state = state, lightCenter = lightCenter, style = magentaStyle()) }
        }
        waitForIdle()
        lightCenter = false
        waitForIdle()
        assertEquals(seed, state.color)
        val c = circleCoordsOf(seed, false)
        val r = with(density) { SelectorRadius.toPx() }
        assertTrue(onNodeWithTag(PickerTestTags.Canvas).pixels().selectorIsAt(c, r))
        onNodeWithTag(PickerTestTags.BrightnessBar).performTouchInput {
            click(Offset(height / 2f + (width - height) * c.bar, height / 2f))
        }
        waitForIdle()
        assertColorNear(seed, state.color, tolerance = 3)
    }

    @Test
    fun usesLatestCallbacks() = runComposeUiTest {
        val state = ColorPickerState(Color.Red)
        var label by mutableStateOf("a")
        val changed = mutableListOf<String>()
        val finished = mutableListOf<String>()
        setContent {
            val current = label
            MaterialTheme {
                CircleColorPicker(
                    state = state,
                    onColorChanged = { changed += current },
                    onColorChangeFinished = { finished += current },
                )
            }
        }
        // Prime the gesture coroutines: the defect only shows after a first gesture.
        onNodeWithTag(PickerTestTags.Canvas).performTouchInput { dragTo(Offset(100f, 40f), Offset(120f, 100f)) }
        onNodeWithTag(PickerTestTags.BrightnessBar).performTouchInput { dragTo(Offset(40f, 5f), Offset(90f, 5f)) }
        waitForIdle()
        changed.clear(); finished.clear()

        label = "b"
        waitForIdle()
        onNodeWithTag(PickerTestTags.Canvas).performTouchInput { dragTo(Offset(100f, 40f), Offset(60f, 120f)) }
        onNodeWithTag(PickerTestTags.BrightnessBar).performTouchInput { dragTo(Offset(40f, 5f), Offset(150f, 5f)) }
        waitForIdle()

        assertEquals(setOf("b"), changed.toSet())
        assertEquals(listOf("b", "b"), finished)
    }
}
