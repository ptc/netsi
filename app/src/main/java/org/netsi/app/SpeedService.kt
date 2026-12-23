package org.netsi.app

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.content.ContextCompat

/**
 * Foreground Service, der im konfigurierten Intervall die Netzwerkgeschwindigkeit
 * misst und in der Notification anzeigt.
 *
 * Energiesparend: Die Messung (Ticker) läuft nur, während das Display eingeschaltet
 * ist. Bei SCREEN_OFF pausiert der Ticker vollständig; der Service zeigt dann nur
 * noch eine minimale, stille Notification (Vorgabe des Systems für Frontend-Services).
 */
class SpeedService : Service() {

    companion object {
        const val ACTION_START = "org.netsi.app.action.START"
        const val ACTION_STOP = "org.netsi.app.action.STOP"

        /** Ab dieser Rate (B/s) wird der Pfeil dick, erst darunter (Hysterese) wieder dünn. */
        private const val THICK_ON_BYTES_PER_SEC = 512.0
        private const val THICK_OFF_BYTES_PER_SEC = 256.0
    }

    private val handler = Handler(Looper.getMainLooper())
    private val meter = SpeedMeter()

    private var running = false
    private var screenOn = true
    private var downThick = false
    private var upThick = false

    private val ticker = object : Runnable {
        override fun run() {
            if (!running || !screenOn) return
            val speed = meter.sample()
            SpeedState.update(speed)
            updateArrowState(speed)
            if (Settings.showNotification(this@SpeedService)) {
                SpeedNotification.update(this@SpeedService, speed, currentIcon())
            }
            handler.postDelayed(this, Settings.intervalMs(this@SpeedService))
        }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_ON -> onScreenOn()
                Intent.ACTION_SCREEN_OFF -> onScreenOff()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        SpeedNotification.createChannels(this)
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        ContextCompat.registerReceiver(
            this,
            screenReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        screenOn = isInteractive()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startMeasurement()
            ACTION_STOP -> {
                stopMeasurement()
                stopSelf()
            }
            null -> {
                // Neustart durch das System (START_STICKY)
                if (Settings.isEnabled(this)) startMeasurement() else stopSelf()
            }
        }
        return START_STICKY
    }

    private fun startMeasurement() {
        running = true
        meter.reset()
        downThick = false
        upThick = false
        handler.removeCallbacks(ticker)
        updateForegroundNotification()
        if (screenOn) handler.post(ticker)
    }

    private fun stopMeasurement() {
        running = false
        handler.removeCallbacks(ticker)
        stopForeground(STOP_FOREGROUND_REMOVE)
        SpeedNotification.cancel(this)
    }

    private fun onScreenOn() {
        screenOn = true
        if (!running) return
        meter.reset()
        updateForegroundNotification()
        handler.removeCallbacks(ticker)
        handler.post(ticker)
    }

    private fun onScreenOff() {
        screenOn = false
        handler.removeCallbacks(ticker)
        meter.reset()
        if (running) updateForegroundNotification()
    }

    /** Zeigt je nach Zustand die Speed-Anzeige oder die minimale Notification. */
    private fun updateForegroundNotification() {
        val notification = if (screenOn && Settings.showNotification(this)) {
            SpeedNotification.buildSpeed(this, SpeedState.lastSpeed, currentIcon())
        } else {
            SpeedNotification.buildMinimal(this)
        }
        startForeground(SpeedNotification.NOTIFICATION_ID, notification)
    }

    /** Hysterese: Pfeil wird ab THICK_ON dick und erst unter THICK_OFF wieder dünn. */
    private fun updateArrowState(speed: Speed) {
        downThick = if (downThick) {
            speed.downBytesPerSec >= THICK_OFF_BYTES_PER_SEC
        } else {
            speed.downBytesPerSec >= THICK_ON_BYTES_PER_SEC
        }
        upThick = if (upThick) {
            speed.upBytesPerSec >= THICK_OFF_BYTES_PER_SEC
        } else {
            speed.upBytesPerSec >= THICK_ON_BYTES_PER_SEC
        }
    }

    private fun currentIcon(): Int = when {
        downThick && upThick -> R.drawable.ic_stat_both
        downThick -> R.drawable.ic_stat_down
        upThick -> R.drawable.ic_stat_up
        else -> R.drawable.ic_stat_netsi
    }

    private fun isInteractive(): Boolean {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isInteractive
    }

    override fun onDestroy() {
        running = false
        handler.removeCallbacks(ticker)
        try {
            unregisterReceiver(screenReceiver)
        } catch (e: IllegalArgumentException) {
            // Receiver war nicht registriert – ignorieren.
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
