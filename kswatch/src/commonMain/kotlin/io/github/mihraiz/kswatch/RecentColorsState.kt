package io.github.mihraiz.kswatch

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Storage for recently used colors. Both functions may be called from a background
 * thread. A failing store is tolerated: the in-memory list stays valid for the session.
 */
public interface RecentColorsStore {
    /** Returns the stored colors, newest first. */
    public suspend fun load(): List<Color>
    /** Replaces the stored colors with [colors], newest first. */
    public suspend fun save(colors: List<Color>)
}

/** Process-wide in-memory store: recents survive navigation, not process death. */
public object InMemoryRecentColorsStore : RecentColorsStore {
    @kotlin.concurrent.Volatile
    private var colors: List<Color> = emptyList()
    override suspend fun load(): List<Color> = colors
    override suspend fun save(colors: List<Color>) { this.colors = colors }
}

/**
 * Recently used colors, newest first. A picker shows its recents row only when a state
 * is passed and adds an entry when the user confirms; call [add] yourself when there is
 * no confirm button. The library never clears the list - call [clear]. Call [add] and
 * [clear] from the UI thread.
 */
@Stable
public class RecentColorsState internal constructor(
    private val maxSize: Int,
    private val store: RecentColorsStore,
    private val storeScope: CoroutineScope,
) {
    init { require(maxSize > 0) { "maxSize must be positive" } }

    /** The colors, newest first. Reading it in composition subscribes to changes. */
    public var colors: List<Color> by mutableStateOf(emptyList())
        private set

    private val stored = CompletableDeferred<List<Color>>()
    private val ops = Channel<(List<Color>) -> List<Color>>(Channel.UNLIMITED)

    @kotlin.concurrent.Volatile
    private var cleared = false

    init {
        // One consumer applies every change to the freshly loaded stored list, in the order
        // the changes were made. It reads the store before the first change, so showStored()
        // and every save can rely on that read.
        storeScope.launch {
            try {
                stored.complete(store.load())
            } catch (e: Throwable) {
                if (!currentCoroutineContext().isActive) {
                    stored.cancel()
                    throw e
                }
                stored.complete(emptyList())
            }
            for (op in ops) {
                // A failed load skips the save: unread history is never overwritten.
                val base = try {
                    store.load()
                } catch (e: Throwable) {
                    if (!currentCoroutineContext().isActive) throw e
                    continue
                }
                try {
                    store.save(op(base))
                } catch (e: Throwable) {
                    if (!currentCoroutineContext().isActive) throw e
                }
            }
        }.invokeOnCompletion { stored.cancel() }
    }

    /** Puts [color] first; an equal color further down is removed and the list is trimmed to the maximum size. */
    public fun add(color: Color) {
        colors = merge(listOf(color), colors)
        ops.trySend { base -> merge(listOf(color), base) }
    }

    /** Removes all colors, in memory and in the store. */
    public fun clear() {
        cleared = true
        colors = emptyList()
        ops.trySend { emptyList() }
    }

    /** Puts the stored colors under whatever was added meanwhile; a clear() made meanwhile wins. */
    internal suspend fun showStored() {
        val older = stored.await()
        if (!cleared) colors = merge(colors, older)
    }

    private fun merge(newer: List<Color>, older: List<Color>): List<Color> =
        (newer + older).distinctBy { it.toArgb() }.take(maxSize)
}

/**
 * Remembers a [RecentColorsState] backed by [store].
 * Two states on the same store do not observe each other; the changes of each are merged
 * into what is stored. Truly simultaneous saves from two states may still race, so share
 * one state where possible.
 */
@Composable
public fun rememberRecentColorsState(
    maxSize: Int = 8,
    store: RecentColorsStore = InMemoryRecentColorsStore,
): RecentColorsState {
    val state = remember(maxSize, store) {
        RecentColorsState(maxSize, store, CoroutineScope(SupervisorJob() + Dispatchers.Default))
    }
    LaunchedEffect(state) { state.showStored() }
    return state
}
