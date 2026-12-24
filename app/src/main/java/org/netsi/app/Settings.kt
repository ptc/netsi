package org.netsi.app

import android.content.Context
import android.content.SharedPreferences

/** Central access to the netsi settings (SharedPreferences). */
object Settings {

    private const val PREFS_NAME = "netsi_settings"

    const val KEY_ENABLED = "enabled"
    const val KEY_INTERVAL_MS = "interval_ms"
    const val KEY_SHOW_NOTIFICATION = "show_notification"
    const val KEY_SHOW_TILE = "show_tile"
    const val KEY_UNIT_MODE = "unit_mode"
    const val KEY_SHOW_BATTERY = "show_battery"
    const val KEY_SHOW_BATTERY_AVG = "show_battery_avg"

    const val INTERVAL_FAST = 500L
    const val INTERVAL_SLOW = 1000L

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun intervalMs(context: Context): Long =
        prefs(context).getLong(KEY_INTERVAL_MS, INTERVAL_SLOW)

    fun setIntervalMs(context: Context, intervalMs: Long) {
        prefs(context).edit().putLong(KEY_INTERVAL_MS, intervalMs).apply()
    }

    fun showNotification(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SHOW_NOTIFICATION, true)

    fun setShowNotification(context: Context, show: Boolean) {
        prefs(context).edit().putBoolean(KEY_SHOW_NOTIFICATION, show).apply()
    }

    fun showTile(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SHOW_TILE, true)

    fun setShowTile(context: Context, show: Boolean) {
        prefs(context).edit().putBoolean(KEY_SHOW_TILE, show).apply()
    }

    fun unitMode(context: Context): UnitMode {
        val stored = prefs(context).getString(KEY_UNIT_MODE, UnitMode.BYTES.name)
        return stored?.let {
            runCatching { UnitMode.valueOf(it) }.getOrNull()
        } ?: UnitMode.BYTES
    }

    fun setUnitMode(context: Context, mode: UnitMode) {
        prefs(context).edit().putString(KEY_UNIT_MODE, mode.name).apply()
    }

    fun showBattery(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SHOW_BATTERY, true)

    fun setShowBattery(context: Context, show: Boolean) {
        prefs(context).edit().putBoolean(KEY_SHOW_BATTERY, show).apply()
    }

    fun showBatteryAvg(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SHOW_BATTERY_AVG, true)

    fun setShowBatteryAvg(context: Context, show: Boolean) {
        prefs(context).edit().putBoolean(KEY_SHOW_BATTERY_AVG, show).apply()
    }
}
