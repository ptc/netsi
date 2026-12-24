package org.netsi.app

import android.os.SystemClock

/**
 * Rolling average of signed battery power (positive = charging) over a time window.
 * Sample-count weighted; with a fixed measurement interval this approximates a
 * time-weighted average. Old samples outside the window are dropped on every add.
 */
class PowerAverage(private val windowMs: Long = 60_000L) {

    private val samples = ArrayDeque<Pair<Long, Double>>()

    @Synchronized
    fun add(signedWatts: Double, nowMs: Long = SystemClock.elapsedRealtime()): Double {
        samples.addLast(nowMs to signedWatts)
        while (samples.isNotEmpty() && nowMs - samples.first().first > windowMs) {
            samples.removeFirst()
        }
        return samples.sumOf { it.second } / samples.size
    }

    @Synchronized
    fun reset() {
        samples.clear()
    }
}
