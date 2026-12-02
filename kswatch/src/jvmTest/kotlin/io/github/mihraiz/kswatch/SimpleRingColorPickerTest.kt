package io.github.mihraiz.kswatch

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.mihraiz.kswatch.helper.ColorPickerHelper
import io.github.mihraiz.kswatch.helper.PickerTestTags
import io.github.mihraiz.kswatch.helper.SimpleRingGeometry
import io.github.mihraiz.kswatch.helper.pointOnCircle
import io.github.mihraiz.kswatch.helper.simpleRingColorAt
import io.github.mihraiz.kswatch.pickers.SimpleRingColorPicker
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

@OptIn(ExperimentalTestApi::class)
class SimpleRingColorPickerTest {

    private val center = Offset(140f, 140f)
    private val g = SimpleRingGeometry(140f, 20f, 24f, 5, 24)

    private fun pointOf(sector: Int, track: Int, geometry: SimpleRingGeometry = g): Offset =
        pointOnCircle(center, 140f - geometry.inset(track), (sector + 0.5f) / geometry.sectorsCount)

    @Test
    fun tapSelectsTheDrawnCell() = runComposeUiTest {
        val state = ColorPickerState(Color.Blue)
        setContent { MaterialTheme { SimpleRingColorPicker(state = state) } }
        waitForIdle()
        for ((sector, track) in listOf(0 to 0, 1 to 0, 5 to 2, 23 to 4, 12 to 3)) {
            onNodeWithTag(PickerTestTags.Canvas).performTouchInput { click(pointOf(sector, track)) }
            waitForIdle()
            assertEquals(simpleRingColorAt(sector, track, 24, 5), state.color, "cell ($sector, $track)")
        }
    }

    @Test
    fun dragEndsOnTheCellUnderThePointer() = runComposeUiTest {
        val state = ColorPickerState(Color.Blue)
        var finished = 0
        setContent {
            MaterialTheme { SimpleRingColorPicker(state = state, onColorChangeFinished = { finished++ }) }
        }
        waitForIdle()
        onNodeWithTag(PickerTestTags.Canvas).performTouchInput { dragTo(this.center, pointOf(7, 1)) }
        waitForIdle()
        assertEquals(simpleRingColorAt(7, 1, 24, 5), state.color)
        assertEquals(1, finished)
    }

    @Test
    fun opensOnNearestCell() {
        // Seeds off the grid: hue 79.5 degrees is sector 5.3, value 0.78 is track 2.2.
        // Hue 84 degrees is sector 5.6 and must round up to cell 6.
        for ((hue, sector) in listOf(79.5f to 5, 84f to 6)) runComposeUiTest {
            val seed = ColorPickerHelper.hsvToColor(hue, 1f, 0.78f)
            val state = ColorPickerState(seed)
            setContent { MaterialTheme { SimpleRingColorPicker(state = state) } }
            waitForIdle()
            val canvas = onNodeWithTag(PickerTestTags.Canvas).pixels()
            val rp = 140f - g.inset(2) + 10f + 1f
            val selected = pointOnCircle(center, rp, (sector + 0.5f) / 24f)
            canvas.assertPixel(selected.x, selected.y, simpleRingColorAt(sector, 2, 24, 5))
            val other = pointOnCircle(center, rp, 9.5f / 24f)
            canvas.assertPixel(other.x, other.y, simpleRingColorAt(9, 1, 24, 5))
            assertEquals(seed, state.color, "opening must not write the snapped color back (hue $hue)")
        }
    }

    @Test
    fun changingCountsReseeds() = runComposeUiTest {
        val seed = simpleRingColorAt(3, 4, 24, 5)
        val state = ColorPickerState(seed)
        var tracks by mutableStateOf(5)
        setContent { MaterialTheme { SimpleRingColorPicker(state = state, tracksCount = tracks) } }
        waitForIdle()
        tracks = 3
        waitForIdle()
        assertEquals(seed, state.color)
        val g3 = SimpleRingGeometry(140f, 20f, 24f, 3, 24)
        val overhang = pointOnCircle(center, 140f - g3.inset(2) + 11f, 3.5f / 24f)
        onNodeWithTag(PickerTestTags.Canvas).pixels()
            .assertPixel(overhang.x, overhang.y, simpleRingColorAt(3, 2, 24, 3))
        onNodeWithTag(PickerTestTags.Canvas).performTouchInput { click(pointOf(0, 2, g3)) }
        waitForIdle()
        assertEquals(simpleRingColorAt(0, 2, 24, 3), state.color)
    }

    @Test
    fun tapSelectsEveryTrackWhenTheyDoNotFitAtFullWidth() = runComposeUiTest {
        val state = ColorPickerState(Color.Blue)
        setContent { MaterialTheme { SimpleRingColorPicker(state = state, tracksCount = 8) } }
        waitForIdle()
        val g8 = SimpleRingGeometry.of(140f, 20f, 4f, 8, 24)
        for (track in 0 until 8) {
            onNodeWithTag(PickerTestTags.Canvas).performTouchInput { click(pointOf(3, track, g8)) }
            waitForIdle()
            assertEquals(simpleRingColorAt(3, track, 24, 8), state.color, "track $track")
        }
    }

    @Test
    fun tapSelectsTheDrawnCellOnASqueezedCanvas() = runComposeUiTest {
        val state = ColorPickerState(Color.Blue)
        setContent {
            MaterialTheme {
                Box(Modifier.height(200.dp)) { SimpleRingColorPicker(state = state, showPreview = false) }
            }
        }
        waitForIdle()
        // A bounded height keeps the canvas square (200 x 200, centred); the track width scales with it.
        val g = SimpleRingGeometry.of(100f, 20f * 200f / 280f, 4f, 5, 24)
        val squeezedCenter = Offset(100f, 100f)
        for ((sector, track) in listOf(5 to 2, 0 to 0, 20 to 4)) {
            val at = pointOnCircle(squeezedCenter, 100f - g.inset(track), (sector + 0.5f) / 24f)
            onNodeWithTag(PickerTestTags.Canvas).performTouchInput { click(at) }
            waitForIdle()
            assertEquals(simpleRingColorAt(sector, track, 24, 5), state.color, "cell ($sector, $track)")
        }
    }

    @Test
    fun rejectsNonPositiveCounts() {
        assertFailsWith<IllegalArgumentException> {
            runComposeUiTest {
                setContent { MaterialTheme { SimpleRingColorPicker(tracksCount = 0) } }
                waitForIdle()
            }
        }
    }
}
