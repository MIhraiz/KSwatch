package io.github.mihraiz.kswatch

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import io.github.mihraiz.kswatch.ext.argb
import io.github.mihraiz.kswatch.helper.PickerTestTags
import io.github.mihraiz.kswatch.pickers.CircleColorPicker
import io.github.mihraiz.kswatch.pickers.ClassicColorPicker
import io.github.mihraiz.kswatch.pickers.RingColorPicker
import io.github.mihraiz.kswatch.pickers.SimpleRingColorPicker
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class HexFieldTest {

    private val seed = Color(0xff2e8b57)
    private val state = ColorPickerState(seed)
    private val changed = mutableListOf<Color>()
    private var finished = 0

    private fun ComposeUiTest.hex() = onNodeWithTag(PickerTestTags.Hex)

    private fun ComposeUiTest.show(content: @Composable () -> Unit) {
        setContent { MaterialTheme { content() } }
        waitForIdle()
    }

    private fun ComposeUiTest.showClassic(palette: List<Color> = emptyList(), showAlphaBar: Boolean = true) = show {
        ClassicColorPicker(
            state = state,
            showAlphaBar = showAlphaBar,
            palette = palette,
            onColorChanged = { changed += it },
            onColorChangeFinished = { finished++ },
        )
    }

    /** The text of the field: the fixed prefix and the editable digits. */
    private fun ComposeUiTest.assertDigits(digits: String) {
        hex().assertHexDigits(digits)
    }

    /** Lets the pause pass after which invalid text counts as an error. */
    private fun ComposeUiTest.waitForError() {
        mainClock.advanceTimeBy(1_100)
        waitForIdle()
    }

    private fun ComposeUiTest.type(text: String) {
        hex().performTextReplacement(text)
        waitForIdle()
    }

    private fun ComposeUiTest.press(key: Key) {
        hex().performKeyInput { pressKey(key) }
        waitForIdle()
    }

    private fun ComposeUiTest.assertError(expected: Boolean) {
        val hasError = SemanticsMatcher.keyIsDefined(SemanticsProperties.Error)
        hex().assert(if (expected) hasError else !hasError)
    }

    /** Leaves the field the way Tab or a screen reader does. */
    private fun ComposeUiTest.leaveField() {
        onNodeWithTag(PickerTestTags.Canvas).requestFocus()
        waitForIdle()
        hex().assertIsNotFocused()
    }

    @Test
    fun everyPickerHasAnEditableField() {
        val pickers: Map<String, @Composable (ColorPickerState, (Color) -> Unit) -> Unit> = mapOf(
            "classic" to { s, c -> ClassicColorPicker(state = s, onColorChanged = c) },
            "circle" to { s, c -> CircleColorPicker(state = s, onColorChanged = c) },
            "ring" to { s, c -> RingColorPicker(state = s, onColorChanged = c) },
            "simpleRing" to { s, c -> SimpleRingColorPicker(state = s, onColorChanged = c) },
        )
        for ((name, picker) in pickers) runComposeUiTest {
            val state = ColorPickerState(seed)
            val changed = mutableListOf<Color>()
            show { picker(state) { changed += it } }
            hex().assert(hasSetTextAction())
            assertDigits("ff2e8b57")
            type("#80123456")
            assertEquals(Color(0x80123456), state.color, name)
            assertEquals(listOf(Color(0x80123456)), changed, name)
            assertDigits("80123456")
        }
    }

    @Test
    fun typingChangesTheColorLiveAndKeepsTheText() = runComposeUiTest {
        showClassic()
        type("")
        for (character in "80AbCdE") {
            hex().performTextInput(character.toString())
            waitForIdle()
        }
        assertDigits("80AbCdE")
        waitForError()
        assertError(true)
        // The first six digits were a complete code on the way.
        assertEquals(listOf(Color(0xff80abcd)), changed)
        hex().performTextInput("f")
        waitForIdle()
        assertDigits("80AbCdEf")
        assertError(false)
        assertEquals(Color(0x80abcdef), state.color)
        assertEquals(listOf(Color(0xff80abcd), Color(0x80abcdef)), changed)
        assertEquals(0, finished)
    }

    @Test
    fun sixDigitsKeepTheAlpha() = runComposeUiTest {
        state.color = Color(0x402e8b57)
        showClassic()
        type("#123456")
        assertEquals(Color(0x40123456), state.color)
        assertDigits("123456")
        press(Key.Enter)
        assertDigits("40123456")
    }

    @Test
    fun hiddenAlphaBarChangesNothing() = runComposeUiTest {
        showClassic(showAlphaBar = false)
        assertDigits("ff2e8b57")
        type("#40123456")
        assertEquals(Color(0x40123456), state.color)
        type("654321")
        assertEquals(Color(0x40654321), state.color)
    }

    @Test
    fun otherCharactersCannotBeEntered() = runComposeUiTest {
        showClassic()
        type("xyz-12 3")
        assertDigits("123")
        hex().performTextInput("g")
        waitForIdle()
        assertDigits("123")
        type(" #123456\n")
        assertDigits("123456")
        assertEquals(Color(0xff123456), state.color)
    }

    @Test
    fun invalidTextShowsAnErrorAndKeepsTheColor() = runComposeUiTest {
        showClassic()
        assertError(false)
        for (text in listOf("", "1", "12345", "1234567")) {
            type(text)
            assertDigits(text)
            waitForError()
            hex().assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, ColorPickerDefaults.labels().hexError))
        }
        assertEquals(seed, state.color)
        assertEquals(emptyList(), changed)
        assertEquals(0, finished)
    }

    @Test
    fun errorOutlineUsesTheErrorColor() = runComposeUiTest {
        var error = Color.Unspecified
        show {
            error = MaterialTheme.colorScheme.error
            ClassicColorPicker(state = state)
        }
        // The lower edge of the box: 56 dp, below the room for the label.
        val bottom = hex().pixels().height - 1
        fun outline(): Color = hex().pixels().let { it[it.width / 2, bottom] }
        assertTrue(outline().argb().toList() != error.argb().toList())
        type("12")
        waitForError()
        assertColorNear(error, outline(), tolerance = 24)
    }

    @Test
    fun leavingTheFieldClearsInvalidText() = runComposeUiTest {
        showClassic()
        type("#12")
        waitForError()
        assertError(true)
        hex().assertIsFocused()
        leaveField()
        assertDigits("ff2e8b57")
        assertError(false)
        assertEquals(seed, state.color)
        assertEquals(0, finished)
    }

    /** A hardware Enter, which is what a desktop user presses. */
    @Test
    fun enterFormatsTheTextAndFinishesOnce() = runComposeUiTest {
        showClassic()
        type("ABCDEF")
        press(Key.Enter)
        assertDigits("ffabcdef")
        assertEquals(1, finished)
        press(Key.Enter)
        leaveField()
        assertEquals(1, finished)
    }

    @Test
    fun imeDoneFormatsTheTextAndFinishesOnce() = runComposeUiTest {
        showClassic()
        type("#ABCDEF")
        hex().performImeAction()
        waitForIdle()
        assertDigits("ffabcdef")
        assertEquals(1, finished)
        type("#12")
        hex().performImeAction()
        waitForIdle()
        assertDigits("ffabcdef")
        assertEquals(1, finished)
    }

    @Test
    fun leavingTheFieldFinishesOnceOnlyAfterAChange() = runComposeUiTest {
        showClassic()
        hex().requestFocus()
        leaveField()
        assertEquals(0, finished)
        type("#123456")
        type("#654321")
        assertEquals(0, finished)
        leaveField()
        assertEquals(1, finished)
        assertDigits("ff654321")
        // The displayed code typed again is not a change.
        type("654321")
        leaveField()
        assertEquals(1, finished)
        assertEquals(listOf(Color(0xff123456), Color(0xff654321)), changed)
    }

    @Test
    fun removingTheFieldWhileTypingFinishes() = runComposeUiTest {
        var visible by mutableStateOf(true)
        show {
            if (visible) ClassicColorPicker(state = state, onColorChangeFinished = { finished++ })
        }
        type("#123456")
        visible = false
        waitForIdle()
        assertEquals(1, finished)
    }

    /** The gesture reports the end for the typed change too, so leaving the field must not report it again. */
    @Test
    fun aGestureOrSwatchAfterTypingFinishesForBoth() = runComposeUiTest {
        showClassic(palette = listOf(Color.Red))
        type("#123456")
        onNodeWithTag(PickerTestTags.Canvas).performTouchInput { dragTo(Offset(50f, 50f), Offset(120f, 80f)) }
        waitForIdle()
        assertEquals(1, finished)
        leaveField()
        assertEquals(1, finished)
        type("#123456")
        onNodeWithTag("${PickerTestTags.Palette}_0").performSemanticsAction(
            SemanticsActions.OnClick
        )
        waitForIdle()
        leaveField()
        assertEquals(2, finished)
    }

    @Test
    fun outsideChangesReplaceTheText() = runComposeUiTest {
        showClassic(palette = listOf(Color(0x80ff0000)))
        type("#12")
        waitForError()
        assertError(true)
        state.color = Color(0xff00ff00)
        waitForIdle()
        assertDigits("ff00ff00")
        assertError(false)
        type("abc")
        onNodeWithTag("${PickerTestTags.Palette}_0").performClick()
        waitForIdle()
        assertDigits("80ff0000")
        type("abc")
        onNodeWithTag(PickerTestTags.HueBar).performTouchInput { dragTo(Offset(30f, 5f), Offset(120f, 5f)) }
        waitForIdle()
        assertError(false)
    }

    /** Fails if text typed for a color is kept and comes back when the color returns to that value. */
    @Test
    fun replacedTextDoesNotComeBack() = runComposeUiTest {
        showClassic()
        type("#12")
        state.color = Color.Blue
        waitForIdle()
        state.color = seed
        waitForIdle()
        assertDigits("ff2e8b57")
    }

    @Test
    fun colorsOutsideSrgbStayUntouchedUntilTheCodeDiffers() = runComposeUiTest {
        val wide = Color(0.2f, 0.5f, 0.4f, 1f, ColorSpaces.DisplayP3)
        state.color = wide
        showClassic()
        val (_, red, green, blue) = wide.argb()
        val digits = listOf(red, green, blue).joinToString("") { it.toString(16).padStart(2, '0') }
        assertDigits("ff$digits")
        type(digits.uppercase())
        assertDigits(digits.uppercase())
        assertEquals(wide, state.color)
        assertEquals(emptyList(), changed)
        type("#123456")
        assertEquals(Color(0xff123456), state.color)
        assertDigits("123456")
    }

    @Test
    fun keysInTheFieldDoNotMoveThePicker() = runComposeUiTest {
        showClassic()
        hex().requestFocus()
        for (key in listOf(
            Key.DirectionLeft, Key.DirectionRight, Key.DirectionUp, Key.DirectionDown,
            Key.MoveHome, Key.MoveEnd, Key.PageUp, Key.PageDown,
        )) {
            hex().performKeyInput { pressKey(key) }
            waitForIdle()
            assertEquals(seed, state.color, "$key")
        }
        assertEquals(emptyList(), changed)
    }

    @Test
    fun labelsNameTheFieldAndTheError() = runComposeUiTest {
        val labels = ColorPickerDefaults.labels(hexField = "F", hexError = "E")
        show { ClassicColorPicker(state = state, labels = labels) }
        hex().assertTextContains("F")
        type("1")
        waitForError()
        hex().assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "E"))
    }

    /** Fails if the field does not take the content color of its surface, as the text before it did. */
    @Test
    fun textFollowsTheContentColor() = runComposeUiTest {
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface { Column { ClassicColorPicker(state = state) } }
            }
        }
        waitForIdle()
        val pixels = hex().pixels()
        val light = (0 until pixels.height).any { y ->
            (pixels.width / 8 until pixels.width * 7 / 8).any { x ->
                val (_, r, g, b) = pixels[x, y].argb()
                y > pixels.height / 4 && y < pixels.height * 3 / 4 && r > 180 && g > 180 && b > 180
            }
        }
        assertTrue(light, "no light text on the dark surface")
    }

    @Test
    fun worksInsideTheContainers() {
        val containers: Map<String, @Composable (@Composable () -> Unit) -> Unit> = mapOf(
            "dialog" to { content -> ColorPickerDialog(show = true, onDismissRequest = {}, content = content) },
            "sheet" to { content -> ColorPickerBottomSheet(show = true, onDismissRequest = {}, content = content) },
        )
        for ((name, container) in containers) runComposeUiTest {
            val state = ColorPickerState(seed)
            var finished = 0
            show { container { ClassicColorPicker(state = state, onColorChangeFinished = { finished++ }) } }
            hex().performClick()
            waitForIdle()
            hex().assertIsFocused()
            type("#80123456")
            assertEquals(Color(0x80123456), state.color, name)
            press(Key.Enter)
            assertEquals(1, finished, name)
            assertDigits("80123456")
        }
    }
}
