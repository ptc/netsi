package org.netsi.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat

/** Baut und aktualisiert die Netsi-Notifications (Speed-Anzeige und Minimal-Zustand). */
object SpeedNotification {

    const val NOTIFICATION_ID = 1001

    private const val CHANNEL_SPEED = "netsi_speed"
    private const val CHANNEL_MINIMAL = "netsi_status"

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return

        val speed = NotificationChannel(
            CHANNEL_SPEED,
            context.getString(R.string.channel_speed_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.channel_speed_description)
            setShowBadge(false)
            setSound(null, null)
        }

        val minimal = NotificationChannel(
            CHANNEL_MINIMAL,
            context.getString(R.string.channel_minimal_name),
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            setShowBadge(false)
            setSound(null, null)
        }

        nm.createNotificationChannel(speed)
        nm.createNotificationChannel(minimal)
    }

    /** Notification mit der Live-Anzeige: Upload über Download, zwei feste Wertspalten. */
    fun buildSpeed(
        context: Context,
        speed: Speed,
        iconRes: Int = R.drawable.ic_stat_netsi
    ): Notification {
        val mode = Settings.unitMode(context)
        val views = RemoteViews(context.packageName, R.layout.notification_speed).apply {
            when (mode) {
                UnitMode.BYTES -> {
                    setViewVisibility(R.id.text_upload_bits, View.GONE)
                    setViewVisibility(R.id.text_download_bits, View.GONE)
                    setViewVisibility(R.id.text_upload_bytes, View.VISIBLE)
                    setViewVisibility(R.id.text_download_bytes, View.VISIBLE)
                    setTextViewText(R.id.text_upload_bytes, SpeedFormatter.formatBytes(speed.upBytesPerSec))
                    setTextViewText(R.id.text_download_bytes, SpeedFormatter.formatBytes(speed.downBytesPerSec))
                }
                UnitMode.BITS -> {
                    setViewVisibility(R.id.text_upload_bytes, View.GONE)
                    setViewVisibility(R.id.text_download_bytes, View.GONE)
                    setViewVisibility(R.id.text_upload_bits, View.VISIBLE)
                    setViewVisibility(R.id.text_download_bits, View.VISIBLE)
                    setTextViewText(R.id.text_upload_bits, SpeedFormatter.formatBits(speed.upBytesPerSec * 8.0))
                    setTextViewText(R.id.text_download_bits, SpeedFormatter.formatBits(speed.downBytesPerSec * 8.0))
                }
                UnitMode.BOTH -> {
                    setViewVisibility(R.id.text_upload_bytes, View.VISIBLE)
                    setViewVisibility(R.id.text_upload_bits, View.VISIBLE)
                    setViewVisibility(R.id.text_download_bytes, View.VISIBLE)
                    setViewVisibility(R.id.text_download_bits, View.VISIBLE)
                    setTextViewText(R.id.text_upload_bytes, SpeedFormatter.formatBytes(speed.upBytesPerSec))
                    setTextViewText(R.id.text_upload_bits, SpeedFormatter.formatBits(speed.upBytesPerSec * 8.0))
                    setTextViewText(R.id.text_download_bytes, SpeedFormatter.formatBytes(speed.downBytesPerSec))
                    setTextViewText(R.id.text_download_bits, SpeedFormatter.formatBits(speed.downBytesPerSec * 8.0))
                }
            }
        }

        return NotificationCompat.Builder(context, CHANNEL_SPEED)
            .setSmallIcon(iconRes)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(views)
            .setContentIntent(settingsPendingIntent(context))
            .setOngoing(true)
            .setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setSortKey("0")
            .setOnlyAlertOnce(true)
            .build()
    }

    /**
     * Minimale, stille Notification. Noch nötig, solange der Service im Vordergrund
     * läuft (z. B. bei ausgeschaltetem Display oder deaktivierter Speed-Anzeige).
     */
    fun buildMinimal(context: Context): Notification {
        return NotificationCompat.Builder(context, CHANNEL_MINIMAL)
            .setSmallIcon(R.drawable.ic_stat_netsi)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(context.getString(R.string.notification_minimal_text))
            .setContentIntent(settingsPendingIntent(context))
            .setOngoing(true)
            .setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setOnlyAlertOnce(true)
            .build()
    }

    fun update(context: Context, speed: Speed, iconRes: Int = R.drawable.ic_stat_netsi) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.notify(NOTIFICATION_ID, buildSpeed(context, speed, iconRes))
    }

    fun cancel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.cancel(NOTIFICATION_ID)
    }

    private fun settingsPendingIntent(context: Context): PendingIntent {
        return PendingIntent.getActivity(
            context,
            0,
            Intent(context, SettingsActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }
}
