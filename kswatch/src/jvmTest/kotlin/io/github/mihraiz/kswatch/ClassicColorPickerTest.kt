package io.github.mihraiz.kswatch

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import io.github.mihraiz.kswatch.ext.SelectorRadius
import io.github.mihraiz.kswatch.ext.toHsv
import io.github.mihraiz.kswatch.helper.ClassicCoords
import io.github.mihraiz.kswatch.helper.PickerTestTags
import io.github.mihraiz.kswatch.helper.classicCoordsOf
import io.github.mihraiz.kswatch.helper.toColor
import io.github.mihraiz.kswatch.pickers.ClassicColorPicker
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ClassicColorPickerTest {

    private val seed = Color(0xff2e8b57)

    @Composable
    private fun magentaStyle() = ColorPickerDefaults.classicStyle(
        selectorColor = Color.Magenta,
        slideBar = ColorPickerDefaults.slideBarStyle(thumbColor = Color.Magenta),
    )

    @Test
    fun opensPositionedOnStateColor() = runComposeUiTest {
        val state = ColorPickerState(seed)
        setContent { MaterialTheme { ClassicColorPicker(state = state, style = magentaStyle()) } }
        waitForIdle()
        val c = classicCoordsOf(seed)
        val r = with(density) { SelectorRadius.toPx() }
        val canvas = onNodeWithTag(PickerTestTags.Canvas).pixels()
        canvas.assertPixel(canvas.width * c.saturation + r, canvas.height * (1f - c.value), Color.Magenta)
        assertTrue(onNodeWithTag(PickerTestTags.HueBar).pixels().hasBarThumbAt(c.hue))
        assertTrue(onNodeWithTag(PickerTestTags.AlphaBar).pixels().hasBarThumbAt(1f))
    }

    @Test
    fun externalWriteRepositions() = runComposeUiTest {
        val state = ColorPickerState(seed)
        setContent { MaterialTheme { ClassicColorPicker(state = state, style = magentaStyle()) } }
        waitForIdle()
        val old = classicCoordsOf(seed)
        val next = Color(0x80123456)
        state.color = next
        waitForIdle()
        val c = classicCoordsOf(next)
        val r = with(density) { SelectorRadius.toPx() }
        val canvas = onNodeWithTag(PickerTestTags.Canvas).pixels()
        canvas.assertPixel(canvas.width * c.saturation + r, canvas.height * (1f - c.value), Color.Magenta)
        assertFalse(
            canvas.pixelIs(canvas.width * old.saturation + r, canvas.height * (1f - old.value), Color.Magenta)
        )
        assertTrue(onNodeWithTag(PickerTestTags.HueBar).pixels().hasBarThumbAt(c.hue))
        assertTrue(onNodeWithTag(PickerTestTags.AlphaBar).pixels().hasBarThumbAt(0x80 / 255f))
    }

    @Test
    fun dragSetsColorAndCallbacks() = runComposeUiTest {
        val state = ColorPickerState(seed)
        val changed = mutableListOf<Color>()
        var finished = 0
        setContent {
            MaterialTheme {
                ClassicColorPicker(
                    state = state,
                    onColorChanged = { changed += it },
                    onColorChangeFinished = { finished++ },
                )
            }
        }
        waitForIdle()
        val hue0 = classicCoordsOf(seed).hue
        onNodeWithTag(PickerTestTags.Canvas).performTouchInput {
            dragTo(Offset(40f, 40f), Offset(0.75f * width, 0.25f * height))
        }
        waitForIdle()
        assertColorNear(ClassicCoords(hue0, 0.75f, 0.75f, 1f).toColor(), state.color)
        assertTrue(changed.isNotEmpty())
        assertEquals(state.color, changed.last())
        assertEquals(1, finished)
    }

    @Test
    fun tapPicksWithoutDrag() = runComposeUiTest {
        val state = ColorPickerState(seed)
        var finished = 0
        setContent {
            MaterialTheme { ClassicColorPicker(state = state, onColorChangeFinished = { finished++ }) }
        }
        waitForIdle()
        onNodeWithTag(PickerTestTags.Canvas).performTouchInput { click(Offset(0.5f * width, 0.5f * height)) }
        waitForIdle()
        val hsv = state.color.toHsv()
        assertTrue(abs(hsv.saturation - 0.5f) <= 0.02f, "saturation ${hsv.saturation}")
        assertTrue(abs(hsv.value - 0.5f) <= 0.02f, "value ${hsv.value}")
        onNodeWithTag(PickerTestTags.HueBar).performTouchInput { click(center) }
        waitForIdle()
        assertTrue(abs(state.color.toHsv().hue - 180f) <= 4f, "hue ${state.color.toHsv().hue}")
        assertEquals(2, finished)
    }

    @Test
    fun usesLatestStateAndCallbacks() = runComposeUiTest {
        val first = ColorPickerState(Color.Red)
        val second = ColorPickerState(Color.Blue)
        var useSecond by mutableStateOf(false)
        var label by mutableStateOf("a")
        val changed = mutableListOf<String>()
        val finished = mutableListOf<String>()
        setContent {
            val current = label
            MaterialTheme {
                ClassicColorPicker(
                    state = if (useSecond) second else first,
                    onColorChanged = { changed += current },
                    onColorChangeFinished = { finished += current },
                )
            }
        }
        // Prime both gesture coroutines: the defect only shows after a first gesture.
        onNodeWithTag(PickerTestTags.Canvas).performTouchInput { dragTo(Offset(50f, 50f), Offset(100f, 100f)) }
        onNodeWithTag(PickerTestTags.HueBar).performTouchInput { dragTo(Offset(40f, 5f), Offset(90f, 5f)) }
        waitForIdle()
        val firstAfterPriming = first.color
        changed.clear(); finished.clear()

        useSecond = true; label = "b"
        waitForIdle()
        onNodeWithTag(PickerTestTags.Canvas).performTouchInput { dragTo(Offset(50f, 50f), Offset(150f, 120f)) }
        onNodeWithTag(PickerTestTags.HueBar).performTouchInput { dragTo(Offset(40f, 5f), Offset(150f, 5f)) }
        waitForIdle()

        assertEquals(firstAfterPriming, first.color)
        assertNotEquals(Color.Blue, second.color)
        assertEquals(setOf("b"), changed.toSet())
        assertEquals(listOf("b", "b"), finished)
    }

    @Test
    fun dragToBlackKeepsHue() = runComposeUiTest {
        val state = ColorPickerState(seed)
        setContent { MaterialTheme { ClassicColorPicker(state = state, style = magentaStyle()) } }
        waitForIdle()
        val hue0 = classicCoordsOf(seed).hue
        onNodeWithTag(PickerTestTags.Canvas).performTouchInput {
            dragTo(Offset(40f, 40f), Offset(0.5f * width, height.toFloat()))
        }
        waitForIdle()
        assertEquals(Color.Black, state.color)
        assertTrue(onNodeWithTag(PickerTestTags.HueBar).pixels().hasBarThumbAt(hue0))
        onNodeWithTag(PickerTestTags.Canvas).performTouchInput {
            dragTo(Offset(0.5f * width, height - 40f), Offset(0.75f * width, 0.25f * height))
        }
        waitForIdle()
        val hue = state.color.toHsv().hue
        assertTrue(abs(hue - hue0 * 360f) <= 3f, "hue $hue")
    }

    @Test
    fun barAtFullProgressStays() = runComposeUiTest {
        val state = ColorPickerState(Color.Red)
        setContent { MaterialTheme { ClassicColorPicker(state = state, style = magentaStyle()) } }
        waitForIdle()
        onNodeWithTag(PickerTestTags.HueBar).performTouchInput {
            dragTo(Offset(width / 2f, height / 2f), Offset(width.toFloat(), height / 2f))
        }
        waitForIdle()
        assertColorNear(Color.Red, state.color)
        val bar = onNodeWithTag(PickerTestTags.HueBar).pixels()
        val h = bar.height.toFloat()
        assertTrue(bar.pixelIs(bar.width - h / 2f, h / 2f, Color.Magenta))
        assertFalse(bar.pixelIs(h / 2f, h / 2f, Color.Magenta))
    }

    @Test
    fun finishedFiresWhenDragIsTakenOver() = runComposeUiTest {
        var steal = false
        var finished = 0
        setContent {
            MaterialTheme {
                Box(
                    Modifier.testTag("host").pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                if (steal) event.changes.forEach { it.consume() }
                            }
                        }
                    }
                ) { ClassicColorPicker(onColorChangeFinished = { finished++ }) }
            }
        }
        onNodeWithTag("host").performTouchInput { down(Offset(50f, 50f)); repeat(4) { moveBy(Offset(15f, 15f)) } }
        waitForIdle()
        steal = true
        onNodeWithTag("host").performTouchInput { moveBy(Offset(15f, 15f)); moveBy(Offset(15f, 15f)) }
        waitForIdle()
        assertEquals(1, finished, "finished must fire when the drag is taken over, before the pointer lifts")
        onNodeWithTag("host").performTouchInput { up() }
        waitForIdle()
        assertEquals(1, finished)
    }

    @Test
    fun rootWidthIsPickerSize() = runComposeUiTest {
        setContent { MaterialTheme { ClassicColorPicker(modifier = Modifier.testTag("root")) } }
        waitForIdle()
        assertEquals(200.dp, onNodeWithTag("root").getUnclippedBoundsInRoot().width)
    }
}
