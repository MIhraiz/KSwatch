# Getting started

## Download

Both modules are published to Maven Central. Add them to the
`commonMain` dependencies of a multiplatform module, or to the dependencies of a single-platform module:

```kotlin
implementation("io.github.mihraiz:kswatch:1.1.0")

// optional: DataStore backed recent colors
implementation("io.github.mihraiz:kswatch-datastore:1.1.0")
```

| Module | What it contains | Targets |
|---|---|---|
| `kswatch` | the pickers, the dialog and sheet containers, styles, recent colors | Android, JVM (desktop), iOS (`iosArm64`, `iosSimulatorArm64`), macOS (`macosArm64`), JS and Wasm JS |
| `kswatch-datastore` | `DataStoreRecentColorsStore`, which keeps recent colors in a preferences DataStore | Android, JVM, iOS (`iosArm64`, `iosSimulatorArm64`), macOS (`macosArm64`), JS and Wasm JS |

Requirements:

- Version 1.1.0 is built with Kotlin 2.5.0, Compose Multiplatform 1.13.0 and Material 3 1.13.0. Use these versions or newer in your project.
- Android: `minSdk` 29 or higher, `compileSdk` 37.1 or higher, and Android Gradle Plugin 9.1.0 or newer.
- JVM: Java 11 or newer.
- `kswatch` brings Compose runtime, UI and Material 3 with it, because their types appear in its API. The pickers and the
  containers take their default colors and text styles from `MaterialTheme`.
- `kswatch-datastore` brings `androidx.datastore:datastore-preferences-core` 1.3.0 with it, so you can create the
  DataStore without another dependency.

The pickers live in the package `io.github.mihraiz.kswatch.pickers`, the extensions in `io.github.mihraiz.kswatch.ext`, and
everything else in `io.github.mihraiz.kswatch`. No opt-in annotation is needed, except for the bottom sheet overload that
takes a `SheetState` (see [Containers](containers.md)).

## Quick start

```kotlin
val state = rememberColorPickerState(Color.Red)
ClassicColorPicker(state = state)
Box(Modifier.size(48.dp).background(state.color))
```

`state` holds the current color and is the single source of truth. Reading `state.color` in composition subscribes to
changes; the pickers themselves read it only while drawing, so dragging does not recompose them.
