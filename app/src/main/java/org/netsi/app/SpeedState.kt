package org.netsi.app

import android.os.SystemClock

/** Shares the latest measured speed between service and QS tile. */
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

    @Volatile
    var lastBatteryPower: BatteryPower? = null
        private set

    fun updateBattery(power: BatteryPower?) {
        lastBatteryPower = power
    }
}
