package org.netsi.app

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.core.content.ContextCompat
import kotlin.math.abs

/**
 * Current battery power: watts, direction (charging/discharging), support flag and the
 * rolling average of signed watts (positive = net charging) over the last minute.
 */
data class BatteryPower(
    val watts: Double,
    val charging: Boolean,
    val supported: Boolean,
    val avgWatts: Double = 0.0
)

/**
 * Samples the battery current (µA) and voltage (mV) and derives the power in watts.
 *
 * Measured battery-side, not at the USB input – the actual charger wattage and
 * fast-charging negotiation are not exposed by the public Android API. Devices
 * without a current sensor report Int.MIN_VALUE and are flagged as unsupported.
 */
object BatteryPowerSampler {

    fun sample(context: Context): BatteryPower {
        val batteryManager = context.getSystemService(BatteryManager::class.java)
        val currentUa = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
            ?: Int.MIN_VALUE

        // Sticky broadcast: returns the latest battery intent without registering a receiver.
        val sticky = ContextCompat.registerReceiver(
            context,
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        val voltageMv = sticky?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val status = sticky?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1

        if (currentUa == Int.MIN_VALUE || voltageMv <= 0) {
            return BatteryPower(watts = 0.0, charging = false, supported = false)
        }

        // Direction from the battery status (robust against device-specific sign conventions).
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val watts = abs(currentUa) / 1_000_000.0 * (voltageMv / 1000.0)
        return BatteryPower(watts, charging, supported = true)
    }
}
