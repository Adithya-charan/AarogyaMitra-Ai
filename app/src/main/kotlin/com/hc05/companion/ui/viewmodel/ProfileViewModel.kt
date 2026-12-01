package com.hc05.companion.ui.viewmodel

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hc05.companion.core.data.ConnectivityObserver
import com.hc05.companion.core.data.HcRepository
import com.hc05.companion.core.data.ThemePreferences
import com.hc05.companion.core.localization.LanguageManager
import com.hc05.companion.core.model.AppLanguage
import com.hc05.companion.core.model.ConnectivityState
import com.hc05.companion.core.model.HealthWorker
import com.hc05.companion.core.model.PendingSms
import com.hc05.companion.core.model.SmsDispatchStatus
import com.hc05.companion.core.model.ThemePreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class ProfileUiState(
    val worker: HealthWorker? = null,
    val currentLanguage: AppLanguage = AppLanguage.ENGLISH,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val connectivityState: ConnectivityState = ConnectivityState.OFFLINE,
    val householdCount: Int = 0,
    val visitCount: Int = 0,
    val pendingSmsList: List<PendingSms> = emptyList(),
    val queuedSmsCount: Int = 0,
    val resetBannerVisible: Boolean = false
)

class ProfileViewModel(
    private val repository: HcRepository,
    private val languageManager: LanguageManager,
    private val themePreferences: ThemePreferences,
    connectivityObserver: ConnectivityObserver
) : ViewModel() {

    private val resetBannerVisible = MutableStateFlow(false)

    private val preferencesFlow = combine(
        languageManager.currentLanguage,
        themePreferences.themePreference,
        connectivityObserver.state,
        repository.observePendingSms()
    ) { language, theme, connectivity, smsList ->
        PreferencesSnapshot(language, theme, connectivity, smsList)
    }

    private data class PreferencesSnapshot(
        val language: AppLanguage,
        val theme: ThemePreference,
        val connectivity: ConnectivityState,
        val smsList: List<PendingSms>
    )

    val uiState: StateFlow<ProfileUiState> = combine(
        repository.observeWorkerProfile(),
        preferencesFlow,
        repository.observeHouseholds(),
        repository.observeVisits(),
        resetBannerVisible
    ) { worker, prefs, households, visits, resetVisible ->
        ProfileUiState(
            worker = worker,
            currentLanguage = prefs.language,
            themePreference = prefs.theme,
            connectivityState = prefs.connectivity,
            householdCount = households.size,
            visitCount = visits.size,
            pendingSmsList = prefs.smsList,
            queuedSmsCount = prefs.smsList.count { it.status != SmsDispatchStatus.CONFIRMED_SENT },
            resetBannerVisible = resetVisible
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProfileUiState()
    )

    fun selectLanguage(language: AppLanguage) {
        languageManager.setLanguage(language)
    }

    fun selectTheme(preference: ThemePreference) {
        themePreferences.setThemePreference(preference)
    }

    fun updateWorkerProfile(worker: HealthWorker) {
        if (worker.name.isBlank()) return
        viewModelScope.launch {
            repository.updateWorkerProfile(worker)
        }
    }

    fun updateSmsStatus(smsId: String, status: SmsDispatchStatus) {
        viewModelScope.launch {
            repository.updateSmsStatus(smsId, status)
        }
    }

    fun deleteSms(smsId: String) {
        viewModelScope.launch {
            repository.deleteSms(smsId)
        }
    }

    fun resetDemoData() {
        viewModelScope.launch {
            repository.resetSyntheticData()
            resetBannerVisible.value = true
        }
    }
}
