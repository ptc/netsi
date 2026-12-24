package org.netsi.app

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.service.quicksettings.TileService
import android.view.View
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.materialswitch.MaterialSwitch

/** Minimal settings screen in Material 3 design. */
class SettingsActivity : AppCompatActivity() {

    private lateinit var switchEnabled: MaterialSwitch
    private lateinit var switchNotification: MaterialSwitch
    private lateinit var switchTile: MaterialSwitch
    private lateinit var switchBattery: MaterialSwitch
    private lateinit var switchBatteryAvg: MaterialSwitch
    private lateinit var radioInterval: RadioGroup
    private lateinit var radioUnit: RadioGroup
    private lateinit var previewUploadBytes: TextView
    private lateinit var previewUploadBits: TextView
    private lateinit var previewDownloadBytes: TextView
    private lateinit var previewDownloadBits: TextView
    private lateinit var previewRowBattery: View
    private lateinit var previewBatteryAvg: TextView
    private lateinit var previewBattery: TextView

    private val handler = Handler(Looper.getMainLooper())
    private val previewMeter = SpeedMeter()
    private val powerAverage = PowerAverage()
    private var lastPreviewSpeed = Speed(0.0, 0.0)
    private var lastBatteryPower: BatteryPower? = null

    private val previewTicker = object : Runnable {
        override fun run() {
            lastPreviewSpeed = previewMeter.sample()
            val power = BatteryPowerSampler.sample(this@SettingsActivity)
            lastBatteryPower = if (power.supported) {
                val signed = if (power.charging) power.watts else -power.watts
                power.copy(avgWatts = powerAverage.add(signed))
            } else {
                power
            }
            renderPreview()
            handler.postDelayed(this, PREVIEW_INTERVAL_MS)
        }
    }

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!granted) {
                // Without the permission the drawer display stays invisible on
                // Android 13+; the service keeps running (e.g. for the QS tile).
                Toast.makeText(this, R.string.notification_permission_denied, Toast.LENGTH_LONG).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        switchEnabled = findViewById(R.id.switch_enabled)
        switchNotification = findViewById(R.id.switch_notification)
        switchTile = findViewById(R.id.switch_tile)
        switchBattery = findViewById(R.id.switch_battery)
        switchBatteryAvg = findViewById(R.id.switch_battery_avg)
        radioInterval = findViewById(R.id.radio_interval)
        radioUnit = findViewById(R.id.radio_unit)
        previewUploadBytes = findViewById(R.id.preview_upload_bytes)
        previewUploadBits = findViewById(R.id.preview_upload_bits)
        previewDownloadBytes = findViewById(R.id.preview_download_bytes)
        previewDownloadBits = findViewById(R.id.preview_download_bits)
        previewRowBattery = findViewById(R.id.preview_row_battery)
        previewBatteryAvg = findViewById(R.id.preview_battery_avg)
        previewBattery = findViewById(R.id.preview_battery)

        loadSettings()

        switchEnabled.setOnCheckedChangeListener { _, checked ->
            Settings.setEnabled(this, checked)
            if (checked) ensureNotificationPermission()
            applyServiceState()
        }

        switchNotification.setOnCheckedChangeListener { _, checked ->
            Settings.setShowNotification(this, checked)
            applyServiceState()
        }

        switchTile.setOnCheckedChangeListener { _, checked ->
            Settings.setShowTile(this, checked)
            applyServiceState()
        }

        switchBattery.setOnCheckedChangeListener { _, checked ->
            Settings.setShowBattery(this, checked)
            applyServiceState()
            renderPreview()
        }

        switchBatteryAvg.setOnCheckedChangeListener { _, checked ->
            Settings.setShowBatteryAvg(this, checked)
            applyServiceState()
            renderPreview()
        }

        radioInterval.setOnCheckedChangeListener { _, checkedId ->
            val ms = if (checkedId == R.id.radio_fast) {
                Settings.INTERVAL_FAST
            } else {
                Settings.INTERVAL_SLOW
            }
            Settings.setIntervalMs(this, ms)
            applyServiceState()
        }

        radioUnit.setOnCheckedChangeListener { _, checkedId ->
            val mode = when (checkedId) {
                R.id.radio_unit_bits -> UnitMode.BITS
                R.id.radio_unit_both -> UnitMode.BOTH
                else -> UnitMode.BYTES
            }
            Settings.setUnitMode(this, mode)
            applyServiceState()
            renderPreview()
        }
    }

    private fun loadSettings() {
        switchEnabled.isChecked = Settings.isEnabled(this)
        switchNotification.isChecked = Settings.showNotification(this)
        switchTile.isChecked = Settings.showTile(this)
        switchBattery.isChecked = Settings.showBattery(this)
        switchBatteryAvg.isChecked = Settings.showBatteryAvg(this)
        radioInterval.check(
            if (Settings.intervalMs(this) == Settings.INTERVAL_FAST) {
                R.id.radio_fast
            } else {
                R.id.radio_slow
            }
        )
        radioUnit.check(
            when (Settings.unitMode(this)) {
                UnitMode.BITS -> R.id.radio_unit_bits
                UnitMode.BOTH -> R.id.radio_unit_both
                UnitMode.BYTES -> R.id.radio_unit_bytes
            }
        )
    }

    override fun onResume() {
        super.onResume()
        previewMeter.reset()
        powerAverage.reset()
        lastBatteryPower = null
        handler.removeCallbacks(previewTicker)
        handler.post(previewTicker)
    }

    override fun onPause() {
        handler.removeCallbacks(previewTicker)
        super.onPause()
    }

    /** Shows the latest sample in the currently selected unit format. */
    private fun renderPreview() {
        val mode = Settings.unitMode(this)
        val showBytes = mode != UnitMode.BITS
        val showBits = mode != UnitMode.BYTES

        previewUploadBytes.text = if (showBytes) SpeedFormatter.formatBytes(lastPreviewSpeed.upBytesPerSec) else ""
        previewUploadBits.text = if (showBits) SpeedFormatter.formatBits(lastPreviewSpeed.upBytesPerSec * 8.0) else ""
        previewUploadBytes.visibility = if (showBytes) View.VISIBLE else View.GONE
        previewUploadBits.visibility = if (showBits) View.VISIBLE else View.GONE

        previewDownloadBytes.text = if (showBytes) SpeedFormatter.formatBytes(lastPreviewSpeed.downBytesPerSec) else ""
        previewDownloadBits.text = if (showBits) SpeedFormatter.formatBits(lastPreviewSpeed.downBytesPerSec * 8.0) else ""
        previewDownloadBytes.visibility = if (showBytes) View.VISIBLE else View.GONE
        previewDownloadBits.visibility = if (showBits) View.VISIBLE else View.GONE

        val battery = lastBatteryPower
        val showBattery = Settings.showBattery(this) && battery?.supported == true
        val showAvg = showBattery && Settings.showBatteryAvg(this)
        previewRowBattery.visibility = if (showBattery) View.VISIBLE else View.GONE
        previewBatteryAvg.visibility = if (showAvg) View.VISIBLE else View.GONE
        if (showBattery && battery != null) {
            if (showAvg) {
                previewBatteryAvg.text = SpeedFormatter.formatAvgPower(battery.avgWatts)
            }
            previewBattery.text = SpeedFormatter.formatPower(battery.watts, battery.charging)
        }
    }

    private fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    /** Starts/stops the service or lets it re-read the settings. */
    private fun applyServiceState() {
        val intent = Intent(this, SpeedService::class.java)
        if (Settings.isEnabled(this)) {
            intent.action = SpeedService.ACTION_START
            ContextCompat.startForegroundService(this, intent)
        } else {
            intent.action = SpeedService.ACTION_STOP
            startService(intent)
        }
        TileService.requestListeningState(
            this,
            ComponentName(this, NetsiTileService::class.java)
        )
    }

    companion object {
        private const val PREVIEW_INTERVAL_MS = 500L
    }
}
