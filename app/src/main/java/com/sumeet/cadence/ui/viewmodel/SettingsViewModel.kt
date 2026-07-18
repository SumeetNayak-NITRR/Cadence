package com.sumeet.cadence.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.sumeet.cadence.data.AppPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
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
