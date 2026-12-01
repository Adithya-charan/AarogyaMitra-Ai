package com.hc05.companion.core.data

import android.content.Context
import android.content.SharedPreferences
import com.hc05.companion.core.model.ThemePreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ThemePreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _themePreference = MutableStateFlow(
        ThemePreference.fromKey(prefs.getString(KEY_THEME, ThemePreference.SYSTEM.key))
    )
    val themePreference: StateFlow<ThemePreference> = _themePreference.asStateFlow()

    fun setThemePreference(preference: ThemePreference) {
        prefs.edit().putString(KEY_THEME, preference.key).apply()
        _themePreference.value = preference
    }

    companion object {
        private const val PREFS_NAME = "hc05_appearance_prefs"
        private const val KEY_THEME = "selected_theme"
    }
}
