package io.github.mihraiz.kswatch

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * Modal bottom sheet container for any picker, always fully expanded.
 * Content taller than the sheet scrolls vertically.
 * The content is laid out at the sheet's content width: the available width minus 24 dp padding per side,
 * at most 360 dp, and at most half the available height (but not below 160 dp for that reason). Pass
 * `Modifier.requiredWidth(...)` to the picker to keep a fixed width. The sheet keeps its content clear of the
 * system bars and of display cutouts.
 * Setting [show] to false animates the sheet out before it leaves the composition.
 *
 * @param modifier applied to the sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun ColorPickerBottomSheet(
    show: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    shape: Shape = BottomSheetDefaults.ExpandedShape,
    content: @Composable () -> Unit,
) {
    ColorPickerBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = modifier,
        containerColor = containerColor,
        shape = shape,
        content = content,
    )
}

/**
 * Modal bottom sheet container driven by a host-owned [sheetState], for example to read
 * [SheetState.isVisible] or to hide the sheet from a coroutine. Content taller than the
 * sheet scrolls vertically.
 * The content is laid out at the sheet's content width: the available width minus 24 dp padding per side,
 * at most 360 dp, and at most half the available height (but not below 160 dp for that reason). Pass
 * `Modifier.requiredWidth(...)` to the picker to keep a fixed width. The sheet keeps its content clear of the
 * system bars and of display cutouts.
 * Setting [show] to false animates the sheet out with
 * [SheetState.hide] before it leaves the composition; setting it back to true during that
 * animation expands the sheet again.
 *
 * @param modifier applied to the sheet.
 */
@ExperimentalMaterial3Api
@Composable
public fun ColorPickerBottomSheet(
    show: Boolean,
    onDismissRequest: () -> Unit,
    sheetState: SheetState,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    shape: Shape = BottomSheetDefaults.ExpandedShape,
    content: @Composable () -> Unit,
) {
    var visible by remember { mutableStateOf(show) }
    // A hide animation was started and has not finished.
    var hiding by remember { mutableStateOf(false) }
    LaunchedEffect(show) {
        if (show) {
            visible = true
            // An interrupted hide leaves the sheet in the composition; a new sheet shows itself.
            if (hiding) {
                hiding = false
                sheetState.show()
            }
        } else if (visible) {
            hiding = true
            // hide() is also cancelled by any other operation on the sheet, such as a drag during the
            // animation. While show stays false, hide again on the next frame until it completes.
            while (true) {
                try {
                    sheetState.hide()
                    break
                } catch (e: CancellationException) {
                    currentCoroutineContext().ensureActive() // Show returned to true: stop here.
                    withFrameNanos {}
                }
            }
            hiding = false
            visible = false
        }
    }
    if (visible) {
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            sheetState = sheetState,
            containerColor = containerColor,
            shape = shape,
        ) {
            // Top and bottom insets come from the sheet's default contentWindowInsets; the sides are covered here.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                contentAlignment = Alignment.TopCenter,
            ) {
                ContainerContent(
                    PaddingValues(start = ContainerPadding, end = ContainerPadding, bottom = ContainerPadding),
                ) { content() }
            }
        }
    }
}
