package io.github.mihraiz.kswatch.datastore

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.mihraiz.kswatch.RecentColorsStore
import kotlinx.coroutines.flow.first

/**
 * Persists recent colors in a preferences DataStore the host already owns, under [key],
 * as comma separated ARGB integers. Entries that cannot be parsed are skipped.
 */
public class DataStoreRecentColorsStore(
    private val dataStore: DataStore<Preferences>,
    key: String = "recent_colors",
) : RecentColorsStore {

    private val preferencesKey = stringPreferencesKey(key)

    override suspend fun load(): List<Color> {
        val raw = dataStore.data.first()[preferencesKey] ?: return emptyList()
        return raw.split(',').mapNotNull { entry -> entry.trim().toIntOrNull()?.let { Color(it) } }
    }

    override suspend fun save(colors: List<Color>) {
        dataStore.edit { preferences ->
            preferences[preferencesKey] = colors.joinToString(",") { it.toArgb().toString() }
        }
    }
}
