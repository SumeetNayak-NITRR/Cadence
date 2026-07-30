package com.sumeet.cadence.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class CadenceAccessibilityService : AccessibilityService() {

    companion object {
        private val _foregroundPackageName = MutableStateFlow<String?>(null)
        val foregroundPackageName: StateFlow<String?> = _foregroundPackageName.asStateFlow()
        
        var isServiceRunning = false
            private set
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        isServiceRunning = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val packageName = event.packageName?.toString()
            if (packageName != null) {
                _foregroundPackageName.value = packageName
            }
        }
    }

    override fun onInterrupt() {
        // Nothing to do
    }

    override fun onUnbind(intent: Intent?): Boolean {
        isServiceRunning = false
        _foregroundPackageName.value = null
        return super.onUnbind(intent)
    }
}
