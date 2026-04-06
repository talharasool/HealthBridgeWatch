package com.elytrastudios.rayoff.wear.data

import android.util.Log
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.tasks.await
import java.util.Date

class FirestoreRepository {

    private val db = Firebase.firestore

    suspend fun ensureDeviceDocument(deviceId: String) {
        try {
            db.collection("users").document(deviceId).set(
                mapOf(
                    "createdAt" to FieldValue.serverTimestamp(),
                    "lastSeen" to FieldValue.serverTimestamp(),
                    "platform" to "wear_os"
                ),
                com.google.firebase.firestore.SetOptions.merge()
            ).await()
            Log.d(TAG, "Device document ensured for $deviceId")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to ensure device document", e)
        }
    }

    suspend fun writeHeartRate(deviceId: String, heartRate: Int) {
        try {
            db.collection("users")
                .document(deviceId)
                .collection("readings")
                .add(
                    mapOf(
                        "heartRate" to heartRate,
                        "steps" to null,
                        "breathingRate" to null,
                        "timestamp" to FieldValue.serverTimestamp(),
                        "clientTimestamp" to Date(),
                        "source" to "watch_direct"
                    )
                ).await()
            Log.d(TAG, "HR written: $heartRate bpm")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to write HR", e)
        }
    }

    companion object {
        private const val TAG = "FirestoreRepo"
    }
}
