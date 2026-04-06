package com.elytrastudios.rayoff.wear

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.IBinder
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.Text
import com.elytrastudios.rayoff.wear.data.DeviceIdRepository
import com.elytrastudios.rayoff.wear.health.HealthServicesManager
import com.elytrastudios.rayoff.wear.service.HeartRateService
import com.elytrastudios.rayoff.wear.ui.DeviceIdScreen
import com.elytrastudios.rayoff.wear.ui.WearHealthScreen
import com.elytrastudios.rayoff.wear.ui.theme.HealthBridgeWatchTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var deviceIdRepo: DeviceIdRepository
    private lateinit var healthManager: HealthServicesManager

    private var hasDeviceId by mutableStateOf(false)
    private var hasPermission by mutableStateOf(false)
    private var hasHrCapability by mutableStateOf(false)

    private var heartRateService: HeartRateService? = null
    private var serviceBound by mutableStateOf(false)

    private val fallbackHr = MutableStateFlow(0)
    private val fallbackMonitoring = MutableStateFlow(false)

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (granted) bindHeartRateService()
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            val localBinder = binder as HeartRateService.LocalBinder
            heartRateService = localBinder.getService()
            serviceBound = true
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            heartRateService = null
            serviceBound = false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        deviceIdRepo = DeviceIdRepository(this)
        healthManager = HealthServicesManager(this)

        hasDeviceId = deviceIdRepo.hasDeviceId()
        hasPermission = ContextCompat.checkSelfPermission(
            this, Manifest.permission.BODY_SENSORS
        ) == PackageManager.PERMISSION_GRANTED

        lifecycleScope.launch {
            hasHrCapability = healthManager.hasHeartRateCapability()
        }

        if (hasPermission) {
            bindHeartRateService()
        }

        setContent {
            HealthBridgeWatchTheme {
                WatchApp()
            }
        }
    }

    @Composable
    private fun WatchApp() {
        if (!hasPermission) {
            RequestPermissionScreen()
            return
        }

        if (!hasDeviceId) {
            DeviceIdScreen(
                onDeviceIdSet = { id ->
                    deviceIdRepo.setDeviceId(id)
                    hasDeviceId = true
                },
                onGenerateNew = {
                    deviceIdRepo.generateDeviceId()
                }
            )
            return
        }

        val service = heartRateService
        WearHealthScreen(
            heartRateFlow = service?.heartRate ?: fallbackHr,
            isMonitoringFlow = service?.isMonitoring ?: fallbackMonitoring,
            hasCapability = hasHrCapability,
            onStartStop = {
                service?.let {
                    if (it.isMonitoring.value) it.stopMonitoring()
                    else it.startMonitoring()
                }
            }
        )
    }

    @Composable
    private fun RequestPermissionScreen() {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Body Sensors\npermission needed",
                textAlign = TextAlign.Center,
                color = Color.White,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = {
                    permissionLauncher.launch(Manifest.permission.BODY_SENSORS)
                }
            ) {
                Text("Grant")
            }
        }
    }

    private fun bindHeartRateService() {
        val intent = Intent(this, HeartRateService::class.java)
        startService(intent)
        bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
    }

    override fun onDestroy() {
        if (serviceBound) {
            unbindService(serviceConnection)
            serviceBound = false
        }
        super.onDestroy()
    }
}
