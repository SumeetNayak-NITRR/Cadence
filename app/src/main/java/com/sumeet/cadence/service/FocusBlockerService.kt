package com.sumeet.cadence.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.sumeet.cadence.data.FocusState
import com.sumeet.cadence.ui.BlockOverlayActivity

class FocusBlockerService : AccessibilityService() {

    private val TAG = "FocusBlockerService"

    // Mock blacklisted packages (e.g. social media, games)
    private val blockedPackages = setOf(
        "com.instagram.android",
        "com.zhiliaoapp.musically", // TikTok
        "com.twitter.android",
        "com.facebook.katana",
        "com.snapchat.android",
        "com.google.android.youtube"
    )

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val packageName = event.packageName?.toString() ?: return
            
            if (FocusState.isFocusing.value) {
                if (blockedPackages.contains(packageName)) {
                    Log.d(TAG, "Blocked app launched: $packageName! Intercepting...")
                    showBlockOverlay()
                }
            }
        }
    }

    private fun showBlockOverlay() {
        val intent = Intent(this, BlockOverlayActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        startActivity(intent)
    }

    override fun onInterrupt() {
        Log.d(TAG, "FocusBlockerService interrupted")
    }
}
