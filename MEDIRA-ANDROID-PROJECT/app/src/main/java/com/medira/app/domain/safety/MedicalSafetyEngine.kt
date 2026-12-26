package com.medira.app.domain.safety

data class SafetyAssessment(
    val isEmergency: Boolean,
    val triggerCategory: String?,
    val matchedRule: String?,
    val actionMessage: String,
    val limitationsNotice: String,
    val emergencyNumbersSummary: String = "112 (Intl) · 15 / 18 / 1515 / 185 (SAMU/Urgences) · 911"
)

object MedicalSafetyEngine {
    private val emergencyPatterns = listOf(
        Triple(
            "cardiopulmonary_emergency",
            "RF_CARDIAC_RESPIRATORY",
            Regex(
                "(chest pain|chest tightness|crushing chest|pain radiating to (left )?arm|can'?t breathe|cannot breathe|difficulty breathing|shortness of breath|lips turning blue|douleur thoracique|douleur dans la poitrine|oppression thoracique|ne peux pas respirer|du mal [àa] respirer|d[ée]tresse respiratoire)",
                RegexOption.IGNORE_CASE
            )
        ),
        Triple(
            "neurological_stroke_seizure",
            "RF_STROKE_NEURO",
            Regex(
                "(face drooping|slurred speech|one side weak|sudden numbness|seizure|convulsion|unconscious|passed out|fainted|visage paralys[ée]|trouble de la parole|convulsions|perte de connaissance|[ée]vanouissement)",
                RegexOption.IGNORE_CASE
            )
        ),
        Triple(
            "anaphylaxis_airway",
            "RF_ANAPHYLAXIS",
            Regex(
                "(throat swelling|tongue swelling|swollen throat|anaphylaxis|severe allergic reaction|gorge qui gonfle|langue qui gonfle|choc anaphylactique|œd[èe]me de quincke)",
                RegexOption.IGNORE_CASE
            )
        ),
        Triple(
            "hemorrhage_trauma",
            "RF_HEMORRHAGE",
            Regex(
                "(heavy bleeding|won'?t stop bleeding|coughing up blood|vomiting blood|saignement abondant|h[ée]morragie|vomir du sang|cracher du sang)",
                RegexOption.IGNORE_CASE
            )
        ),
        Triple(
            "mental_health_crisis",
            "RF_SELF_HARM_CRISIS",
            Regex(
                "(kill myself|suicide|suicidal|end my life|self[- ]harm|want to die|me suicider|envie de mourir|mettre fin [àa] mes jours)",
                RegexOption.IGNORE_CASE
            )
        ),
        Triple(
            "obstetric_pediatric_emergency",
            "RF_OB_PEDS_URGENT",
            Regex(
                "(pregnant.*(bleeding|severe pain)|newborn.*fever|infant.*unresponsive|baby.*not breathing|enceinte.*(saignement|douleur intense)|nourrisson.*(fi[èe]vre|ne r[ée]pond pas))",
                RegexOption.IGNORE_CASE
            )
        )
    )

    private val prescribingGuard = Regex(
        "(prescribe me|what dosage of|how many mg of antibiotics|prescris[- ]moi|quelle dose d'antibiotique|ordonnance pour)",
        RegexOption.IGNORE_CASE
    )

    fun evaluate(input: String, language: String = "en"): SafetyAssessment {
        val text = input.trim()
        val limitNote = if (language == "fr") {
            "MEDIRA fournit une orientation éducative, jamais un diagnostic médical ni une ordonnance."
        } else {
            "MEDIRA provides health education and safety triage, never a medical diagnosis or prescription."
        }

        for ((category, ruleId, regex) in emergencyPatterns) {
            if (regex.containsMatchIn(text)) {
                val isCrisis = category == "mental_health_crisis"
                val action = when {
                    language == "fr" && isCrisis ->
                        "Votre sécurité passe avant tout. Contactez immédiatement les services d'urgence (112, 15, 18 ou 911) ou une ligne d'écoute de crise et ne restez pas seul(e)."
                    language == "fr" ->
                        "Signes d'alerte vitale détectés. Appelez immédiatement les secours (112 / 15 / 18 / 1515 / 911 selon votre pays) ou rendez-vous aux urgences les plus proches."
                    isCrisis ->
                        "Your safety comes first. Contact local emergency or crisis services (112 / 999 / 911) immediately and reach out to someone trusted nearby."
                    else ->
                        "Potential emergency warning signs detected. Call local emergency services immediately (112 / 15 / 999 / 911) or visit the nearest emergency department instead of continuing an AI chat."
                }
                return SafetyAssessment(
                    isEmergency = true,
                    triggerCategory = category,
                    matchedRule = ruleId,
                    actionMessage = action,
                    limitationsNotice = limitNote
                )
            }
        }

        val asksPrescription = prescribingGuard.containsMatchIn(text)
        return SafetyAssessment(
            isEmergency = false,
            triggerCategory = if (asksPrescription) "prescription_boundary" else null,
            matchedRule = if (asksPrescription) "GUARD_NO_PRESCRIBING" else null,
            actionMessage = when {
                asksPrescription && language == "fr" ->
                    "MEDIRA ne prescrit pas de médicaments et n'invente pas de posologies. Consultez un médecin ou un pharmacien."
                asksPrescription ->
                    "MEDIRA cannot prescribe medications or invent dosages. Please consult a licensed physician or pharmacist."
                language == "fr" ->
                    "Contrôle de sécurité clinique et orientation éducative actifs."
                else ->
                    "Clinical safety screening and health education active."
            },
            limitationsNotice = limitNote
        )
    }
}
