package io.github.mihraiz.kswatch

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class RecentColorsStateTest {

    /** Runs [block] with a store scope on the test scheduler; the scope ends with the test. */
    private fun stateTest(block: suspend TestScope.(storeScope: CoroutineScope) -> Unit) = runTest {
        val storeScope = CoroutineScope(StandardTestDispatcher(testScheduler) + SupervisorJob())
        try {
            block(storeScope)
        } finally {
            storeScope.cancel()
        }
    }

    @Test
    fun addPrependsDedupesAndTrims() = stateTest { scope ->
        val store = FakeRecentColorsStore()
        val state = RecentColorsState(3, store, scope)
        state.add(Color.Red)
        state.add(Color.Green)
        state.add(Color.Blue)
        state.add(Color.Green)
        assertEquals(listOf(Color.Green, Color.Blue, Color.Red), state.colors)
        state.add(Color.Yellow)
        assertEquals(listOf(Color.Yellow, Color.Green, Color.Blue), state.colors)
        advanceUntilIdle()
        assertEquals(state.colors, store.stored)
    }

    @Test
    fun dedupeUsesArgb() = stateTest { scope ->
        val state = RecentColorsState(3, FakeRecentColorsStore(), scope)
        state.add(Color(0xff112233))
        state.add(Color(0x11, 0x22, 0x33))
        assertEquals(1, state.colors.size)
        val inP3 = Color(0xff112233).convert(ColorSpaces.DisplayP3)
        assertNotEquals(Color(0xff112233), inP3)
        state.add(inP3)
        assertEquals(1, state.colors.size)
        advanceUntilIdle()
    }

    @Test
    fun clearEmptiesAndPersists() = stateTest { scope ->
        val store = FakeRecentColorsStore(listOf(Color.Green))
        val state = RecentColorsState(3, store, scope)
        state.add(Color.Red)
        state.clear()
        assertTrue(state.colors.isEmpty())
        advanceUntilIdle()
        assertTrue(store.stored.isEmpty())
        assertTrue(store.saves.last().isEmpty())
    }

    @Test
    fun showStoredKeepsOrderAndCap() = stateTest { scope ->
        val store = FakeRecentColorsStore(listOf(Color.Red, Color.Green, Color.Blue, Color.Yellow))
        val state = RecentColorsState(3, store, scope)
        state.showStored()
        assertEquals(listOf(Color.Red, Color.Green, Color.Blue), state.colors)
        advanceUntilIdle()
        assertTrue(store.saves.isEmpty())
    }

    @Test
    fun addBeforeLoadFinishesStaysOnTopAndKeepsStored() = stateTest { scope ->
        val store = FakeRecentColorsStore(listOf(Color.Red, Color.Green, Color.Blue)).apply { loadGate = CompletableDeferred() }
        val state = RecentColorsState(3, store, scope)
        launch { state.showStored() }
        runCurrent()
        state.add(Color.Yellow)
        runCurrent()
        assertTrue(store.saves.isEmpty(), "no save before the stored list was read")
        store.loadGate!!.complete(Unit)
        advanceUntilIdle()
        assertEquals(listOf(Color.Yellow, Color.Red, Color.Green), state.colors)
        assertEquals(listOf(Color.Yellow, Color.Red, Color.Green), store.stored)
    }

    @Test
    fun addWithoutShowStoredStillKeepsStored() = stateTest { scope ->
        val store = FakeRecentColorsStore(listOf(Color.Red, Color.Green, Color.Blue))
        val state = RecentColorsState(3, store, scope)
        state.add(Color.Yellow)
        advanceUntilIdle()
        assertEquals(listOf(Color.Yellow, Color.Red, Color.Green), store.stored)
    }

    @Test
    fun clearBeforeLoadFinishesWins() = stateTest { scope ->
        val store = FakeRecentColorsStore(listOf(Color.Red, Color.Green)).apply { loadGate = CompletableDeferred() }
        val state = RecentColorsState(3, store, scope)
        launch { state.showStored() }
        runCurrent()
        state.clear()
        store.loadGate!!.complete(Unit)
        advanceUntilIdle()
        assertTrue(state.colors.isEmpty())
        assertTrue(store.stored.isEmpty())
    }

    @Test
    fun overlappingSavesEndWithLatest() = stateTest { scope ->
        val store = FakeRecentColorsStore().apply { saveDelayMillis = 100 }
        val state = RecentColorsState(3, store, scope)
        state.add(Color.Red)
        state.add(Color.Green)
        state.add(Color.Blue)
        advanceUntilIdle()
        assertEquals(listOf(Color.Blue, Color.Green, Color.Red), store.stored)
        assertEquals(state.colors, store.saves.last())
    }

    @Test
    fun failingStoreIsTolerated() = stateTest { scope ->
        val store = FakeRecentColorsStore().apply { fail = true }
        val state = RecentColorsState(3, store, scope)
        state.showStored()
        state.add(Color.Red)
        advanceUntilIdle()
        assertEquals(listOf(Color.Red), state.colors)
    }

    @Test
    fun rejectsNonPositiveMaxSize() = stateTest { scope ->
        assertFailsWith<IllegalArgumentException> { RecentColorsState(0, FakeRecentColorsStore(), scope) }
    }

    @Test
    fun inMemoryStoreRoundTrips() = runTest {
        InMemoryRecentColorsStore.save(listOf(Color.Red, Color.Blue))
        assertEquals(listOf(Color.Red, Color.Blue), InMemoryRecentColorsStore.load())
        InMemoryRecentColorsStore.save(emptyList())
    }

    @Test
    fun twoStatesOnOneStoreDoNotOverwriteEachOther() = stateTest { scope ->
        val store = FakeRecentColorsStore()
        val a = RecentColorsState(3, store, scope)
        val b = RecentColorsState(3, store, scope)
        a.add(Color.Red)
        advanceUntilIdle()
        b.add(Color.Blue)
        advanceUntilIdle()
        assertEquals(listOf(Color.Blue, Color.Red), store.stored)
        a.clear()
        advanceUntilIdle()
        b.add(Color.Green)
        advanceUntilIdle()
        assertEquals(listOf(Color.Green), store.stored)
    }

    private fun failureToleranceTest(hook: suspend () -> Unit) = stateTest { scope ->
        val store = FakeRecentColorsStore().apply { loadHook = hook }
        val state = RecentColorsState(3, store, scope)
        state.showStored()
        state.add(Color.Red)
        advanceUntilIdle()
        assertTrue(store.saves.isEmpty())
        assertEquals(listOf(Color.Red), state.colors)
        store.loadHook = null                       // the store recovers
        state.add(Color.Green)
        advanceUntilIdle()
        assertEquals(1, store.saves.size)
        assertEquals(listOf(Color.Green, Color.Red), state.colors)
        assertEquals(listOf(Color.Green), store.stored)
    }

    @Test
    fun loadThrowingIllegalStateIsTolerated() = failureToleranceTest { throw IllegalStateException("load") }

    @Test
    fun loadThrowingErrorIsTolerated() = failureToleranceTest { throw Error("load") }

    @Test
    fun loadTimingOutIsTolerated() = failureToleranceTest { withTimeout(10) { awaitCancellation() } }

    @Test
    fun loadFailureOnAddLeavesStoredHistoryUntouched() = stateTest { scope ->
        val store = FakeRecentColorsStore(listOf(Color.Green, Color.Blue)).apply {
            loadHook = { throw IllegalStateException("load") }
        }
        val state = RecentColorsState(3, store, scope)
        state.add(Color.Red)
        advanceUntilIdle()
        assertTrue(store.saves.isEmpty())
        assertEquals(listOf(Color.Green, Color.Blue), store.stored)
        assertEquals(listOf(Color.Red), state.colors)
    }

    @Test
    fun savesLandInIssuedOrderWhenLaterOnesAreFaster() = stateTest { scope ->
        val store = FakeRecentColorsStore().apply {
            saveDelayMillis = 300
            saveDelayStep = -100
        }
        val state = RecentColorsState(3, store, scope)
        state.add(Color.Red)
        state.add(Color.Green)
        state.add(Color.Blue)
        state.clear()
        advanceUntilIdle()
        assertEquals(
            listOf(
                listOf(Color.Red),
                listOf(Color.Green, Color.Red),
                listOf(Color.Blue, Color.Green, Color.Red),
                emptyList(),
            ),
            store.saves,
        )
        assertTrue(store.stored.isEmpty())
    }
}
