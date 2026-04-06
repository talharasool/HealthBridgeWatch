package com.elytrastudios.rayoff.wear.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Binder
import android.os.IBinder
import android.util.Log
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.elytrastudios.rayoff.wear.MainActivity
import com.elytrastudios.rayoff.wear.R
import com.elytrastudios.rayoff.wear.data.DeviceIdRepository
import com.elytrastudios.rayoff.wear.data.FirestoreRepository
import com.elytrastudios.rayoff.wear.health.HealthServicesManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HeartRateService : LifecycleService() {

    private lateinit var healthManager: HealthServicesManager
    private lateinit var firestoreRepo: FirestoreRepository
    private lateinit var deviceIdRepo: DeviceIdRepository

    private val _heartRate = MutableStateFlow(0)
    val heartRate: StateFlow<Int> = _heartRate.asStateFlow()

    private val _isMonitoring = MutableStateFlow(false)
    val isMonitoring: StateFlow<Boolean> = _isMonitoring.asStateFlow()

    private var monitoringJob: Job? = null
    private var lastWriteTime = 0L

    private val binder = LocalBinder()

    inner class LocalBinder : Binder() {
        fun getService(): HeartRateService = this@HeartRateService
    }

    override fun onBind(intent: Intent): IBinder {
        super.onBind(intent)
        return binder
    }

    override fun onCreate() {
        super.onCreate()
        healthManager = HealthServicesManager(this)
        firestoreRepo = FirestoreRepository()
        deviceIdRepo = DeviceIdRepository(this)
        createNotificationChannel()
    }

    fun startMonitoring() {
        if (_isMonitoring.value) return

        val deviceId = deviceIdRepo.getDeviceId() ?: run {
            Log.e(TAG, "No device ID set")
            return
        }

        _isMonitoring.value = true
        startForeground(NOTIFICATION_ID, buildNotification())

        lifecycleScope.launch {
            firestoreRepo.ensureDeviceDocument(deviceId)
        }

        monitoringJob = lifecycleScope.launch {
            healthManager.heartRateFlow().collect { hr ->
                _heartRate.value = hr
                updateNotification(hr)
                debouncedWrite(deviceId, hr)
            }
        }

        Log.d(TAG, "Monitoring started")
    }

    fun stopMonitoring() {
        monitoringJob?.cancel()
        monitoringJob = null
        _isMonitoring.value = false
        _heartRate.value = 0
        stopForeground(STOP_FOREGROUND_REMOVE)
        Log.d(TAG, "Monitoring stopped")
    }

    private suspend fun debouncedWrite(deviceId: String, hr: Int) {
        val now = System.currentTimeMillis()
        if (now - lastWriteTime < WRITE_DEBOUNCE_MS) return

        if (isBatteryLow()) {
            Log.w(TAG, "Battery low, skipping write")
            stopMonitoring()
            return
        }

        lastWriteTime = now
        firestoreRepo.writeHeartRate(deviceId, hr)
    }

    private fun isBatteryLow(): Boolean {
        val batteryStatus = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        if (level == -1 || scale == -1) return false
        val pct = level * 100 / scale
        return pct < 15
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_description)
        }
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(hr: Int = 0): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pending = PendingIntent.getActivity(
            this, 0, intent, PendingIntent.FLAG_IMMUTABLE
        )
        val text = if (hr > 0) "Heart rate: $hr BPM" else "Monitoring heart rate..."
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("Rayoff Watch")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentIntent(pending)
            .setOngoing(true)
            .build()
    }

    private fun updateNotification(hr: Int) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification(hr))
    }

    override fun onDestroy() {
        stopMonitoring()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "HeartRateService"
        private const val CHANNEL_ID = "hr_monitoring"
        private const val NOTIFICATION_ID = 1
        private const val WRITE_DEBOUNCE_MS = 30_000L // 30 seconds
    }
}
