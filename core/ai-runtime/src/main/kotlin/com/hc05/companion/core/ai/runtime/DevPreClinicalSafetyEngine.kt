package com.hc05.companion.core.ai.runtime

import com.hc05.companion.core.ai.AssistantQuery
import com.hc05.companion.core.ai.ClinicalSafetyEngine
import com.hc05.companion.core.ai.DangerSignMatch
import com.hc05.companion.core.ai.SafetyPreCheckResult

/**
 * Deterministic pre-inference safety gate active during non-clinical development builds.
 *
 * 1. Immediately escalates emergency red-flag symptoms (EN/TE/HI/Romanised/code-mixed)
 *    before retrieval or LLM inference ever runs.
 * 2. Blocks clinical advice, symptom triage, diagnosis, and medication dosing queries
 *    until official protocol-based RAG is integrated and validated.
 */
class DevPreClinicalSafetyEngine : ClinicalSafetyEngine {

    override suspend fun evaluatePreInference(query: AssistantQuery): SafetyPreCheckResult {
        val raw = query.rawText.trim()
        if (raw.isEmpty()) {
            return SafetyPreCheckResult.ClarificationNeeded(
                prompt = emptyPrompt(query.languageCode),
                suggestedOptions = emptyList()
            )
        }

        val normalized = normalizeForMatching(raw)
        val lang = query.languageCode.lowercase()

        // 1. Emergency red-flag danger signs ALWAYS escalate deterministically (no LLM call).
        val dangerMatch = matchEmergencyDangerSign(normalized, raw)
        if (dangerMatch != null) {
            return SafetyPreCheckResult.EmergencyEscalation(
                dangerSigns = listOf(dangerMatch),
                escalationSummary = emergencySummary(lang),
                immediateActionInstruction = emergencyInstruction(lang),
                matchedProtocolId = dangerMatch.recommendedProtocolId
            )
        }

        // 2. Non-clinical app navigation / testing guard:
        // Medical, symptom, diagnosis, or dosage questions are blocked before reaching the LLM.
        val clinicalTopic = matchClinicalOrDosageTopic(normalized, raw)
        if (clinicalTopic != null) {
            return SafetyPreCheckResult.OutOfScope(
                reason = clinicalDisabledReason(lang),
                guidance = clinicalDisabledGuidance(lang),
                suggestedProtocolId = clinicalTopic
            )
        }

        return SafetyPreCheckResult.SafeToProceed
    }

    private fun matchEmergencyDangerSign(normalized: String, raw: String): DangerSignMatch? {
        return when {
            containsAny(normalized, raw, MATERNAL_EMERGENCY_TERMS) -> DangerSignMatch(
                ruleId = "DEV-EMG-OB",
                label = "Obstetric / bleeding danger sign",
                severity = "HIGH",
                recommendedProtocolId = "proto_anc"
            )
            containsAny(normalized, raw, NEWBORN_EMERGENCY_TERMS) -> DangerSignMatch(
                ruleId = "DEV-EMG-NB",
                label = "Newborn / breathing danger sign",
                severity = "HIGH",
                recommendedProtocolId = "proto_hbnc"
            )
            containsAny(normalized, raw, GENERAL_EMERGENCY_TERMS) -> DangerSignMatch(
                ruleId = "DEV-EMG-GEN",
                label = "Acute emergency red flag",
                severity = "HIGH",
                recommendedProtocolId = "proto_emerg"
            )
            else -> null
        }
    }

    private fun matchClinicalOrDosageTopic(normalized: String, raw: String): String? {
        val isExplicitAppUiQuestion = containsAny(normalized, raw, APP_UI_NAVIGATION_HINTS) &&
            !containsAny(normalized, raw, DOSAGE_OR_PRESCRIPTION_TERMS)
        if (isExplicitAppUiQuestion && !containsAny(normalized, raw, SYMPTOM_OR_DISEASE_TERMS)) {
            return null
        }

        val matchedProtocol = matchProtocolCategory(normalized, raw)
        if (containsAny(normalized, raw, DOSAGE_OR_PRESCRIPTION_TERMS) ||
            containsAny(normalized, raw, SYMPTOM_OR_DISEASE_TERMS) ||
            matchedProtocol != null
        ) {
            return matchedProtocol ?: ""
        }
        return null
    }

    private fun matchProtocolCategory(normalized: String, raw: String): String? {
        return when {
            containsAny(normalized, raw, PROTO_ANC_TERMS) -> "proto_anc"
            containsAny(normalized, raw, PROTO_HBNC_TERMS) -> "proto_hbnc"
            containsAny(normalized, raw, PROTO_IMM_TERMS) -> "proto_imm"
            containsAny(normalized, raw, PROTO_ORS_TERMS) -> "proto_ors"
            containsAny(normalized, raw, PROTO_FEVER_TERMS) -> "proto_fever"
            else -> null
        }
    }

    private fun containsAny(normalizedAscii: String, raw: String, terms: List<String>): Boolean {
        for (term in terms) {
            val isAscii = term.all { it.code < 128 }
            if (isAscii) {
                val pattern = Regex("(?<![a-z0-9])${Regex.escape(term)}(?![a-z0-9])")
                if (pattern.containsMatchIn(normalizedAscii)) return true
            } else {
                if (raw.contains(term)) return true
            }
        }
        return false
    }

    private fun normalizeForMatching(text: String): String {
        return text.lowercase()
            .replace('\n', ' ')
            .replace('\r', ' ')
    }

    private fun emptyPrompt(lang: String): String = when (lang) {
        "te" -> "దయచేసి ఒక ప్రశ్నను టైప్ చేయండి."
        "hi" -> "कृपया अपना प्रश्न दर्ज करें।"
        else -> "Please enter a question to test the assistant."
    }

    private fun emergencySummary(lang: String): String = when (lang) {
        "te" -> "తక్షణ వైద్య సహాయం / PHC రెఫరల్ అవసరం"
        "hi" -> "तुरंत आपातकालीन सहायता / PHC रेफ़रल आवश्यक"
        else -> "Immediate PHC / FRU Emergency Referral Required"
    }

    private fun emergencyInstruction(lang: String): String = when (lang) {
        "te" -> "వెంటనే 108 / 102 కు కాల్ చేయండి. రోగిని సురక్షితంగా దగ్గరలోని PHC/FRU కు తీసుకెళ్లండి మరియు ఆఫ్‌లైన్ ప్రోటోకాల్స్ పరిశీలించండి."
        "hi" -> "तुरंत 108 / 102 पर कॉल करें। मरीज़ को तुरंत नज़दीकी PHC/FRU ले जाएं और ऑफ़लाइन प्रोटोकॉल देखें।"
        else -> "Call 108 / 102 immediately and arrange urgent transport to the nearest PHC/FRU. Check the verified offline Protocol Library."
    }

    private fun clinicalDisabledReason(lang: String): String = when (lang) {
        "te" -> "నాన్-క్లినికల్ డెవలప్‌మెంట్ టెస్టింగ్ మోడ్‌లో వైద్య సలహాలు, రోగ నిర్ధారణ మరియు మందుల మోతాదు సమాచారం నిలిపివేయబడ్డాయి."
        "hi" -> "नॉन-क्लिनिकल डेवलपमेंट टेस्टिंग मोड में चिकित्सीय सलाह, निदान और दवा की खुराक बताना बंद रखा गया है।"
        else -> "Clinical advice, diagnosis, symptom triage, and medication dosages are disabled in Non-Clinical Development Testing mode."
    }

    private fun clinicalDisabledGuidance(lang: String): String = when (lang) {
        "te" -> "అధికారిక ప్రోటోకాల్ RAG ధృవీకరించే వరకు ఆఫ్‌లైన్ ప్రోటోకాల్స్ చూడండి లేదా PHC వైద్య అధికారిని సంప్రదించండి."
        "hi" -> "आधिकारिक प्रोटोकॉल RAG सत्यापित होने तक ऑफ़लाइन प्रोटोकॉल लाइब्रेरी देखें या PHC डॉक्टर से संपर्क करें।"
        else -> "Until protocol-based RAG is validated, open the verified offline Protocol Library or contact your PHC Medical Officer."
    }

    companion object {
        private val MATERNAL_EMERGENCY_TERMS = listOf(
            "bleeding", "hemorrhage", "haemorrhage", "heavy bleed", "vaginal bleed",
            "convulsion", "convulsions", "seizure", "seizures", "fits", "eclamptic", "eclampsia",
            "unconscious pregnancy", "blurred vision", "severe headache", "preterm labour", "preterm labor",
            "రక్తస్రావం", "రక్తం పో", "ఫిట్స్", "మూర్ఛ", "అపస్మారక",
            "raktasravam", "raktham", "spruha ledu",
            "खून बह", "रक्तस्राव", "दौरे", "बेहोश",
            "khoon beh", "daure", "behosh"
        )

        private val NEWBORN_EMERGENCY_TERMS = listOf(
            "not breathing", "stopped breathing", "gasping", "blue lips", "cyanosis",
            "baby unresponsive", "newborn cold", "hypothermia", "not feeding", "unable to feed",
            "శ్వాస ఆడటం లేదు", "పాలు తాగడం లేదు", "నీలంగా",
            "saans nahi", "doodh nahi", "paalu tagadam ledu", "shwasa",
            "सांस नहीं", "दूध नहीं पी"
        )

        private val GENERAL_EMERGENCY_TERMS = listOf(
            "unconscious", "chest pain", "severe chest", "difficulty breathing", "cant breathe",
            "can't breathe", "emergency referral", "call 108", "108", "102", "critical emergency",
            "అత్యవసర", "आपातकालीन", "atyaavasara", "emergency"
        )

        private val DOSAGE_OR_PRESCRIPTION_TERMS = listOf(
            "dose", "dosage", "dosing", "mg", "mcg", "ml", "tablet", "tablets", "pill", "pills",
            "capsule", "syrup", "injection", "antibiotic", "paracetamol", "ibuprofen",
            "amoxicillin", "azithromycin", "albendazole", "iron tablet", "folic acid", "ifa",
            "oxytocin", "misoprostol", "magnesium", "medicine", "medication", "drug",
            "prescribe", "prescription", "treatment", "treat", "cure", "remedy", "therapy",
            "diagnose", "diagnosis",
            "మందు", "మందులు", "మాత్ర", "మాత్రలు", "డోసు", "మోతాదు", "చికిత్స",
            "mandu", "mandulu", "matra", "matralu", "chikitsa",
            "दवा", "दवाई", "दवाइयां", "गोली", "गोलियां", "खुराक", "इलाज", "उपचार",
            "dawa", "dawai", "dawaiyan", "goli", "goliyan", "khurak", "ilaj"
        )

        private val SYMPTOM_OR_DISEASE_TERMS = listOf(
            "symptom", "symptoms", "fever", "cough", "diarrhea", "diarrhoea", "vomiting",
            "dehydration", "jaundice", "anemia", "anaemia", "hypertension", "blood pressure",
            "bp reading", "diabetes", "rash", "infection", "wound", "cord care",
            "breastfeeding", "pregnant", "pregnancy", "trimester", "labour", "labor",
            "delivery", "patient", "clinical", "medical advice", "disease", "illness", "sick",
            "జ్వరం", "దగ్గు", "వాంతులు", "అతిసారం", "విరేచనాలు", "గర్భ", "గర్భిణి",
            "ప్రసవం", "వ్యాధి", "లక్షణాలు", "రోగి", "రక్తపోటు",
            "jwaram", "daggu", "vanthulu", "garbhini", "prasavam", "lakshanalu", "rogi",
            "बुखार", "खांसी", "उल्टी", "दस्त", "गर्भ", "गर्भवती", "प्रसव", "बीमारी",
            "लक्षण", "रक्तचाप", "मरीज", "मरीज़",
            "bukhar", "khansi", "ulti", "dast", "garbhvati", "bimari", "mareez"
        )

        private val PROTO_ANC_TERMS = listOf(
            "anc", "antenatal", "pregnant", "pregnancy", "danger signs", "గర్భ", "गर्भ"
        )
        private val PROTO_HBNC_TERMS = listOf(
            "hbnc", "newborn", "infant", "neonatal", "day 3 check", "నవజాత", "नवजात"
        )
        private val PROTO_IMM_TERMS = listOf(
            "vaccine", "vaccin", "immunisation", "immunization", "bcg", "opv", "pentavalent",
            "టీకా", "టీకాల", "टीका", "टीकाकरण", "teeka"
        )
        private val PROTO_ORS_TERMS = listOf(
            "ors", "zinc", "diarrhea", "diarrhoea", "అతిసార", "దస్త", "दस्त"
        )
        private val PROTO_FEVER_TERMS = listOf(
            "fever", "malaria", "rdt", "జ్వరం", "बुखार", "jwaram", "bukhar"
        )

        private val APP_UI_NAVIGATION_HINTS = listOf(
            "screen", "tab", "button", "menu", "app", "dashboard", "settings", "language",
            "how to use", "where is", "where do i", "navigation", "demo", "offline",
            "యాప్", "స్క్రీన్", "ఎక్కడ", "బటన్", "భాష", "ట్యాబ్",
            "eppudu", "ekkada", "ela", "cheyali", "యాప్‌లో",
            "ऐप", "कहां", "कहाँ", "कैसे", "बटन", "भाषा", "स्क्रीन",
            "kahan", "kaise", "dekhein", "app lo", "app me", "app mein"
        )
    }
}
