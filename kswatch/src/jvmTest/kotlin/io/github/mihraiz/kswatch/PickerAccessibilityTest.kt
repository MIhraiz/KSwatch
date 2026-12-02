package io.github.mihraiz.kswatch

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.mihraiz.kswatch.helper.Axis
import io.github.mihraiz.kswatch.helper.pickerArea
import io.github.mihraiz.kswatch.helper.pickerSlider
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * The shared accessibility modifiers on a bare box, for the paths the Classic picker does not use:
 * wrapping axes, Home/End on a wrapping axis, an axis with step 0, key-up routing and focus loss.
 */
@OptIn(ExperimentalTestApi::class)
class PickerAccessibilityTest {

    private val events = mutableListOf<Pair<KeyEventType, Key>>()
    private var finished = 0
    private val focused = mutableStateOf(false)

    private fun record(event: KeyEvent): Boolean {
        events += event.type to event.key
        return false
    }

    private fun seenDown(key: Key) = (KeyEventType.KeyDown to key) in events
    private fun seenUp(key: Key) = (KeyEventType.KeyUp to key) in events

    private fun ComposeUiTest.press(node: SemanticsNodeInteraction, key: Key) {
        events.clear()
        node.requestFocus()
        node.performKeyInput { pressKey(key) }
        waitForIdle()
    }

    private fun near(expected: Float, actual: Float, message: String) =
        assertTrue(abs(expected - actual) < 1e-4f, "$message: expected $expected, was $actual")

    private fun ComposeUiTest.slider(value: MutableState<Float>, wraps: Boolean): SemanticsNodeInteraction {
        setContent {
            Column(Modifier.onKeyEvent(::record)) {
                Box(
                    Modifier.size(100.dp).testTag("slider").pickerSlider(
                        axis = Axis("X", { value.value }, { value.value = it }, 0.01f, 0.1f, wraps),
                        displayMax = 360f,
                        onFinished = { finished++ },
                        focused = focused,
                    )
                )
                Box(Modifier.size(10.dp).testTag("other").focusable())
            }
        }
        waitForIdle()
        return onNodeWithTag("slider")
    }

    private fun ComposeUiTest.area(h: MutableState<Float>, v: MutableState<Float>, vStep: Float): SemanticsNodeInteraction {
        setContent {
            Box(Modifier.onKeyEvent(::record)) {
                Box(
                    Modifier.size(100.dp).testTag("area").pickerArea(
                        label = "Area",
                        stateDescription = { "state" },
                        horizontal = Axis("Hue", { h.value }, { h.value = it }, 0.01f, 0.1f, wraps = true),
                        vertical = Axis("Value", { v.value }, { v.value = it }, vStep, vStep),
                        labels = ColorPickerDefaults.labels(),
                        onFinished = { finished++ },
                        focused = focused,
                    )
                )
            }
        }
        waitForIdle()
        return onNodeWithTag("area")
    }

    @Test
    fun wrappingSliderWrapsAndAlwaysConsumesArrows() = runComposeUiTest {
        val value = mutableStateOf(0.995f)
        val node = slider(value, wraps = true)
        press(node, Key.DirectionRight)
        near(0.005f, value.value, "Right past 1")
        assertFalse(seenDown(Key.DirectionRight), "Right on a wrapping axis was not consumed")
        assertFalse(seenUp(Key.DirectionRight), "the key-up of a used key was not consumed")
        value.value = 0f
        press(node, Key.DirectionLeft)
        near(0.99f, value.value, "Left past 0")
        assertFalse(seenDown(Key.DirectionLeft), "Left on a wrapping axis was not consumed")
        assertEquals(2, finished)
    }

    @Test
    fun wrappingSliderIgnoresHomeAndEnd() = runComposeUiTest {
        val value = mutableStateOf(0.5f)
        val node = slider(value, wraps = true)
        press(node, Key.MoveHome)
        press(node, Key.MoveEnd)
        near(0.5f, value.value, "Home/End moved a wrapping axis")
        assertTrue(seenDown(Key.MoveEnd) && seenUp(Key.MoveEnd), "End was consumed")
        assertEquals(0, finished)
    }

    @Test
    fun sliderLeavesUnusedKeysAndCoercesSetProgress() = runComposeUiTest {
        val value = mutableStateOf(1f)
        val node = slider(value, wraps = false)
        press(node, Key.PageUp)
        assertTrue(seenDown(Key.PageUp) && seenUp(Key.PageUp), "Page Up at 1 was consumed")
        press(node, Key.DirectionDown)
        assertTrue(seenDown(Key.DirectionDown), "Down on a slider was consumed")
        assertEquals(0, finished)
        node.performSemanticsAction(SemanticsActions.SetProgress) { assertTrue(it(-90f)) }
        near(0f, value.value, "SetProgress below the range")
        assertEquals(1, finished)
    }

    @Test
    fun focusFlagFollowsFocus() = runComposeUiTest {
        val node = slider(mutableStateOf(0.5f), wraps = false)
        assertFalse(focused.value)
        node.requestFocus()
        waitForIdle()
        assertTrue(focused.value)
        onNodeWithTag("other").requestFocus()
        waitForIdle()
        assertFalse(focused.value)
    }

    @Test
    fun losingFocusWhileAKeyIsHeldFinishes() = runComposeUiTest {
        val node = slider(mutableStateOf(0.5f), wraps = false)
        node.requestFocus()
        node.performKeyInput { keyDown(Key.DirectionRight) }
        waitForIdle()
        assertEquals(0, finished)
        onNodeWithTag("other").requestFocus()
        waitForIdle()
        assertEquals(1, finished)
    }

    @Test
    fun areaAxisWithZeroStepHasNoActionsAndLeavesItsKeys() = runComposeUiTest {
        val h = mutableStateOf(0.995f)
        val v = mutableStateOf(1f)
        val node = area(h, v, vStep = 0f)
        val actions = node.fetchSemanticsNode().config.getOrNull(SemanticsActions.CustomActions)
        assertNotNull(actions, "no custom actions")
        assertEquals(listOf("Increase Hue", "Decrease Hue"), actions.map { it.label })
        press(node, Key.DirectionUp)
        assertTrue(seenDown(Key.DirectionUp), "Up on a zero-step axis was consumed")
        press(node, Key.DirectionRight)
        near(0.005f, h.value, "Right wraps the horizontal axis")
        assertFalse(seenDown(Key.DirectionRight))
        press(node, Key.PageUp)
        assertTrue(seenDown(Key.PageUp), "Page Up on an area was consumed")
        assertEquals(1, finished)
        assertTrue(actions[1].action())
        near(0.905f, h.value, "Decrease Hue wraps by bigStep")
        assertEquals(2, finished)
    }
}
