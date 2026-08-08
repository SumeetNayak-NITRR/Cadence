package com.sumeet.cadence.data

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

@Singleton
class AppPreferences @Inject constructor(@ApplicationContext context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("cadence_prefs", Context.MODE_PRIVATE)
    
    var schedulePopulated: Boolean
        get() = prefs.getBoolean("schedule_populated", false)
        set(value) = prefs.edit().putBoolean("schedule_populated", value).apply()

    var schedulePopulatedV2: Boolean
        get() = prefs.getBoolean("schedule_populated_v2", false)
        set(value) = prefs.edit().putBoolean("schedule_populated_v2", value).apply()

    var schedulePopulatedV3: Boolean
        get() = prefs.getBoolean("schedule_populated_v3", false)
        set(value) = prefs.edit().putBoolean("schedule_populated_v3", value).apply()

    var hasSeenOnboarding: Boolean
        get() = prefs.getBoolean("has_seen_onboarding", false)
        set(value) = prefs.edit().putBoolean("has_seen_onboarding", value).apply()

    private val _notificationsEnabled = MutableStateFlow(prefs.getBoolean("notifications", true))
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled.asStateFlow()

    private val _soundEnabled = MutableStateFlow(prefs.getBoolean("sound", false))
    val soundEnabled: StateFlow<Boolean> = _soundEnabled.asStateFlow()

    private val _themeMode = MutableStateFlow(prefs.getString("theme", "system") ?: "system")
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    private val _pomoLength = MutableStateFlow(prefs.getFloat("pomo_length", 25f))
    val pomoLength: StateFlow<Float> = _pomoLength.asStateFlow()

    private val _strictModeEnabled = MutableStateFlow(prefs.getBoolean("strict_mode", false))
    val strictModeEnabled: StateFlow<Boolean> = _strictModeEnabled.asStateFlow()

    private val defaultWhitelist = setOf(
        "com.sumeet.cadence",
        "com.android.systemui",
        "com.android.server.telecom",
        "com.google.android.dialer",
        "com.android.settings"
    )

    private val _whitelistedApps = MutableStateFlow(prefs.getStringSet("whitelisted_apps", defaultWhitelist) ?: defaultWhitelist)
    val whitelistedApps: StateFlow<Set<String>> = _whitelistedApps.asStateFlow()

    // Distraction apps — these are the ones that trigger the awareness overlay during focus
    private val defaultBlockedApps = setOf(
        "com.instagram.android",
        "com.google.android.youtube",
        "com.zhiliaoapp.musically",       // TikTok
        "com.twitter.android",
        "com.X.android",                  // X (Twitter)
        "com.snapchat.android",
        "com.reddit.frontpage",
        "com.facebook.katana",
        "com.facebook.lite",
        "com.whatsapp",                   // Can be a distraction too
        "com.discord"
    )

    private val _blockedApps = MutableStateFlow(prefs.getStringSet("blocked_apps", defaultBlockedApps) ?: defaultBlockedApps)
    val blockedApps: StateFlow<Set<String>> = _blockedApps.asStateFlow()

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

    fun setStrictModeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("strict_mode", enabled).apply()
        _strictModeEnabled.value = enabled
    }

    fun setWhitelistedApps(apps: Set<String>) {
        prefs.edit().putStringSet("whitelisted_apps", apps).apply()
        _whitelistedApps.value = apps
    }

    fun setBlockedApps(apps: Set<String>) {
        prefs.edit().putStringSet("blocked_apps", apps).apply()
        _blockedApps.value = apps
    }

    private val defaultCategories = setOf(
        "Work", "Study", "Exercise", "Reading", "Finance", 
        "Health", "Personal", "Deep Work", "Routine", "Rest", 
        "Fitness", "Learning", "Focus"
    )

    private val _categories = MutableStateFlow(
        prefs.getStringSet("custom_categories", defaultCategories) ?: defaultCategories
    )
    val categories: StateFlow<Set<String>> = _categories.asStateFlow()

    fun addCategory(category: String) {
        val current = _categories.value.toMutableSet()
        val normalized = category.trim().lowercase().replaceFirstChar { it.uppercase() }
        if (normalized.isNotBlank() && current.add(normalized)) {
            prefs.edit().putStringSet("custom_categories", current).apply()
            _categories.value = current
        }
    }

    fun removeCategory(category: String) {
        val current = _categories.value.toMutableSet()
        if (current.remove(category)) {
            prefs.edit().putStringSet("custom_categories", current).apply()
            _categories.value = current
        }
    }

    // ── Category Colors ────────────────────────────────────────────────────────
    // Stored as a JSON object: { "Study": "#6C63FF", "College": "#FF6B6B", ... }

    private val defaultCategoryColors: Map<String, String> = mapOf(
        "Study"     to "#6C63FF",
        "Fitness"   to "#FF6B6B",
        "Sport"     to "#FF9F43",
        "Health"    to "#1DD1A1",
        "Skill"     to "#A29BFE",
        "Dev"       to "#00CEC9",
        "Work"      to "#00CEC9",
        "Learning"  to "#6C63FF",
        "Personal"  to "#A29BFE",
        "College"   to "#FD79A8",
        "Finance"   to "#55EFC4",
        "Reading"   to "#FDCB6E",
        "Focus"     to "#74B9FF",
        "Deep Work" to "#0984E3",
        "Rest"      to "#B2BEC3",
        "Routine"   to "#636E72",
        "Exercise"  to "#FF7675"
    )

    private fun loadCategoryColors(): Map<String, String> {
        val json = prefs.getString("category_colors", null)
        if (json.isNullOrBlank()) return defaultCategoryColors
        return try {
            val obj = JSONObject(json)
            val map = mutableMapOf<String, String>()
            obj.keys().forEach { key -> map[key] = obj.getString(key) }
            // Merge with defaults so new built-ins always have a color
            defaultCategoryColors + map
        } catch (e: Exception) { defaultCategoryColors }
    }

    private fun saveCategoryColors(map: Map<String, String>) {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString("category_colors", obj.toString()).apply()
    }

    private val _categoryColors = MutableStateFlow(loadCategoryColors())
    val categoryColors: StateFlow<Map<String, String>> = _categoryColors.asStateFlow()

    fun setCategoryColor(category: String, hexColor: String) {
        val current = _categoryColors.value.toMutableMap()
        current[category] = hexColor
        saveCategoryColors(current)
        _categoryColors.value = current
    }
}


