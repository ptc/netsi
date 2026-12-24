package org.netsi.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeedFormatterTest {

    @Test
    fun `byte field always has a fixed width of 12 chars`() {
        val samples = listOf(0.0, 5.0, 842.0, 1023.0, 1024.0, 86_000.0, 1_048_576.0, 524_288_000.0)
        for (bps in samples) {
            assertEquals("width for $bps B/s", 12, SpeedFormatter.formatBytes(bps).length)
        }
    }

    @Test
    fun `bit field always has a fixed width of 15 chars`() {
        val samples = listOf(0.0, 5.0, 842.0, 1024.0, 86_000.0, 1_048_576.0, 2_000_000_000.0)
        for (bps in samples) {
            assertEquals("width for $bps B/s", 15, SpeedFormatter.formatBits(bps * 8.0).length)
        }
    }

    @Test
    fun `bits are bytes times eight`() {
        // 1000 B/s = 8000 bit/s = 8.0 kbit/s
        val formatted = SpeedFormatter.formatBits(8000.0)
        assertEquals(15, formatted.length)
        assertTrue(formatted.trim().startsWith("8.0 kbit/s"))
    }

    @Test
    fun `bytes use binary units`() {
        // 1048576 B/s = 1.00 MB/s
        val formatted = SpeedFormatter.formatBytes(1_048_576.0)
        assertEquals(12, formatted.length)
        assertTrue(formatted.trim().startsWith("1.00 MB/s"))
    }

    @Test
    fun `power field has fixed width of 8 chars and a direction sign`() {
        assertEquals(8, SpeedFormatter.formatPower(6.3, charging = true).length)
        assertEquals(8, SpeedFormatter.formatPower(1.8, charging = false).length)
        assertTrue(SpeedFormatter.formatPower(6.3, true).trim().startsWith("+6.3 W"))
        assertTrue(SpeedFormatter.formatPower(1.8, false).trim().startsWith("-1.8 W"))
    }

    @Test
    fun `average power has Ø prefix and fixed width of 9 chars`() {
        assertEquals(9, SpeedFormatter.formatAvgPower(5.2).length)
        assertEquals(9, SpeedFormatter.formatAvgPower(-1.8).length)
        assertTrue(SpeedFormatter.formatAvgPower(5.2).startsWith("Ø"))
        assertTrue(SpeedFormatter.formatAvgPower(5.2).contains("+5.2 W"))
        assertTrue(SpeedFormatter.formatAvgPower(-1.8).contains("-1.8 W"))
    }

    @Test
    fun `both mode combines byte and bit field`() {
        val combined = SpeedFormatter.format(86_000.0, UnitMode.BOTH)
        assertEquals(12 + 1 + 15, combined.length)
        assertTrue(combined.contains("KB/s"))
        assertTrue(combined.contains("kbit/s"))
    }
}
