package io.github.mihraiz.kswatch.datastore

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class DataStoreRecentColorsStoreTest {

    private fun withStore(file: File, block: suspend (DataStore<Preferences>) -> Unit) = runBlocking {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        try {
            block(PreferenceDataStoreFactory.create(scope = scope) { file })
        } finally {
            scope.coroutineContext[Job]!!.cancelAndJoin()      // releases the file for the next instance
        }
    }

    private fun withTempFile(block: (File) -> Unit) {
        val dir = Files.createTempDirectory("kswatch-datastore").toFile()
        try {
            block(File(dir, "recents.preferences_pb"))       // DataStore requires this extension
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun roundTripsAcrossInstances() = withTempFile { file ->
        val colors = listOf(Color.Red, Color(0x802e8b57), Color(0xff123456))
        withStore(file) { dataStore ->
            val store = DataStoreRecentColorsStore(dataStore)
            assertEquals(emptyList(), store.load())
            store.save(colors)
            assertEquals(colors.map { it.toArgb() }, store.load().map { it.toArgb() })
        }
        withStore(file) { dataStore ->
            val store = DataStoreRecentColorsStore(dataStore)
            assertEquals(colors.map { it.toArgb() }, store.load().map { it.toArgb() })
            store.save(emptyList())
            assertEquals(emptyList(), store.load())
        }
    }

    @Test
    fun skipsMalformedEntries() = withTempFile { file ->
        withStore(file) { dataStore ->
            dataStore.edit { it[stringPreferencesKey("recent_colors")] = "abc,-65536,,12x" }
            assertEquals(listOf(-65536), DataStoreRecentColorsStore(dataStore).load().map { it.toArgb() })
        }
    }

    @Test
    fun keysAreIsolated() = withTempFile { file ->
        withStore(file) { dataStore ->
            val a = DataStoreRecentColorsStore(dataStore, "a")
            val b = DataStoreRecentColorsStore(dataStore, "b")
            a.save(listOf(Color.Red))
            b.save(listOf(Color.Blue))
            assertEquals(listOf(Color.Red.toArgb()), a.load().map { it.toArgb() })
            assertEquals(listOf(Color.Blue.toArgb()), b.load().map { it.toArgb() })
        }
    }
}
