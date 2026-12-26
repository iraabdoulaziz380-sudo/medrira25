package com.medira.app.domain.model

enum class MediraLanguage(val code: String, val label: String) {
    EN("en", "English"),
    FR("fr", "Français")
}

data class UserProfile(
    val uid: String = "",
    val displayName: String = "MEDIRA Member",
    val email: String = "",
    val language: String = "fr",
    val planTier: String = "free",
    val region: String = "Dakar, Senegal",
    val bloodGroup: String = "O+",
    val sex: String = "prefer_not_to_say",
    val birthYear: Int = 1994,
    val heightCm: Double = 172.0,
    val weightKg: Double = 68.0,
    val emergencyContact: String = "",
    val consentAccepted: Boolean = true
)

data class ConsultationMessage(
    val isUser: Boolean,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis()
)

data class StructuredConsultationResult(
    val reply: String,
    val followUpQuestions: List<String>,
    val possibleCauses: String,
    val uncertaintyNote: String,
    val recommendedNextSteps: String,
    val triageLevel: String,
    val emergencyWarningSigns: List<String>,
    val consultationSummary: String,
    val educationalDisclaimer: String
)

data class MediaFinding(
    val label: String,
    val observedValue: String,
    val referenceRange: String,
    val status: String,
    val explanation: String
)

data class MediaAnalysisResult(
    val overview: String,
    val findings: List<MediaFinding>,
    val questionsForDoctor: List<String>,
    val warningSigns: List<String>,
    val safetyLimitation: String
)

data class MedicationEducationInfo(
    val medicationName: String,
    val pharmacologicalClass: String,
    val purpose: String,
    val commonPrecautions: List<String>,
    val contraindications: List<String>,
    val knownInteractions: List<String>,
    val personalizedAlert: String,
    val pharmacistNote: String
)

data class MealRecommendation(
    val mealTime: String,
    val dishName: String,
    val localIngredients: List<String>,
    val budgetTip: String,
    val benefit: String
)

data class NutritionPlanResult(
    val hydrationTarget: String,
    val nutritionSummary: String,
    val meals: List<MealRecommendation>,
    val restrictionNotice: String
)

data class AppNotificationItem(
    val id: String,
    val title: String,
    val body: String,
    val category: String,
    val timestampLabel: String,
    val read: Boolean = false
)

data class DeviceCoordinates(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float = 0f,
    val providerLabel: String = "GPS"
)

data class NearbyFacility(
    val id: String,
    val name: String,
    val category: String,
    val latitude: Double,
    val longitude: Double,
    val distanceKm: Double,
    val address: String = "",
    val phone: String = ""
)
