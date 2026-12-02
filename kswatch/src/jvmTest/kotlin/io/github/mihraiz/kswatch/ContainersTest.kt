package io.github.mihraiz.kswatch

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.mihraiz.kswatch.helper.PickerTestTags
import io.github.mihraiz.kswatch.pickers.ClassicColorPicker
import io.github.mihraiz.kswatch.pickers.RingColorPicker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

private typealias Container = @Composable (
    show: Boolean, onDismissRequest: () -> Unit, containerColor: Color, content: @Composable () -> Unit,
) -> Unit

private val dialogContainer: Container = { show, dismiss, color, content ->
    ColorPickerDialog(show = show, onDismissRequest = dismiss, containerColor = color, content = content)
}
private val sheetContainer: Container = { show, dismiss, color, content ->
    ColorPickerBottomSheet(show = show, onDismissRequest = dismiss, containerColor = color, content = content)
}
private val containers = mapOf("dialog" to dialogContainer, "sheet" to sheetContainer)

@OptIn(ExperimentalTestApi::class)
class ContainersTest {

    private val seed = Color(0xff2e8b57)

    private fun forEachContainer(block: ComposeUiTest.(name: String, container: Container) -> Unit) {
        for ((name, container) in containers) runComposeUiTest { block(name, container) }
    }

    @Test
    fun showsAndHidesContent() = forEachContainer { name, container ->
        val state = ColorPickerState(seed)
        var show by mutableStateOf(false)
        var picked: Color? = null
        setContent {
            MaterialTheme {
                container(show, { show = false }, MaterialTheme.colorScheme.surface) {
                    ClassicColorPicker(state = state, onConfirm = { picked = it; show = false })
                }
            }
        }
        waitForIdle()
        onNodeWithTag(PickerTestTags.Hex).assertDoesNotExist()
        show = true
        waitForIdle()
        onNodeWithTag(PickerTestTags.Hex).assertExists()
        onNodeWithTag(PickerTestTags.Confirm).performClick()
        waitForIdle()
        assertEquals(state.color, picked, name)
        onNodeWithTag(PickerTestTags.Hex).assertDoesNotExist()
    }

    @Test
    fun pickerWorksInside() = forEachContainer { name, container ->
        val state = ColorPickerState(seed)
        setContent {
            MaterialTheme {
                container(true, {}, MaterialTheme.colorScheme.surface) { ClassicColorPicker(state = state) }
            }
        }
        waitForIdle()
        onNodeWithTag(PickerTestTags.Canvas).performTouchInput { click() }
        waitForIdle()
        assertNotEquals(seed, state.color, name)
    }

    @Test
    fun containersProvideLegibleContentColorInDarkTheme() {
        for ((scheme, label) in listOf(darkColorScheme() to "dark", lightColorScheme() to "light")) {
            forEachContainer { name, container ->
                var captured: Color? = null
                setContent {
                    MaterialTheme(colorScheme = scheme) {
                        container(true, {}, MaterialTheme.colorScheme.surface) {
                            captured = LocalContentColor.current
                        }
                    }
                }
                waitForIdle()
                assertEquals(scheme.onSurface, captured, "$label $name")
            }
        }
    }

    @Test
    fun customContainerColorDrivesContentColor() = forEachContainer { name, container ->
        var captured: Color? = null
        setContent {
            MaterialTheme(colorScheme = lightColorScheme()) {
                container(true, {}, MaterialTheme.colorScheme.primary) {
                    captured = LocalContentColor.current
                }
            }
        }
        waitForIdle()
        assertEquals(lightColorScheme().onPrimary, captured, name)
    }

    @Test
    fun confirmIsReachableByScrollingInAShortWindow() {
        for ((name, container) in containers) runDesktopComposeUiTest(400, 300) {
            val state = ColorPickerState(seed)
            var show by mutableStateOf(true)
            var picked: Color? = null
            setContent {
                MaterialTheme {
                    container(show, { show = false }, MaterialTheme.colorScheme.surface) {
                        RingColorPicker(
                            state = state,
                            palette = List(12) { Color(0xff000000 + it * 0x151515L) },
                            onConfirm = { picked = it; show = false },
                        )
                    }
                }
            }
            waitForIdle()
            onNodeWithTag(PickerTestTags.Confirm).performScrollTo().performClick()
            waitForIdle()
            assertEquals(state.color, picked, name)
            onNodeWithTag(PickerTestTags.Hex).assertDoesNotExist()
        }
    }

    private fun ComposeUiTest.scrollableContent(container: Container, state: ColorPickerState) {
        setContent {
            MaterialTheme {
                container(true, {}, MaterialTheme.colorScheme.surface) {
                    ClassicColorPicker(state = state, palette = List(12) { Color.Red })
                }
            }
        }
        waitForIdle()
    }

    private fun ComposeUiTest.canvasTop() = onNodeWithTag(PickerTestTags.Canvas).getUnclippedBoundsInRoot().top

    @Test
    fun verticalDragOnTheCanvasPicksInsteadOfScrolling() {
        for ((name, container) in containers) {
            // Precondition and control: the content overflows and a drag beside the canvas scrolls it.
            runDesktopComposeUiTest(400, 300) {
                scrollableContent(container, ColorPickerState(seed))
                onNodeWithTag("${PickerTestTags.Palette}_11").assertIsNotDisplayed()
                val top = canvasTop()
                onNodeWithTag(PickerTestTags.Canvas).performTouchInput {
                    dragTo(Offset(-16f, height * 0.75f), Offset(-16f, height * 0.15f))
                }
                waitForIdle()
                assertNotEquals(top, canvasTop(), "$name: control drag beside the canvas did not scroll")
            }
            // A drag that starts on the canvas picks and never moves the container, in both directions.
            // Positions as fractions of the canvas size, which follows the container width.
            for ((from, to) in listOf(Offset(0.5f, 0.8f) to Offset(0.5f, 0.2f), Offset(0.5f, 0.2f) to Offset(0.5f, 0.8f))) {
                runDesktopComposeUiTest(400, 300) {
                    val state = ColorPickerState(seed)
                    scrollableContent(container, state)
                    val top = canvasTop()
                    onNodeWithTag(PickerTestTags.Canvas).performTouchInput {
                        fun at(f: Offset) = Offset(f.x * width, f.y * height)
                        down(at(from))
                        for (i in 1..8) moveTo(at(lerp(from, to, i / 8f)))
                    }
                    waitForIdle()
                    assertEquals(top, canvasTop(), "$name $from -> $to")
                    assertNotEquals(seed, state.color, "$name $from -> $to")
                    onNodeWithTag(PickerTestTags.Canvas).performTouchInput { up() }
                    waitForIdle()
                }
            }
        }
    }

    @Test
    fun sheetAnimatesOut() = runComposeUiTest {
        var show by mutableStateOf(true)
        setContent {
            MaterialTheme {
                ColorPickerBottomSheet(show = show, onDismissRequest = { show = false }) { ClassicColorPicker() }
            }
        }
        waitForIdle()
        onNodeWithTag(PickerTestTags.Hex).assertExists()
        mainClock.autoAdvance = false
        show = false
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeByFrame()
        onNodeWithTag(PickerTestTags.Hex).assertExists()
        mainClock.autoAdvance = true
        waitForIdle()
        onNodeWithTag(PickerTestTags.Hex).assertDoesNotExist()
        // The remembered sheet state survives the hide; showing again expands it.
        show = true
        waitForIdle()
        onNodeWithTag(PickerTestTags.Hex).assertIsDisplayed()
    }

    @Test
    fun sheetReopensWhenShowReturnsDuringHide() = runComposeUiTest {
        var show by mutableStateOf(true)
        setContent {
            MaterialTheme {
                ColorPickerBottomSheet(show = show, onDismissRequest = { show = false }) { ClassicColorPicker() }
            }
        }
        waitForIdle()
        mainClock.autoAdvance = false
        show = false
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeByFrame()
        show = true
        mainClock.autoAdvance = true
        waitForIdle()
        onNodeWithTag(PickerTestTags.Hex).assertExists().assertIsDisplayed()
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun hostSheetStateIsUsed() = runComposeUiTest {
        var show by mutableStateOf(false)
        lateinit var sheetState: SheetState
        setContent {
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            MaterialTheme {
                ColorPickerBottomSheet(show = show, onDismissRequest = { show = false }, sheetState = sheetState) {
                    ClassicColorPicker()
                }
            }
        }
        waitForIdle()
        assertFalse(sheetState.isVisible)
        show = true
        waitForIdle()
        assertTrue(sheetState.isVisible)
        show = false
        waitForIdle()
        assertFalse(sheetState.isVisible)
        onNodeWithTag(PickerTestTags.Hex).assertDoesNotExist()
    }

    @OptIn(ExperimentalMaterial3Api::class)
    private fun ComposeUiTest.hidingSheet(content: @Composable () -> Unit): Pair<SheetState, CoroutineScope> {
        var show by mutableStateOf(true)
        lateinit var sheetState: SheetState
        lateinit var scope: CoroutineScope
        setContent {
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            scope = rememberCoroutineScope()
            MaterialTheme {
                ColorPickerBottomSheet(show = show, onDismissRequest = { show = false }, sheetState = sheetState) {
                    content()
                }
            }
        }
        waitForIdle()
        mainClock.autoAdvance = false
        show = false
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeByFrame()
        return sheetState to scope
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun sheetHidesWhenAnotherSheetOperationInterruptsTheHide() = runComposeUiTest {
        val (sheetState, scope) = hidingSheet { ClassicColorPicker() }
        // A competing operation on the sheet state cancels the running hide().
        scope.launch { sheetState.show() }
        mainClock.autoAdvance = true
        waitForIdle()
        onNodeWithTag(PickerTestTags.Hex).assertDoesNotExist()
        assertEquals(SheetValue.Hidden, sheetState.currentValue)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun sheetHidesWhenADragInterruptsTheHide() = runComposeUiTest {
        val (sheetState, _) = hidingSheet { Box(Modifier.fillMaxWidth().height(200.dp).testTag("body")) }
        // Touching the sheet during the hide animation starts a drag at once; dragging it back up and
        // releasing settles it open while show is false.
        onNodeWithTag("body").performTouchInput {
            down(center)
            for (i in 1..8) moveBy(Offset(0f, -40f))
            up()
        }
        mainClock.autoAdvance = true
        waitForIdle()
        onNodeWithTag("body").assertDoesNotExist()
        assertEquals(SheetValue.Hidden, sheetState.currentValue)
    }

    @Test
    @OptIn(ExperimentalMaterial3Api::class)
    fun modifierIsApplied() {
        var sheetState: SheetState? = null
        val tagged: Map<String, @Composable (@Composable () -> Unit) -> Unit> = mapOf(
            "dialog" to { content ->
                ColorPickerDialog(show = true, onDismissRequest = {}, modifier = Modifier.testTag("container"), content = content)
            },
            "sheet" to { content ->
                val state = rememberModalBottomSheetState(skipPartiallyExpanded = true).also { sheetState = it }
                ColorPickerBottomSheet(
                    show = true,
                    onDismissRequest = {},
                    sheetState = state,
                    modifier = Modifier.testTag("container"),
                    content = content,
                )
            },
        )
        for ((name, container) in tagged) runComposeUiTest {
            sheetState = null
            setContent { MaterialTheme { container { ClassicColorPicker() } } }
            waitForIdle()
            onNode(hasTestTag(PickerTestTags.Hex) and hasAnyAncestor(hasTestTag("container"))).assertExists()
            // material3 applies the sheet's modifier before the layout that moves the sheet to its
            // offset, so the tagged node keeps the sheet's size at the top of the window. Shift it by
            // the sheet offset to get the visible sheet.
            val offset = with(density) { (sheetState?.requireOffset() ?: 0f).toDp() }
            val outer = onNodeWithTag("container").getUnclippedBoundsInRoot()
            val hex = onNodeWithTag(PickerTestTags.Hex).getUnclippedBoundsInRoot()
            assertTrue(
                hex.left >= outer.left && hex.right <= outer.right &&
                    hex.top >= outer.top + offset && hex.bottom <= outer.bottom + offset,
                "$name: container $outer at offset $offset does not contain hex $hex",
            )
        }
    }
}
