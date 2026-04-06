package com.elytrastudios.rayoff.wear.health

import android.content.Context
import android.util.Log
import androidx.concurrent.futures.await
import androidx.health.services.client.HealthServices
import androidx.health.services.client.MeasureCallback
import androidx.health.services.client.MeasureClient
import androidx.health.services.client.data.Availability
import androidx.health.services.client.data.DataPointContainer
import androidx.health.services.client.data.DataType
import androidx.health.services.client.data.DeltaDataType
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.channels.trySendBlocking
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.runBlocking

class HealthServicesManager(context: Context) {

    private val measureClient: MeasureClient =
        HealthServices.getClient(context).measureClient

    suspend fun hasHeartRateCapability(): Boolean {
        return try {
            val capabilities = measureClient.getCapabilitiesAsync().await()
            DataType.HEART_RATE_BPM in capabilities.supportedDataTypesMeasure
        } catch (e: Exception) {
            Log.e(TAG, "Failed to check HR capability", e)
            false
        }
    }

    fun heartRateFlow(): Flow<Int> = callbackFlow {
        val callback = object : MeasureCallback {
            override fun onAvailabilityChanged(
                dataType: DeltaDataType<*, *>,
                availability: Availability
            ) {
                Log.d(TAG, "Availability changed: $availability")
            }

            override fun onDataReceived(data: DataPointContainer) {
                val heartRateSamples = data.getData(DataType.HEART_RATE_BPM)
                for (sample in heartRateSamples) {
                    val hr = sample.value.toInt()
                    Log.d(TAG, "HR received: $hr bpm")
                    trySendBlocking(hr)
                }
            }
        }

        Log.d(TAG, "Registering HR callback")
        measureClient.registerMeasureCallback(DataType.HEART_RATE_BPM, callback)

        awaitClose {
            Log.d(TAG, "Unregistering HR callback")
            runBlocking {
                measureClient.unregisterMeasureCallbackAsync(DataType.HEART_RATE_BPM, callback)
                    .await()
            }
        }
    }

    companion object {
        private const val TAG = "HealthServicesManager"
    }
}
