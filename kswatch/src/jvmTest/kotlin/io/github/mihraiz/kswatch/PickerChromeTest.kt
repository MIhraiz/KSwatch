package io.github.mihraiz.kswatch

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import io.github.mihraiz.kswatch.ext.SelectorRadius
import io.github.mihraiz.kswatch.helper.PickerTestTags
import io.github.mihraiz.kswatch.helper.classicCoordsOf
import io.github.mihraiz.kswatch.pickers.CircleColorPicker
import io.github.mihraiz.kswatch.pickers.ClassicColorPicker
import io.github.mihraiz.kswatch.pickers.RingColorPicker
import io.github.mihraiz.kswatch.pickers.SimpleRingColorPicker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private typealias Variant = @Composable (
    state: ColorPickerState, palette: List<Color>, recents: RecentColorsState?,
    showPreview: Boolean, onConfirm: ((Color) -> Unit)?,
    onColorChanged: (Color) -> Unit, onFinished: () -> Unit,
) -> Unit

private val classicVariant: Variant = { s, p, r, sp, oc, ch, f ->
    ClassicColorPicker(
        state = s, palette = p, recentColorsState = r, showPreview = sp,
        onConfirm = oc, onColorChanged = ch, onColorChangeFinished = f,
    )
}
private val circleVariant: Variant = { s, p, r, sp, oc, ch, f ->
    CircleColorPicker(
        state = s, palette = p, recentColorsState = r, showPreview = sp,
        onConfirm = oc, onColorChanged = ch, onColorChangeFinished = f,
    )
}
private val ringVariant: Variant = { s, p, r, sp, oc, ch, f ->
    RingColorPicker(
        state = s, palette = p, recentColorsState = r, showPreview = sp,
        onConfirm = oc, onColorChanged = ch, onColorChangeFinished = f,
    )
}
private val simpleRingVariant: Variant = { s, p, r, sp, oc, ch, f ->
    SimpleRingColorPicker(
        state = s, palette = p, recentColorsState = r, showPreview = sp,
        onConfirm = oc, onColorChanged = ch, onColorChangeFinished = f,
    )
}

private val variants: Map<String, Variant> = mapOf(
    "classic" to classicVariant,
    "circle" to circleVariant,
    "ring" to ringVariant,
    "simpleRing" to simpleRingVariant,
)

private val pickerSizes = mapOf("classic" to 200.dp, "circle" to 200.dp, "ring" to 200.dp, "simpleRing" to 280.dp)

@OptIn(ExperimentalTestApi::class)
class PickerChromeTest {

    private val seed = Color(0xff2e8b57)

    private fun newRecents(colors: List<Color> = emptyList()) =
        RecentColorsState(8, FakeRecentColorsStore(), CoroutineScope(Dispatchers.Unconfined)).also { recents ->
            colors.reversed().forEach { recents.add(it) }
        }

    private fun forEachVariant(block: ComposeUiTest.(name: String, variant: Variant) -> Unit) {
        for ((name, variant) in variants) runComposeUiTest { block(name, variant) }
    }

    private fun swatches(count: Int) = List(count) { Color(0xff000000 + it * 0x101010L) }

    /** Each picker called with only `state`, so every section default is the real default. */
    private val defaultPickers: Map<String, @Composable (ColorPickerState) -> Unit> = mapOf(
        "classic" to { s -> ClassicColorPicker(state = s) },
        "circle" to { s -> CircleColorPicker(state = s) },
        "ring" to { s -> RingColorPicker(state = s) },
        "simpleRing" to { s -> SimpleRingColorPicker(state = s) },
    )

    @Test
    fun sectionsHiddenByDefault() {
        for ((name, picker) in defaultPickers) runComposeUiTest {
            val state = ColorPickerState(seed)
            setContent { MaterialTheme { picker(state) } }
            waitForIdle()
            for (tag in listOf(PickerTestTags.Palette, PickerTestTags.Recents, PickerTestTags.Confirm)) {
                try {
                    onNodeWithTag(tag).assertDoesNotExist()
                } catch (e: AssertionError) {
                    throw AssertionError("$name $tag: ${e.message}", e)
                }
            }
            for (tag in listOf(PickerTestTags.Hex, PickerTestTags.PreviewSwatch)) {
                try {
                    onNodeWithTag(tag).assertExists()
                } catch (e: AssertionError) {
                    throw AssertionError("$name $tag: ${e.message}", e)
                }
            }
        }
    }

    @Test
    fun previewHiddenWhenDisabled() = forEachVariant { name, variant ->
        val state = ColorPickerState(seed)
        setContent { MaterialTheme { variant(state, emptyList(), null, false, null, {}, {}) } }
        waitForIdle()
        for (tag in listOf(PickerTestTags.Hex, PickerTestTags.PreviewSwatch)) {
            try {
                onNodeWithTag(tag).assertDoesNotExist()
            } catch (e: AssertionError) {
                throw AssertionError("$name $tag: ${e.message}", e)
            }
        }
    }

    @Test
    fun emptyRecentsStayHidden() = forEachVariant { name, variant ->
        val state = ColorPickerState(seed)
        val recents = newRecents()
        setContent {
            MaterialTheme { variant(state, emptyList(), recents, false, null, {}, {}) }
        }
        waitForIdle()
        try {
            onNodeWithTag(PickerTestTags.Recents).assertDoesNotExist()
        } catch (e: AssertionError) {
            throw AssertionError("$name: ${e.message}", e)
        }
    }

    @Test
    fun labelsShowAndEmptyLabelHides() {
        forEachVariant { name, variant ->
            val state = ColorPickerState(seed)
            setContent {
                MaterialTheme { variant(state, swatches(3), null, false, null, {}, {}) }
            }
            waitForIdle()
            try {
                onNodeWithText("Colors").assertExists()
            } catch (e: AssertionError) {
                throw AssertionError("$name: ${e.message}", e)
            }
        }
        runComposeUiTest {
            val state = ColorPickerState(seed)
            setContent {
                MaterialTheme { ClassicColorPicker(state = state, palette = swatches(3), paletteLabel = "") }
            }
            waitForIdle()
            onNodeWithText("Colors").assertDoesNotExist()
            onNodeWithTag("kswatch_palette_0").assertExists()
        }
    }

    @Test
    fun paletteTapSetsStateAndCallbacks() {
        val palette = listOf(Color(0xff123456), Color(0x802e8b57))
        forEachVariant { name, variant ->
            val state = ColorPickerState(seed)
            val changed = mutableListOf<Color>()
            var finished = 0
            setContent {
                MaterialTheme { variant(state, palette, null, true, null, { changed += it }, { finished++ }) }
            }
            waitForIdle()
            onNodeWithTag("kswatch_palette_1").performClick()
            waitForIdle()
            assertEquals(palette[1], state.color, name)
            assertEquals(listOf(palette[1]), changed, name)
            assertEquals(1, finished, name)
            onNodeWithTag(PickerTestTags.Hex).assertHexDigits("802e8b57")
        }
        runComposeUiTest {
            val state = ColorPickerState(seed)
            setContent {
                MaterialTheme {
                    ClassicColorPicker(
                        state = state,
                        palette = palette,
                        style = ColorPickerDefaults.classicStyle(selectorColor = Color.Magenta),
                    )
                }
            }
            waitForIdle()
            onNodeWithTag("kswatch_palette_1").performClick()
            waitForIdle()
            val c = classicCoordsOf(palette[1])
            val r = with(density) { SelectorRadius.toPx() }
            val canvas = onNodeWithTag(PickerTestTags.Canvas).pixels()
            canvas.assertPixel(canvas.width * c.saturation + r, canvas.height * (1f - c.value), Color.Magenta)
        }
    }

    @Test
    fun confirmReportsAndRecords() = forEachVariant { name, variant ->
        val state = ColorPickerState(seed)
        val recents = newRecents()
        var confirmed: Color? = null
        setContent {
            MaterialTheme { variant(state, emptyList(), recents, false, { confirmed = it }, {}, {}) }
        }
        waitForIdle()
        onNodeWithTag(PickerTestTags.Confirm).performClick()
        waitForIdle()
        assertEquals(state.color, confirmed, name)
        assertEquals(state.color, recents.colors.first(), name)
        onNodeWithTag("kswatch_recents_0").assertExists()
    }

    @Test
    fun recentTapSelects() = forEachVariant { name, variant ->
        val state = ColorPickerState(Color.Green)
        val recents = newRecents(listOf(Color.Red, Color.Blue))
        setContent {
            MaterialTheme { variant(state, emptyList(), recents, false, null, {}, {}) }
        }
        waitForIdle()
        onNodeWithTag("kswatch_recents_1").performClick()
        waitForIdle()
        assertEquals(Color.Blue, state.color, name)
    }

    @Test
    fun paletteWrapsInsidePickerWidth() = forEachVariant { name, variant ->
        val state = ColorPickerState(seed)
        setContent {
            MaterialTheme {
                Box(Modifier.testTag("root")) { variant(state, swatches(20), null, false, null, {}, {}) }
            }
        }
        waitForIdle()
        val size = pickerSizes.getValue(name)
        val bounds = onNodeWithTag(PickerTestTags.Palette).getUnclippedBoundsInRoot()
        assertTrue(bounds.width <= size, "$name palette width ${bounds.width}")
        assertTrue(bounds.height > 48.dp * 2, "$name palette height ${bounds.height}")
        assertEquals(size, onNodeWithTag("root").getUnclippedBoundsInRoot().width, name)
    }

    @Test
    fun chromeOrder() = forEachVariant { name, variant ->
        val state = ColorPickerState(seed)
        val recents = newRecents(listOf(Color.Red, Color.Blue))
        setContent {
            MaterialTheme { variant(state, swatches(2), recents, true, {}, {}, {}) }
        }
        waitForIdle()
        fun top(tag: String): Dp = onNodeWithTag(tag).getUnclippedBoundsInRoot().top
        val tops = listOf(
            PickerTestTags.Canvas, PickerTestTags.Palette, PickerTestTags.Recents,
            PickerTestTags.PreviewSwatch, PickerTestTags.Confirm,
        ).map { top(it) }
        for (i in 0 until tops.lastIndex) assertTrue(tops[i] < tops[i + 1], "$name order $tops")
    }

    @Test
    fun chromeIsIdenticalAcrossVariants() {
        data class Box4(val width: Float, val height: Float, val left: Float)

        val measured = mutableMapOf<String, List<Box4>>()
        val confirmWidths = mutableMapOf<String, Float>()
        val hexWidths = mutableMapOf<String, Float>()
        val stretched = setOf(PickerTestTags.Hex, PickerTestTags.Confirm)
        forEachVariant { name, variant ->
            val state = ColorPickerState(seed)
            val recents = newRecents(listOf(Color.Red, Color.Blue))
            setContent {
                MaterialTheme { variant(state, swatches(4), recents, true, {}, {}, {}) }
            }
            waitForIdle()
            val paletteLeft = onNodeWithTag(PickerTestTags.Palette).getUnclippedBoundsInRoot().left
            val tags = (0..3).map { "kswatch_palette_$it" } + (0..1).map { "kswatch_recents_$it" } +
                listOf(PickerTestTags.PreviewSwatch, PickerTestTags.Hex, PickerTestTags.Confirm)
            measured[name] = tags.map { tag ->
                val b = onNodeWithTag(tag).getUnclippedBoundsInRoot()
                Box4(
                    width = if (tag in stretched) 0f else (b.right - b.left).value,
                    height = (b.bottom - b.top).value,
                    left = (b.left - paletteLeft).value,
                )
            }
            confirmWidths[name] = onNodeWithTag(PickerTestTags.Confirm).getUnclippedBoundsInRoot().width.value
            hexWidths[name] = onNodeWithTag(PickerTestTags.Hex).getUnclippedBoundsInRoot().width.value
            onNodeWithTag(PickerTestTags.Hex).assertHexDigits("ff2e8b57")
        }
        val reference = measured.getValue("classic")
        for ((name, list) in measured) assertEquals(reference, list, name)
        assertEquals(200f, confirmWidths.getValue("classic"))
        assertEquals(280f, confirmWidths.getValue("simpleRing"))
        // The field takes what the 42 dp swatch and the 16 dp gap leave.
        assertEquals(142f, hexWidths.getValue("classic"))
        assertEquals(222f, hexWidths.getValue("simpleRing"))
    }

    @Test
    fun previewSwatchShowsColor() = forEachVariant { name, variant ->
        val state = ColorPickerState(seed)
        setContent {
            MaterialTheme { variant(state, emptyList(), null, true, null, {}, {}) }
        }
        waitForIdle()
        val swatch = onNodeWithTag(PickerTestTags.PreviewSwatch).pixels()
        swatch.assertPixel(swatch.width / 2f, swatch.height / 2f, seed)
    }
}
