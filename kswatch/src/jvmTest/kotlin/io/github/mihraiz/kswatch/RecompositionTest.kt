package io.github.mihraiz.kswatch

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.mihraiz.kswatch.ext.SelectorRadius
import io.github.mihraiz.kswatch.ext.toHsv
import io.github.mihraiz.kswatch.helper.ClassicCoords
import io.github.mihraiz.kswatch.helper.toColor
import kotlin.math.abs
import io.github.mihraiz.kswatch.ext.transparentBackground
import io.github.mihraiz.kswatch.helper.LocalRecompositionProbe
import io.github.mihraiz.kswatch.helper.PickerTestTags
import io.github.mihraiz.kswatch.helper.classicCoordsOf
import io.github.mihraiz.kswatch.helper.simpleRingColorAt
import io.github.mihraiz.kswatch.helper.SimpleRingGeometry
import io.github.mihraiz.kswatch.helper.pointOnCircle
import io.github.mihraiz.kswatch.pickers.CircleColorPicker
import io.github.mihraiz.kswatch.pickers.ClassicColorPicker
import io.github.mihraiz.kswatch.pickers.RingColorPicker
import io.github.mihraiz.kswatch.pickers.SimpleRingColorPicker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

private fun changeCount(): Long = Recomposer.runningRecomposers.value.sumOf { it.changeCount }

@OptIn(ExperimentalTestApi::class)
class RecompositionTest {

    private val counts = mutableMapOf<String, Int>()

    private fun newRecents() =
        RecentColorsState(8, FakeRecentColorsStore(), CoroutineScope(Dispatchers.Unconfined))

    private fun ComposeUiTest.show(content: @Composable () -> Unit) {
        setContent {
            MaterialTheme {
                CompositionLocalProvider(
                    LocalRecompositionProbe provides { counts[it] = (counts[it] ?: 0) + 1 },
                    content = content,
                )
            }
        }
        waitForIdle()
    }

    private fun ComposeUiTest.dragBars(state: ColorPickerState, vararg tags: String) {
        for ((i, tag) in tags.withIndex()) {
            val (from, to) = if (i % 2 == 0) 30f to 160f else 160f to 60f
            val colorBefore = state.color
            onNodeWithTag(tag).performTouchInput { dragTo(Offset(from, 5f), Offset(to, 5f)) }
            waitForIdle()
            assertNotEquals(colorBefore, state.color, "the drag on $tag did not change the color")
        }
    }

    private fun ComposeUiTest.canvasDragIsDrawOnly(
        state: ColorPickerState,
        first: Offset,
        second: Offset,
        probeOffset: (Offset, Float) -> Offset,
        vararg bars: String,
    ) {
        assertTrue((counts["picker"] ?: 0) >= 1)          // the probe is wired
        counts.clear()
        val before = changeCount()
        val r = with(density) { SelectorRadius.toPx() }

        onNodeWithTag(PickerTestTags.Canvas).performTouchInput {
            down(Offset(40f, 40f)); moveTo(Offset(80f, 80f)); moveTo(first)
        }
        waitForIdle()
        val firstPixels = onNodeWithTag(PickerTestTags.Canvas).pixels()
        val at1 = probeOffset(first, r)
        firstPixels.assertPixel(at1.x, at1.y, Color.Magenta)

        onNodeWithTag(PickerTestTags.Canvas).performTouchInput { moveTo(second) }
        waitForIdle()
        val secondPixels = onNodeWithTag(PickerTestTags.Canvas).pixels()
        val at2 = probeOffset(second, r)
        secondPixels.assertPixel(at2.x, at2.y, Color.Magenta)
        assertFalse(secondPixels.pixelIs(at1.x, at1.y, Color.Magenta))
        onNodeWithTag(PickerTestTags.Canvas).performTouchInput { up() }

        dragBars(state, *bars)

        assertEquals(0L, changeCount() - before, "recompositions during drags")
        assertTrue(counts.isEmpty(), "scopes or caches that ran during drags: $counts")
    }

    @Test
    fun classicDragIsDrawOnly() = runComposeUiTest {
        val state = ColorPickerState(Color(0xff2e8b57))
        show {
            ClassicColorPicker(
                state = state,
                style = ColorPickerDefaults.classicStyle(selectorColor = Color.Magenta),
                palette = listOf(Color.Red, Color.Green),
                recentColorsState = newRecents(),
                showPreview = false,
                onConfirm = {},
            )
        }
        canvasDragIsDrawOnly(
            state, Offset(100f, 120f), Offset(150f, 60f), { p, r -> Offset(p.x + r - 1f, p.y) },
            PickerTestTags.HueBar, PickerTestTags.AlphaBar,
        )
    }

    @Test
    fun circleDragIsDrawOnly() = runComposeUiTest {
        val state = ColorPickerState(Color(0xff2e8b57))
        show {
            CircleColorPicker(
                state = state,
                style = ColorPickerDefaults.circleStyle(selectorColor = Color.Magenta),
                palette = listOf(Color.Red, Color.Green),
                recentColorsState = newRecents(),
                showPreview = false,
                onConfirm = {},
            )
        }
        canvasDragIsDrawOnly(
            state, Offset(100f, 120f), Offset(150f, 100f), { p, r -> Offset(p.x + r - 1f, p.y) },
            PickerTestTags.BrightnessBar, PickerTestTags.AlphaBar,
        )
    }

    @Test
    fun ringDragIsDrawOnly() = runComposeUiTest {
        val state = ColorPickerState(Color(0xff2e8b57))
        show {
            RingColorPicker(
                state = state,
                style = ColorPickerDefaults.ringStyle(selectorColor = Color.Magenta),
                palette = listOf(Color.Red, Color.Green),
                recentColorsState = newRecents(),
                showPreview = false,
                onConfirm = {},
            )
        }
        canvasDragIsDrawOnly(
            state, Offset(100f, 195f), Offset(100f, 5f), { p, r -> Offset(p.x + r - 1f, p.y) },
            PickerTestTags.LightnessBar, PickerTestTags.DarknessBar, PickerTestTags.AlphaBar,
        )
    }

    @Test
    fun simpleRingDragIsDrawOnly() = runComposeUiTest {
        val seed = simpleRingColorAt(5, 2, 24, 5)
        val state = ColorPickerState(seed)
        show {
            SimpleRingColorPicker(
                state = state,
                palette = listOf(Color.Red, Color.Green),
                recentColorsState = newRecents(),
                showPreview = false,
                onConfirm = {},
            )
        }
        assertTrue((counts["picker"] ?: 0) >= 1)
        counts.clear()
        val g = SimpleRingGeometry(140f, 20f, 24f, 5, 24)
        val center = Offset(140f, 140f)
        val overhang = pointOnCircle(center, 140f - g.inset(2) + 11f, 5.5f / 24f)
        onNodeWithTag(PickerTestTags.Canvas).pixels().assertPixel(overhang.x, overhang.y, seed)
        val before = changeCount()

        val target = pointOnCircle(center, 140f - g.inset(1), 9.5f / 24f)
        onNodeWithTag(PickerTestTags.Canvas).performTouchInput {
            down(pointOnCircle(center, 140f - g.inset(2), 5.5f / 24f))
            moveTo(pointOnCircle(center, 140f - g.inset(0), 7.5f / 24f))
            moveTo(target)
        }
        waitForIdle()
        assertFalse(onNodeWithTag(PickerTestTags.Canvas).pixels().pixelIs(overhang.x, overhang.y, seed))
        onNodeWithTag(PickerTestTags.Canvas).performTouchInput { up() }
        waitForIdle()

        assertEquals(0L, changeCount() - before, "recompositions during drag")
        assertTrue(counts.isEmpty(), "scopes or caches that ran during drag: $counts")
    }

    @Test
    fun onlyHexRecomposesWhenPreviewIsShown() = runComposeUiTest {
        val state = ColorPickerState(Color(0xff2e8b57))
        show { ClassicColorPicker(state = state, showPreview = true) }
        counts.clear()
        val before = changeCount()
        onNodeWithTag(PickerTestTags.Canvas).performTouchInput {
            dragTo(Offset(100f, 120f), Offset(150f, 60f))
        }
        waitForIdle()
        assertEquals(setOf("hex"), counts.keys)
        assertTrue(counts.getValue("hex") >= 1)
        assertTrue(changeCount() - before >= 1)
    }

    @Test
    fun externalWriteDoesNotRecomposePicker() = runComposeUiTest {
        val state = ColorPickerState(Color(0xff2e8b57))
        show {
            ClassicColorPicker(
                state = state,
                style = ColorPickerDefaults.classicStyle(selectorColor = Color.Magenta),
                showPreview = false,
            )
        }
        assertTrue((counts["picker"] ?: 0) >= 1)          // the probe is wired
        counts.clear()
        val before = changeCount()
        val next = Color(0xff123456)
        state.color = next
        waitForIdle()
        assertEquals(0L, changeCount() - before)
        assertTrue(counts.isEmpty(), "ran: $counts")
        val c = classicCoordsOf(next)
        val r = with(density) { SelectorRadius.toPx() }
        val canvas = onNodeWithTag(PickerTestTags.Canvas).pixels()
        canvas.assertPixel(canvas.width * c.saturation + r, canvas.height * (1f - c.value), Color.Magenta)
    }

    @Test
    fun swatchTapDoesNotRecomposePicker() = runComposeUiTest {
        val state = ColorPickerState(Color(0xff2e8b57))
        show {
            ClassicColorPicker(state = state, palette = listOf(Color.Red, Color.Green), showPreview = false)
        }
        assertTrue((counts["picker"] ?: 0) >= 1, "the probe is wired: $counts")
        assertTrue((counts["swatches"] ?: 0) >= 1, "the probe is wired: $counts")
        counts.clear()
        onNodeWithTag("kswatch_palette_0").performClick()
        waitForIdle()
        assertEquals(Color.Red, state.color)
        for (scope in listOf("picker", "bar", "chrome", "swatches")) {
            assertFalse(scope in counts, "$scope ran: $counts")
        }
    }

    @Test
    fun hueDragRebuildsOnlyTheHueDependentBrush() = runComposeUiTest {
        val state = ColorPickerState(Color(0xff2e8b57))
        show { ClassicColorPicker(state = state, showPreview = false) }
        counts.clear()
        onNodeWithTag(PickerTestTags.HueBar).performTouchInput { dragTo(Offset(30f, 5f), Offset(160f, 5f)) }
        waitForIdle()
        val newHue = (160f - 11f) / 178f * 360f
        assertTrue(abs(state.color.toHsv().hue - newHue) <= 4f, "hue ${state.color.toHsv().hue}, expected about $newHue")
        onNodeWithTag(PickerTestTags.Canvas).pixels()
            .assertPixel(150f, 50f, ClassicCoords(newHue / 360f, 0.75f, 0.75f, 1f).toColor(), tolerance = 12)
        assertEquals(null, counts["cache:canvas"])
        assertEquals(null, counts["cache:bar"])
    }

    @Test
    fun resizeRebuildsCaches() = runComposeUiTest {
        val state = ColorPickerState(Color(0xff2e8b57))
        var width by mutableStateOf(150.dp)
        show {
            Box(Modifier.width(width)) {
                ClassicColorPicker(
                    state = state,
                    style = ColorPickerDefaults.classicStyle(pickerSize = 200.dp),
                    showPreview = false,
                )
            }
        }
        counts.clear()
        width = 180.dp
        waitForIdle()
        assertTrue((counts["cache:canvas"] ?: 0) >= 1, "ran: $counts")
        assertTrue((counts["cache:bar"] ?: 0) >= 1, "ran: $counts")
        assertEquals(null, counts["picker"], "ran: $counts")
    }

    @Test
    fun checkerboardMatchesReference() = runComposeUiTest {
        setContent {
            Box(Modifier.size(64.dp, 16.dp).transparentBackground(4).testTag("c"))
        }
        waitForIdle()
        val px = onNodeWithTag("c").pixels()
        px.assertPixel(2f, 2f, Color.LightGray, tolerance = 0)
        px.assertPixel(6f, 2f, Color.White, tolerance = 0)
        px.assertPixel(2f, 6f, Color.White, tolerance = 0)
        px.assertPixel(6f, 6f, Color.LightGray, tolerance = 0)
    }
}
