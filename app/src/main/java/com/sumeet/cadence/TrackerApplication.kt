package com.sumeet.cadence

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class TrackerApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Supabase client is a singleton object — no init needed here
        // Room database initialized via Hilt module
    }
}
