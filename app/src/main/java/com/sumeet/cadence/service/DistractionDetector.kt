package com.sumeet.cadence.service

import com.sumeet.cadence.data.model.RoutineBlock

class DistractionDetector {

    // A hardcoded list of common distraction apps for Phase 3.
    // Later, this could be customized per block or fetched from Supabase user_settings.
    private val distractionPackages = setOf(
        "com.instagram.android",
        "com.google.android.youtube",
        "com.snapchat.android",
        "com.twitter.android",
        "com.facebook.katana",
        "com.reddit.frontpage",
        "com.zhiliaoapp.musically", // TikTok
        "com.netflix.mediaclient"
    )

    /**
     * Determines if the currently foreground app is a distraction based on the active block.
     * Returns true if the user should be blocked/alerted.
     */
    fun isDistraction(foregroundPackage: String?, activeBlock: RoutineBlock?): Boolean {
        if (foregroundPackage == null) return false
        
        // If there's no active block, the user is free to do whatever they want.
        if (activeBlock == null) return false
        
        // If the block is marked as a "maintenance" or free-time block (e.g., lunch/rest), no distractions.
        // Wait, RoutineBlock doesn't have `isMaintenance` yet in Phase 1 schema, but let's just check category.
        val freeCategories = setOf("health", "sport", "other") // e.g. Meals, Workout
        if (activeBlock.category in freeCategories) return false

        // If it's a productive block, check against the blocklist
        return distractionPackages.contains(foregroundPackage)
    }
}
