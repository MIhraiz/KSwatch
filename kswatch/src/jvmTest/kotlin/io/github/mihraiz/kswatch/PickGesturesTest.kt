package io.github.mihraiz.kswatch

import androidx.compose.material3.MaterialTheme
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
import io.github.mihraiz.kswatch.ext.toHsv
import io.github.mihraiz.kswatch.helper.ClassicCoords
import io.github.mihraiz.kswatch.helper.PickerTestTags
import io.github.mihraiz.kswatch.helper.classicCoordsOf
import io.github.mihraiz.kswatch.helper.toColor
import io.github.mihraiz.kswatch.pickers.ClassicColorPicker
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Press-to-pick and follow-from-the-first-move behaviour of the shared picking gesture. */
@OptIn(ExperimentalTestApi::class)
class PickGesturesTest {

    private val seed = Color(0xff2e8b57)
    private val hue0 = classicCoordsOf(seed).hue

    @Test
    fun pressPicksImmediately() = runComposeUiTest {
        val state = ColorPickerState(seed)
        var finished = 0
        setContent {
            MaterialTheme { ClassicColorPicker(state = state, onColorChangeFinished = { finished++ }) }
        }
        waitForIdle()
        onNodeWithTag(PickerTestTags.Canvas).performTouchInput { down(Offset(150f, 50f)) }
        waitForIdle()
        assertColorNear(ClassicCoords(hue0, 0.75f, 0.75f, 1f).toColor(), state.color)
        assertEquals(0, finished)
        onNodeWithTag(PickerTestTags.Canvas).performTouchInput { up() }
        waitForIdle()
        assertEquals(1, finished)
    }

    @Test
    fun smallMoveIsFollowed() = runComposeUiTest {
        val state = ColorPickerState(seed)
        setContent { MaterialTheme { ClassicColorPicker(state = state) } }
        waitForIdle()
        onNodeWithTag(PickerTestTags.Canvas).performTouchInput {
            down(Offset(100f, 100f))
            moveBy(Offset(6f, 0f))
        }
        waitForIdle()
        val saturation = state.color.toHsv().saturation
        assertTrue(abs(saturation - 0.53f) <= 0.01f, "saturation $saturation")
        onNodeWithTag(PickerTestTags.Canvas).performTouchInput { up() }
    }

    @Test
    fun barPressPicksImmediately() = runComposeUiTest {
        val state = ColorPickerState(seed)
        var finished = 0
        setContent {
            MaterialTheme { ClassicColorPicker(state = state, onColorChangeFinished = { finished++ }) }
        }
        waitForIdle()
        onNodeWithTag(PickerTestTags.HueBar).performTouchInput { down(center) }
        waitForIdle()
        val hue = state.color.toHsv().hue
        assertTrue(abs(hue - 180f) <= 4f, "hue $hue")
        assertEquals(0, finished)
        onNodeWithTag(PickerTestTags.HueBar).performTouchInput { up() }
        waitForIdle()
        assertEquals(1, finished)
    }

    /**
     * Characterization: passes before E2. Guards against calling the finished callback both on the
     * loop exit and in the `finally` block.
     */
    @Test
    fun finishedOncePerGesture() = runComposeUiTest {
        var finished = 0
        setContent { MaterialTheme { ClassicColorPicker(onColorChangeFinished = { finished++ }) } }
        waitForIdle()
        onNodeWithTag(PickerTestTags.Canvas).performTouchInput {
            down(Offset(50f, 50f))
            repeat(3) { moveBy(Offset(20f, 20f)) }
            up()
        }
        waitForIdle()
        assertEquals(1, finished)
        onNodeWithTag(PickerTestTags.Canvas).performTouchInput { click(Offset(100f, 100f)) }
        waitForIdle()
        assertEquals(2, finished)
    }

    @Test
    fun finishedWhenRemovedMidGesture() = runComposeUiTest {
        var visible by mutableStateOf(true)
        var finished = 0
        setContent {
            MaterialTheme { if (visible) ClassicColorPicker(onColorChangeFinished = { finished++ }) }
        }
        waitForIdle()
        onNodeWithTag(PickerTestTags.Canvas).performTouchInput { down(Offset(100f, 100f)) }
        waitForIdle()
        visible = false
        waitForIdle()
        assertEquals(1, finished)
    }

    @Test
    fun secondPointerIsIgnored() = runComposeUiTest {
        val state = ColorPickerState(seed)
        setContent { MaterialTheme { ClassicColorPicker(state = state) } }
        waitForIdle()
        onNodeWithTag(PickerTestTags.Canvas).performTouchInput {
            down(0, Offset(50f, 50f))
            down(1, Offset(150f, 150f))
            moveBy(1, Offset(20f, 20f))
        }
        waitForIdle()
        assertColorNear(ClassicCoords(hue0, 0.25f, 0.75f, 1f).toColor(), state.color)
        onNodeWithTag(PickerTestTags.Canvas).performTouchInput { up(1); up(0) }
    }
}
