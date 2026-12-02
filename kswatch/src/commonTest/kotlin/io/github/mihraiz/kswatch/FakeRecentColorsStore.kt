package io.github.mihraiz.kswatch

import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay

internal class FakeRecentColorsStore(initial: List<Color> = emptyList()) : RecentColorsStore {
    @kotlin.concurrent.Volatile
    var stored: List<Color> = initial
    val saves = mutableListOf<List<Color>>()
    var loadGate: CompletableDeferred<Unit>? = null
    var loadHook: (suspend () -> Unit)? = null
    var saveDelayMillis = 0L
    var saveDelayStep = 0L
    var fail = false
    private var saveCalls = 0

    override suspend fun load(): List<Color> {
        loadGate?.await()
        loadHook?.invoke()
        if (fail) throw IllegalStateException("load")
        return stored
    }

    override suspend fun save(colors: List<Color>) {
        delay((saveDelayMillis + saveDelayStep * saveCalls++).coerceAtLeast(0L))
        if (fail) throw IllegalStateException("save")
        saves += colors
        stored = colors
    }
}
