package com.hc05.companion.core.localization

import android.content.Context
import android.content.SharedPreferences
import com.hc05.companion.core.model.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class LanguageManager(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _currentLanguage = MutableStateFlow(
        AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE_CODE, AppLanguage.ENGLISH.code))
    )
    val currentLanguage: StateFlow<AppLanguage> = _currentLanguage.asStateFlow()

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE_CODE, language.code).apply()
        _currentLanguage.value = language
    }

    companion object {
        private const val PREFS_NAME = "hc05_localization_prefs"
        private const val KEY_LANGUAGE_CODE = "selected_language_code"
    }
}
