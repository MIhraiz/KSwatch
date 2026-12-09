# Containers

Any picker can be placed in a dialog or a modal bottom sheet. Wire the picker's `onConfirm` to your dismiss logic. Content taller
than the window scrolls vertically; a touch that starts on a picker canvas or bar always picks; scroll by dragging outside them.

The content is laid out at the container's content width: the available width minus 24 dp padding per side, at most 360 dp, and
at most half the available height (but not below 160 dp for that reason). The dialog does not use the platform default width; it
keeps a 24 dp margin to the window edges. The sheet keeps its content clear of the system bars and display cutouts. To keep a
fixed width inside a container, give the picker a required width:

```kotlin
ColorPickerDialog(show = true, onDismissRequest = { }) {
    ClassicColorPicker(modifier = Modifier.requiredWidth(240.dp))
}
```

![containers](assets/containers.png)

```kotlin
var show by remember { mutableStateOf(false) }
val state = rememberColorPickerState()
Button(onClick = { show = true }) { Text("Pick a color") }
ColorPickerDialog(show = show, onDismissRequest = { show = false }) {
    RingColorPicker(state = state, onConfirm = { show = false })
}
```

```kotlin
var show by remember { mutableStateOf(false) }
val state = rememberColorPickerState()
Button(onClick = { show = true }) { Text("Pick a color") }
ColorPickerBottomSheet(show = show, onDismissRequest = { show = false }) {
    CircleColorPicker(state = state, onConfirm = { show = false })
}
```

Both containers take a `modifier`, applied to the dialog surface or to the sheet. The sheet animates out when `show` becomes
false; to drive it from your own `SheetState`, pass one to the experimental overload. That overload needs
`@OptIn(ExperimentalMaterial3Api::class)` and lets you read `sheetState.isVisible` or hide the sheet from a coroutine. Setting
`show` back to true while the sheet is animating out expands it again.

```kotlin
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColorSheet() {
    var show by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    Button(onClick = { show = true }) { Text("Pick a color") }
    ColorPickerBottomSheet(
        show = show,
        onDismissRequest = { show = false },
        sheetState = sheetState,
        modifier = Modifier.testTag("color-sheet"),
    ) {
        ClassicColorPicker(onConfirm = { show = false })
    }
}
```

By default both containers use `MaterialTheme.colorScheme.surface` and set the content color to match, so a dark theme needs no overrides.

| Parameter | Dialog default | Sheet default | Meaning |
|---|---|---|---|
| `show` | required | required | Whether the container is shown. |
| `onDismissRequest` | required | required | Runs when the user taps outside, presses back or swipes the sheet down. Set `show` to false here. |
| `modifier` | `Modifier` | `Modifier` | Applied to the dialog surface or to the sheet. |
| `properties` | `DialogProperties(usePlatformDefaultWidth = false)` | not available | Dialog behavior. |
| `sheetState` | not available | required in the experimental overload | Your own `SheetState`. The overload without it uses `rememberModalBottomSheetState(skipPartiallyExpanded = true)`. |
| `containerColor` | `MaterialTheme.colorScheme.surface` | `MaterialTheme.colorScheme.surface` | Background color. |
| `shape` | `RoundedCornerShape(32.dp)` | `BottomSheetDefaults.ExpandedShape` | Shape of the dialog surface or the sheet. |
| `content` | required | required | The picker, and anything else you want to show. |

When you pass your own `DialogProperties`, keep `usePlatformDefaultWidth = false` to keep the 24 dp margin. With
`usePlatformDefaultWidth = true` the platform limits the width and no margin is added.

```kotlin
var show by remember { mutableStateOf(false) }
ColorPickerDialog(
    show = show,
    onDismissRequest = { show = false },
    properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    shape = RoundedCornerShape(16.dp),
) {
    ClassicColorPicker(onConfirm = { show = false })
}
```

The sheet without a `sheetState` parameter always opens fully expanded.
