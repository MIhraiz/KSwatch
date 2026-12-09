# Recent colors

## Palette and recent colors

A palette is a list of tappable swatches that wraps inside the picker width. Recent colors appear when a `RecentColorsState` is passed and
are added only when the user confirms with the confirm button. A tap on a swatch selects the color and counts as a finished change.

```kotlin
val palette = listOf(Color(0xfff44336), Color(0xff4caf50), Color(0xff2196f3))
val recents = rememberRecentColorsState(maxSize = 8)
ClassicColorPicker(
    palette = palette,
    paletteLabel = "Colors",
    recentColorsState = recents,
    recentColorsLabel = "Recent",
    onConfirm = { color -> println("picked #${color.toHex()}") },
)
```

Without a confirm button, add colors yourself. The library never clears the list; call `clear()`.

```kotlin
val recents = rememberRecentColorsState()
val state = rememberColorPickerState()
ClassicColorPicker(state = state, recentColorsState = recents)
Button(onClick = { recents.add(state.color) }) { Text("Remember") }
Button(onClick = { recents.clear() }) { Text("Clear") }
```

How the list behaves:

- `recents.colors` is the list, newest first. Reading it in composition subscribes to changes.
- `add(color)` puts the color first and removes an equal color further down, so a color appears only once. The list is
  then cut to `maxSize` (default 8, must be greater than zero).
- `clear()` empties the list in memory and in the store.
- Call `add` and `clear` from the UI thread.
- Several pickers can show the same `RecentColorsState`.

## Persistence

By default recents live in memory for the process: `rememberRecentColorsState()` uses `InMemoryRecentColorsStore`, which is
shared by the whole app, so the list survives navigation and configuration changes but not the end of the process. Pass a
store to keep them longer. Two states on the same store do not observe
each other: the changes of each state are merged into what is stored. Truly simultaneous saves from two states may still race, so share
one state where possible. A store that fails to load or save is tolerated: the in-memory list stays valid and the stored history is never
overwritten with an incomplete list.

With the optional `kswatch-datastore` module, hand it a `DataStore<Preferences>` you own:

```kotlin
val store = remember(dataStore) { DataStoreRecentColorsStore(dataStore) }
val recents = rememberRecentColorsState(store = store)
ClassicColorPicker(recentColorsState = recents, onConfirm = { })
```

The colors are stored as one text entry under the key `"recent_colors"`. Pass another `key` to keep several lists in the
same DataStore; entries that cannot be read are skipped:

```kotlin
val store = remember(dataStore) { DataStoreRecentColorsStore(dataStore, key = "background_recents") }
val recents = rememberRecentColorsState(maxSize = 12, store = store)
CircleColorPicker(recentColorsState = recents, onConfirm = { })
```

**Creating the DataStore on each platform**

Create the DataStore once and keep that one instance for the whole process, for example in your dependency injection
setup or in a top-level property. DataStore does not allow two instances for the same file at the same time, so do not
create it inside a composable. The file name must end with `.preferences_pb`. A shared helper in `commonMain`
(`toPath` is `okio.Path.Companion.toPath`; okio comes with DataStore):

```kotlin
fun createRecentColorsDataStore(producePath: () -> String): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(produceFile = { producePath().toPath() })
```

Android, in `androidMain`, with an application `Context`:

```kotlin
fun createAndroidDataStore(context: Context): DataStore<Preferences> = createRecentColorsDataStore {
    context.filesDir.resolve("kswatch.preferences_pb").absolutePath
}
```

Desktop (JVM), in `jvmMain`. Choose a folder that belongs to your app:

```kotlin
fun createDesktopDataStore(): DataStore<Preferences> = createRecentColorsDataStore {
    File(System.getProperty("user.home"), ".myapp/kswatch.preferences_pb").absolutePath
}
```

iOS, in `iosMain`. On macOS, use the same approach in `macosMain`:

```kotlin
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
```

JS and Wasm JS can use the same shared helper, but on the web `createWithPath` does not write a file. It keeps the data in
the browser's sessionStorage, keyed by the file name of the path, so recent colors last only for the tab session.

Or implement the two-function interface yourself:

```kotlin
val store = remember {
    object : RecentColorsStore {
        override suspend fun load(): List<Color> = emptyList()
        override suspend fun save(colors: List<Color>) { }
    }
}
val recents = rememberRecentColorsState(store = store)
ClassicColorPicker(recentColorsState = recents)
```

`load()` returns the stored colors and `save(colors)` replaces them, both newest first. Both may be called from a
background thread. Keep the store instance stable (as with `remember` above); a new instance creates a new
`RecentColorsState`.
