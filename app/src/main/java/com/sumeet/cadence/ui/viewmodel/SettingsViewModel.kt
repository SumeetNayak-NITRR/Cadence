package com.sumeet.cadence.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumeet.cadence.data.AppPreferences
import com.sumeet.cadence.data.sync.SyncManager
import com.sumeet.cadence.data.sync.SyncState
import dagger.hilt.android.lifecycle.HiltViewModel
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val prefs: AppPreferences,
    private val syncManager: SyncManager,
    private val authRepository: com.sumeet.cadence.data.repository.AuthRepository
) : ViewModel() {
    val notificationsEnabled = prefs.notificationsEnabled
    val soundEnabled = prefs.soundEnabled
    val pomoLength = prefs.pomoLength
    val themeMode = prefs.themeMode
    val categories = prefs.categories
    val categoryColors = prefs.categoryColors

    fun addCategory(category: String) = prefs.addCategory(category)
    fun removeCategory(category: String) = prefs.removeCategory(category)
    fun setCategoryColor(category: String, hexColor: String) = prefs.setCategoryColor(category, hexColor)

    val strictModeEnabled = prefs.strictModeEnabled

    /** Sync state exposed to the UI */
    val syncState: StateFlow<SyncState> = syncManager.syncState
    val syncErrorMessage: StateFlow<String?> = syncManager.syncErrorMessage
    val lastSyncedAt: StateFlow<Long?> = syncManager.lastSyncedAt

    val userName = authRepository.getUserName()
    val userEmail = authRepository.getUserEmail()

    fun triggerSync() {
        syncManager.syncAll()
    }

    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
        }
    }

    private val _hasUsageStatsPermission = MutableStateFlow(false)
    val hasUsageStatsPermission = _hasUsageStatsPermission.asStateFlow()
    
    private val _hasAccessibilityPermission = MutableStateFlow(false)
    val hasAccessibilityPermission = _hasAccessibilityPermission.asStateFlow()

    private val _hasOverlayPermission = MutableStateFlow(false)
    val hasOverlayPermission = _hasOverlayPermission.asStateFlow()

    private val _hasNotificationPermission = MutableStateFlow(false)
    val hasNotificationPermission = _hasNotificationPermission.asStateFlow()

    private val _hasExactAlarmPermission = MutableStateFlow(false)
    val hasExactAlarmPermission = _hasExactAlarmPermission.asStateFlow()

    init {
        checkPermissions()
    }

    fun checkPermissions() {
        _hasUsageStatsPermission.value = checkUsageStatsPermission()
        _hasAccessibilityPermission.value = com.sumeet.cadence.util.PermissionHelper.hasAccessibilityPermission(context)
        _hasOverlayPermission.value = android.provider.Settings.canDrawOverlays(context)
        _hasNotificationPermission.value = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED
        } else {
            androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
        _hasExactAlarmPermission.value = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    @Suppress("DEPRECATION")
    private fun checkUsageStatsPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as android.app.AppOpsManager
        val mode = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                android.app.AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(),
                context.packageName
            )
        } else {
            appOps.checkOpNoThrow(
                android.app.AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(),
                context.packageName
            )
        }
        return mode == android.app.AppOpsManager.MODE_ALLOWED
    }

    fun setStrictModeEnabled(enabled: Boolean) {
        prefs.setStrictModeEnabled(enabled)
    }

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
