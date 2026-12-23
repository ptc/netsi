package org.netsi.app

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/**
 * Quick-Settings-Tile, das die aktuelle Down-/Upload-Rate anzeigt.
 * Aktualisiert nur, solange die Quick-Settings-Leiste geöffnet ist
 * (onStartListening/onStopListening) – dadurch kein Dauer-Polling.
 */
class NetsiTileService : TileService() {

    private val handler = Handler(Looper.getMainLooper())

    private val refresher = object : Runnable {
        override fun run() {
            updateTile()
            handler.postDelayed(this, 1000L)
        }
    }

    override fun onStartListening() {
        super.onStartListening()
        handler.removeCallbacks(refresher)
        handler.post(refresher)
    }

    override fun onStopListening() {
        handler.removeCallbacks(refresher)
        super.onStopListening()
    }

    override fun onClick() {
        super.onClick()
        val launch = Intent(this, SettingsActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= 34) {
            val pendingIntent = PendingIntent.getActivity(
                this,
                0,
                launch,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            startActivityAndCollapse(pendingIntent)
        } else {
            // API < 34: nur die Intent-Variante verfügbar (versionsbedingt korrekt).
            @SuppressLint("StartActivityAndCollapseDeprecated")
            startActivityAndCollapse(launch)
        }
    }

    private fun updateTile() {
        val tile = qsTile ?: return
        val active = Settings.isEnabled(this) && Settings.showTile(this)

        if (!active) {
            tile.state = Tile.STATE_INACTIVE
            tile.label = getString(R.string.tile_label)
            if (Build.VERSION.SDK_INT >= 29) tile.subtitle = null
        } else {
            tile.state = Tile.STATE_ACTIVE
            val speed = SpeedState.lastSpeed
            val mode = Settings.unitMode(this)
            val text = getString(
                R.string.tile_speed,
                SpeedFormatter.format(speed.upBytesPerSec, mode),
                SpeedFormatter.format(speed.downBytesPerSec, mode)
            )
            if (Build.VERSION.SDK_INT >= 29) {
                tile.label = getString(R.string.tile_label)
                tile.subtitle = text
            } else {
                tile.label = text
            }
        }
        tile.updateTile()
    }
}
