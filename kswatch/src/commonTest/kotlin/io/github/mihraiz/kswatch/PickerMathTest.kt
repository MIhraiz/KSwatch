package io.github.mihraiz.kswatch

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntOffset
import io.github.mihraiz.kswatch.ext.alpha
import io.github.mihraiz.kswatch.ext.blue
import io.github.mihraiz.kswatch.ext.green
import io.github.mihraiz.kswatch.ext.red
import io.github.mihraiz.kswatch.ext.toHex
import io.github.mihraiz.kswatch.helper.PickerModel
import io.github.mihraiz.kswatch.helper.SimpleRingGeometry
import io.github.mihraiz.kswatch.helper.angleProgress
import io.github.mihraiz.kswatch.helper.circleCoordsOf
import io.github.mihraiz.kswatch.helper.classicCoordsOf
import io.github.mihraiz.kswatch.helper.ringCoordsOf
import io.github.mihraiz.kswatch.helper.simpleRingCellOf
import io.github.mihraiz.kswatch.helper.simpleRingColorAt
import io.github.mihraiz.kswatch.helper.toColor
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PickerMathTest {

    private val samples = listOf(
        Color(0xffff0000), Color(0xff00ff00), Color(0xff0000ff),
        Color(0xffffff00), Color(0xff00ffff), Color(0xffff00ff),
        Color(0xff8b4513), Color(0xff2e8b57), Color(0xff9370db),
        Color(0xffc71585), Color(0xff20b2aa), Color(0xff778899),
        Color(0x80e1a1c1), Color(0xff123456), Color(0xfffedcba),
        Color.Black, Color.White, Color(0xff808080),
    )

    private fun assertNear(expected: Color, actual: Color, tolerance: Int = 2) {
        val close = abs(expected.red() - actual.red()) <= tolerance &&
            abs(expected.green() - actual.green()) <= tolerance &&
            abs(expected.blue() - actual.blue()) <= tolerance &&
            abs(expected.alpha() - actual.alpha()) <= tolerance
        assertTrue(close, "expected #${expected.toHex()} but was #${actual.toHex()}")
    }

    @Test
    fun classicRoundTrips() {
        for (c in samples) assertNear(c, classicCoordsOf(c).toColor())
    }

    @Test
    fun circleRoundTripsBothCenters() {
        for (c in samples) {
            for (lightCenter in listOf(true, false)) {
                val coords = circleCoordsOf(c, lightCenter)
                assertNear(c, coords.toColor(lightCenter))
                assertTrue(coords.radiusProgress in 0f..1f, "radiusProgress ${coords.radiusProgress}")
                assertTrue(coords.bar in 0f..1f, "bar ${coords.bar}")
            }
        }
    }

    @Test
    fun ringRoundTrips() {
        for (c in samples) assertNear(c, ringCoordsOf(c).toColor())
        assertTrue(abs(ringCoordsOf(Color(0x802e8b57)).alpha - 0x80 / 255f) <= 1f / 255f)
    }

    @Test
    fun simpleRingCellRoundTrips() {
        for (sector in 0 until 24) {
            for (track in 0 until 5) {
                assertEquals(
                    IntOffset(sector, track),
                    simpleRingCellOf(simpleRingColorAt(sector, track, 24, 5), 24, 5),
                )
            }
        }
    }

    @Test
    fun simpleRingGeometryHitsDrawnBands() {
        val g = SimpleRingGeometry(140f, 20f, 24f, 5, 24)
        for (track in 0 until 5) {
            val distance = 140f - g.inset(track)
            assertEquals(track, g.trackAt(distance))
            assertEquals(track, g.trackAt(distance + 9f))
            assertEquals(track, g.trackAt(distance - 9f))
        }
        assertEquals(0, g.trackAt(139f))
        assertEquals(4, g.trackAt(0f))
        for (sector in 0 until 24) {
            assertEquals(sector, g.sectorAt((sector + 0.5f) / 24f))
            assertEquals(sector, g.sectorAt((sector + 0.95f) / 24f))
        }
    }

    @Test
    fun simpleRingTracksFitSmallCanvases() {
        for (tracks in listOf(5, 7, 12)) {
            val g = SimpleRingGeometry.of(60f, 20f, 4f, tracks, 24)
            for (track in 0 until tracks) {
                assertTrue(g.inset(track) < g.radius, "tracks $tracks track $track inset ${g.inset(track)}")
                assertEquals(track, g.trackAt(g.radius - g.inset(track)), "tracks $tracks")
            }
        }
    }

    @Test
    fun simpleRingDefaultTrackWidthIsUnchanged() {
        val g = SimpleRingGeometry.of(140f, 20f, 4f, 5, 24)
        assertEquals(20f, g.colorWidth)
        assertEquals(24f, g.selectWidth)
    }

    @Test
    fun angleProgressQuadrants() {
        val center = Offset(100f, 100f)
        assertEquals(0f, angleProgress(Offset(150f, 100f), center), 1e-4f)
        assertEquals(0.25f, angleProgress(Offset(100f, 150f), center), 1e-4f)
        assertEquals(0.5f, angleProgress(Offset(50f, 100f), center), 1e-4f)
        assertEquals(0.75f, angleProgress(Offset(100f, 50f), center), 1e-4f)
    }

    @Test
    fun modelKeepsCoordsOnlyForItsOwnColor() {
        val m = PickerModel<Int>()
        assertEquals(7, m.resolve(Color.Red) { 7 })
        m.commit(Color.Red, 1)
        assertEquals(1, m.resolve(Color.Red) { 7 })
        assertEquals(7, m.resolve(Color.Blue) { 7 })
    }
}
