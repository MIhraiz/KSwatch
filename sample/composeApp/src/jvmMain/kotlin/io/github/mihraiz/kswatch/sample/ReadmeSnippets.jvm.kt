package io.github.mihraiz.kswatch.sample

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import java.io.File

// The desktop block of the Persistence section in documentation/pages/recent-colors.md, compiled as written.

fun createDesktopDataStore(): DataStore<Preferences> = createRecentColorsDataStore {
    File(System.getProperty("user.home"), ".myapp/kswatch.preferences_pb").absolutePath
}
