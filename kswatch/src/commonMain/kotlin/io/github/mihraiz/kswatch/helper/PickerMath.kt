package io.github.mihraiz.kswatch.helper

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntOffset
import io.github.mihraiz.kswatch.ext.blue
import io.github.mihraiz.kswatch.ext.darken
import io.github.mihraiz.kswatch.ext.green
import io.github.mihraiz.kswatch.ext.lighten
import io.github.mihraiz.kswatch.ext.red
import io.github.mihraiz.kswatch.ext.toHsv
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

internal data class ClassicCoords(val hue: Float, val saturation: Float, val value: Float, val alpha: Float)
internal data class CircleCoords(val hue: Float, val radiusProgress: Float, val bar: Float, val alpha: Float)
internal data class RingCoords(val hue: Float, val lightness: Float, val darkness: Float, val alpha: Float)

internal fun hueColor(hue: Float): Color =
    ColorPickerHelper.hueToRgb(hue.toDouble()).let { (r, g, b) -> Color(r, g, b) }

// Classic: x = width * S, y = height * (1 - V); hue bar = H / 360; alpha bar = alpha
internal fun classicCoordsOf(color: Color): ClassicCoords {
    val hsv = color.toHsv()
    return ClassicCoords(hsv.hue / 360f, hsv.saturation, hsv.value, color.alpha)
}

internal fun ClassicCoords.toColor(): Color =
    ColorPickerHelper.classicColorAt(hueColor(hue), 1f - saturation, 1f - value, alpha)

// Circle: radiusProgress is 1 at the center and 0 on the rim; bar is the bar thumb progress.
internal fun circleCoordsOf(color: Color, lightCenter: Boolean): CircleCoords {
    val hsv = color.toHsv()
    val radiusProgress: Float
    val bar: Float
    if (lightCenter) {
        radiusProgress = 1f - hsv.saturation
        bar = hsv.value
    } else {
        val barLighten = hsv.value * (1f - hsv.saturation)
        bar = 1f - barLighten
        radiusProgress = if (barLighten < 1f) (1f - hsv.value) / (1f - barLighten) else 0f
    }
    return CircleCoords(hsv.hue / 360f, radiusProgress, bar, color.alpha)
}

internal fun CircleCoords.wheelColor(lightCenter: Boolean): Color {
    val (r, g, b) = ColorPickerHelper.hueToRgb(hue.toDouble())
    return Color(
        r.moveColorTo(lightCenter, radiusProgress),
        g.moveColorTo(lightCenter, radiusProgress),
        b.moveColorTo(lightCenter, radiusProgress),
    )
}

internal fun CircleCoords.toColor(lightCenter: Boolean): Color {
    val wheel = wheelColor(lightCenter)
    val amount = 1f - bar
    return Color(
        wheel.red().moveColorTo(!lightCenter, amount),
        wheel.green().moveColorTo(!lightCenter, amount),
        wheel.blue().moveColorTo(!lightCenter, amount),
        (255 * alpha).roundToInt(),
    )
}

internal fun Int.moveColorTo(toWhite: Boolean, progress: Float): Int =
    if (toWhite) lighten(progress) else darken(progress)

// Ring: lightness bar = S, darkness bar = V
internal fun ringCoordsOf(color: Color): RingCoords {
    val hsv = color.toHsv()
    return RingCoords(hsv.hue / 360f, hsv.saturation, hsv.value, color.alpha)
}

internal fun RingCoords.lightColor(): Color {
    val hue = hueColor(hue)
    val amount = 1f - lightness
    return Color(hue.red().lighten(amount), hue.green().lighten(amount), hue.blue().lighten(amount))
}

internal fun RingCoords.opaqueColor(): Color {
    val light = lightColor()
    val amount = 1f - darkness
    return Color(light.red().darken(amount), light.green().darken(amount), light.blue().darken(amount))
}

internal fun RingCoords.toColor(): Color {
    val opaque = opaqueColor()
    return Color(opaque.red(), opaque.green(), opaque.blue(), (255 * alpha).roundToInt())
}

// Geometry shared by Circle and Ring
internal fun angleProgress(position: Offset, center: Offset): Float =
    (((atan2(position.y - center.y, position.x - center.x) * 180.0 / PI) + 360.0) % 360.0 / 360.0).toFloat()

internal fun pointOnCircle(center: Offset, distance: Float, hue: Float): Offset {
    val angle = MathHelper.toRadians(hue * 360.0)
    return Offset((center.x + cos(angle) * distance).toFloat(), (center.y + sin(angle) * distance).toFloat())
}

// SimpleRing
internal fun simpleRingColorAt(sector: Int, track: Int, sectorsCount: Int, tracksCount: Int): Color {
    val (r, g, b) = ColorPickerHelper.hueToRgb(sector / sectorsCount.toDouble())
    val dark = 0.5f * (track / tracksCount.toFloat()).coerceIn(0f, 1f)
    return Color(r.darken(dark), g.darken(dark), b.darken(dark))
}

/** x = sector, y = track. Track is round(2 * (1 - V) * tracksCount), coerced. */
internal fun simpleRingCellOf(color: Color, sectorsCount: Int, tracksCount: Int): IntOffset {
    val hsv = color.toHsv()
    return IntOffset(
        (hsv.hue / 360f * sectorsCount).roundToInt() % sectorsCount,
        (2f * (1f - hsv.value) * tracksCount).roundToInt().coerceIn(0, tracksCount - 1),
    )
}

/** Single source of truth for where tracks and sectors are, used by drawing and hit-testing. */
internal class SimpleRingGeometry(
    val radius: Float,
    val colorWidth: Float,
    val selectWidth: Float,
    val tracksCount: Int,
    val sectorsCount: Int,
) {
    val sweep: Float get() = 360f / sectorsCount

    /** Distance from the canvas edge to the center line of the stroke of a track. */
    fun inset(track: Int): Float = track * colorWidth + colorWidth / 2 + selectWidth / 2

    fun trackAt(distanceFromCenter: Float): Int =
        floor((radius - selectWidth / 2 - distanceFromCenter) / colorWidth).toInt().coerceIn(0, tracksCount - 1)

    fun sectorAt(angleProgress: Float): Int =
        floor(angleProgress * sectorsCount).toInt().coerceIn(0, sectorsCount - 1)

    companion object {
        /**
         * Geometry for a canvas of the given [radius]. The track width is [styleColorWidth], capped
         * so that every track, with its highlight of [selectExtra] more, fits inside the radius.
         */
        fun of(
            radius: Float,
            styleColorWidth: Float,
            selectExtra: Float,
            tracksCount: Int,
            sectorsCount: Int,
        ): SimpleRingGeometry {
            val colorWidth = minOf(styleColorWidth, (radius - selectExtra / 2f) / (tracksCount + 0.5f))
            return SimpleRingGeometry(radius, colorWidth, colorWidth + selectExtra, tracksCount, sectorsCount)
        }
    }
}

/** Factor between the laid-out canvas and the size the style was written for. 1 at the preferred size. */
internal fun canvasScale(canvasSidePx: Float, pickerSizePx: Float): Float =
    if (pickerSizePx > 0f && canvasSidePx > 0f) canvasSidePx / pickerSizePx else 1f
