package io.github.mihraiz.kswatch.sample

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

// The iOS block of the Persistence section in documentation/pages/recent-colors.md, compiled as written.

@OptIn(ExperimentalForeignApi::class)
fun createAppleDataStore(): DataStore<Preferences> = createRecentColorsDataStore {
    val documents = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = false,
        error = null,
    )
    requireNotNull(documents).path + "/kswatch.preferences_pb"
}
