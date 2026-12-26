package com.medira.app.data.ai

import android.graphics.Bitmap
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.medira.app.domain.model.MealRecommendation
import com.medira.app.domain.model.MediaAnalysisResult
import com.medira.app.domain.model.MediaFinding
import com.medira.app.domain.model.MedicationEducationInfo
import com.medira.app.domain.model.NutritionPlanResult
import com.medira.app.domain.model.StructuredConsultationResult
import org.json.JSONArray
import org.json.JSONObject

class FirebaseAiMedicalService {

    private fun textModel(systemText: String) = Firebase.ai(backend = GenerativeBackend.googleAI())
        .generativeModel(
            modelName = "gemini-2.5-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
            },
            systemInstruction = content { text(systemText) }
        )

    suspend fun consult(
        message: String,
        language: String,
        duration: String,
        severity: String,
        patientContext: String,
        transcript: String
    ): Result<StructuredConsultationResult> = runCatching {
        val langRule = if (language == "fr") {
            "Respond strictly in clear, empathetic, medically accurate French."
        } else {
            "Respond strictly in clear, empathetic, medically accurate English."
        }
        val sys = """
            You are MEDIRA, an international intelligent clinical decision-support and health education assistant for Africa and global users.
            $langRule
            NEVER pretend to be a licensed physician, NEVER give a definitive diagnosis, and NEVER prescribe medications or dosages.
            Return ONLY valid JSON with keys:
            reply (string),
            followUpQuestions (array of 2-3 strings),
            possibleCauses (string),
            uncertaintyNote (string),
            recommendedNextSteps (string),
            triageLevel (one of: self_care, routine_care, urgent_care, emergency),
            emergencyWarningSigns (array of strings),
            consultationSummary (string),
            educationalDisclaimer (string).
        """.trimIndent()

        val prompt = buildString {
            if (patientContext.isNotBlank()) appendLine("Patient context: $patientContext")
            appendLine("Duration: $duration | Severity: $severity")
            if (transcript.isNotBlank()) appendLine("Previous messages:\n$transcript")
            appendLine("Current symptom message: $message")
        }

        val raw = textModel(sys).generateContent(prompt).text
            ?: error("Empty AI response.")
        val json = JSONObject(extractJsonObject(raw))
        StructuredConsultationResult(
            reply = json.optString("reply"),
            followUpQuestions = json.optJSONArray("followUpQuestions").toStringList(),
            possibleCauses = json.optString("possibleCauses"),
            uncertaintyNote = json.optString("uncertaintyNote"),
            recommendedNextSteps = json.optString("recommendedNextSteps"),
            triageLevel = json.optString("triageLevel", "routine_care"),
            emergencyWarningSigns = json.optJSONArray("emergencyWarningSigns").toStringList(),
            consultationSummary = json.optString("consultationSummary"),
            educationalDisclaimer = json.optString("educationalDisclaimer")
        )
    }

    suspend fun analyzeMedicalMedia(
        bitmap: Bitmap,
        analysisType: String,
        notes: String,
        language: String
    ): Result<MediaAnalysisResult> = runCatching {
        val langRule = if (language == "fr") "Respond in French." else "Respond in English."
        val rolePrompt = when (analysisType) {
            "skin_photo" ->
                "Explain visible features of this skin photo for health education only. Never claim an image alone confirms any disease."
            "lab_result" ->
                "Explain this medical laboratory report. Identify visible tests, values, reference ranges, and out-of-range items without diagnosing."
            "prescription" ->
                "Explain visible medication names and general precautions on this prescription without changing dosages."
            else ->
                "Summarize this medical report clearly for the patient."
        }
        val sys = """
            $rolePrompt $langRule
            Return ONLY valid JSON with keys:
            overview (string),
            extractedFindings (array of {label, observedValue, referenceRange, status, explanation}),
            questionsForDoctor (array of strings),
            warningSigns (array of strings),
            safetyLimitation (string).
        """.trimIndent()

        val inputContent = content {
            image(bitmap)
            text("Patient notes: ${notes.ifBlank { "None" }}")
        }
        val raw = textModel(sys).generateContent(inputContent).text
            ?: error("Empty multimodal AI response.")
        val json = JSONObject(extractJsonObject(raw))
        val findingsArr = json.optJSONArray("extractedFindings") ?: JSONArray()
        val findings = buildList {
            for (i in 0 until findingsArr.length()) {
                val obj = findingsArr.optJSONObject(i) ?: continue
                add(
                    MediaFinding(
                        label = obj.optString("label"),
                        observedValue = obj.optString("observedValue"),
                        referenceRange = obj.optString("referenceRange"),
                        status = obj.optString("status", "info"),
                        explanation = obj.optString("explanation")
                    )
                )
            }
        }
        MediaAnalysisResult(
            overview = json.optString("overview"),
            findings = findings,
            questionsForDoctor = json.optJSONArray("questionsForDoctor").toStringList(),
            warningSigns = json.optJSONArray("warningSigns").toStringList(),
            safetyLimitation = json.optString("safetyLimitation")
        )
    }

    suspend fun lookupMedication(
        query: String,
        allergies: String,
        currentMeds: String,
        language: String
    ): Result<MedicationEducationInfo> = runCatching {
        val langRule = if (language == "fr") "Respond in French." else "Respond in English."
        val sys = """
            Provide reliable pharmaceutical reference education without prescribing or adjusting treatment. $langRule
            Return ONLY valid JSON with keys:
            medicationName, pharmacologicalClass, purpose,
            commonPrecautions (array), contraindications (array), knownInteractions (array),
            personalizedAlert, pharmacistNote.
        """.trimIndent()
        val prompt = "Medication: $query\nDeclared allergies: ${allergies.ifBlank { "None" }}\nCurrent medications: ${currentMeds.ifBlank { "None" }}"
        val raw = textModel(sys).generateContent(prompt).text ?: error("Empty response.")
        val json = JSONObject(extractJsonObject(raw))
        MedicationEducationInfo(
            medicationName = json.optString("medicationName", query),
            pharmacologicalClass = json.optString("pharmacologicalClass"),
            purpose = json.optString("purpose"),
            commonPrecautions = json.optJSONArray("commonPrecautions").toStringList(),
            contraindications = json.optJSONArray("contraindications").toStringList(),
            knownInteractions = json.optJSONArray("knownInteractions").toStringList(),
            personalizedAlert = json.optString("personalizedAlert"),
            pharmacistNote = json.optString("pharmacistNote")
        )
    }

    suspend fun generateNutritionPlan(
        goal: String,
        region: String,
        budget: String,
        restrictions: String,
        language: String
    ): Result<NutritionPlanResult> = runCatching {
        val langRule = if (language == "fr") "Respond in French." else "Respond in English."
        val sys = """
            Create a balanced, budget-conscious daily nutrition plan incorporating locally relevant African & international healthy foods (fonio, millet, sorghum, beans/niebe, leafy greens, fish, avocado, unsweetened hibiscus/bissap, oats).
            $langRule
            Return ONLY valid JSON with keys:
            hydrationTarget, nutritionSummary,
            meals (array of {mealTime, dishName, localIngredients (array), budgetTip, benefit}),
            restrictionNotice.
        """.trimIndent()
        val prompt = "Goal: $goal | Region: $region | Budget: $budget | Restrictions: ${restrictions.ifBlank { "None" }}"
        val raw = textModel(sys).generateContent(prompt).text ?: error("Empty response.")
        val json = JSONObject(extractJsonObject(raw))
        val mealsArr = json.optJSONArray("meals") ?: JSONArray()
        val meals = buildList {
            for (i in 0 until mealsArr.length()) {
                val m = mealsArr.optJSONObject(i) ?: continue
                add(
                    MealRecommendation(
                        mealTime = m.optString("mealTime"),
                        dishName = m.optString("dishName"),
                        localIngredients = m.optJSONArray("localIngredients").toStringList(),
                        budgetTip = m.optString("budgetTip"),
                        benefit = m.optString("benefit")
                    )
                )
            }
        }
        NutritionPlanResult(
            hydrationTarget = json.optString("hydrationTarget"),
            nutritionSummary = json.optString("nutritionSummary"),
            meals = meals,
            restrictionNotice = json.optString("restrictionNotice")
        )
    }

    private fun extractJsonObject(raw: String): String {
        val trimmed = raw.trim()
        val start = trimmed.indexOf('{')
        val end = trimmed.lastIndexOf('}')
        return if (start >= 0 && end > start) trimmed.substring(start, end + 1) else "{}"
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                val item = optString(i)
                if (item.isNotBlank()) add(item)
            }
        }
    }
}
