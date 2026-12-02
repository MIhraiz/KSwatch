package io.github.mihraiz.kswatch.sample

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences

// The Android block of the README's Persistence section, compiled as written.

fun createAndroidDataStore(context: Context): DataStore<Preferences> = createRecentColorsDataStore {
    context.filesDir.resolve("kswatch.preferences_pb").absolutePath
}
