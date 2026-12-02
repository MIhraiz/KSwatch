package io.github.mihraiz.kswatch

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.mihraiz.kswatch.ext.SelectorRadius
import io.github.mihraiz.kswatch.helper.PickerTestTags
import io.github.mihraiz.kswatch.helper.classicCoordsOf
import io.github.mihraiz.kswatch.pickers.ClassicColorPicker
import io.github.mihraiz.kswatch.pickers.RingColorPicker
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Cached draw objects must follow style and density changes. */
@OptIn(ExperimentalTestApi::class)
class PickerInvalidationTest {

    private val seed = Color(0xff2e8b57)

    /** The selector ring is 2 px wide and antialiased, so look at a few pixels around the expected spot. */
    private fun PixelMap.ringHas(x: Float, y: Float, color: Color): Boolean =
        (-2..2).any { dx -> pixelIs(x + dx, y, color) }

    @Test
    fun classicFollowsSelectorColorAndThumbRadius() = runComposeUiTest {
        val state = ColorPickerState(seed)
        var selector by mutableStateOf(Color.Magenta)
        var thumbRadius by mutableStateOf(6.dp)
        setContent {
            MaterialTheme {
                ClassicColorPicker(
                    state = state,
                    style = ColorPickerDefaults.classicStyle(
                        selectorColor = selector,
                        slideBar = ColorPickerDefaults.slideBarStyle(thumbColor = Color.Magenta, thumbRadius = thumbRadius),
                    ),
                )
            }
        }
        waitForIdle()
        val c = classicCoordsOf(seed)
        val r = with(density) { SelectorRadius.toPx() }
        fun selectorProbe(color: Color): Boolean {
            val canvas = onNodeWithTag(PickerTestTags.Canvas).pixels()
            return canvas.ringHas(canvas.width * c.saturation + r, canvas.height * (1f - c.value), color)
        }
        fun thumbProbe(): Boolean {
            val bar = onNodeWithTag(PickerTestTags.HueBar).pixels()
            val h = bar.height.toFloat()
            return bar.pixelIs(h / 2f + (bar.width - h) * c.hue + 8f, h / 2f, Color.Magenta)
        }
        assertTrue(selectorProbe(Color.Magenta))
        assertFalse(thumbProbe())

        selector = Color.Cyan
        thumbRadius = 10.dp
        waitForIdle()
        assertTrue(selectorProbe(Color.Cyan))
        assertFalse(selectorProbe(Color.Magenta))
        assertTrue(thumbProbe())
    }

    @Test
    fun ringFollowsRingWidth() = runComposeUiTest {
        val state = ColorPickerState(Color.Red)
        var ringWidth by mutableStateOf(10.dp)
        setContent {
            MaterialTheme {
                RingColorPicker(state = state, style = ColorPickerDefaults.ringStyle(ringWidth = ringWidth))
            }
        }
        waitForIdle()
        fun topRingAlpha(): Float = onNodeWithTag(PickerTestTags.Canvas).pixels().let { it[it.width / 2, 15].alpha }
        assertEquals(0f, topRingAlpha())
        ringWidth = 20.dp
        waitForIdle()
        assertEquals(1f, topRingAlpha())
    }

    @Test
    fun classicFollowsDensity() = runComposeUiTest {
        val state = ColorPickerState(seed)
        var scale by mutableStateOf(1f)
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(scale)) {
                MaterialTheme {
                    ClassicColorPicker(
                        state = state,
                        style = ColorPickerDefaults.classicStyle(
                            selectorColor = Color.Magenta,
                            slideBar = ColorPickerDefaults.slideBarStyle(thumbColor = Color.Magenta),
                        ),
                    )
                }
            }
        }
        waitForIdle()
        scale = 2f
        waitForIdle()
        val c = classicCoordsOf(seed)
        val r = with(Density(2f)) { SelectorRadius.toPx() }
        val canvas = onNodeWithTag(PickerTestTags.Canvas).pixels()
        assertEquals(400, canvas.width)
        assertTrue(canvas.ringHas(canvas.width * c.saturation + r, canvas.height * (1f - c.value), Color.Magenta))
        assertTrue(onNodeWithTag(PickerTestTags.HueBar).pixels().hasBarThumbAt(c.hue))
    }

    @Test
    fun ringFollowsDensity() = runComposeUiTest {
        val state = ColorPickerState(Color.Red)
        var scale by mutableStateOf(1f)
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(scale)) {
                MaterialTheme { RingColorPicker(state = state) }
            }
        }
        waitForIdle()
        fun topRingAlpha(): Float = onNodeWithTag(PickerTestTags.Canvas).pixels().let { it[it.width / 2, 15].alpha }
        assertEquals(0f, topRingAlpha())          // 10 px ring: y = 15 is outside
        scale = 2f
        waitForIdle()
        assertEquals(1f, topRingAlpha())          // 20 px ring: y = 15 is inside
    }
}
