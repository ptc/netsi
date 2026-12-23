package org.netsi.app

import java.util.Locale

/** Einheit, in der die Geschwindigkeit angezeigt wird. */
enum class UnitMode { BYTES, BITS, BOTH }

/**
 * Formatiert Byte-Raten menschlich lesbar – mit fester Zeichenbreite pro Feld,
 * damit die Ziffern in der Notification immer an der gleichen Position stehen
 * (tabellenartige Ausrichtung; Voraussetzung: Monospace-Schrift im Layout).
 */
object SpeedFormatter {

    private const val NUMBER_WIDTH = 7
    private const val BITS_NUMBER_WIDTH = 8

    fun format(bytesPerSec: Double, mode: UnitMode): String = when (mode) {
        UnitMode.BYTES -> formatBytes(bytesPerSec)
        UnitMode.BITS -> formatBits(bytesPerSec * 8.0)
        UnitMode.BOTH -> "${formatBytes(bytesPerSec)} ${formatBits(bytesPerSec * 8.0)}"
    }

    /** Feste Breite: 7 Stellen Zahl + Leerzeichen + 4 Stellen Einheit = 12 Zeichen. */
    fun formatBytes(bytesPerSec: Double): String = when {
        bytesPerSec >= 1024.0 * 1024.0 ->
            String.format(Locale.US, "%${NUMBER_WIDTH}.2f MB/s", bytesPerSec / (1024.0 * 1024.0))
        bytesPerSec >= 1024.0 ->
            String.format(Locale.US, "%${NUMBER_WIDTH}.1f KB/s", bytesPerSec / 1024.0)
        else ->
            String.format(Locale.US, "%${NUMBER_WIDTH}.0f B/s ", bytesPerSec)
    }

    /** Feste Breite: 8 Stellen Zahl + Leerzeichen + 6 Stellen Einheit = 15 Zeichen. */
    fun formatBits(bitsPerSec: Double): String = when {
        bitsPerSec >= 1_000_000.0 ->
            String.format(Locale.US, "%${BITS_NUMBER_WIDTH}.2f Mbit/s", bitsPerSec / 1_000_000.0)
        bitsPerSec >= 1_000.0 ->
            String.format(Locale.US, "%${BITS_NUMBER_WIDTH}.1f kbit/s", bitsPerSec / 1_000.0)
        else ->
            String.format(Locale.US, "%${BITS_NUMBER_WIDTH}.0f bit/s ", bitsPerSec)
    }
}
