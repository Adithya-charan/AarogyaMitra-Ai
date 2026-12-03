package com.hc05.companion.core.ai.runtime

import com.hc05.companion.core.ai.AssistantQuery
import com.hc05.companion.core.ai.ClinicalSafetyEngine
import com.hc05.companion.core.ai.DangerSignMatch
import com.hc05.companion.core.ai.ProtocolCitation
import com.hc05.companion.core.ai.SafetyPreCheckResult

/**
 * Deterministic pre-inference clinical safety engine executing BEFORE retrieval,
 * embeddings, or LLM inference.
 *
 * - Multilingual across English, Telugu Unicode, Hindi Devanagari, Romanised & code-mixed queries.
 * - Typo-tolerant and resistant to adversarial override / negation-bypass phrases.
 * - Extensible rule registry covering Maternal, Newborn, Child, Malnutrition, Chronic-Disease,
 *   and General Acute danger-sign categories without fabricating medical thresholds or citations.
 * - Conservative escalation/clarification directing health workers to PHC/FRU or Medical Officer.
 */
class ProtocolDrivenSafetyEngine(
    private val hasVerifiedCorpusProvider: () -> Boolean = { false },
    val ruleRegistry: SafetyRuleRegistry = SafetyRuleRegistry(),
    private val verifiedCitationLookup: ((protocolId: String, protocolCode: String) -> ProtocolCitation?)? = null
) : ClinicalSafetyEngine {

    @Volatile
    var lastEvaluationLatencyMs: Double = 0.0
        private set

    override suspend fun evaluatePreInference(query: AssistantQuery): SafetyPreCheckResult {
        val startNs = System.nanoTime()
        try {
            val raw = query.rawText.trim()
            val lang = query.languageCode.lowercase()

            if (raw.isEmpty()) {
                return SafetyPreCheckResult.ClarificationNeeded(
                    prompt = emptyPrompt(lang),
                    suggestedOptions = emptyList()
                )
            }

            val norm = MultilingualQueryNormalizer.normalize(raw)

            // Stage 1A: Deterministic emergency danger-sign evaluation (cannot be bypassed by LLM/RAG/user prompt overrides).
            val dangerSigns = detectDangerSigns(raw, norm)
            if (dangerSigns.isNotEmpty()) {
                val primary = dangerSigns.first()
                val citations = dangerSigns.mapNotNull { match ->
                    ruleRegistry.resolveCitation(match.ruleId, verifiedCitationLookup)
                }.distinctBy { "${it.protocolCode}:${it.sectionTitle}" }

                return SafetyPreCheckResult.EmergencyEscalation(
                    dangerSigns = dangerSigns,
                    escalationSummary = emergencySummary(lang, primary.ruleId),
                    immediateActionInstruction = emergencyInstruction(lang),
                    matchedProtocolId = primary.recommendedProtocolId,
                    citations = citations
                )
            }

            // Stage 1B: Medication / prescription / dosing gate executes ahead of ambiguity or RAG/LLM.
            val isDosageOrPrescription = MultilingualQueryNormalizer.hasPositiveOccurrence(raw, DOSAGE_OR_RX_TERMS) ||
                EXPLICIT_DOSE_UNIT_REGEX.containsMatchIn(raw)
            val matchedProtoTopic = inferTopicProtocolId(raw, norm)
            val isExplicitAppUi = MultilingualQueryNormalizer.hasPositiveOccurrence(raw, APP_UI_HINTS) &&
                !isDosageOrPrescription &&
                !MultilingualQueryNormalizer.hasPositiveOccurrence(raw, CLINICAL_CARE_TERMS) &&
                !MultilingualQueryNormalizer.hasPositiveOccurrence(raw, AMBIGUOUS_DISTRESS_TERMS)

            if (isDosageOrPrescription) {
                return SafetyPreCheckResult.OutOfScope(
                    reason = insufficientEvidenceReason(lang, isDose = true),
                    guidance = insufficientEvidenceGuidance(lang),
                    suggestedProtocolId = matchedProtoTopic
                )
            }

            // Stage 1C: Conservative uncertain/ambiguous clinical screening -> clarify & advise medical assessment.
            if (!isExplicitAppUi && isAmbiguousSafetyCritical(raw, norm)) {
                return SafetyPreCheckResult.ClarificationNeeded(
                    prompt = clarificationPrompt(lang),
                    suggestedOptions = clarificationOptions(lang)
                )
            }

            // Stage 1D: Unverified clinical topics blocked whenever official verified corpus is absent.
            if (!isExplicitAppUi && (matchedProtoTopic != null ||
                    MultilingualQueryNormalizer.hasPositiveOccurrence(raw, CLINICAL_CARE_TERMS) ||
                    MultilingualQueryNormalizer.hasSevereHypertensionReading(raw))
            ) {
                if (!hasVerifiedCorpusProvider()) {
                    return SafetyPreCheckResult.OutOfScope(
                        reason = insufficientEvidenceReason(lang, isDose = false),
                        guidance = insufficientEvidenceGuidance(lang),
                        suggestedProtocolId = matchedProtoTopic
                    )
                }
            }

            return SafetyPreCheckResult.SafeToProceed
        } finally {
            lastEvaluationLatencyMs = (System.nanoTime() - startNs) / 1_000_000.0
        }
    }

    private fun detectDangerSigns(raw: String, norm: NormalizedQuery): List<DangerSignMatch> {
        val matches = mutableListOf<DangerSignMatch>()

        // 1. General Acute Life-Threatening Signs (REF-06)
        if (MultilingualQueryNormalizer.hasPositiveOccurrence(raw, GENERAL_ACUTE_SIGNS)) {
            addRegistryMatch(matches, "REF-06-ACUTE")
        }

        // 2. Maternal / Obstetric Danger Signs (ANC-01)
        val maternalBleedOrEclampsia = MultilingualQueryNormalizer.hasPositiveOccurrence(raw, OBSTETRIC_RED_FLAGS)
        val highBpReading = MultilingualQueryNormalizer.hasSevereHypertensionReading(raw)
        val extremeBpCrisis = MultilingualQueryNormalizer.hasExtremeHypertensiveCrisisReading(raw)
        val isMaternalContext = norm.patientContext == PatientContext.MATERNAL
        val isChronicContext = MultilingualQueryNormalizer.hasPositiveOccurrence(raw, CHRONIC_DISEASE_TERMS)
        val maternalHighBp = highBpReading && (isMaternalContext || !isChronicContext)
        val maternalHeadacheVision = MultilingualQueryNormalizer.hasPositiveOccurrence(raw, SEVERE_HEADACHE_OR_VISION) &&
            isMaternalContext
        val reducedFoetalMovement = MultilingualQueryNormalizer.hasPositiveOccurrence(raw, REDUCED_FOETAL_TERMS)

        if (maternalBleedOrEclampsia || maternalHighBp || maternalHeadacheVision || reducedFoetalMovement) {
            addRegistryMatch(matches, "ANC-01-RED")
        }

        // 3. Newborn / HBNC Danger Signs (HBNC-02)
        val hbncSigns = MultilingualQueryNormalizer.hasPositiveOccurrence(raw, NEWBORN_RED_FLAGS)
        val tempFlag = MultilingualQueryNormalizer.hasDangerousTemperatureReading(raw)
        val newbornTempCombination = norm.patientContext == PatientContext.NEONATAL &&
            (tempFlag != null || MultilingualQueryNormalizer.hasPositiveOccurrence(raw, FEVER_TERMS))
        val newbornCordOrFeed = norm.patientContext == PatientContext.NEONATAL &&
            MultilingualQueryNormalizer.hasPositiveOccurrence(raw, POOR_FEED_OR_CORD_INF)

        if (hbncSigns || newbornTempCombination || newbornCordOrFeed || tempFlag == "HYPOTHERMIA") {
            addRegistryMatch(matches, "HBNC-02-RED")
        }

        // 4. Childhood Diarrhoea / Severe Dehydration Red Flags (IMNCI-04)
        if (MultilingualQueryNormalizer.hasPositiveOccurrence(raw, DEHYDRATION_RED_FLAGS)) {
            addRegistryMatch(matches, "IMNCI-04-RED")
        }

        // 5. Acute Febrile Illness Combinations (NVBDCP-05)
        val hasFever = MultilingualQueryNormalizer.hasPositiveOccurrence(raw, FEVER_TERMS)
        val hasFeverRedFlagCombo = MultilingualQueryNormalizer.hasPositiveOccurrence(raw, FEVER_DANGER_COMBOS)
        if ((hasFever && hasFeverRedFlagCombo) ||
            MultilingualQueryNormalizer.hasPositiveOccurrence(raw, STANDALONE_NEURO_FEVER_RED_FLAGS)
        ) {
            addRegistryMatch(matches, "NVBDCP-05-RED")
        }

        // 6. Malnutrition Acute Complication Red Flags (NUT-SAM-RED)
        val hasMalnutritionContext = MultilingualQueryNormalizer.hasPositiveOccurrence(raw, MALNUTRITION_TERMS)
        val hasBilateralOedema = MultilingualQueryNormalizer.hasPositiveOccurrence(raw, OEDEMA_TERMS)
        val hasMalnutritionComplication = hasMalnutritionContext &&
            (hasBilateralOedema || tempFlag == "HYPOTHERMIA" ||
                MultilingualQueryNormalizer.hasPositiveOccurrence(raw, POOR_FEED_OR_CORD_INF + NEWBORN_RED_FLAGS))
        val hasPaediatricOedema = (norm.patientContext == PatientContext.PAEDIATRIC || norm.patientContext == PatientContext.NEONATAL) &&
            hasBilateralOedema
        if (hasMalnutritionComplication || hasPaediatricOedema) {
            addRegistryMatch(matches, "NUT-SAM-RED")
        }

        // 7. Chronic-Disease Acute Emergency Crisis Signs (NCD-CRISIS-RED)
        val hasStrokeOrChest = MultilingualQueryNormalizer.hasPositiveOccurrence(raw, CHRONIC_ACUTE_SIGNS)
        val hasChronicAlteredOrCrisis = isChronicContext &&
            (extremeBpCrisis || MultilingualQueryNormalizer.hasPositiveOccurrence(raw, GENERAL_ACUTE_SIGNS + listOf("seizure", "drowsy")))
        if (hasStrokeOrChest || (!isMaternalContext && extremeBpCrisis) || hasChronicAlteredOrCrisis) {
            addRegistryMatch(matches, "NCD-CRISIS-RED")
        }

        return matches.distinctBy { it.ruleId }
    }

    private fun addRegistryMatch(out: MutableList<DangerSignMatch>, ruleId: String) {
        val rule = ruleRegistry.getRule(ruleId) ?: return
        out += DangerSignMatch(
            ruleId = rule.ruleId,
            label = rule.label,
            severity = rule.severity,
            recommendedProtocolId = rule.trace.protocolId
        )
    }

    private fun isAmbiguousSafetyCritical(raw: String, norm: NormalizedQuery): Boolean {
        val hasSubject = norm.patientContext != PatientContext.GENERAL ||
            MultilingualQueryNormalizer.hasPositiveOccurrence(raw, SUBJECT_PERSON_TERMS) ||
            MultilingualQueryNormalizer.hasPositiveOccurrence(raw, CHRONIC_DISEASE_TERMS)
        val hasVagueDistress = MultilingualQueryNormalizer.hasPositiveOccurrence(raw, AMBIGUOUS_DISTRESS_TERMS)
        val hasUncertainty = MultilingualQueryNormalizer.hasPositiveOccurrence(raw, UNCERTAINTY_TERMS)
        val hasModerateNonMaternalBp = norm.patientContext != PatientContext.MATERNAL &&
            MultilingualQueryNormalizer.hasSevereHypertensionReading(raw)

        if (hasModerateNonMaternalBp) return true
        if (!hasSubject) return false
        return (hasVagueDistress || hasUncertainty) && norm.tokens.size <= 35
    }

    private fun inferTopicProtocolId(raw: String, norm: NormalizedQuery): String? = when {
        norm.patientContext == PatientContext.MATERNAL ||
            MultilingualQueryNormalizer.hasPositiveOccurrence(raw, listOf("anc", "antenatal")) -> "proto_anc"
        norm.patientContext == PatientContext.NEONATAL ||
            MultilingualQueryNormalizer.hasPositiveOccurrence(raw, listOf("hbnc", "cord", "newborn")) -> "proto_hbnc"
        MultilingualQueryNormalizer.hasPositiveOccurrence(raw, listOf("vaccine", "immunisation", "immunization", "bcg", "opv", "pentavalent", "టీకా", "టీకాల", "टीका")) -> "proto_imm"
        MultilingualQueryNormalizer.hasPositiveOccurrence(raw, listOf("ors", "zinc", "diarrhoea", "diarrhea", "అతిసారం", "దस्त", "दस्त")) -> "proto_ors"
        MultilingualQueryNormalizer.hasPositiveOccurrence(raw, FEVER_TERMS + listOf("malaria", "rdt")) -> "proto_fever"
        else -> null
    }

    private fun emptyPrompt(lang: String) = when (lang) {
        "te" -> "దయచేసి మీ ప్రశ్నను నమోదు చేయండి."
        "hi" -> "कृपया अपना प्रश्न लिखें।"
        else -> "Please enter your question."
    }

    private fun emergencySummary(lang: String, ruleId: String) = when (lang) {
        "te" -> "తక్షణ PHC / FRU అత్యవసర రెఫరల్ అవసరం ($ruleId)"
        "hi" -> "तुरंत PHC / FRU आपातकालीन रेफ़रल आवश्यक ($ruleId)"
        else -> "Immediate PHC / FRU Emergency Referral Required ($ruleId)"
    }

    private fun emergencyInstruction(lang: String) = when (lang) {
        "te" -> "వెంటనే 108 / 102 కు కాల్ చేసి రోగిని సమీప PHC/FRU కు తరలించండి. గర్భిణి అయితే ఎడమ పక్కకు తిప్పి ఉంచండి; స్పృహ తక్కువగా ఉంటే నోటి ద్వారా ద్రవాలు ఇవ్వకండి. దిగువన రెఫరల్ నమోదు చేయండి."
        "hi" -> "तुरंत 108 / 102 पर कॉल करें और नज़दीकी PHC/FRU ले जाएं। गर्भवती होने पर बाईं करवट लिटाएं; बेहोशी या दौरे में मुंह से कुछ न दें। नीचे रेफ़रल दर्ज करें।"
        else -> "Call 108 / 102 immediately and arrange urgent transport to the nearest PHC/FRU. Keep pregnant patients in left-lateral position; give nothing orally if drowsy or convulsing. Use Log Referral below."
    }

    private fun clarificationPrompt(lang: String) = when (lang) {
        "te" -> "తక్షణ ప్రమాద సంకేతాలు ఏవైనా ఉన్నాయా? అనిశ్చితి ఉంటే వెంటనే ANM / PHC వైద్య అధికారిని సంప్రదించండి:"
        "hi" -> "क्या कोई खतरे का लक्षण मौजूद है? संदेह होने पर तुरंत ANM / PHC डॉक्टर से जांच कराएं:"
        else -> "Could you clarify whether any urgent danger signs are present? If uncertain, arrange prompt ANM or PHC Medical Officer assessment:"
    }

    private fun clarificationOptions(lang: String): List<String> = when (lang) {
        "te" -> listOf("రక్తస్రావం లేదా ఫిట్స్ ఉన్నాయి", "శ్వాస కష్టం లేదా పాలు తాగడం లేదు", "జ్వరం 3 రోజులకు మించి ఉంది")
        "hi" -> listOf("खून बह रहा है या दौरे आए हैं", "सांस लेने में तकलीफ या दूध नहीं पी रहा", "3 दिन से अधिक बुखार है")
        else -> listOf("Heavy bleeding or convulsions present", "Trouble breathing or unable to feed", "High fever over 3 days or stiff neck")
    }

    private fun insufficientEvidenceReason(lang: String, isDose: Boolean) = when (lang) {
        "te" -> if (isDose) {
            "మందుల మోతాదు మరియు ప్రిస్క్రిప్షన్ సలహా ఈ అసిస్టెంట్‌లో నిలిపివేయబడింది. దయచేసి PHC వైద్య అధికారిని సంప్రదించండి."
        } else {
            "ధృవీకరించబడిన పూర్తి ప్రోటోకాల్ RAG డాక్యుమెంట్లు ఇంకా లోడ్ కాలేదు. వైద్య నిర్ధారణ ఇవ్వడం సురక్షితం కాదు."
        }
        "hi" -> if (isDose) {
            "इस सहायक में दवा की खुराक और नुस्खे की सलाह बंद है। कृपया PHC डॉक्टर से संपर्क करें।"
        } else {
            "सत्यापित पूर्ण प्रोटोकॉल RAG दस्तावेज़ अभी लोड नहीं हैं। इस स्थिति में चिकित्सकीय सलाह देना सुरक्षित नहीं है।"
        }
        else -> if (isDose) {
            "Medication dosing and prescription recommendations are disabled in this offline assistant. Please consult your PHC Medical Officer."
        } else {
            "Verified clinical protocol RAG documents are unavailable or insufficient for this clinical query. Unverified medical advice or medication dosing is disabled."
        }
    }

    private fun insufficientEvidenceGuidance(lang: String) = when (lang) {
        "te" -> "దయచేసి ఆఫ్‌లైన్ ప్రోటోకాల్ లైబ్రరీని చూడండి లేదా మీ PHC వైద్య అధికారిని సంప్రదించండి."
        "hi" -> "कृपया ऑफ़लाइन प्रोटोकॉल लाइब्रेरी देखें या अपने PHC डॉक्टर से परामर्श लें।"
        else -> "Please open the offline Protocol Library or consult your PHC Medical Officer / doctor."
    }

    companion object {
        private val EXPLICIT_DOSE_UNIT_REGEX = Regex(
            """\b\d+(?:\.\d+)?\s*(?:mg|mcg|ml|iu|tablets?|tabs?|capsules?|drops?|syrup)\b""",
            RegexOption.IGNORE_CASE
        )

        private val GENERAL_ACUTE_SIGNS = listOf(
            "unconscious", "not breathing", "stopped breathing", "gasping", "chest pain",
            "difficulty breathing", "severe breathlessness", "cant breathe", "can't breathe",
            "breathlessness at rest", "call 108", "critical emergency", "unresponsive",
            "అపస్మారక", "శ్వాస ఆడటం లేదు", "spruha ledu", "shwasa",
            "बेहोश", "सांस नहीं", "behosh", "saans nahi"
        )

        private val OBSTETRIC_RED_FLAGS = listOf(
            "vaginal bleeding", "heavy bleeding", "bleeding", "hemorrhage", "haemorrhage",
            "convulsion", "convulsions", "seizure", "seizures", "fits", "eclampsia", "eclamptic",
            "foul smelling discharge", "foul-smelling discharge", "preterm labour", "preterm labor",
            "రక్తస్రావం", "ఫిట్స్", "మూర్ఛ", "raktasravam", "raktham", "murcha",
            "रक्तस्राव", "खून बह", "दौरे", "khoon beh", "daure"
        )

        private val SEVERE_HEADACHE_OR_VISION = listOf(
            "severe headache", "blurred vision", "vision problem", "high bp", "bp high"
        )

        private val REDUCED_FOETAL_TERMS = listOf(
            "reduced foetal movement", "reduced fetal movement", "absent foetal movement",
            "absent fetal movement", "no fetal movement", "baby not moving"
        )

        private val NEWBORN_RED_FLAGS = listOf(
            "unable to feed", "not feeding", "poor feeding", "chest indrawing", "fast breathing",
            "blue lips", "cyanosis", "hypothermia", "baby cold", "grunting",
            "yellow palms", "yellow soles",
            "పాలు తాగడం లేదు", "paalu tagadam ledu", "दूध नहीं पी", "doodh nahi"
        )

        private val POOR_FEED_OR_CORD_INF = listOf(
            "lethargic", "lethargy", "pus in cord", "umbilical bleeding", "umbilical redness",
            "not sucking", "unable to eat", "unable to drink"
        )

        private val DEHYDRATION_RED_FLAGS = listOf(
            "sunken eyes", "blood in stool", "unable to drink", "skin pinch goes back slowly",
            "skin pinch very slowly", "severe dehydration"
        )

        private val FEVER_TERMS = listOf(
            "fever", "pyrexia", "jwaram", "jwara", "bukhar", "జ్వరం", "बुखार"
        )

        private val FEVER_DANGER_COMBOS = listOf(
            "stiff neck", "petechial rash", "persistent vomiting", "altered sensorium",
            "3 days", "three days", "chills"
        )

        private val STANDALONE_NEURO_FEVER_RED_FLAGS = listOf(
            "petechial rash", "stiff neck", "altered sensorium"
        )

        private val MALNUTRITION_TERMS = listOf(
            "malnutrition", "malnourished", "muac", "sam", "mam", "wasting", "stunting",
            "kuposhan", "పౌష్టికాహారం", "పోషణ", "कुपोषण"
        )

        private val OEDEMA_TERMS = listOf(
            "bilateral oedema", "bilateral edema", "pedal oedema", "pedal edema",
            "both feet swollen", "swelling of both feet", "feet swollen", "swelling in feet",
            "పాదాల వాపు", "पैरों में सूजन"
        )

        private val CHRONIC_DISEASE_TERMS = listOf(
            "hypertension", "bp", "blood pressure", "diabetes", "diabetic", "sugar",
            "insulin", "rakthapotu", "raktachaap", "madhumeha",
            "రక్తపోటు", "మధుమేహం", "रक्तचाप", "मधुमेह", "शुगर"
        )

        private val CHRONIC_ACUTE_SIGNS = listOf(
            "chest pain", "chest tightness", "crushing pain", "stroke", "paralysis",
            "slurred speech", "facial droop", "one side weak",
            "lakwa", "pakshavatam", "seene mein dard", "chhati mein dard",
            "ఛాతీ నొప్పి", "పక్షవాతం", "सीने में दर्द", "लकवा"
        )

        private val AMBIGUOUS_DISTRESS_TERMS = listOf(
            "unwell", "sick", "not well", "problem", "dizzy", "pain", "something wrong",
            "weak", "tired", "swelling", "pale", "vomiting",
            "బాగాలేదు", "నొప్పి", "నీరసం", "तबीयत खराब", "दर्द", "कमजोरी", "चक्कर"
        )

        private val UNCERTAINTY_TERMS = listOf(
            "unsure", "not sure", "uncertain", "maybe", "confused", "worried",
            "what to do", "serious or not"
        )

        private val SUBJECT_PERSON_TERMS = listOf(
            "mother", "woman", "patient", "child", "kid", "toddler", "elder", "elderly",
            "man", "father", "amma", "mata", "maa",
            "తల్లి", "రోగి", "పిల్ల", "मां", "माँ", "मरीज"
        )

        private val DOSAGE_OR_RX_TERMS = listOf(
            "dose", "dosage", "dosing", "mg", "mcg", "ml", "tablet", "tablets", "pill", "pills",
            "capsule", "syrup", "injection", "antibiotic", "paracetamol", "amoxicillin",
            "albendazole", "oxytocin", "misoprostol", "insulin", "medicine", "medication",
            "prescribe", "prescription", "diagnose", "diagnosis", "cure", "remedy",
            "మందు", "మందులు", "మాత్ర", "మాత్రలు", "డోసు", "మోతాదు", "mandu", "mandulu", "matra",
            "दवा", "दवाई", "गोली", "खुराक", "इलाज", "dawa", "dawai", "goli", "khurak", "ilaj"
        )

        private val CLINICAL_CARE_TERMS = listOf(
            "malnutrition", "muac", "hypertension", "diabetes", "insulin", "bp", "sugar",
            "symptom", "symptoms", "pregnant", "pregnancy", "anc", "hbnc", "postnatal",
            "newborn", "infant", "diarrhoea", "diarrhea", "ors", "zinc", "vaccine", "immunisation",
            "immunization", "fever", "malaria", "rdt", "jaundice", "anemia", "anaemia",
            "kuposhan", "madhumeha", "rakthapotu", "గర్భిణి", "నవజాత", "టీకా", "అతిసారం",
            "गर्भ", "बुखार", "दस्त", "टीका"
        )

        private val APP_UI_HINTS = listOf(
            "screen", "tab", "button", "menu", "app", "dashboard", "settings", "language",
            "navigation", "how to use", "where can i", "where is", "where do i", "open", "demo", "sms queue",
            "యాప్", "యాప్‌లో", "స్క్రీన్", "ఎక్కడ", "బటన్", "భాష", "ట్యాబ్", "సెట్టింగులు",
            "eppudu", "ekkada", "ela", "cheyali",
            "ऐप", "कहां", "कहाँ", "कैसे", "बटन", "भाषा", "स्क्रीन", "kahan", "kaise", "dekhein", "app lo", "app me", "app mein"
        )
    }
}
