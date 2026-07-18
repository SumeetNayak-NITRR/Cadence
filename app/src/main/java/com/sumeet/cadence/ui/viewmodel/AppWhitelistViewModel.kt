package com.sumeet.cadence.ui.viewmodel

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumeet.cadence.data.AppPreferences
import com.sumeet.cadence.data.model.AppInfo
import com.sumeet.cadence.data.model.AppStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class AppWhitelistViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val appPrefs: AppPreferences
) : ViewModel() {

    private val _installedApps = MutableStateFlow<List<AppInfo>>(emptyList())
    val installedApps: StateFlow<List<AppInfo>> = _installedApps.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        loadInstalledApps()
    }

    private fun loadInstalledApps() {
        viewModelScope.launch {
            _isLoading.value = true
            val apps = withContext(Dispatchers.IO) {
                val pm = context.packageManager
                val intent = Intent(Intent.ACTION_MAIN, null).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                }
                val resolveInfos = pm.queryIntentActivities(intent, 0)
                
                val blocked = appPrefs.blockedApps.value
                val whitelisted = appPrefs.whitelistedApps.value

                resolveInfos
                    .distinctBy { it.activityInfo.packageName }
                    .mapNotNull { resolveInfo ->
                        val packageName = resolveInfo.activityInfo.packageName
                        if (packageName == context.packageName) return@mapNotNull null // Skip our own app
                        
                        val label = resolveInfo.loadLabel(pm).toString()
                        val icon = resolveInfo.loadIcon(pm)
                        
                        val status = when {
                            blocked.contains(packageName) -> AppStatus.BLOCKED
                            whitelisted.contains(packageName) -> AppStatus.WHITELISTED
                            else -> AppStatus.NEUTRAL
                        }
                        
                        AppInfo(packageName, label, icon, status)
                    }.sortedBy { it.label.lowercase() }
            }
            _installedApps.value = apps
            _isLoading.value = false
        }
    }

    fun updateAppStatus(packageName: String, status: AppStatus) {
        val currentBlocked = appPrefs.blockedApps.value.toMutableSet()
        val currentWhitelisted = appPrefs.whitelistedApps.value.toMutableSet()

        when (status) {
            AppStatus.BLOCKED -> {
                currentBlocked.add(packageName)
                currentWhitelisted.remove(packageName)
            }
            AppStatus.WHITELISTED -> {
                currentWhitelisted.add(packageName)
                currentBlocked.remove(packageName)
            }
            AppStatus.NEUTRAL -> {
                currentBlocked.remove(packageName)
                currentWhitelisted.remove(packageName)
            }
        }

        appPrefs.setBlockedApps(currentBlocked)
        appPrefs.setWhitelistedApps(currentWhitelisted)

        // Update local state for UI
        _installedApps.value = _installedApps.value.map { app ->
            if (app.packageName == packageName) app.copy(status = status) else app
        }
    }
}
