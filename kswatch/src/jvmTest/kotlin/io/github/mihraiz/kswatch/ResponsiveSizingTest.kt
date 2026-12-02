package io.github.mihraiz.kswatch

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import io.github.mihraiz.kswatch.helper.PickerTestTags
import io.github.mihraiz.kswatch.helper.SimpleRingGeometry
import io.github.mihraiz.kswatch.helper.angleProgress
import io.github.mihraiz.kswatch.helper.classicCoordsOf
import io.github.mihraiz.kswatch.helper.pointOnCircle
import io.github.mihraiz.kswatch.helper.simpleRingColorAt
import io.github.mihraiz.kswatch.pickers.CircleColorPicker
import io.github.mihraiz.kswatch.pickers.ClassicColorPicker
import io.github.mihraiz.kswatch.pickers.RingColorPicker
import io.github.mihraiz.kswatch.pickers.SelectExtraWidth
import io.github.mihraiz.kswatch.pickers.SimpleRingColorPicker
import kotlin.math.abs
import kotlin.math.floor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** A picker with every bar it has and a confirm button, laid out with [modifier]. */
private typealias SizedVariant = @Composable (modifier: Modifier, state: ColorPickerState) -> Unit

private val sizedVariants: Map<String, SizedVariant> = mapOf(
    "classic" to { m, s -> ClassicColorPicker(modifier = m, state = s, onConfirm = {}) },
    "circle" to { m, s -> CircleColorPicker(modifier = m, state = s, onConfirm = {}) },
    "ring" to { m, s -> RingColorPicker(modifier = m, state = s, onConfirm = {}) },
    "simpleRing" to { m, s -> SimpleRingColorPicker(modifier = m, state = s, onConfirm = {}) },
)

private val preferredSizes = mapOf("classic" to 200.dp, "circle" to 200.dp, "ring" to 200.dp, "simpleRing" to 280.dp)

/** The first full-width bar of each variant; SimpleRing has none. */
private val firstBars = mapOf(
    "classic" to PickerTestTags.HueBar,
    "circle" to PickerTestTags.BrightnessBar,
    "ring" to PickerTestTags.LightnessBar,
)

@OptIn(ExperimentalTestApi::class)
class ResponsiveSizingTest {

    private val seed = Color(0xff2e8b57)

    private fun forEachVariant(block: ComposeUiTest.(name: String, variant: SizedVariant) -> Unit) {
        for ((name, variant) in sizedVariants) runComposeUiTest { block(name, variant) }
    }

    private fun ComposeUiTest.widthOf(tag: String): Dp = onNodeWithTag(tag).getUnclippedBoundsInRoot().width
    private fun ComposeUiTest.heightOf(tag: String): Dp = onNodeWithTag(tag).getUnclippedBoundsInRoot().height

    private fun near(expected: Float, actual: Float, tolerance: Float, message: String) =
        assertTrue(abs(expected - actual) <= tolerance, "$message: expected $expected was $actual")

    /** R1, characterization: without a modifier, in a loose parent, every picker is exactly its preferred size. */
    @Test
    fun defaultSizeIsUnchanged() = forEachVariant { name, variant ->
        setContent {
            MaterialTheme { Box { variant(Modifier.testTag("root"), ColorPickerState(seed)) } }
        }
        waitForIdle()
        val size = preferredSizes.getValue(name)
        assertEquals(size, widthOf("root"), "$name root")
        assertEquals(size, widthOf(PickerTestTags.Canvas), "$name canvas width")
        assertEquals(size, heightOf(PickerTestTags.Canvas), "$name canvas height")
    }

    /** R2: a parent narrower than the preferred size shrinks the whole picker; the canvas stays square. */
    @Test
    fun canvasShrinksSquare() = forEachVariant { name, variant ->
        setContent {
            MaterialTheme { Box(Modifier.width(150.dp)) { variant(Modifier.testTag("root"), ColorPickerState(seed)) } }
        }
        waitForIdle()
        assertEquals(150.dp, widthOf("root"), "$name root")
        assertEquals(150.dp, widthOf(PickerTestTags.Canvas), "$name canvas width")
        assertEquals(150.dp, heightOf(PickerTestTags.Canvas), "$name canvas height")
    }

    /** R3: a width given through the modifier sizes the whole picker, canvas included. */
    @Test
    fun modifierWidthSizesTheCanvas() = forEachVariant { name, variant ->
        setContent {
            MaterialTheme { variant(Modifier.width(320.dp), ColorPickerState(seed)) }
        }
        waitForIdle()
        assertEquals(320.dp, widthOf(PickerTestTags.Canvas), "$name canvas width")
        assertEquals(320.dp, heightOf(PickerTestTags.Canvas), "$name canvas height")
        firstBars[name]?.let { assertEquals(320.dp, widthOf(it), "$name bar") }
        assertEquals(320.dp, widthOf(PickerTestTags.Confirm), "$name confirm")
    }

    /** R4: the fill-with-cap idiom of the README. */
    @Test
    fun fillWithCap() {
        for ((box, expected) in listOf(300.dp to 300.dp, 411.dp to 360.dp, 800.dp to 360.dp)) runComposeUiTest {
            setContent {
                MaterialTheme {
                    Box(Modifier.width(box)) {
                        ClassicColorPicker(
                            modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
                            state = ColorPickerState(seed),
                        )
                    }
                }
            }
            waitForIdle()
            assertEquals(expected, widthOf(PickerTestTags.Canvas), "box $box width")
            assertEquals(expected, heightOf(PickerTestTags.Canvas), "box $box height")
        }
    }

    /** R5: a bounded height smaller than the width keeps the canvas square. */
    @Test
    fun boundedHeightKeepsTheCanvasSquare() = runComposeUiTest {
        setContent {
            MaterialTheme { Box(Modifier.size(300.dp, 120.dp)) { CircleColorPicker(state = ColorPickerState(seed)) } }
        }
        waitForIdle()
        val w = widthOf(PickerTestTags.Canvas)
        val h = heightOf(PickerTestTags.Canvas)
        assertEquals(w, h, "canvas $w x $h")
        assertTrue(h <= 120.dp, "canvas height $h")
    }

    /** R6: picking maps against the laid-out canvas, not against pickerSize. */
    @Test
    fun gesturesFollowTheLaidOutSize() = runComposeUiTest {
        val state = ColorPickerState(seed)
        setContent { MaterialTheme { ClassicColorPicker(modifier = Modifier.width(320.dp), state = state) } }
        waitForIdle()
        onNodeWithTag(PickerTestTags.Canvas).performTouchInput { down(Offset(240f, 80f)); up() }
        waitForIdle()
        val c = classicCoordsOf(state.color)
        near(0.75f, c.saturation, 0.01f, "saturation")
        near(0.75f, c.value, 0.01f, "value")
    }

    /** R7: ring width and preview radius scale with the canvas. */
    @Test
    fun ringScalesWithTheCanvas() = runComposeUiTest {
        val background = Color.White
        setContent {
            MaterialTheme {
                Box(Modifier.background(background)) {
                    RingColorPicker(
                        modifier = Modifier.width(400.dp),
                        state = ColorPickerState(seed),
                        style = ColorPickerDefaults.ringStyle(pickerSize = 200.dp),
                        showLightnessBar = false, showDarknessBar = false, showAlphaBar = false,
                        showPreview = false,
                    )
                }
            }
        }
        waitForIdle()
        val px = onNodeWithTag(PickerTestTags.Canvas).pixels()
        val d = density.density
        assertFalse(px.pixelIs(200 * d, 15 * d, background), "ring is not 20 dp wide at 400 dp")
        px.assertPixel(350 * d, 200 * d, seed)
    }

    /** R8: at two widths, the cell under a press is the cell drawn there. */
    @Test
    fun simpleRingTouchMatchesDrawingAtTwoWidths() {
        val sectors = 24
        val tracks = 5
        val expected = simpleRingColorAt(5, 2, sectors, tracks)
        for (w in listOf(280f, 420f)) runComposeUiTest {
            val state = ColorPickerState(Color.Red)
            setContent {
                MaterialTheme { SimpleRingColorPicker(modifier = Modifier.width(w.dp), state = state) }
            }
            waitForIdle()
            val d = density.density
            val side = w * d
            val radius = side / 2f
            val style = 20f * d
            val extra = SelectExtraWidth.value * d
            val g = SimpleRingGeometry.of(radius, style * (side / (280f * d)), extra, tracks, sectors) // colorWidth scaled to the canvas
            val center = Offset(radius, radius)
            val distance = radius - g.inset(2)
            val point = pointOnCircle(center, distance, (5 + 0.5f) / sectors)
            assertEquals(5, g.sectorAt(angleProgress(point, center)), "$w sector of the probe point")
            assertEquals(2, g.trackAt(distance), "$w track of the probe point")
            if (w == 420f) {
                val unscaled = SimpleRingGeometry.of(radius, style, extra, tracks, sectors)
                val track = unscaled.trackAt(distance)
                assertNotEquals(2, track, "an unscaled gesture would resolve the same track")
                assertNotEquals(expected, simpleRingColorAt(5, track, sectors, tracks))
            }

            onNodeWithTag(PickerTestTags.Canvas).pixels().assertPixel(point.x, point.y, expected)
            onNodeWithTag(PickerTestTags.Canvas).performTouchInput { down(point); up() }
            waitForIdle()
            assertEquals(expected, state.color, "$w press")
        }
    }

    /** R9, characterization of the chrome: more swatches fit per row at a larger width, cells keep 48 dp. */
    @Test
    fun swatchesUseTheWidth() = runComposeUiTest {
        setContent {
            MaterialTheme {
                ClassicColorPicker(
                    modifier = Modifier.width(360.dp),
                    state = ColorPickerState(seed),
                    palette = List(8) { Color(0xff000000 + it * 0x151515L) },
                )
            }
        }
        waitForIdle()
        fun bounds(i: Int) = onNodeWithTag("${PickerTestTags.Palette}_$i").getUnclippedBoundsInRoot()
        assertEquals(bounds(0).top, bounds(6).top, "seven swatches in the first row")
        assertTrue(bounds(7).top > bounds(0).top, "the eighth swatch wraps")
        assertTrue(bounds(1).left - bounds(0).left >= 48.dp, "cell pitch ${bounds(1).left - bounds(0).left}")
    }

    /** R10, characterization: bars, the preview swatch and the focus ring keep their dp size at any width. */
    @Test
    fun fixedDimensionsDoNotScale() {
        for (w in listOf(150.dp, 360.dp)) runComposeUiTest {
            val state = ColorPickerState(seed)
            val style = mutableListOf<ClassicColorPickerStyle>()
            setContent {
                MaterialTheme {
                    ClassicColorPicker(
                        modifier = Modifier.width(w),
                        state = state,
                        style = ColorPickerDefaults.classicStyle(
                            slideBar = ColorPickerDefaults.slideBarStyle(thumbColor = Color.Magenta),
                        ).also { style += it },
                    )
                }
            }
            waitForIdle()
            assertEquals(22.dp, heightOf(PickerTestTags.HueBar), "$w hue bar height")
            assertEquals(50.dp, widthOf(PickerTestTags.PreviewSwatch), "$w preview width")
            assertEquals(30.dp, heightOf(PickerTestTags.PreviewSwatch), "$w preview height")
            if (w == 360.dp) assertBarFocusRing(onNodeWithTag(PickerTestTags.HueBar), style.last(), state)
        }
    }

    /** The A8 bar assertions of `AccessibilityTest.focusRingIsDrawn`, same offsets from the thumb centre. */
    private fun ComposeUiTest.assertBarFocusRing(bar: SemanticsNodeInteraction, style: ClassicColorPickerStyle, state: ColorPickerState) {
        val px = density.density
        fun at(x: Float, d: Float) = floor(x + d - 0.5f) + 0.5f
        val bar0 = bar.pixels()
        val h = bar0.height.toFloat()
        val cx = h / 2 + (bar0.width - h) * classicCoordsOf(state.color).hue
        val barInner = style.slideBar.thumbRadius.value * px + style.slideBar.borderWidth.value * px / 2
        val black = at(cx, barInner + 1f * px)
        val white = at(cx, barInner + 3f * px)
        assertFalse(bar0.pixelIs(black, h / 2, Color.Black), "bar ring drawn before focus")
        bar.requestFocus()
        waitForIdle()
        val bar1 = bar.pixels()
        bar1.assertPixel(black, h / 2, Color.Black)
        bar1.assertPixel(white, h / 2, Color.White)
    }
}
