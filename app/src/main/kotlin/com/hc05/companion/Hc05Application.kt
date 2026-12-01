package com.hc05.companion

import android.app.Application
import android.content.Context
import com.hc05.companion.core.ai.AssistantGateway
import com.hc05.companion.core.ai.UnconnectedAssistantGateway
import com.hc05.companion.core.data.ConnectivityObserver
import com.hc05.companion.core.data.HcRepository
import com.hc05.companion.core.data.OfflineHcRepository
import com.hc05.companion.core.data.ThemePreferences
import com.hc05.companion.core.database.HcDatabase
import com.hc05.companion.core.localization.LanguageManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    private val database: HcDatabase = HcDatabase.getInstance(context)
    val repository: HcRepository = OfflineHcRepository(database)
    val languageManager: LanguageManager = LanguageManager(context)
    val themePreferences: ThemePreferences = ThemePreferences(context)
    val connectivityObserver: ConnectivityObserver = ConnectivityObserver(context)

    /**
     * Isolated AI gateway façade. Replace [UnconnectedAssistantGateway] with
     * [com.hc05.companion.core.ai.SafetyFirstAssistantPipeline] once the deterministic
     * safety engine, RAG retriever, and on-device model are integrated.
     */
    val assistantGateway: AssistantGateway = UnconnectedAssistantGateway(::matchLocalProtocolTopic)

    private fun matchLocalProtocolTopic(query: String): String? {
        val q = query.lowercase()
        return when {
            q.contains("anc") || q.contains("pregnan") || q.contains("bp") || q.contains("bleed") ||
                q.contains("గర్భ") || q.contains("गर्भ") -> "proto_anc"
            q.contains("hbnc") || q.contains("newborn") || q.contains("baby") || q.contains("cord") ||
                q.contains("నవజాత") || q.contains("नवजात") -> "proto_hbnc"
            q.contains("immun") || q.contains("vaccin") || q.contains("penta") || q.contains("bcg") ||
                q.contains("టీకా") || q.contains("टीका") -> "proto_imm"
            q.contains("ors") || q.contains("zinc") || q.contains("diarrh") ||
                q.contains("అతిసార") || q.contains("दस्त") -> "proto_ors"
            q.contains("fever") || q.contains("malaria") || q.contains("rdt") ||
                q.contains("జ్వరం") || q.contains("बुखार") -> "proto_fever"
            q.contains("emerg") || q.contains("108") || q.contains("102") || q.contains("refer") -> "proto_emerg"
            else -> null
        }
    }
}

class Hc05Application : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            container.repository.ensureInitialized()
        }
    }
}
