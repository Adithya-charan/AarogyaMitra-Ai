package com.hc05.companion.ui.viewmodel

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hc05.companion.core.data.HcRepository
import com.hc05.companion.core.model.ImportedProtocol
import com.hc05.companion.core.model.ProtocolCategory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class ProtocolLibraryUiState(
    val importedProtocols: List<ImportedProtocol> = emptyList()
)

class ProtocolLibraryViewModel(
    private val repository: HcRepository
) : ViewModel() {

    val uiState: StateFlow<ProtocolLibraryUiState> = repository.observeImportedProtocols()
        .map { ProtocolLibraryUiState(importedProtocols = it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ProtocolLibraryUiState()
        )

    fun importProtocol(
        title: String,
        category: ProtocolCategory,
        sourceFileName: String,
        contentBody: String
    ) {
        if (contentBody.isBlank()) return
        viewModelScope.launch {
            repository.importProtocolDocument(title, category, sourceFileName, contentBody)
        }
    }

    fun deleteImportedProtocol(protocolId: String) {
        viewModelScope.launch {
            repository.deleteImportedProtocol(protocolId)
        }
    }
}
