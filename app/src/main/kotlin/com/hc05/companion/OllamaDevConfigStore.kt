package com.hc05.companion

import android.content.Context
import com.hc05.companion.core.ai.runtime.OllamaConfig

/**
 * Persists configurable Ollama development endpoint settings in debug builds only.
 * Release builds always resolve to disabled [OllamaConfig].
 */
class OllamaDevConfigStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadConfig(): OllamaConfig {
        if (!BuildConfig.OLLAMA_DEV_ENABLED) {
            return OllamaConfig(enabled = false, baseUrl = "", modelId = "")
        }
        val enabled = prefs.getBoolean(KEY_ENABLED, true)
        val baseUrl = prefs.getString(KEY_BASE_URL, BuildConfig.OLLAMA_BASE_URL)
            ?.takeIf { it.isNotBlank() }
            ?: BuildConfig.OLLAMA_BASE_URL
        val modelId = prefs.getString(KEY_MODEL_ID, BuildConfig.OLLAMA_MODEL_ID)
            ?.takeIf { it.isNotBlank() }
            ?: BuildConfig.OLLAMA_MODEL_ID
        return OllamaConfig(
            enabled = enabled,
            baseUrl = baseUrl,
            modelId = modelId
        )
    }

    fun saveConfig(config: OllamaConfig) {
        if (!BuildConfig.OLLAMA_DEV_ENABLED) return
        prefs.edit()
            .putBoolean(KEY_ENABLED, config.enabled)
            .putString(KEY_BASE_URL, config.normalizedBaseUrl())
            .putString(KEY_MODEL_ID, config.modelId.trim())
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "hc05_debug_ollama_prefs"
        private const val KEY_ENABLED = "ollama_enabled"
        private const val KEY_BASE_URL = "ollama_base_url"
        private const val KEY_MODEL_ID = "ollama_model_id"
    }
}
