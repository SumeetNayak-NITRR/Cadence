package com.sumeet.cadence.data

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Singleton
class AppPreferences @Inject constructor(@ApplicationContext context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("cadence_prefs", Context.MODE_PRIVATE)

    private val _notificationsEnabled = MutableStateFlow(prefs.getBoolean("notifications", true))
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled.asStateFlow()

    private val _soundEnabled = MutableStateFlow(prefs.getBoolean("sound", false))
    val soundEnabled: StateFlow<Boolean> = _soundEnabled.asStateFlow()

    private val _themeMode = MutableStateFlow(prefs.getString("theme", "system") ?: "system")
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    private val _pomoLength = MutableStateFlow(prefs.getFloat("pomo_length", 25f))
    val pomoLength: StateFlow<Float> = _pomoLength.asStateFlow()

    fun setNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("notifications", enabled).apply()
        _notificationsEnabled.value = enabled
    }

    fun setSoundEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("sound", enabled).apply()
        _soundEnabled.value = enabled
    }

    fun setThemeMode(mode: String) {
        prefs.edit().putString("theme", mode).apply()
        _themeMode.value = mode
    }

    fun setPomoLength(length: Float) {
        prefs.edit().putFloat("pomo_length", length).apply()
        _pomoLength.value = length
    }
}
