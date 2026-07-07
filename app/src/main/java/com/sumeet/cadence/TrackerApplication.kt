package com.sumeet.cadence

import android.app.Application
import com.sumeet.cadence.data.local.CadenceDatabase
import com.sumeet.cadence.data.local.SeedData
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class TrackerApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Seed Room DB on first launch (no-op on subsequent launches)
        SeedData.seedIfNeeded(this, CadenceDatabase.getInstance(this))
    }
}
