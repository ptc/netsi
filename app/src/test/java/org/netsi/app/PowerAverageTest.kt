package org.netsi.app

import org.junit.Assert.assertEquals
import org.junit.Test

class PowerAverageTest {

    @Test
    fun `rolling average drops samples outside the window`() {
        val avg = PowerAverage(windowMs = 1000L)
        assertEquals(4.0, avg.add(4.0, nowMs = 0L), 0.0001)
        assertEquals(6.0, avg.add(8.0, nowMs = 500L), 0.0001)
        // At t=1600 both earlier samples are outside the 1000ms window.
        assertEquals(8.0, avg.add(8.0, nowMs = 1600L), 0.0001)
    }

    @Test
    fun `signed values average out across charge and discharge`() {
        val avg = PowerAverage(windowMs = 60_000L)
        avg.add(6.0, nowMs = 0L)    // charging
        avg.add(-2.0, nowMs = 1L)   // discharging
        assertEquals(4.0 / 3.0, avg.add(0.0, nowMs = 2L), 0.0001) // (6 - 2 + 0) / 3
    }

    @Test
    fun `reset clears the window`() {
        val avg = PowerAverage(windowMs = 60_000L)
        avg.add(10.0, nowMs = 0L)
        avg.reset()
        assertEquals(5.0, avg.add(5.0, nowMs = 1L), 0.0001)
    }
}
