package com.medira.app.data.remote

import android.graphics.Bitmap
import android.util.Base64
import com.medira.app.domain.model.ConsultationMessage
import com.medira.app.domain.model.MealRecommendation
import com.medira.app.domain.model.MediaAnalysisResult
import com.medira.app.domain.model.MediaFinding
import com.medira.app.domain.model.MedicationEducationInfo
import com.medira.app.domain.model.NearbyFacility
import com.medira.app.domain.model.NutritionPlanResult
import com.medira.app.domain.model.StructuredConsultationResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

class MediraBackendClient {

    suspend fun testHealth(baseUrl: String): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = validateHttpsUrl(baseUrl)
            val conn = (URL("$cleanBase/api/health").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
            }
            try {
                val code = conn.responseCode
                val body = readBody(conn)
                if (code !in 200..299) {
                    error("Erreur serveur HTTP $code")
                }
                val json = JSONObject(body)
                json.optBoolean("aiConfigured", false)
            } finally {
                conn.disconnect()
            }
        }
    }

    suspend fun consult(
        baseUrl: String,
        message: String,
        language: String,
        duration: String,
        severity: String,
        memberName: String,
        ageGroup: String,
        allergies: String,
        conditions: String,
        medications: String,
        history: List<ConsultationMessage>
    ): Result<StructuredConsultationResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = validateHttpsUrl(baseUrl)
            val historyJson = JSONArray()
            history.takeLast(10).forEach { turn ->
                historyJson.put(
                    JSONObject().apply {
                        put("role", if (turn.isUser) "user" else "assistant")
                        put("text", turn.text)
                    }
                )
            }

            val payload = JSONObject().apply {
                put("message", message)
                put("language", language)
                put("duration", duration)
                put("severity", severity)
                put("history", historyJson)
                put(
                    "patientContext",
                    JSONObject().apply {
                        put("memberName", memberName)
                        put("ageGroup", ageGroup)
                        put("allergies", allergies)
                        put("conditions", conditions)
                        put("medications", medications)
                    }
                )
            }

            val respJson = postJson("$cleanBase/api/medira/consult", payload)
            val resultJson = respJson.optJSONObject("result")
                ?: error("Réponse invalide du serveur médical MEDIRA.")

            StructuredConsultationResult(
                reply = resultJson.optString("reply"),
                followUpQuestions = resultJson.optJSONArray("followUpQuestions").toStringList(),
                possibleCauses = resultJson.optString("possibleCauses"),
                uncertaintyNote = resultJson.optString("uncertaintyNote"),
                recommendedNextSteps = resultJson.optString("recommendedNextSteps"),
                triageLevel = resultJson.optString("triageLevel", "routine_care"),
                emergencyWarningSigns = resultJson.optJSONArray("emergencyWarningSigns").toStringList(),
                consultationSummary = resultJson.optString("consultationSummary"),
                educationalDisclaimer = resultJson.optString("educationalDisclaimer")
            )
        }
    }

    suspend fun analyzeMedicalMedia(
        baseUrl: String,
        bitmap: Bitmap,
        analysisType: String,
        notes: String,
        language: String
    ): Result<MediaAnalysisResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = validateHttpsUrl(baseUrl)
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)

            val payload = JSONObject().apply {
                put("base64Data", b64)
                put("mimeType", "image/jpeg")
                put("analysisType", analysisType)
                put("notes", notes)
                put("language", language)
            }

            val respJson = postJson("$cleanBase/api/medira/analyze-media", payload)
            val json = respJson.optJSONObject("analysis")
                ?: error("Réponse multimodale invalide du serveur.")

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
    }

    suspend fun lookupMedication(
        baseUrl: String,
        query: String,
        allergies: String,
        currentMeds: String,
        language: String
    ): Result<MedicationEducationInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = validateHttpsUrl(baseUrl)
            val payload = JSONObject().apply {
                put("query", query)
                put("allergies", allergies)
                put("currentMeds", currentMeds)
                put("language", language)
            }
            val respJson = postJson("$cleanBase/api/medira/medication-info", payload)
            val json = respJson.optJSONObject("info")
                ?: error("Réponse médicament invalide.")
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
    }

    suspend fun generateNutritionPlan(
        baseUrl: String,
        goal: String,
        region: String,
        budget: String,
        restrictions: String,
        language: String
    ): Result<NutritionPlanResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = validateHttpsUrl(baseUrl)
            val payload = JSONObject().apply {
                put("goal", goal)
                put("region", region)
                put("budget", budget)
                put("restrictions", restrictions)
                put("language", language)
            }
            val respJson = postJson("$cleanBase/api/medira/nutrition", payload)
            val json = respJson.optJSONObject("plan")
                ?: error("Réponse nutrition invalide.")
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
    }

    suspend fun fetchNearbyFacilities(
        latitude: Double,
        longitude: Double,
        category: String
    ): Result<List<NearbyFacility>> = withContext(Dispatchers.IO) {
        runCatching {
            val filter = when (category) {
                "hospitals" -> "\"amenity\"~\"hospital\""
                "clinics" -> "\"amenity\"~\"clinic|doctors\""
                "pharmacies" -> "\"amenity\"~\"pharmacy\""
                else -> "\"amenity\"~\"hospital|clinic|pharmacy|doctors\""
            }
            val query = "[out:json][timeout:14];(node[$filter](around:8000,$latitude,$longitude);way[$filter](around:8000,$latitude,$longitude););out center 25;"
            val conn = (URL("https://overpass-api.de/api/interpreter").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 15_000
                readTimeout = 20_000
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                setRequestProperty("User-Agent", "MEDIRA-Android/1.1")
            }
            try {
                conn.outputStream.use { os ->
                    val encoded = "data=" + URLEncoder.encode(query, "UTF-8")
                    os.write(encoded.toByteArray(Charsets.UTF_8))
                }
                val code = conn.responseCode
                val body = readBody(conn)
                if (code !in 200..299) {
                    error("Service cartographique indisponible (HTTP $code)")
                }
                val json = JSONObject(body)
                val elements = json.optJSONArray("elements") ?: JSONArray()
                buildList {
                    for (i in 0 until elements.length()) {
                        val el = elements.optJSONObject(i) ?: continue
                        val tags = el.optJSONObject("tags") ?: continue
                        val name = tags.optString("name")
                            .ifBlank { tags.optString("name:fr") }
                            .ifBlank { tags.optString("name:en") }
                        if (name.isBlank()) continue
                        val center = el.optJSONObject("center")
                        val pLat = if (el.has("lat")) el.optDouble("lat") else center?.optDouble("lat") ?: continue
                        val pLon = if (el.has("lon")) el.optDouble("lon") else center?.optDouble("lon") ?: continue
                        val street = tags.optString("addr:street")
                        val city = tags.optString("addr:city")
                        val addr = listOf(street, city).filter { it.isNotBlank() }.joinToString(", ")
                        val phone = tags.optString("phone").ifBlank { tags.optString("contact:phone") }
                        val cat = tags.optString("amenity").ifBlank { tags.optString("healthcare", "healthcare") }
                        add(
                            NearbyFacility(
                                id = el.optLong("id").toString(),
                                name = name,
                                category = cat,
                                latitude = pLat,
                                longitude = pLon,
                                distanceKm = haversineKm(latitude, longitude, pLat, pLon),
                                address = addr,
                                phone = phone
                            )
                        )
                    }
                }.sortedBy { it.distanceKm }
            } finally {
                conn.disconnect()
            }
        }
    }

    private fun postJson(urlStr: String, bodyObj: JSONObject): JSONObject {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 20_000
            readTimeout = 60_000
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
        }
        try {
            conn.outputStream.use { os ->
                os.write(bodyObj.toString().toByteArray(Charsets.UTF_8))
            }
            val code = conn.responseCode
            val raw = readBody(conn)
            val parsed = runCatching { JSONObject(raw) }.getOrNull()
            if (code !in 200..299) {
                val errMsg = parsed?.optString("error")?.takeIf { it.isNotBlank() }
                    ?: "Erreur serveur (HTTP $code)."
                error(errMsg)
            }
            return parsed ?: error("Réponse JSON vide ou invalide.")
        } finally {
            conn.disconnect()
        }
    }

    private fun readBody(conn: HttpURLConnection): String {
        val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
        return stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
    }

    private fun validateHttpsUrl(url: String): String {
        val trimmed = url.trim().trimEnd('/')
        require(trimmed.startsWith("https://")) {
            "L'URL du serveur doit utiliser HTTPS sécurisé (https://...)."
        }
        return trimmed
    }

    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        val dist = r * 2 * atan2(sqrt(a), sqrt(1 - a))
        return kotlin.math.round(dist * 100.0) / 100.0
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
