package io.github.mihraiz.kswatch.pickers

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import io.github.mihraiz.kswatch.SlideBarStyle
import io.github.mihraiz.kswatch.ext.checkerboardPath
import io.github.mihraiz.kswatch.ext.drawCheckerboard
import io.github.mihraiz.kswatch.ext.drawFocusRing
import io.github.mihraiz.kswatch.helper.Axis
import io.github.mihraiz.kswatch.helper.ContinuousBigStep
import io.github.mihraiz.kswatch.helper.ContinuousStep
import io.github.mihraiz.kswatch.helper.LocalRecompositionProbe
import io.github.mihraiz.kswatch.helper.pickGestures
import io.github.mihraiz.kswatch.helper.pickerSlider

/**
 * A horizontal gradient bar with a draggable thumb. Fully controlled: the
 * parent owns [progress], because only the parent knows what the bar means
 * (hue, alpha, brightness, ...) and therefore where its thumb starts. Touch,
 * thumb and gradient share one mapping: the track runs from half the bar
 * height to half the bar height before the end. Screen readers and keys see the bar as
 * [label] with a 0..[displayMax] range, see `pickerSlider`; the focus ring is drawn around the
 * thumb, outside the clip of the bar shape.
 */
@Composable
internal fun ColorSlideBar(
    label: String,
    colors: () -> List<Color>,
    progress: () -> Float,
    style: SlideBarStyle,
    onProgressChange: (Float) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier,
    displayMax: Float = 100f,
    step: Float = ContinuousStep,
    bigStep: Float = ContinuousBigStep,
    wraps: Boolean = false,
) {
    val probe = LocalRecompositionProbe.current
    probe?.invoke("bar")
    val focused = remember { mutableStateOf(false) }
    Spacer(
        modifier
            .fillMaxWidth()
            .height(style.height)
            .pickGestures(
                onPick = { position, size ->
                    val inset = size.height / 2f
                    val track = size.width - 2 * inset
                    if (track > 0f) onProgressChange(((position.x - inset) / track).coerceIn(0f, 1f))
                },
                onFinished = onDragEnd,
            )
            .pickerSlider(
                axis = Axis(label, progress, onProgressChange, step, bigStep, wraps),
                displayMax = displayMax,
                onFinished = onDragEnd,
                focused = focused,
            )
            .drawWithContent {
                drawContent()
                val inset = size.height / 2f
                val center = Offset(inset + (size.width - 2 * inset) * progress(), size.height / 2f)
                val radius = style.thumbRadius.toPx()
                val border = style.borderWidth.toPx()
                drawCircle(style.thumbColor, radius, center)
                drawCircle(style.borderColor, radius, center, style = Stroke(border))
                if (focused.value) drawFocusRing(center, radius + border / 2)
            }
            .clip(style.shape)
            .border(style.borderWidth, style.borderColor, style.shape)
            .drawWithCache {
                probe?.invoke("cache:bar")
                val inset = size.height / 2f
                val checker = checkerboardPath(size, 3)
                var lastColors: List<Color>? = null
                var brush: Brush? = null
                onDrawBehind {
                    val current = colors()
                    if (current != lastColors) {
                        brush = Brush.horizontalGradient(current, startX = inset, endX = size.width - inset)
                        lastColors = current
                    }
                    drawCheckerboard(checker)
                    drawRect(brush!!)
                }
            }
    )
}
