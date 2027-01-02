package app.klyra.shared

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CamelotWheelTest {
    @Test
    fun mapsKeysToCamelot() {
        assertEquals("8B", CamelotWheel.toCamelot("C major"))
        assertEquals("8A", CamelotWheel.toCamelot("Am"))
        assertEquals("1A", CamelotWheel.toCamelot("G#m"))
        assertEquals("12B", CamelotWheel.toCamelot("E"))
        assertEquals("10A", CamelotWheel.toCamelot("10a"))
    }

    @Test
    fun checksCircularCompatibility() {
        assertTrue(CamelotWheel.isCompatible("12A", "1A"))
        assertTrue(CamelotWheel.isCompatible("8A", "8B"))
        assertTrue(CamelotWheel.isCompatible("8A", "9A"))
        assertFalse(CamelotWheel.isCompatible("8A", "2A"))
    }

    @Test
    fun scoresCloseTempoAndKeyHighest() {
        val good = CamelotWheel.transitionScore("8A", "9A", 120.0, 122.0)
        val poor = CamelotWheel.transitionScore("8A", "2B", 78.0, 113.0)
        assertTrue(good > 0.85)
        assertTrue(poor < 0.35)
    }

    @Test
    fun formatsAutoMixLivePill() {
        assertEquals("Mixing · 118 → 120 BPM · Bass Swap", AutoMixLiveState(true, 118, 120, "Bass Swap").pillLabel())
        assertEquals(null, AutoMixLiveState(active = false).pillLabel())
    }
}
