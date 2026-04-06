package com.elytrastudios.rayoff.wear

import android.app.Application
import com.google.firebase.FirebaseApp

class WearApp : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
    }
}
