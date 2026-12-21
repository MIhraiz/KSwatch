package io.github.mihraiz.kswatch

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.mihraiz.kswatch.ext.SelectorOutlineWidth
import io.github.mihraiz.kswatch.ext.SelectorRadius
import io.github.mihraiz.kswatch.ext.SelectorRingWidth
import io.github.mihraiz.kswatch.helper.LocalRecompositionProbe
import io.github.mihraiz.kswatch.ext.toHex
import io.github.mihraiz.kswatch.helper.PickerTestTags
import io.github.mihraiz.kswatch.helper.SimpleRingGeometry
import io.github.mihraiz.kswatch.helper.circleCoordsOf
import io.github.mihraiz.kswatch.helper.classicCoordsOf
import io.github.mihraiz.kswatch.helper.pointOnCircle
import io.github.mihraiz.kswatch.helper.ringCoordsOf
import io.github.mihraiz.kswatch.helper.simpleRingColorAt
import io.github.mihraiz.kswatch.pickers.CircleColorPicker
import io.github.mihraiz.kswatch.pickers.ClassicColorPicker
import io.github.mihraiz.kswatch.pickers.RingColorPicker
import io.github.mihraiz.kswatch.pickers.SimpleRingColorPicker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.math.abs
import kotlin.math.floor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

private fun changeCount(): Long = Recomposer.runningRecomposers.value.sumOf { it.changeCount }

/** Accessibility acceptance tests A1-A15 and the batch 6 rows: semantics, keys and focus of the four pickers and the chrome. */
@OptIn(ExperimentalTestApi::class)
class AccessibilityTest {

    private val seed = Color(0xff2e8b57)
    private val counts = mutableMapOf<String, Int>()
    private var finished = 0
    private var shownStyle: ClassicColorPickerStyle? = null

    private fun newRecents(colors: List<Color> = emptyList()) =
        RecentColorsState(8, FakeRecentColorsStore(), CoroutineScope(Dispatchers.Unconfined)).also { recents ->
            colors.reversed().forEach { recents.add(it) }
        }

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

    private fun ComposeUiTest.showClassic(
        state: ColorPickerState,
        showPreview: Boolean = true,
        magenta: Boolean = false,
    ) = show {
        ClassicColorPicker(
            state = state,
            style = if (magenta) {
                ColorPickerDefaults.classicStyle(
                    selectorColor = Color.Magenta,
                    slideBar = ColorPickerDefaults.slideBarStyle(thumbColor = Color.Magenta),
                ).also { shownStyle = it }
            } else {
                ColorPickerDefaults.classicStyle()
            },
            showPreview = showPreview,
            onColorChangeFinished = { finished++ },
        )
    }

    private fun SemanticsNodeInteraction.range(): ProgressBarRangeInfo {
        val info = fetchSemanticsNode().config.getOrNull(SemanticsProperties.ProgressBarRangeInfo)
        assertNotNull(info, "node has no ProgressBarRangeInfo")
        return info
    }

    private fun hue(state: ColorPickerState) = classicCoordsOf(state.color).hue * 360f
    private fun ComposeUiTest.hueBar() = onNodeWithTag(PickerTestTags.HueBar)
    private fun ComposeUiTest.alphaBar() = onNodeWithTag(PickerTestTags.AlphaBar)
    private fun ComposeUiTest.canvas() = onNodeWithTag(PickerTestTags.Canvas)

    private fun ComposeUiTest.key(node: SemanticsNodeInteraction, block: androidx.compose.ui.test.KeyInjectionScope.() -> Unit) {
        node.requestFocus()
        node.performKeyInput(block)
        waitForIdle()
    }

    private fun near(expected: Float, actual: Float, tolerance: Float, message: String) =
        assertTrue(abs(expected - actual) <= tolerance, "$message: expected $expected, was $actual")

    /** A1: fails if the bar has no label or range, or the range is not scaled to degrees. */
    @Test
    fun barExposesRange() = runComposeUiTest {
        val state = ColorPickerState(seed)
        showClassic(state)
        val node = hueBar()
        assertEquals(
            listOf("Hue"),
            node.fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription),
        )
        val range = node.range()
        assertEquals(0f..360f, range.range)
        near(hue(state), range.current, 1f, "hue progress")
    }

    /** A2: fails if the range needs recomposition to follow a drag or an external write, or goes stale. */
    @Test
    fun rangeFollowsStateWithoutRecomposition() = runComposeUiTest {
        val state = ColorPickerState(seed)
        showClassic(state, showPreview = false)
        assertTrue((counts["picker"] ?: 0) >= 1)          // the probe is wired
        hueBar().range()                                    // semantics are built before measuring
        counts.clear()
        val before = changeCount()

        hueBar().performTouchInput { dragTo(Offset(30f, 5f), Offset(160f, 5f)) }
        waitForIdle()
        near(hue(state), hueBar().range().current, 1f, "after drag")

        state.color = Color(0xff3366cc)
        waitForIdle()
        near(hue(state), hueBar().range().current, 1f, "after external write")

        assertEquals(0L, changeCount() - before, "recompositions")
        assertTrue(counts.isEmpty(), "scopes or caches that ran: $counts")
    }

    /** A3: fails if SetProgress is missing or not scaled by displayMax. */
    @Test
    fun setProgressSetsValue() = runComposeUiTest {
        val state = ColorPickerState(seed)
        showClassic(state)
        var result = false
        hueBar().performSemanticsAction(SemanticsActions.SetProgress) { result = it(180f) }
        waitForIdle()
        assertTrue(result, "SetProgress returned false")
        near(180f, hue(state), 2f, "hue")
        assertEquals(1, finished)
    }

    /** A4: fails on a wrong step, a missing finished call, or finished on key down. */
    @Test
    fun arrowKeysStepTheBar() = runComposeUiTest {
        val state = ColorPickerState(seed)
        showClassic(state)
        val start = hue(state)
        val colorBefore = state.color

        key(hueBar()) { keyDown(Key.DirectionRight) }
        assertNotEquals(colorBefore, state.color, "Right did not change the color")
        near(start + 1f, hueBar().range().current, 0.6f, "Right")
        assertEquals(0, finished, "finished on key down")
        key(hueBar()) { keyUp(Key.DirectionRight) }
        assertEquals(1, finished, "finished on key up")

        key(hueBar()) { withKeyDown(Key.ShiftLeft) { pressKey(Key.DirectionRight) } }
        near(start + 31f, hueBar().range().current, 0.6f, "Shift+Right")
        assertEquals(2, finished)

        key(hueBar()) { pressKey(Key.PageDown) }
        near(start + 1f, hueBar().range().current, 0.6f, "Page Down")

        key(hueBar()) { pressKey(Key.MoveHome) }
        near(0f, hueBar().range().current, 0.01f, "Home")

        key(hueBar()) { pressKey(Key.MoveEnd) }
        near(360f, hueBar().range().current, 0.01f, "End")
        assertEquals(5, finished)
    }

    /** A5: fails if unusable keys are swallowed (D-pad trap) or used keys are not consumed. */
    @Test
    fun unusedKeysAreNotConsumed() = runComposeUiTest {
        val state = ColorPickerState(seed)
        val seen = mutableListOf<Key>()
        show {
            Box(Modifier.onKeyEvent { if (it.type == KeyEventType.KeyDown) seen += it.key; false }) {
                ClassicColorPicker(state = state)
            }
        }
        fun seenAfter(node: SemanticsNodeInteraction, key: Key): Boolean {
            seen.clear()
            key(node) { pressKey(key) }
            return key in seen
        }
        assertTrue(seenAfter(alphaBar(), Key.DirectionRight), "Right at alpha 1 was swallowed")
        assertFalse(seenAfter(alphaBar(), Key.DirectionLeft), "Left at alpha 1 was not consumed")
        assertTrue(seenAfter(alphaBar(), Key.DirectionUp), "Up on a bar was swallowed")
        assertTrue(seenAfter(alphaBar(), Key.DirectionDown), "Down on a bar was swallowed")

        state.color = Color(0xff00ff80)                     // value 1
        waitForIdle()
        assertTrue(seenAfter(canvas(), Key.DirectionUp), "Up at value 1 was swallowed")
        assertFalse(seenAfter(canvas(), Key.DirectionDown), "Down at value 1 was not consumed")
    }

    /** A6: fails if the area has no label, state description or actions, or the actions do not move it. */
    @Test
    fun areaExposesActions() = runComposeUiTest {
        val state = ColorPickerState(seed)
        showClassic(state, showPreview = false)
        val config = canvas().fetchSemanticsNode().config
        assertEquals(listOf("Color"), config.getOrNull(SemanticsProperties.ContentDescription))
        assertEquals("#ff2e8b57", config.getOrNull(SemanticsProperties.StateDescription))
        val actions = config.getOrNull(SemanticsActions.CustomActions)
        assertNotNull(actions, "no custom actions")
        assertEquals(
            listOf("Increase Saturation", "Decrease Saturation", "Increase Brightness", "Decrease Brightness"),
            actions.map { it.label },
        )
        val start = classicCoordsOf(state.color).saturation
        assertTrue(actions[0].action())
        waitForIdle()
        near(start + 0.1f, classicCoordsOf(state.color).saturation, 0.02f, "saturation")
        assertEquals(1, finished)

        counts.clear()
        val before = changeCount()
        state.color = Color(0xff3366cc)
        waitForIdle()
        assertEquals(
            "#ff3366cc",
            canvas().fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription),
        )
        assertEquals(0L, changeCount() - before, "recompositions")
        assertTrue(counts.isEmpty(), "scopes or caches that ran: $counts")
    }

    /** A7: fails on a wrong step or axis for the arrow keys on the area. */
    @Test
    fun areaArrowKeys() = runComposeUiTest {
        val state = ColorPickerState(seed)
        showClassic(state)
        val c0 = classicCoordsOf(state.color)
        key(canvas()) { pressKey(Key.DirectionRight) }
        near(c0.saturation + 0.01f, classicCoordsOf(state.color).saturation, 0.006f, "Right")
        key(canvas()) { pressKey(Key.DirectionUp) }
        near(c0.value + 0.01f, classicCoordsOf(state.color).value, 0.006f, "Up")
        key(canvas()) { withKeyDown(Key.ShiftLeft) { pressKey(Key.DirectionLeft) } }
        near(c0.saturation - 0.09f, classicCoordsOf(state.color).saturation, 0.02f, "Shift+Left")
        assertEquals(3, finished)
    }

    /** A8: fails if the ring is missing, clipped by the bar shape, or drawn in the wrong order. */
    @Test
    fun focusRingIsDrawn() = runComposeUiTest {
        val state = ColorPickerState(seed)
        showClassic(state, magenta = true)
        val style = assertNotNull(shownStyle)
        val px = density.density

        // Index of the pixel whose centre is at distance d right of x.
        fun at(x: Float, d: Float) = floor(x + d - 0.5f) + 0.5f

        // Bar: the ring starts at the outer edge of the thumb outline.
        val barPixels = { hueBar().pixels() }
        val bar0 = barPixels()
        val h = bar0.height.toFloat()
        val cx = h / 2 + (bar0.width - h) * (hue(state) / 360f)
        val barInner = style.slideBar.thumbRadius.value * px + style.slideBar.borderWidth.value * px / 2
        val barBlack = at(cx, barInner + 1f * px)
        val barWhite = at(cx, barInner + 3f * px)
        assertFalse(bar0.pixelIs(barBlack, h / 2, Color.Black), "bar ring drawn before focus")
        hueBar().requestFocus()
        waitForIdle()
        val bar1 = barPixels()
        bar1.assertPixel(barBlack, h / 2, Color.Black)
        bar1.assertPixel(barWhite, h / 2, Color.White)

        // Canvas selector.
        val c = classicCoordsOf(state.color)
        val canvas0 = canvas().pixels()
        val sx = canvas0.width * c.saturation
        val sy = floor(canvas0.height * (1f - c.value)) + 0.5f
        val inner = (SelectorRadius.value + SelectorRingWidth.value / 2 + SelectorOutlineWidth.value) * px
        val black = at(sx, inner + 1f * px)
        val white = at(sx, inner + 3f * px)
        assertFalse(canvas0.pixelIs(black, sy, Color.Black), "selector ring drawn before focus")
        canvas().requestFocus()
        waitForIdle()
        val canvas1 = canvas().pixels()
        canvas1.assertPixel(black, sy, Color.Black)
        canvas1.assertPixel(white, sy, Color.White)
    }

    /** A9: fails if the keys of a bar mirror under RTL. */
    @Test
    fun keysDoNotMirrorInRtl() = runComposeUiTest {
        val state = ColorPickerState(seed)
        show {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                ClassicColorPicker(state = state)
            }
        }
        val start = hue(state)
        key(hueBar()) { withKeyDown(Key.ShiftLeft) { pressKey(Key.DirectionRight) } }
        near(start + 30f, hue(state), 1f, "Shift+Right under RTL")
    }

    /**
     * A10: fails for a picker or section that ignores `labels`. The expected descriptions list what each
     * picker exposes: the color area (a slider named "Hue" on the ring), every bar and the chrome.
     */
    @Test
    fun labelsAreThreaded() {
        val labels = ColorPickerDefaults.labels(
            hue = "H", saturation = "S", brightness = "B", alpha = "A", colorArea = "C", selectedColor = "P",
            hexField = "F",
            describeColor = { "named" },
        )
        class Row(val expected: List<String>, val picker: @Composable (ColorPickerState, RecentColorsState) -> Unit)
        val pickers = mapOf(
            "classic" to Row(listOf("C", "H", "A", "P")) { s, r ->
                ClassicColorPicker(state = s, labels = labels, palette = listOf(Color.Red), recentColorsState = r)
            },
            "circle" to Row(listOf("C", "B", "A", "P")) { s, r ->
                CircleColorPicker(state = s, labels = labels, palette = listOf(Color.Red), recentColorsState = r)
            },
            "ring" to Row(listOf("H", "S", "B", "A", "P")) { s, r ->
                RingColorPicker(state = s, labels = labels, palette = listOf(Color.Red), recentColorsState = r)
            },
            "simpleRing" to Row(listOf("C", "P")) { s, r ->
                SimpleRingColorPicker(state = s, labels = labels, palette = listOf(Color.Red), recentColorsState = r)
            },
        )
        for ((name, row) in pickers) runComposeUiTest {
            val expected = row.expected
            val picker = row.picker
            val state = ColorPickerState(seed)
            val recents = newRecents(listOf(Color.Blue))
            show { picker(state, recents) }
            for (description in expected) {
                onNodeWithContentDescription(description).assertExistsWithMessage("$name: no node \"$description\"")
            }
            // The label of the text field names it.
            onNodeWithTag(PickerTestTags.Hex).assertTextContains("F")
            onNodeWithTag("${PickerTestTags.Palette}_0").assert(hasContentDescription("named"))
            onNodeWithTag("${PickerTestTags.Recents}_0").assert(hasContentDescription("named"))
        }
    }

    private fun SemanticsNodeInteraction.assertExistsWithMessage(message: String) {
        try {
            assertExists()
        } catch (e: AssertionError) {
            throw AssertionError(message, e)
        }
    }

    /** A11: fails if a swatch has no description, role or click action, or a section label is no heading. */
    @Test
    fun swatchSemantics() = runComposeUiTest {
        val state = ColorPickerState(seed)
        show { ClassicColorPicker(state = state, palette = listOf(Color.Red)) }
        onNodeWithTag("${PickerTestTags.Palette}_0")
            .assert(hasContentDescription("#ffff0000"))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assertHasClickAction()
        onNodeWithText("Colors").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
    }

    /** A12: fails if the swatch cell is under the minimum touch target, the opt-out is ignored, or the drawn swatch grows. */
    @Test
    fun swatchTouchTarget() {
        fun ComposeUiTest.pitch(): Float {
            val first = onNodeWithTag("${PickerTestTags.Palette}_0").getUnclippedBoundsInRoot()
            val second = onNodeWithTag("${PickerTestTags.Palette}_1").getUnclippedBoundsInRoot()
            return (second.left - first.left).value
        }
        runComposeUiTest {
            val state = ColorPickerState(seed)
            show { ClassicColorPicker(state = state, palette = listOf(Color.Red, Color.Blue)) }
            val pitch = pitch()
            assertTrue(pitch >= 48f, "pitch $pitch dp")

            val section = onNodeWithTag(PickerTestTags.Palette)
            val origin = section.getUnclippedBoundsInRoot()
            val cell = onNodeWithTag("${PickerTestTags.Palette}_0").getUnclippedBoundsInRoot()
            val px = density.density
            val centerX = ((cell.left + cell.right) / 2 - origin.left).value * px
            val centerY = ((cell.top + cell.bottom) / 2 - origin.top).value * px
            val pixels = section.pixels()
            pixels.assertPixel(centerX, centerY, Color.Red)
            assertFalse(pixels.pixelIs(centerX + 17f * px, centerY, Color.Red), "swatch is drawn wider than 32 dp")
        }
        runComposeUiTest {
            val state = ColorPickerState(seed)
            show {
                CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
                    ClassicColorPicker(state = state, palette = listOf(Color.Red, Color.Blue))
                }
            }
            assertEquals(34f, pitch(), "pitch with the opt-out")
        }
    }

    /** A13 (characterization): guards the framework's minimum-target hit on a 22 dp bar against the modifier order. */
    @Test
    fun barTouchReachesBeyondItsBounds() = runComposeUiTest {
        val state = ColorPickerState(seed)
        showClassic(state)
        alphaBar().performTouchInput {
            down(Offset(30f, -8f))
            up()
        }
        waitForIdle()
        assertTrue(state.color.alpha < 0.5f, "alpha ${state.color.alpha}")
    }

    /** A15: fails if two default `labels` instances are not equal (the picker would recompose with its parent). */
    @Test
    fun parentRecompositionSkipsPicker() = runComposeUiTest {
        val state = ColorPickerState(seed)
        var counter by mutableStateOf(0)
        show {
            Column {
                val value = counter
                LocalRecompositionProbe.current?.invoke("parent")
                Text("$value")
                ClassicColorPicker(state = state, labels = ColorPickerDefaults.labels())
            }
        }
        counts.clear()
        counter++
        waitForIdle()
        assertEquals(1, counts["parent"], "the parent did not recompose")
        assertEquals(null, counts["picker"], "the picker recomposed with its parent")
    }

    // ---- Batch 6: circle, ring, simple ring ----

    private val seen = mutableListOf<Key>()

    private fun ComposeUiTest.showWatched(content: @Composable () -> Unit) = show {
        Box(Modifier.onKeyEvent { if (it.type == KeyEventType.KeyDown) seen += it.key; false }) { content() }
    }

    private fun ComposeUiTest.seenAfter(node: SemanticsNodeInteraction, key: Key): Boolean {
        seen.clear()
        key(node) { pressKey(key) }
        return key in seen
    }

    private fun SemanticsNodeInteraction.description() =
        fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription)

    private fun SemanticsNodeInteraction.actionLabels() =
        fetchSemanticsNode().config.getOrNull(SemanticsActions.CustomActions)?.map { it.label }

    /** Centre of the pixel that contains the point [d] right of [x]: inside a 2 px band centred there. */
    private fun bandAt(x: Float, d: Float) = floor(x + d) + 0.5f

    private fun ComposeUiTest.assertFocusRingRightOf(
        node: SemanticsNodeInteraction,
        x: Float,
        y: Float,
        inner: Float,
        message: String,
    ) {
        val px = density.density
        val black = bandAt(x, inner + 1f * px)
        val white = bandAt(x, inner + 3f * px)
        val row = floor(y) + 0.5f
        assertFalse(node.pixels().pixelIs(black, row, Color.Black), "$message: ring drawn before focus")
        node.requestFocus()
        waitForIdle()
        val focusedPixels = node.pixels()
        focusedPixels.assertPixel(black, row, Color.Black)
        focusedPixels.assertPixel(white, row, Color.White)
    }

    private val selectorInnerDp = SelectorRadius.value + SelectorRingWidth.value / 2 + SelectorOutlineWidth.value

    /** Circle: the canvas is an area; the vertical axis and the bar swap names with `lightCenter`. */
    @Test
    fun circleExposesAreaAndSwapsAxisNames() {
        for (lightCenter in listOf(true, false)) runComposeUiTest {
            finished = 0
            val state = ColorPickerState(Color.hsv(180f, 0.5f, 0.8f))
            show { CircleColorPicker(state = state, lightCenter = lightCenter, onColorChangeFinished = { finished++ }) }
            val vertical = if (lightCenter) "Saturation" else "Brightness"
            val bar = if (lightCenter) "Brightness" else "Saturation"
            val canvas = canvas()
            assertEquals(listOf("Color"), canvas.description(), "lightCenter=$lightCenter")
            assertEquals(
                listOf("Increase Hue", "Decrease Hue", "Increase $vertical", "Decrease $vertical"),
                canvas.actionLabels(),
                "lightCenter=$lightCenter",
            )
            assertEquals(
                "#${state.color.toHex()}",
                canvas.fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription),
            )
            assertEquals(listOf(bar), onNodeWithTag(PickerTestTags.BrightnessBar).description(), "lightCenter=$lightCenter")
            assertEquals(listOf("Opacity"), alphaBar().description())

            val start = circleCoordsOf(state.color, lightCenter).hue * 360f
            val actions = canvas.fetchSemanticsNode().config.getOrNull(SemanticsActions.CustomActions)
            assertNotNull(actions)
            assertTrue(actions[0].action())
            waitForIdle()
            near(start + 30f, circleCoordsOf(state.color, lightCenter).hue * 360f, 1f, "Increase Hue")
            assertEquals(1, finished)
        }
    }

    /** Circle: Right wraps hue from 359.5 to 0.5; Down moves toward the rim; Up at saturation 1 is left to the parent. */
    @Test
    fun circleKeysWrapHueAndRouteTheVerticalAxis() = runComposeUiTest {
        finished = 0
        val state = ColorPickerState(Color.hsv(359.5f, 1f, 1f))
        showWatched { CircleColorPicker(state = state, onColorChangeFinished = { finished++ }) }
        assertTrue(circleCoordsOf(state.color, true).hue * 360f > 359f)
        key(canvas()) { pressKey(Key.DirectionRight) }
        val hue = circleCoordsOf(state.color, true).hue * 360f
        assertTrue(hue < 5f, "hue did not wrap: $hue")
        assertEquals(1, finished)
        assertTrue(seenAfter(canvas(), Key.DirectionUp), "Up at saturation 1 was swallowed")
        val rim = circleCoordsOf(state.color, true).radiusProgress
        assertFalse(seenAfter(canvas(), Key.DirectionDown), "Down was not consumed")
        near(rim + 0.01f, circleCoordsOf(state.color, true).radiusProgress, 0.006f, "Down")
    }

    /** Circle: the focus ring is drawn around the selector, and only once the canvas has focus. */
    @Test
    fun circleFocusRingIsDrawn() = runComposeUiTest {
        val state = ColorPickerState(Color.hsv(90f, 0.5f, 1f))
        show { CircleColorPicker(state = state) }
        val radius = canvas().pixels().width / 2f
        val selector = pointOnCircle(
            Offset(radius, radius),
            (1f - circleCoordsOf(state.color, true).radiusProgress) * radius,
            circleCoordsOf(state.color, true).hue,
        )
        assertFocusRingRightOf(canvas(), selector.x, selector.y, selectorInnerDp * density.density, "circle")
    }

    /** Ring: the canvas is a wrapping slider named Hue with a 0..360 range; the three bars carry their names. */
    @Test
    fun ringCanvasIsAHueSlider() = runComposeUiTest {
        finished = 0
        val state = ColorPickerState(Color.hsv(200f, 0.6f, 0.9f))
        show { RingColorPicker(state = state, onColorChangeFinished = { finished++ }) }
        assertEquals(listOf("Hue"), canvas().description())
        assertEquals(0f..360f, canvas().range().range)
        near(200f, canvas().range().current, 1f, "range")
        assertEquals(listOf("Saturation"), onNodeWithTag(PickerTestTags.LightnessBar).description())
        assertEquals(listOf("Brightness"), onNodeWithTag(PickerTestTags.DarknessBar).description())
        assertEquals(listOf("Opacity"), alphaBar().description())

        var result = false
        canvas().performSemanticsAction(SemanticsActions.SetProgress) { result = it(90f) }
        waitForIdle()
        assertTrue(result, "SetProgress returned false")
        near(90f, ringCoordsOf(state.color).hue * 360f, 2f, "hue")
        near(90f, canvas().range().current, 2f, "range after SetProgress")
        assertEquals(1, finished)
    }

    /** Ring: Right wraps from 359.5 to 0.5, Home is ignored on the wrapping axis, Up and Down leave the canvas. */
    @Test
    fun ringKeysWrapAndLeaveVerticalKeysToTheParent() = runComposeUiTest {
        val state = ColorPickerState(Color.hsv(359.5f, 1f, 1f))
        showWatched { RingColorPicker(state = state) }
        key(canvas()) { pressKey(Key.DirectionRight) }
        val hue = ringCoordsOf(state.color).hue * 360f
        assertTrue(hue < 5f, "hue did not wrap: $hue")
        val color = state.color
        assertTrue(seenAfter(canvas(), Key.DirectionUp), "Up was swallowed")
        assertTrue(seenAfter(canvas(), Key.DirectionDown), "Down was swallowed")
        assertTrue(seenAfter(canvas(), Key.MoveHome), "Home was consumed on a wrapping axis")
        assertEquals(color, state.color)
    }

    /** Ring: the focus ring is drawn around the selector on the ring, and only once the canvas has focus. */
    @Test
    fun ringFocusRingIsDrawn() = runComposeUiTest {
        val state = ColorPickerState(Color.hsv(90f, 1f, 1f))
        var ringWidthDp = 0f
        show {
            val style = ColorPickerDefaults.ringStyle()
            ringWidthDp = style.ringWidth.value
            RingColorPicker(state = state, style = style)
        }
        val px = density.density
        val size = canvas().pixels().width.toFloat()
        val ringRadius = size / 2f - ringWidthDp * px / 2f
        val selector = pointOnCircle(Offset(size / 2f, size / 2f), ringRadius, ringCoordsOf(state.color).hue)
        assertFocusRingRightOf(canvas(), selector.x, selector.y, selectorInnerDp * px, "ring")
    }

    /** Simple ring: an area with hue and brightness actions; one track leaves only the hue actions. */
    @Test
    fun simpleRingExposesAreaActions() {
        runComposeUiTest {
            finished = 0
            val state = ColorPickerState(simpleRingColorAt(23, 1, 24, 5))
            show { SimpleRingColorPicker(state = state, onColorChangeFinished = { finished++ }) }
            assertEquals(listOf("Color"), canvas().description())
            assertEquals(
                listOf("Increase Hue", "Decrease Hue", "Increase Brightness", "Decrease Brightness"),
                canvas().actionLabels(),
            )
            val actions = canvas().fetchSemanticsNode().config.getOrNull(SemanticsActions.CustomActions)
            assertNotNull(actions)
            assertTrue(actions[0].action())
            waitForIdle()
            assertEquals(simpleRingColorAt(0, 1, 24, 5), state.color, "Increase Hue moves one cell and wraps")
            assertTrue(actions[3].action())
            waitForIdle()
            assertEquals(simpleRingColorAt(0, 2, 24, 5), state.color, "Decrease Brightness moves one track")
            assertEquals(2, finished)
        }
        runComposeUiTest {
            val state = ColorPickerState(simpleRingColorAt(3, 0, 24, 1))
            show { SimpleRingColorPicker(state = state, tracksCount = 1) }
            assertEquals(listOf("Increase Hue", "Decrease Hue"), canvas().actionLabels())
        }
    }

    /** Simple ring: arrows move one cell, wrap around the ring, and the track axis leaves at its ends. */
    @Test
    fun simpleRingArrowKeysMoveOneCell() = runComposeUiTest {
        finished = 0
        val state = ColorPickerState(simpleRingColorAt(23, 1, 24, 5))
        showWatched { SimpleRingColorPicker(state = state, onColorChangeFinished = { finished++ }) }
        key(canvas()) { pressKey(Key.DirectionRight) }
        assertEquals(simpleRingColorAt(0, 1, 24, 5), state.color, "Right")
        key(canvas()) { pressKey(Key.DirectionLeft) }
        assertEquals(simpleRingColorAt(23, 1, 24, 5), state.color, "Left")
        key(canvas()) { pressKey(Key.DirectionDown) }
        assertEquals(simpleRingColorAt(23, 2, 24, 5), state.color, "Down")
        key(canvas()) { pressKey(Key.DirectionUp) }
        assertEquals(simpleRingColorAt(23, 1, 24, 5), state.color, "Up")
        assertEquals(4, finished)

        state.color = simpleRingColorAt(5, 4, 24, 5)
        waitForIdle()
        assertTrue(seenAfter(canvas(), Key.DirectionDown), "Down from the last track was swallowed")
        state.color = simpleRingColorAt(5, 0, 24, 5)
        waitForIdle()
        assertTrue(seenAfter(canvas(), Key.DirectionUp), "Up from the first track was swallowed")
    }

    /** Simple ring with one track: the track axis has no step, so Up and Down are never consumed. */
    @Test
    fun simpleRingSingleTrackLeavesVerticalKeys() = runComposeUiTest {
        val state = ColorPickerState(simpleRingColorAt(3, 0, 24, 1))
        showWatched { SimpleRingColorPicker(state = state, tracksCount = 1) }
        assertTrue(seenAfter(canvas(), Key.DirectionUp), "Up was swallowed")
        assertTrue(seenAfter(canvas(), Key.DirectionDown), "Down was swallowed")
        key(canvas()) { pressKey(Key.DirectionRight) }
        assertEquals(simpleRingColorAt(4, 0, 24, 1), state.color)
    }

    /** Simple ring: the focus highlight is a white and a black band around the selected arc, drawn only with focus. */
    @Test
    fun simpleRingFocusHighlightIsDrawn() = runComposeUiTest {
        val state = ColorPickerState(simpleRingColorAt(0, 4, 24, 5))
        var colorWidthDp = 0f
        show {
            val style = ColorPickerDefaults.simpleRingStyle()
            colorWidthDp = style.colorWidth.value
            SimpleRingColorPicker(state = state, style = style)
        }
        val px = density.density
        val canvasPixels = canvas().pixels()
        val size = canvasPixels.width.toFloat()
        val g = SimpleRingGeometry.of(size / 2f, colorWidthDp * px, 4f * px, 5, 24)
        val center = Offset(size / 2f, size / 2f)
        val outerEdge = g.radius - g.inset(4) + g.selectWidth / 2f
        val angle = 0.5f / 24f
        val whitePoint = pointOnCircle(center, outerEdge + 1f * px, angle)
        val blackPoint = pointOnCircle(center, outerEdge + 3f * px, angle)
        assertFalse(canvasPixels.pixelIs(blackPoint.x, blackPoint.y, Color.Black), "highlight drawn before focus")
        assertFalse(canvasPixels.pixelIs(whitePoint.x, whitePoint.y, Color.White), "highlight drawn before focus")
        canvas().requestFocus()
        waitForIdle()
        val focusedPixels = canvas().pixels()
        focusedPixels.assertPixel(whitePoint.x, whitePoint.y, Color.White)
        focusedPixels.assertPixel(blackPoint.x, blackPoint.y, Color.Black)
    }
}
