package com.elytrastudios.rayoff.wear.data

import android.content.Context
import java.util.UUID

class DeviceIdRepository(context: Context) {

    private val prefs = context.getSharedPreferences("rayoff_watch", Context.MODE_PRIVATE)

    fun hasDeviceId(): Boolean = prefs.getString(KEY_DEVICE_ID, null) != null

    fun getDeviceId(): String? = prefs.getString(KEY_DEVICE_ID, null)

    fun setDeviceId(id: String) {
        prefs.edit().putString(KEY_DEVICE_ID, id).apply()
    }

    fun generateDeviceId(): String {
        val id = UUID.randomUUID().toString()
        setDeviceId(id)
        return id
    }

    companion object {
        private const val KEY_DEVICE_ID = "device_id"
    }
}
