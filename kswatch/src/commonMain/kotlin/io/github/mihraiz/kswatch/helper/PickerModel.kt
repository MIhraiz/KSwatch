package io.github.mihraiz.kswatch.helper

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/**
 * Remembers the control coordinates behind the color this picker emitted last.
 * While the state still holds that color the remembered coordinates are used, so
 * information the color cannot carry survives (hue at black or grey, a bar parked
 * at 1.0). For any other color - first frame, external write, swatch tap, restored
 * state, another picker sharing the state - coordinates come from the exact inverse.
 * [resolve] only reads snapshot state, so it is safe in the draw phase.
 */
@Stable
internal class PickerModel<T : Any> {
    private var committed: Pair<Color, T>? by mutableStateOf(null)

    fun resolve(color: Color, inverse: (Color) -> T): T {
        val current = committed
        return if (current != null && current.first == color) current.second else inverse(color)
    }

    fun commit(color: Color, coords: T) {
        committed = color to coords
    }
}
