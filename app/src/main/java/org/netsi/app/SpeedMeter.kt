package org.netsi.app

import android.net.TrafficStats
import android.os.SystemClock

/** Aktuelle Geschwindigkeit in Bytes pro Sekunde. */
data class Speed(val downBytesPerSec: Double, val upBytesPerSec: Double)

/**
 * Misst die Netzwerkgeschwindigkeit über die Delta-Berechnung der
 * Gesamt-Rx/Tx-Bytezähler aus [TrafficStats]. Benötigt keine Permission.
 */
class SpeedMeter {

    private var lastRx = -1L
    private var lastTx = -1L
    private var lastTime = 0L

    /** Nimmt eine Messung vor und gibt die Rate seit der letzten Messung zurück. */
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

    /** Verwirft den letzten Messpunkt (z. B. nach einer Pause). */
    @Synchronized
    fun reset() {
        lastRx = -1L
        lastTx = -1L
        lastTime = 0L
    }
}
