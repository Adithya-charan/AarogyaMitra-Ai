package com.hc05.companion.ui.viewmodel

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hc05.companion.core.ai.AssistantEngineStatus
import com.hc05.companion.core.ai.AssistantGateway
import com.hc05.companion.core.ai.AssistantQuery
import com.hc05.companion.core.ai.AssistantResponse
import com.hc05.companion.core.ai.ModelAvailability
import com.hc05.companion.core.localization.LanguageManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Immutable
data class AssistantChatEntry(
    val id: String,
    val isFromUser: Boolean,
    val userText: String = "",
    val response: AssistantResponse? = null,
    val timestampLabel: String
)

@Immutable
data class AssistantUiState(
    val messages: List<AssistantChatEntry> = emptyList(),
    val inputDraft: String = "",
    val engineStatus: AssistantEngineStatus = AssistantEngineStatus(
        safetyEngineConnected = false,
        retrieverConnected = false,
        modelAvailability = ModelAvailability.UNAVAILABLE
    ),
    val isProcessing: Boolean = false
)

class AssistantViewModel(
    private val assistantGateway: AssistantGateway,
    private val languageManager: LanguageManager
) : ViewModel() {

    private val draft = MutableStateFlow("")
    private val messages = MutableStateFlow<List<AssistantChatEntry>>(emptyList())
    private val isProcessing = MutableStateFlow(false)

    val uiState: StateFlow<AssistantUiState> = combine(
        messages,
        draft,
        assistantGateway.engineStatus,
        isProcessing
    ) { messageList, draftText, status, processing ->
        AssistantUiState(
            messages = messageList,
            inputDraft = draftText,
            engineStatus = status,
            isProcessing = processing
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AssistantUiState()
    )

    fun updateDraft(text: String) {
        draft.value = text
    }

    fun submitQuery(queryText: String, forcedProtocolId: String? = null) {
        val cleanText = queryText.trim()
        if (cleanText.isEmpty() || isProcessing.value) return

        val time = SimpleDateFormat("hh:mm a", Locale.ENGLISH).format(Date())
        val userEntry = AssistantChatEntry(
            id = "U-${UUID.randomUUID().toString().take(8)}",
            isFromUser = true,
            userText = cleanText,
            timestampLabel = time
        )

        messages.update { it + userEntry }
        if (forcedProtocolId == null) {
            draft.value = ""
        }

        viewModelScope.launch {
            isProcessing.value = true
            try {
                val rawResponse = assistantGateway.processQuery(
                    AssistantQuery(
                        rawText = cleanText,
                        languageCode = languageManager.currentLanguage.value.code
                    )
                )
                val finalResponse = if (rawResponse is AssistantResponse.EngineUnavailable && forcedProtocolId != null) {
                    rawResponse.copy(suggestedProtocolId = forcedProtocolId)
                } else {
                    rawResponse
                }
                val assistantEntry = AssistantChatEntry(
                    id = "A-${UUID.randomUUID().toString().take(8)}",
                    isFromUser = false,
                    response = finalResponse,
                    timestampLabel = time
                )
                messages.update { it + assistantEntry }
            } finally {
                isProcessing.value = false
            }
        }
    }

    fun clearConversation() {
        messages.value = emptyList()
    }
}
