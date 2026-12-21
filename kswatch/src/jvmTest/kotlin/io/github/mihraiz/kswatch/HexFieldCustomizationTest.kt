package io.github.mihraiz.kswatch

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.width
import io.github.mihraiz.kswatch.helper.PickerTestTags
import io.github.mihraiz.kswatch.pickers.CircleColorPicker
import io.github.mihraiz.kswatch.pickers.ClassicColorPicker
import io.github.mihraiz.kswatch.pickers.RingColorPicker
import io.github.mihraiz.kswatch.pickers.SimpleRingColorPicker
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val Label = "Hex code"
private const val Placeholder = "AARRGGBB"
private const val Message = "Enter 6 or 8 hex digits"

/** Label, error message, input limits, styling and the slot of the hex field. */
@OptIn(ExperimentalTestApi::class)
class HexFieldCustomizationTest {

    private val seed = Color(0xff2e8b57)
    private val state = ColorPickerState(seed)
    private val changed = mutableListOf<Color>()
    private var finished = 0

    private fun ComposeUiTest.hex() = onNodeWithTag(PickerTestTags.Hex)
    private fun ComposeUiTest.message() = onNodeWithTag(PickerTestTags.HexError, useUnmergedTree = true)

    private fun ComposeUiTest.show(content: @Composable () -> Unit) {
        setContent { MaterialTheme { content() } }
        waitForIdle()
    }

    private fun ComposeUiTest.showClassic(
        labels: ColorPickerLabels = ColorPickerDefaults.labels(),
        style: @Composable () -> ClassicColorPickerStyle = { ColorPickerDefaults.classicStyle() },
    ) = show {
        ClassicColorPicker(
            state = state, labels = labels, style = style(),
            onColorChanged = { changed += it }, onColorChangeFinished = { finished++ },
        )
    }

    /** A picker with a custom field; the state of the field is returned. */
    private fun ComposeUiTest.showSlot(slot: @Composable (HexFieldState) -> Unit): HexFieldState {
        lateinit var fieldState: HexFieldState
        show {
            ClassicColorPicker(
                state = state,
                hexField = { field ->
                    fieldState = field
                    slot(field)
                },
                onColorChanged = { changed += it }, onColorChangeFinished = { finished++ },
            )
        }
        return fieldState
    }

    private fun ComposeUiTest.type(text: String) {
        hex().performTextReplacement(text)
        waitForIdle()
    }

    private fun ComposeUiTest.pass(millis: Long) {
        mainClock.advanceTimeBy(millis)
        waitForIdle()
    }

    private fun ComposeUiTest.leaveField() {
        onNodeWithTag(PickerTestTags.Canvas).requestFocus()
        waitForIdle()
    }

    // ---- Prefix and length ----

    @Test
    fun thePrefixCannotBeSelectedOrDeleted() = runComposeUiTest {
        showClassic()
        hex().requestFocus()
        hex().performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.A) } }
        waitForIdle()
        hex().assert(SemanticsMatcher.expectValue(SemanticsProperties.TextSelectionRange, TextRange(0, 8)))
        hex().performKeyInput { pressKey(Key.Backspace) }
        waitForIdle()
        hex().assertHexDigits("")
        hex().performKeyInput {
            pressKey(Key.Backspace)
            pressKey(Key.Delete)
        }
        waitForIdle()
        hex().assertHexDigits("")
    }

    @Test
    fun aTypedOrPastedHashIsDropped() = runComposeUiTest {
        showClassic()
        type("")
        for (character in "#12") hex().performTextInput(character.toString())
        waitForIdle()
        hex().assertHexDigits("12")
        type("#80123456")
        hex().assertHexDigits("80123456")
        assertEquals(Color(0x80123456), state.color)
    }

    @Test
    fun moreThanEightDigitsCannotBeEntered() = runComposeUiTest {
        showClassic()
        hex().performTextInput("1")
        waitForIdle()
        hex().assertHexDigits("ff2e8b57")
        type("#112233445")
        hex().assertHexDigits("ff2e8b57")
        assertEquals(seed, state.color)
        assertEquals(emptyList(), changed)
    }

    // ---- Label and error message ----

    /** What is merged into the field, without the code itself. */
    private fun texts(node: SemanticsNodeInteraction): List<String> = node.fetchSemanticsNode().config.let { config ->
        config[SemanticsProperties.Text].map { it.text } - config[SemanticsProperties.EditableText].text
    }

    @Test
    fun theLabelNamesTheField() = runComposeUiTest {
        showClassic()
        // Material merges the label into the field. It is there once, and no description repeats it.
        assertEquals(listOf("#", Label), texts(hex()).sorted())
        hex().assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
    }

    @Test
    fun thePlaceholderShowsWhileTheFocusedFieldIsEmpty() = runComposeUiTest {
        showClassic()
        assertFalse(Placeholder in texts(hex()))
        type("")
        assertEquals(listOf("#", Placeholder, Label), texts(hex()).sorted())
        type("1")
        assertFalse(Placeholder in texts(hex()))
    }

    @Test
    fun emptyTextsLeaveTheirPartsOut() = runComposeUiTest {
        showClassic(labels = ColorPickerDefaults.labels(hexField = "", hexPlaceholder = "", hexError = ""))
        type("")
        val height = hex().getUnclippedBoundsInRoot().height
        pass(1_100)
        assertEquals(listOf("#"), texts(hex()))
        // Material's own error text still tells a screen reader about the error.
        hex().assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Error))
        assertEquals(height, hex().getUnclippedBoundsInRoot().height)
    }

    @Test
    fun theMessageIsAnnouncedOnce() = runComposeUiTest {
        showClassic()
        type("1")
        pass(1_100)
        hex().assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, Message))
        message().assertExists()
        // Shown, but not merged into the texts of the field, which would be read next to the error.
        assertEquals(listOf("#", Label), texts(hex()).sorted())
    }

    @Test
    fun theErrorAppearsOneSecondAfterTheLastEdit() = runComposeUiTest {
        mainClock.autoAdvance = false
        showClassic()
        mainClock.advanceTimeBy(200)
        val hasError = SemanticsMatcher.keyIsDefined(SemanticsProperties.Error)
        fun assertShown(shown: Boolean) {
            if (shown) message().assertExists() else message().assertDoesNotExist()
            hex().assert(if (shown) hasError else !hasError)
        }
        hex().performTextReplacement("12")
        mainClock.advanceTimeBy(900)
        assertShown(false)
        // Another edit restarts the wait.
        hex().performTextReplacement("123")
        mainClock.advanceTimeBy(900)
        assertShown(false)
        mainClock.advanceTimeBy(200)
        assertShown(true)
        // An edit clears the error, also when the text it leads to was in error before.
        hex().performTextReplacement("12")
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeByFrame()
        assertShown(false)
        hex().performTextReplacement("123")
        mainClock.advanceTimeBy(500)
        assertShown(false)
        mainClock.advanceTimeBy(700)
        assertShown(true)
    }

    @Test
    fun theErrorIsClearedByAValidCodeEnterLeavingAndOutsideChanges() = runComposeUiTest {
        showClassic()
        val clearing = mapOf<String, () -> Unit>(
            "valid code" to { type("123456") },
            "Enter" to { hex().performKeyInput { pressKey(Key.Enter) } },
            "leaving" to { leaveField() },
            "outside change" to { state.color = Color.Cyan },
        )
        for ((name, clear) in clearing) {
            type("")
            pass(1_100)
            try {
                message().assertExists()
                clear()
                waitForIdle()
                message().assertDoesNotExist()
                pass(2_000)
                message().assertDoesNotExist()
            } catch (e: AssertionError) {
                throw AssertionError("$name: ${e.message}", e)
            }
        }
    }

    @Test
    fun theSwatchStaysLevelWithTheInputAndTheMessageWraps() {
        val long = "Bitte genau 6 oder 8 hexadezimale Ziffern eingeben"
        val labels = ColorPickerDefaults.labels(hexError = long)
        val pickers: Map<String, @Composable () -> Unit> = mapOf(
            "classic" to { ClassicColorPicker(state = state, labels = labels, onConfirm = {}) },
            "circle" to { CircleColorPicker(state = state, labels = labels, onConfirm = {}) },
            "ring" to { RingColorPicker(state = state, labels = labels, onConfirm = {}) },
            "simpleRing" to { SimpleRingColorPicker(state = state, labels = labels, onConfirm = {}) },
        )
        for ((name, picker) in pickers) runComposeUiTest {
            show { Box(Modifier.testTag("root")) { picker() } }
            fun swatch() = onNodeWithTag(PickerTestTags.PreviewSwatch).getUnclippedBoundsInRoot()
            fun root() = onNodeWithTag("root").getUnclippedBoundsInRoot()
            val before = swatch()
            val width = root().width
            val box = hex().getUnclippedBoundsInRoot()
            // The box is the lowest 56 dp, the label needs a little room above it.
            assertEquals(box.bottom.value - 28f, (before.top + before.bottom).value / 2, 1f, name)
            assertEquals(root().right, box.right, name)
            for (text in listOf("1", "")) {
                type(text)
                pass(1_100)
                val message = message().getUnclippedBoundsInRoot()
                assertEquals(before, swatch(), name)
                assertEquals(width, root().width, name)
                assertTrue(message.right <= box.right && message.top >= box.bottom, "$name: $message")
                if (width == 200.dp) assertTrue(message.height > 24.dp, "$name: the message did not wrap: $message")
            }
        }
    }

    /** Compares with the drawn outline, in pixels, at densities that round 42 and 56 dp to even and odd sizes. */
    @Test
    fun theSwatchIsCenteredOnTheOutline() {
        for (density in listOf(1f, 1.25f, 1.375f, 2f, 2.625f)) runDesktopComposeUiTest(width = 700, height = 1400) {
            show {
                CompositionLocalProvider(LocalDensity provides Density(density)) {
                    Box(Modifier.testTag("root")) {
                        ClassicColorPicker(
                            state = state,
                            style = ColorPickerDefaults.classicStyle(
                                hexField = ColorPickerDefaults.hexFieldStyle(
                                    colors = OutlinedTextFieldDefaults.colors(
                                        unfocusedBorderColor = Color.Red, focusedBorderColor = Color.Red,
                                        errorBorderColor = Color.Red,
                                    ),
                                ),
                            ),
                        )
                    }
                }
            }
            fun check(name: String): Rect {
                val swatch = onNodeWithTag(PickerTestTags.PreviewSwatch).fetchSemanticsNode().boundsInRoot
                val field = hex().fetchSemanticsNode().boundsInRoot
                val pixels = onNodeWithTag("root").pixels()
                // Right of the label and left of the rounded corner.
                val x = field.right - 12 * density
                val rows = (field.top.toInt() until field.bottom.toInt())
                    .filter { pixels.pixelIs(x, it.toFloat(), Color.Red) }
                val outline = rows.first() to rows.last() + 1
                val outlineCenter = (outline.first + outline.second) / 2f
                val swatchCenter = (swatch.top + swatch.bottom) / 2f
                assertEquals(outlineCenter, swatchCenter, 0.5f, "$name at $density")
                assertEquals(swatch.width, swatch.height)
                return swatch
            }
            val normal = check("normal")
            type("1")
            pass(1_100)
            message().assertExists()
            assertEquals(normal, check("error"))
        }
    }

    /** A field of the app reports no box, so it is centered as a whole. */
    @Test
    fun aCustomFieldIsCenteredOnTheSwatch() {
        for (height in listOf(20.dp, 100.dp)) runComposeUiTest {
            showSlot { Box(Modifier.size(40.dp, height).testTag("custom")) }
            val swatch = onNodeWithTag(PickerTestTags.PreviewSwatch).getUnclippedBoundsInRoot()
            val custom = onNodeWithTag("custom").getUnclippedBoundsInRoot()
            assertEquals(swatch.top + swatch.bottom, custom.top + custom.bottom)
        }
    }

    @Test
    fun aFullCodeFitsAt200Dp() {
        for (digits in listOf("ff2e8b57", "DDDDDDDD", "88888888")) runComposeUiTest {
            showClassic()
            type(digits)
            val layouts = mutableListOf<TextLayoutResult>()
            hex().performSemanticsAction(SemanticsActions.GetTextLayoutResult) { assertTrue(it(layouts)) }
            val prefix = onNodeWithText("#", useUnmergedTree = true).getUnclippedBoundsInRoot()
            val free = hex().getUnclippedBoundsInRoot().right - 16.dp - prefix.right - 2.dp
            val used = with(density) { layouts.single().getLineRight(0).toDp() }
            assertTrue(used + 2.dp <= free, "$digits needs $used of $free")
        }
    }

    @Test
    fun theCodeReadsLeftToRightInARightToLeftLayout() = runComposeUiTest {
        show {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                ClassicColorPicker(state = state)
            }
        }
        val field = hex().getUnclippedBoundsInRoot()
        val prefix = onNodeWithText("#", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue(prefix.left - field.left < 24.dp, "$prefix in $field")
        assertTrue(field.right < onNodeWithTag(PickerTestTags.PreviewSwatch).getUnclippedBoundsInRoot().left)
    }

    // ---- Undo ----

    @Test
    fun undoKeepsTextAndColorInStep() = runComposeUiTest {
        val field = showSlot { ColorPickerDefaults.HexField(it) }
        type("123456")
        assertEquals(Color(0xff123456), state.color)
        field.textFieldState.undoState.undo()
        waitForIdle()
        hex().assertHexDigits("ff2e8b57")
        assertEquals(seed, state.color)
    }

    @Test
    fun undoCannotRestoreTextReplacedFromOutside() = runComposeUiTest {
        val field = showSlot { ColorPickerDefaults.HexField(it) }
        type("123456")
        state.color = Color.Cyan
        waitForIdle()
        assertFalse(field.textFieldState.undoState.canUndo)
        hex().performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.Z) } }
        waitForIdle()
        hex().assertHexDigits("ff00ffff")
        assertEquals(Color.Cyan, state.color)
    }

    // ---- Style ----

    private fun PixelMap.contains(color: Color): Boolean =
        (0 until height).any { y -> (0 until width).any { x -> pixelIs(x.toFloat(), y.toFloat(), color, 12) } }

    /** Large bold glyphs, so every color covers whole pixels. */
    private val large = TextStyle(fontSize = 32.sp, fontWeight = FontWeight.Black)

    private val text = Color(0xffff00ff)
    private val prefix = Color(0xff008000)
    private val container = Color(0xffffff00)
    private val other = Color(0xff0000ff)

    @Test
    fun colorsAndTextStyleReachTheField() = runComposeUiTest {
        show {
            ClassicColorPicker(
                state = state,
                style = ColorPickerDefaults.classicStyle(
                    pickerSize = 360.dp,
                    hexTextStyle = large,
                    hexField = ColorPickerDefaults.hexFieldStyle(
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedTextColor = text, unfocusedPrefixColor = prefix,
                            unfocusedContainerColor = container, focusedContainerColor = other,
                        ),
                    ),
                ),
            )
        }
        val pixels = hex().pixels()
        for (color in listOf(text, prefix, container)) assertTrue(pixels.contains(color), "$color")
        assertFalse(pixels.contains(other))
        hex().requestFocus()
        waitForIdle()
        assertTrue(hex().pixels().contains(other))
    }

    @Test
    fun aColorInHexTextStyleWins() = runComposeUiTest {
        show {
            ClassicColorPicker(
                state = state,
                style = ColorPickerDefaults.classicStyle(
                    pickerSize = 360.dp,
                    hexTextStyle = large.copy(color = text),
                    hexField = ColorPickerDefaults.hexFieldStyle(
                        colors = OutlinedTextFieldDefaults.colors(unfocusedTextColor = other),
                    ),
                ),
            )
        }
        assertTrue(hex().pixels().contains(text))
        assertFalse(hex().pixels().contains(other))
    }

    @Test
    fun shapeReachesTheField() = runComposeUiTest {
        showClassic {
            ColorPickerDefaults.classicStyle(
                hexField = ColorPickerDefaults.hexFieldStyle(
                    shape = CutCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Color.Red),
                ),
            )
        }
        val pixels = hex().pixels()
        assertFalse(pixels.pixelIs(3f, pixels.height - 4f, Color.Red))
        pixels.assertPixel(pixels.width / 2f, pixels.height - 4f, Color.Red)
    }

    // ---- Slot ----

    @Test
    fun aMaterialFieldWorksInTheSlot() = runComposeUiTest {
        val field = showSlot { hexState ->
            OutlinedTextField(
                state = hexState.textFieldState,
                modifier = Modifier.testTag(PickerTestTags.Hex),
                prefix = { Text("#") },
                isError = hexState.isError,
                inputTransformation = hexState.inputTransformation,
                keyboardOptions = hexState.keyboardOptions,
                onKeyboardAction = hexState.onKeyboardAction,
                lineLimits = TextFieldLineLimits.SingleLine,
            )
        }
        onNodeWithText(Label).assertDoesNotExist()
        type("#80ABCDEF")
        assertEquals("80ABCDEF", field.textFieldState.text.toString())
        assertEquals(Color(0x80abcdef), state.color)
        type("#112233445")
        assertEquals("80ABCDEF", field.textFieldState.text.toString())
        hex().performImeAction()
        waitForIdle()
        assertEquals("80abcdef", field.textFieldState.text.toString())
        assertEquals(1, finished)
        type("12")
        assertFalse(field.isError)
        pass(1_100)
        assertTrue(field.isError)
        leaveField()
        assertFalse(field.isError)
        assertEquals("80abcdef", field.textFieldState.text.toString())
        type("654321")
        leaveField()
        assertEquals(2, finished)
        assertEquals("80654321", field.textFieldState.text.toString())
        state.color = Color.Red
        waitForIdle()
        assertEquals("ffff0000", field.textFieldState.text.toString())
        assertEquals(listOf(Color(0x80abcdef), Color(0x80654321)), changed)
    }

    @Test
    fun theBuiltInFieldCanBeWrapped() = runComposeUiTest {
        val field = showSlot { hexState ->
            Row {
                ColorPickerDefaults.HexField(
                    hexState, Modifier.weight(1f).testTag("mine"),
                    label = "Mine", placeholder = "", errorMessage = "Wrong",
                )
                TextButton(
                    onClick = { hexState.textFieldState.setTextAndPlaceCursorAtEnd("112233") },
                    modifier = Modifier.testTag("button"),
                ) { Text("Set") }
            }
        }
        onNodeWithTag("button").assertIsDisplayed()
        onNodeWithTag("mine").assertTextContains("Mine").performTextReplacement("654321")
        waitForIdle()
        assertEquals(Color(0xff654321), state.color)
        // Moving on to a neighbor in the slot leaves the field too.
        onNodeWithTag("button").requestFocus()
        waitForIdle()
        onNodeWithTag("button").assert(isFocused())
        assertEquals("ff654321", field.textFieldState.text.toString())
        assertEquals(1, finished)
        // Text set by the app is applied like typed text.
        field.textFieldState.setTextAndPlaceCursorAtEnd("112233")
        waitForIdle()
        assertEquals(Color(0xff112233), state.color)
        leaveField()
        assertEquals(2, finished)
    }

    @Test
    fun aCodeSetByTheAppWithoutFocusIsAFinishedChange() = runComposeUiTest {
        val field = showSlot { ColorPickerDefaults.HexField(it) }
        field.textFieldState.setTextAndPlaceCursorAtEnd("112233")
        waitForIdle()
        assertEquals(listOf(Color(0xff112233)), changed)
        assertEquals(1, finished)
        hex().assertHexDigits("ff112233")
    }

    @Test
    fun everyPickerTakesASlot() {
        val pickers: Map<String, @Composable (@Composable (HexFieldState) -> Unit) -> Unit> = mapOf(
            "classic" to { slot -> ClassicColorPicker(state = state, hexField = slot) },
            "circle" to { slot -> CircleColorPicker(state = state, hexField = slot) },
            "ring" to { slot -> RingColorPicker(state = state, hexField = slot) },
            "simpleRing" to { slot -> SimpleRingColorPicker(state = state, hexField = slot) },
        )
        for ((name, picker) in pickers) runComposeUiTest {
            show { picker { Text("custom ${it.textFieldState.text}") } }
            try {
                onNodeWithText("custom ff2e8b57").assertExists()
                hex().assertDoesNotExist()
            } catch (e: AssertionError) {
                throw AssertionError("$name: ${e.message}", e)
            }
        }
    }

    /** Fails if the slot is the last parameter: the lambda of existing calls would silently become the slot. */
    @Test
    fun aTrailingLambdaIsStillTheFinishCallback() = runComposeUiTest {
        show { ClassicColorPicker(state = state) { finished++ } }
        type("123456")
        hex().performImeAction()
        waitForIdle()
        assertEquals(1, finished)
    }
}
