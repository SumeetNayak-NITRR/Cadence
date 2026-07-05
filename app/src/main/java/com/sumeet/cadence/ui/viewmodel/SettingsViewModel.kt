package com.sumeet.cadence.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.sumeet.cadence.data.AppPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val prefs: AppPreferences
) : ViewModel() {
    val notificationsEnabled = prefs.notificationsEnabled
    val soundEnabled = prefs.soundEnabled
    val pomoLength = prefs.pomoLength
    val themeMode = prefs.themeMode

    fun setNotificationsEnabled(enabled: Boolean) {
        prefs.setNotificationsEnabled(enabled)
    }

    fun setSoundEnabled(enabled: Boolean) {
        prefs.setSoundEnabled(enabled)
    }

    fun setThemeMode(mode: String) {
        prefs.setThemeMode(mode)
    }

    fun setPomoLength(length: Float) {
        prefs.setPomoLength(length)
    }
}
