package com.sumeet.cadence.ui.theme

import android.content.Context
import androidx.core.content.edit

// ─────────────────────────────────────────────────────────────────────────────
// ThemePreference — persists the selected theme ID to SharedPreferences
// ─────────────────────────────────────────────────────────────────────────────

object ThemePreference {
    private const val PREFS_NAME = "cadence_prefs"
    private const val KEY_THEME  = "selected_theme"

    fun load(context: Context): AppTheme {
        val id = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_THEME, ThemeAurora.id) ?: ThemeAurora.id
        return AllThemes.firstOrNull { it.id == id } ?: ThemeAurora
    }

    fun save(context: Context, theme: AppTheme) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit { putString(KEY_THEME, theme.id) }
    }
}
