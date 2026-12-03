package com.hc05.companion.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.hc05.companion.AppContainer

class HcViewModelFactory(
    private val container: AppContainer,
    private val householdId: String? = null
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(HomeViewModel::class.java) ->
                HomeViewModel(container.repository, container.connectivityObserver) as T
            modelClass.isAssignableFrom(VisitsViewModel::class.java) ->
                VisitsViewModel(container.repository) as T
            modelClass.isAssignableFrom(AssistantViewModel::class.java) ->
                AssistantViewModel(
                    assistantGateway = container.assistantGateway,
                    languageManager = container.languageManager,
                    ollamaDevConfigStore = container.ollamaDevConfigStore,
                    localModelInstaller = container.localModelInstaller
                ) as T
            modelClass.isAssignableFrom(HouseholdsViewModel::class.java) ->
                HouseholdsViewModel(container.repository) as T
            modelClass.isAssignableFrom(HouseholdDetailViewModel::class.java) ->
                HouseholdDetailViewModel(
                    householdId = requireNotNull(householdId),
                    repository = container.repository
                ) as T
            modelClass.isAssignableFrom(ProtocolLibraryViewModel::class.java) ->
                ProtocolLibraryViewModel(container.repository) as T
            modelClass.isAssignableFrom(ProfileViewModel::class.java) ->
                ProfileViewModel(
                    container.repository,
                    container.languageManager,
                    container.themePreferences,
                    container.connectivityObserver
                ) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
