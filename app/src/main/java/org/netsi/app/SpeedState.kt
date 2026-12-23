package org.netsi.app

import android.os.SystemClock

/** Teilt die letzte gemessene Geschwindigkeit zwischen Service und QS-Tile. */
object SpeedState {

    @Volatile
    var lastSpeed: Speed = Speed(0.0, 0.0)
        private set

    @Volatile
    var lastUpdateElapsed: Long = 0L
        private set

    fun update(speed: Speed) {
        lastSpeed = speed
        lastUpdateElapsed = SystemClock.elapsedRealtime()
    }
}
