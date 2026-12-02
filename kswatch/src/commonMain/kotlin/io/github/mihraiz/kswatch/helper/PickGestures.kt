package io.github.mihraiz.kswatch.helper

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.unit.IntSize

/**
 * Press-to-pick gesture with always-current callbacks.
 *
 * A press picks at once and every move of that pointer picks, with no touch slop. Only the
 * first pointer is tracked. The press and every move used are consumed, so a scrolling
 * ancestor or a bottom sheet does not start a drag from a touch that began here; an ancestor
 * can still take the gesture by consuming in the Initial pass, which ends picking.
 * [onFinished] runs exactly once per gesture: on release, on take-over, or when the node
 * leaves the composition mid-gesture.
 *
 * The pointer-input block is keyed on Unit on purpose: re-keying would cancel a gesture in
 * flight. Freshness comes from rememberUpdatedState.
 */
@Composable
internal fun Modifier.pickGestures(
    onPick: (position: Offset, size: IntSize) -> Unit,
    onFinished: () -> Unit,
): Modifier {
    val pick by rememberUpdatedState(onPick)
    val finished by rememberUpdatedState(onFinished)
    return this.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown()
            down.consume()
            pick(down.position, size)
            try {
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (change.isConsumed) break
                    if (!change.pressed) {
                        change.consume()
                        break
                    }
                    if (change.positionChanged()) {
                        pick(change.position, size)
                        change.consume()
                    }
                }
            } finally {
                finished()
            }
        }
    }
}
