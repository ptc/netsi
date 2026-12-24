package org.netsi.app

import java.util.Locale

/** Unit in which the speed is displayed. */
enum class UnitMode { BYTES, BITS, BOTH }

/**
 * Formats byte rates in a human-readable way – with fixed character width per
 * field, so the digits in the notification always stay at the same position
 * (table-like alignment; requires a monospace font in the layout).
 */
object SpeedFormatter {

    private const val NUMBER_WIDTH = 7
    private const val BITS_NUMBER_WIDTH = 8

    fun format(bytesPerSec: Double, mode: UnitMode): String = when (mode) {
        UnitMode.BYTES -> formatBytes(bytesPerSec)
        UnitMode.BITS -> formatBits(bytesPerSec * 8.0)
        UnitMode.BOTH -> "${formatBytes(bytesPerSec)} ${formatBits(bytesPerSec * 8.0)}"
    }

    /** Fixed width: 7 chars number + space + 4 chars unit = 12 chars. */
    fun formatBytes(bytesPerSec: Double): String = when {
        bytesPerSec >= 1024.0 * 1024.0 ->
            String.format(Locale.US, "%${NUMBER_WIDTH}.2f MB/s", bytesPerSec / (1024.0 * 1024.0))
        bytesPerSec >= 1024.0 ->
            String.format(Locale.US, "%${NUMBER_WIDTH}.1f KB/s", bytesPerSec / 1024.0)
        else ->
            String.format(Locale.US, "%${NUMBER_WIDTH}.0f B/s ", bytesPerSec)
    }

    /** Fixed width: 8 chars number + space + 6 chars unit = 15 chars. */
    fun formatBits(bitsPerSec: Double): String = when {
        bitsPerSec >= 1_000_000.0 ->
            String.format(Locale.US, "%${BITS_NUMBER_WIDTH}.2f Mbit/s", bitsPerSec / 1_000_000.0)
        bitsPerSec >= 1_000.0 ->
            String.format(Locale.US, "%${BITS_NUMBER_WIDTH}.1f kbit/s", bitsPerSec / 1_000.0)
        else ->
            String.format(Locale.US, "%${BITS_NUMBER_WIDTH}.0f bit/s ", bitsPerSec)
    }

    /** Formats an already-signed power value with a fixed width of 8 chars. */
    fun formatSignedPower(signedWatts: Double): String =
        String.format(Locale.US, "%+6.1f W", signedWatts)

    /**
     * Formats battery power in watts with a fixed width of 8 chars.
     * Positive sign = charging (into the battery), negative = discharging.
     */
    fun formatPower(watts: Double, charging: Boolean): String =
        formatSignedPower(if (charging) watts else -watts)

    /** Average power with a Ø prefix, fixed width of 9 chars (signed like [formatSignedPower]). */
    fun formatAvgPower(avgSignedWatts: Double): String = "Ø" + formatSignedPower(avgSignedWatts)
}
