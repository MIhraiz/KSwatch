package io.github.mihraiz.kswatch.helper

import androidx.compose.foundation.focusable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import io.github.mihraiz.kswatch.ColorPickerLabels

/** Steps of a hue control: one degree, and 30 degrees with Shift, Page Up/Down or an accessibility action. */
internal const val HueStep = 1f / 360f
internal const val HueBigStep = 30f / 360f

/** Steps of every other continuous control. */
internal const val ContinuousStep = 0.01f
internal const val ContinuousBigStep = 0.1f

/**
 * One adjustable dimension of a picker control, in 0..1. The accessibility modifiers know nothing
 * about color math: [value] is read in semantics and key handling (so it must read snapshot state
 * only), and [onValue] receives an already coerced or wrapped value and should go through the
 * picker's `update`, exactly like a drag.
 */
internal class Axis(
    val label: String,
    val value: () -> Float,
    val onValue: (Float) -> Unit,
    val step: Float,
    val bigStep: Float,
    val wraps: Boolean = false,
)

/**
 * Accessibility, focus and keys of a one-axis control: every slide bar and the ring canvas.
 * Right/Left step (Shift: big step), Page Up/Down big step, Home/End jump to 0/1 (not on a
 * wrapping axis). Apply after `pickGestures`; draw the focus ring from [focused].
 */
@Composable
internal fun Modifier.pickerSlider(
    axis: Axis,
    displayMax: Float,
    onFinished: () -> Unit,
    focused: MutableState<Boolean>,
): Modifier = pickerControl(
    focused = focused,
    onFinished = onFinished,
    onKeyDown = { key, shift ->
        val step = if (shift) axis.bigStep else axis.step
        when (key) {
            Key.DirectionRight -> axis.moveBy(step)
            Key.DirectionLeft -> axis.moveBy(-step)
            Key.PageUp -> axis.moveBy(axis.bigStep)
            Key.PageDown -> axis.moveBy(-axis.bigStep)
            Key.MoveHome -> !axis.wraps && axis.moveTo(0f)
            Key.MoveEnd -> !axis.wraps && axis.moveTo(1f)
            else -> false
        }
    },
) {
    contentDescription = axis.label
    progressBarRangeInfo = ProgressBarRangeInfo(axis.value() * displayMax, 0f..displayMax)
    setProgress { target ->
        axis.moveTo((target / displayMax).coerceIn(0f, 1f))
        onFinished()
        true
    }
}

/**
 * Accessibility, focus and keys of a two-axis control: the classic plane, the circle wheel and
 * the simple ring. Arrows step [horizontal] (Right increases) and [vertical] (Up increases),
 * Shift for the big step; four custom actions move by the big step. An axis with `step == 0f`
 * contributes no actions. Apply after `pickGestures`; draw the focus ring from [focused].
 */
@Composable
internal fun Modifier.pickerArea(
    label: String,
    stateDescription: () -> String,
    horizontal: Axis,
    vertical: Axis,
    labels: ColorPickerLabels,
    onFinished: () -> Unit,
    focused: MutableState<Boolean>,
): Modifier = pickerControl(
    focused = focused,
    onFinished = onFinished,
    onKeyDown = { key, shift ->
        fun Axis.stepBy(sign: Float) = moveBy(sign * if (shift) bigStep else step)
        when (key) {
            Key.DirectionRight -> horizontal.stepBy(1f)
            Key.DirectionLeft -> horizontal.stepBy(-1f)
            Key.DirectionUp -> vertical.stepBy(1f)
            Key.DirectionDown -> vertical.stepBy(-1f)
            else -> false
        }
    },
) {
    contentDescription = label
    this.stateDescription = stateDescription()
    customActions = listOf(horizontal, vertical).filter { it.step != 0f }.flatMap { axis ->
        listOf(
            CustomAccessibilityAction(labels.increase(axis.label)) {
                axis.moveBy(axis.bigStep)
                onFinished()
                true
            },
            CustomAccessibilityAction(labels.decrease(axis.label)) {
                axis.moveBy(-axis.bigStep)
                onFinished()
                true
            },
        )
    }
}

/**
 * Shared by both controls, in this order: focus flag, focus target, keys, semantics.
 * A key-down that changes the value is consumed and remembered; its key-up is consumed and
 * finishes once. A key that cannot change the value is not consumed, so focus traversal (and a
 * D-pad) can leave the control. Losing focus while a used key is still held finishes as well.
 * The held keys are plain state: they are never read in composition, draw or semantics.
 */
@Composable
private fun Modifier.pickerControl(
    focused: MutableState<Boolean>,
    onFinished: () -> Unit,
    onKeyDown: (key: Key, shift: Boolean) -> Boolean,
    properties: SemanticsPropertyReceiver.() -> Unit,
): Modifier {
    val held = remember { mutableSetOf<Key>() }
    return this
        .onFocusChanged {
            focused.value = it.isFocused
            if (!it.isFocused && held.isNotEmpty()) {
                held.clear()
                onFinished()
            }
        }
        .focusable()
        .onKeyEvent { event -> handleKey(event, held, onFinished, onKeyDown) }
        .semantics(properties = properties)
}

private fun handleKey(
    event: KeyEvent,
    held: MutableSet<Key>,
    onFinished: () -> Unit,
    onKeyDown: (key: Key, shift: Boolean) -> Boolean,
): Boolean = when (event.type) {
    KeyEventType.KeyDown -> onKeyDown(event.key, event.isShiftPressed).also { if (it) held += event.key }
    KeyEventType.KeyUp -> held.remove(event.key).also { if (it) onFinished() }
    else -> false
}

/** Moves by [delta], wrapping or coercing into 0..1. False (and no call) when the value would not change. */
private fun Axis.moveBy(delta: Float): Boolean {
    if (delta == 0f) return false
    val current = value()
    return moveTo(if (wraps) ((current + delta) % 1f + 1f) % 1f else (current + delta).coerceIn(0f, 1f))
}

private fun Axis.moveTo(target: Float): Boolean {
    if (target == value()) return false
    onValue(target)
    return true
}
