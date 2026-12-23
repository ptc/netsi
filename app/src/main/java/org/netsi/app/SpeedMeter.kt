package org.netsi.app

import android.net.TrafficStats
import android.os.SystemClock

/** Current speed in bytes per second. */
data class Speed(val downBytesPerSec: Double, val upBytesPerSec: Double)

/**
 * Measures the network speed via delta calculation of the total Rx/Tx byte
 * counters from [TrafficStats]. Requires no permission.
 */
class SpeedMeter {

    private var lastRx = -1L
    private var lastTx = -1L
    private var lastTime = 0L

    /** Takes a sample and returns the rate since the last sample. */
    @Synchronized
    fun sample(): Speed {
        val rx = TrafficStats.getTotalRxBytes()
        val tx = TrafficStats.getTotalTxBytes()
        val now = SystemClock.elapsedRealtime()

        if (rx == TrafficStats.UNSUPPORTED.toLong() || tx == TrafficStats.UNSUPPORTED.toLong()) {
            reset()
            return Speed(0.0, 0.0)
        }

        if (lastRx < 0 || lastTime == 0L) {
            lastRx = rx
            lastTx = tx
            lastTime = now
            return Speed(0.0, 0.0)
        }

        val dt = (now - lastTime) / 1000.0
        val speed = if (dt > 0.0) {
            Speed(
                downBytesPerSec = (rx - lastRx).coerceAtLeast(0L) / dt,
                upBytesPerSec = (tx - lastTx).coerceAtLeast(0L) / dt
            )
        } else {
            Speed(0.0, 0.0)
        }

        lastRx = rx
        lastTx = tx
        lastTime = now
        return speed
    }

    /** Discards the last sample point (e.g. after a pause). */
    @Synchronized
    fun reset() {
        lastRx = -1L
        lastTx = -1L
        lastTime = 0L
    }
}
