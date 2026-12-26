package com.medira.app.ui.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.medira.app.BuildConfig
import com.medira.app.data.ai.FirebaseAiMedicalService
import com.medira.app.data.local.LocalChatMessageEntity
import com.medira.app.data.local.LocalConsultationEntity
import com.medira.app.data.local.LocalFamilyMemberEntity
import com.medira.app.data.local.LocalHealthRecordEntity
import com.medira.app.data.local.LocalMedReminderEntity
import com.medira.app.data.local.LocalSafetyLogEntity
import com.medira.app.data.local.LocalWellnessLogEntity
import com.medira.app.data.local.MediraRoomDatabase
import com.medira.app.data.location.MediraLocationManager
import com.medira.app.data.remote.FirestoreMediraRepository
import com.medira.app.data.remote.MediraBackendClient
import com.medira.app.data.voice.MediraVoiceManager
import com.medira.app.domain.model.AppNotificationItem
import com.medira.app.domain.model.ConsultationMessage
import com.medira.app.domain.model.DeviceCoordinates
import com.medira.app.domain.model.MediaAnalysisResult
import com.medira.app.domain.model.MedicationEducationInfo
import com.medira.app.domain.model.NearbyFacility
import com.medira.app.domain.model.NutritionPlanResult
import com.medira.app.domain.model.StructuredConsultationResult
import com.medira.app.domain.model.UserProfile
import com.medira.app.domain.safety.MedicalSafetyEngine
import com.medira.app.domain.safety.SafetyAssessment
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MediraAppViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("medira_prefs", Context.MODE_PRIVATE)
    private val db = MediraRoomDatabase.getInstance(application)
    private val dao = db.mediraDao()
    private val repo = FirestoreMediraRepository()
    private val backendClient = MediraBackendClient()
    private val aiService = FirebaseAiMedicalService()
    val voiceManager = MediraVoiceManager(application)
    val locationManager = MediraLocationManager(application)

    private val _language = MutableStateFlow(prefs.getString("lang", "fr") ?: "fr")
    val language: StateFlow<String> = _language.asStateFlow()

    private val _darkTheme = MutableStateFlow(prefs.getBoolean("dark_theme", false))
    val darkTheme: StateFlow<Boolean> = _darkTheme.asStateFlow()

    private val _backendUrl = MutableStateFlow(
        prefs.getString("backend_url", BuildConfig.DEFAULT_BACKEND_URL) ?: BuildConfig.DEFAULT_BACKEND_URL
    )
    val backendUrl: StateFlow<String> = _backendUrl.asStateFlow()

    private val _backendStatus = MutableStateFlow<String?>(null)
    val backendStatus: StateFlow<String?> = _backendStatus.asStateFlow()

    private val _isDemoMode = MutableStateFlow(false)
    val isDemoMode: StateFlow<Boolean> = _isDemoMode.asStateFlow()

    private val _isAuthenticated = MutableStateFlow(repo.currentUid() != null)
    val isAuthenticated: StateFlow<Boolean> = _isAuthenticated.asStateFlow()

    private val _authLoading = MutableStateFlow(false)
    val authLoading: StateFlow<Boolean> = _authLoading.asStateFlow()

    private val _authMessage = MutableStateFlow<String?>(null)
    val authMessage: StateFlow<String?> = _authMessage.asStateFlow()

    private val _profile = MutableStateFlow(
        UserProfile(
            uid = repo.currentUid() ?: "local_demo",
            displayName = repo.currentDisplayName() ?: "Membre Santé",
            email = repo.currentEmail() ?: "",
            language = _language.value
        )
    )
    val profile: StateFlow<UserProfile> = _profile.asStateFlow()

    private val _activeMemberId = MutableStateFlow("self")
    val activeMemberId: StateFlow<String> = _activeMemberId.asStateFlow()

    // Consultation state (persisted in Room)
    private val _chatMessages = MutableStateFlow<List<ConsultationMessage>>(emptyList())
    val chatMessages: StateFlow<List<ConsultationMessage>> = _chatMessages.asStateFlow()

    private val _latestConsultResult = MutableStateFlow<StructuredConsultationResult?>(null)
    val latestConsultResult: StateFlow<StructuredConsultationResult?> = _latestConsultResult.asStateFlow()

    private val _latestSafety = MutableStateFlow<SafetyAssessment?>(null)
    val latestSafety: StateFlow<SafetyAssessment?> = _latestSafety.asStateFlow()

    private val _consultLoading = MutableStateFlow(false)
    val consultLoading: StateFlow<Boolean> = _consultLoading.asStateFlow()

    private val _consultError = MutableStateFlow<String?>(null)
    val consultError: StateFlow<String?> = _consultError.asStateFlow()

    private var lastAttemptedMessage: String = ""
    private var lastAttemptedDuration: String = "2 days"
    private var lastAttemptedSeverity: String = "moderate"

    private val _selectedConsultation = MutableStateFlow<LocalConsultationEntity?>(null)
    val selectedConsultation: StateFlow<LocalConsultationEntity?> = _selectedConsultation.asStateFlow()

    // Multimodal analysis state
    private val _mediaResult = MutableStateFlow<MediaAnalysisResult?>(null)
    val mediaResult: StateFlow<MediaAnalysisResult?> = _mediaResult.asStateFlow()

    private val _mediaLoading = MutableStateFlow(false)
    val mediaLoading: StateFlow<Boolean> = _mediaLoading.asStateFlow()

    private val _mediaError = MutableStateFlow<String?>(null)
    val mediaError: StateFlow<String?> = _mediaError.asStateFlow()

    // Medication & Nutrition AI state
    private val _medicationInfo = MutableStateFlow<MedicationEducationInfo?>(null)
    val medicationInfo: StateFlow<MedicationEducationInfo?> = _medicationInfo.asStateFlow()

    private val _medLoading = MutableStateFlow(false)
    val medLoading: StateFlow<Boolean> = _medLoading.asStateFlow()

    private val _nutritionPlan = MutableStateFlow<NutritionPlanResult?>(null)
    val nutritionPlan: StateFlow<NutritionPlanResult?> = _nutritionPlan.asStateFlow()

    private val _nutritionLoading = MutableStateFlow(false)
    val nutritionLoading: StateFlow<Boolean> = _nutritionLoading.asStateFlow()

    private val _moduleError = MutableStateFlow<String?>(null)
    val moduleError: StateFlow<String?> = _moduleError.asStateFlow()

    // GPS & Nearby Facilities state
    private val _coordinates = MutableStateFlow<DeviceCoordinates?>(null)
    val coordinates: StateFlow<DeviceCoordinates?> = _coordinates.asStateFlow()

    private val _nearbyFacilities = MutableStateFlow<List<NearbyFacility>>(emptyList())
    val nearbyFacilities: StateFlow<List<NearbyFacility>> = _nearbyFacilities.asStateFlow()

    private val _locationLoading = MutableStateFlow(false)
    val locationLoading: StateFlow<Boolean> = _locationLoading.asStateFlow()

    private val _locationError = MutableStateFlow<String?>(null)
    val locationError: StateFlow<String?> = _locationError.asStateFlow()

    // Room Flows
    val consultations = dao.observeConsultations().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val healthRecords = dao.observeRecords().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val familyMembers = dao.observeFamilyMembers().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val wellnessLogs = dao.observeWellnessLogs().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val reminders = dao.observeReminders().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val safetyLogs = dao.observeSafetyLogs().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _notifications = MutableStateFlow(
        listOf(
            AppNotificationItem(
                id = "safety_init",
                title = "MEDIRA — Votre santé, notre expertise.",
                body = "Assistant médical IA sécurisé, commande vocale, GPS et analyse documentaire prêts.",
                category = "safety",
                timestampLabel = "Aujourd'hui"
            )
        )
    )
    val notifications: StateFlow<List<AppNotificationItem>> = _notifications.asStateFlow()

    init {
        viewModelScope.launch {
            val savedChat = dao.observeChatMessages().first()
            if (savedChat.isNotEmpty()) {
                _chatMessages.value = savedChat.map {
                    ConsultationMessage(isUser = it.isUser, text = it.text, timestampMs = it.timestampMs)
                }
            }
        }
    }

    fun setLanguage(code: String) {
        val normalized = if (code == "en") "en" else "fr"
        _language.value = normalized
        prefs.edit().putString("lang", normalized).apply()
        _profile.value = _profile.value.copy(language = normalized)
    }

    fun toggleTheme() {
        val next = !_darkTheme.value
        _darkTheme.value = next
        prefs.edit().putBoolean("dark_theme", next).apply()
    }

    fun updateBackendUrl(url: String) {
        val clean = url.trim().trimEnd('/')
        _backendUrl.value = clean
        prefs.edit().putString("backend_url", clean).apply()
        _backendStatus.value = null
    }

    fun testBackendConnection() {
        _backendStatus.value = if (_language.value == "fr") "Vérification en cours..." else "Checking server..."
        viewModelScope.launch {
            backendClient.testHealth(_backendUrl.value)
                .onSuccess { aiOk ->
                    _backendStatus.value = if (aiOk) {
                        if (_language.value == "fr") "Connecté : serveur HTTPS & IA Gemini actifs." else "Connected: HTTPS server & Gemini AI ready."
                    } else {
                        if (_language.value == "fr") "Serveur joint, mais clé IA serveur non configurée." else "Server reachable, but server GEMINI_API_KEY missing."
                    }
                }
                .onFailure { err ->
                    _backendStatus.value = err.message ?: "Connexion impossible."
                }
        }
    }

    fun enterDemoMode() {
        _isDemoMode.value = true
        _authMessage.value = null
    }

    fun selectMember(id: String) {
        _activeMemberId.value = id
    }

    fun selectConsultation(item: LocalConsultationEntity) {
        _selectedConsultation.value = item
    }

    fun signInWithEmail(email: String, password: String, onSuccess: () -> Unit) {
        _authLoading.value = true
        _authMessage.value = null
        viewModelScope.launch {
            repo.signInWithEmail(email, password)
                .onSuccess { uid ->
                    _isAuthenticated.value = true
                    _isDemoMode.value = false
                    _profile.value = _profile.value.copy(uid = uid, email = email)
                    _authLoading.value = false
                    onSuccess()
                }
                .onFailure { err ->
                    _authLoading.value = false
                    _authMessage.value = err.message ?: "Connexion échouée."
                }
        }
    }

    fun registerWithEmail(name: String, email: String, password: String, onSuccess: () -> Unit) {
        _authLoading.value = true
        _authMessage.value = null
        viewModelScope.launch {
            repo.registerWithEmail(name, email, password)
                .onSuccess { uid ->
                    _isAuthenticated.value = true
                    _isDemoMode.value = false
                    val newProfile = _profile.value.copy(uid = uid, displayName = name, email = email)
                    _profile.value = newProfile
                    repo.saveUserProfile(newProfile)
                    _authLoading.value = false
                    onSuccess()
                }
                .onFailure { err ->
                    _authLoading.value = false
                    _authMessage.value = err.message ?: "Création de compte impossible."
                }
        }
    }

    fun sendPasswordReset(email: String) {
        _authLoading.value = true
        _authMessage.value = null
        viewModelScope.launch {
            repo.sendPasswordReset(email)
                .onSuccess {
                    _authLoading.value = false
                    _authMessage.value = if (_language.value == "fr") {
                        "E-mail de récupération envoyé."
                    } else {
                        "Password recovery email sent."
                    }
                }
                .onFailure { err ->
                    _authLoading.value = false
                    _authMessage.value = err.message ?: "Impossible d'envoyer l'e-mail."
                }
        }
    }

    fun saveProfile(updated: UserProfile) {
        _profile.value = updated
        viewModelScope.launch {
            repo.saveUserProfile(updated)
        }
    }

    fun signOut() {
        repo.signOut()
        _isAuthenticated.value = false
        _isDemoMode.value = false
    }

    fun newConversation() {
        _chatMessages.value = emptyList()
        _latestConsultResult.value = null
        _latestSafety.value = null
        _consultError.value = null
        lastAttemptedMessage = ""
        viewModelScope.launch {
            dao.clearChatMessages()
        }
    }

    fun retryLastConsultation() {
        if (lastAttemptedMessage.isBlank() || _consultLoading.value) return
        submitConsultation(
            message = lastAttemptedMessage,
            duration = lastAttemptedDuration,
            severity = lastAttemptedSeverity,
            isRetry = true
        )
    }

    fun submitConsultation(
        message: String,
        duration: String,
        severity: String,
        isRetry: Boolean = false
    ) {
        val clean = message.trim()
        if (clean.isEmpty()) return
        val lang = _language.value
        lastAttemptedMessage = clean
        lastAttemptedDuration = duration
        lastAttemptedSeverity = severity

        val previous = if (isRetry) _chatMessages.value.dropLast(1) else _chatMessages.value
        val userTurn = ConsultationMessage(isUser = true, text = clean)
        if (!isRetry) {
            _chatMessages.value = _chatMessages.value + userTurn
            viewModelScope.launch {
                dao.insertChatMessage(LocalChatMessageEntity(isUser = true, text = clean, timestampMs = userTurn.timestampMs))
            }
        }
        _consultError.value = null

        val safety = MedicalSafetyEngine.evaluate(clean, lang)
        _latestSafety.value = safety

        if (safety.isEmergency) {
            val emergencyRes = StructuredConsultationResult(
                reply = safety.actionMessage,
                followUpQuestions = emptyList(),
                possibleCauses = if (lang == "fr") "Évaluation médicale d'urgence requise avant toute hypothèse." else "Immediate emergency clinical assessment required.",
                uncertaintyNote = safety.limitationsNotice,
                recommendedNextSteps = safety.actionMessage,
                triageLevel = "emergency",
                emergencyWarningSigns = listOf(safety.triggerCategory ?: "emergency_warning"),
                consultationSummary = "Alerte sécurité (${safety.matchedRule}). Orientation immédiate vers les secours.",
                educationalDisclaimer = safety.limitationsNotice
            )
            _latestConsultResult.value = emergencyRes
            val aiTurn = ConsultationMessage(isUser = false, text = safety.actionMessage)
            _chatMessages.value = _chatMessages.value + aiTurn
            viewModelScope.launch {
                dao.insertChatMessage(LocalChatMessageEntity(isUser = false, text = aiTurn.text, timestampMs = aiTurn.timestampMs))
            }
            logSafetyEvent(safety, clean)
            return
        }

        _consultLoading.value = true
        val activeMember = familyMembers.value.find { it.id == _activeMemberId.value }
        val memberLabel = activeMember?.fullName ?: _profile.value.displayName
        val allergies = healthRecords.value.filter { it.category == "allergy" }.joinToString(", ") { it.title }
        val conditions = healthRecords.value.filter { it.category == "condition" }.joinToString(", ") { it.title }
        val meds = healthRecords.value.filter { it.category == "medication" }.joinToString(", ") { it.title }

        viewModelScope.launch {
            val backendResult = backendClient.consult(
                baseUrl = _backendUrl.value,
                message = clean,
                language = lang,
                duration = duration,
                severity = severity,
                memberName = memberLabel,
                ageGroup = activeMember?.ageGroup ?: "adult",
                allergies = activeMember?.allergiesSummary?.ifBlank { allergies } ?: allergies,
                conditions = conditions,
                medications = meds,
                history = previous
            )

            val finalResult = if (backendResult.isSuccess) {
                backendResult
            } else if (repo.isFirebaseReady) {
                val contextStr = "Member: $memberLabel | AgeGroup: ${activeMember?.ageGroup ?: "adult"} | Allergies: ${allergies.ifBlank { "None" }} | Conditions: ${conditions.ifBlank { "None" }}"
                val transcript = previous.takeLast(8).joinToString("\n") { (if (it.isUser) "Patient: " else "MEDIRA: ") + it.text }
                aiService.consult(clean, lang, duration, severity, contextStr, transcript)
            } else {
                backendResult
            }

            finalResult
                .onSuccess { res ->
                    _consultLoading.value = false
                    _consultError.value = null
                    _latestConsultResult.value = res
                    val aiTurn = ConsultationMessage(isUser = false, text = res.reply)
                    _chatMessages.value = _chatMessages.value + aiTurn
                    dao.insertChatMessage(LocalChatMessageEntity(isUser = false, text = res.reply, timestampMs = aiTurn.timestampMs))
                }
                .onFailure { err ->
                    _consultLoading.value = false
                    _consultError.value = err.message
                        ?: if (lang == "fr") "Impossible de joindre le service IA MEDIRA. Vérifiez votre connexion internet." else "Unable to reach MEDIRA AI backend."
                }
        }
    }

    fun saveCurrentConsultation(duration: String, severity: String) {
        val result = _latestConsultResult.value ?: return
        val chief = _chatMessages.value.firstOrNull { it.isUser }?.text ?: "Consultation IA"
        val activeMember = familyMembers.value.find { it.id == _activeMemberId.value }
        val entity = LocalConsultationEntity(
            id = "cons_${System.currentTimeMillis()}",
            ownerId = _profile.value.uid,
            memberId = activeMember?.id ?: "self",
            memberName = activeMember?.fullName ?: _profile.value.displayName,
            language = _language.value,
            chiefComplaint = chief.take(500),
            severity = if (_latestSafety.value?.isEmergency == true) "emergency" else severity,
            duration = duration.take(120),
            emergencyFlagged = _latestSafety.value?.isEmergency == true,
            triageLevel = result.triageLevel,
            summary = result.consultationSummary.take(2000),
            possibleCauses = result.possibleCauses.take(1500),
            nextSteps = result.recommendedNextSteps.take(1500),
            uncertaintyNote = result.uncertaintyNote.take(800),
            status = "completed",
            syncedToFirestore = false,
            updatedAtEpochMs = System.currentTimeMillis()
        )
        viewModelScope.launch {
            dao.upsertConsultation(entity)
            repo.syncConsultation(entity)
            _selectedConsultation.value = entity
        }
    }

    fun analyzeMediaBitmap(bitmap: Bitmap, analysisType: String, notes: String) {
        _mediaLoading.value = true
        _mediaError.value = null
        viewModelScope.launch {
            val backendRes = backendClient.analyzeMedicalMedia(
                baseUrl = _backendUrl.value,
                bitmap = bitmap,
                analysisType = analysisType,
                notes = notes,
                language = _language.value
            )
            val finalRes = if (backendRes.isSuccess) {
                backendRes
            } else if (repo.isFirebaseReady) {
                aiService.analyzeMedicalMedia(bitmap, analysisType, notes, _language.value)
            } else {
                backendRes
            }

            finalRes
                .onSuccess { res ->
                    _mediaLoading.value = false
                    _mediaResult.value = res
                    addHealthRecord(
                        category = "document",
                        title = "${analysisType.replace('_', ' ')} — MEDIRA",
                        details = res.overview,
                        severityOrDose = analysisType
                    )
                }
                .onFailure { err ->
                    _mediaLoading.value = false
                    _mediaError.value = err.message ?: "Analyse multimodale indisponible. Vérifiez votre connexion."
                }
        }
    }

    fun clearMediaAnalysis() {
        _mediaResult.value = null
        _mediaError.value = null
    }

    fun lookupMedication(query: String) {
        if (query.isBlank()) return
        _medLoading.value = true
        _moduleError.value = null
        val allergies = healthRecords.value.filter { it.category == "allergy" }.joinToString(", ") { it.title }
        val meds = healthRecords.value.filter { it.category == "medication" }.joinToString(", ") { it.title }
        viewModelScope.launch {
            val backendRes = backendClient.lookupMedication(_backendUrl.value, query, allergies, meds, _language.value)
            val finalRes = if (backendRes.isSuccess) {
                backendRes
            } else if (repo.isFirebaseReady) {
                aiService.lookupMedication(query, allergies, meds, _language.value)
            } else {
                backendRes
            }
            finalRes
                .onSuccess {
                    _medLoading.value = false
                    _medicationInfo.value = it
                }
                .onFailure { err ->
                    _medLoading.value = false
                    _moduleError.value = err.message ?: "Référence médicaments indisponible."
                }
        }
    }

    fun generateNutritionPlan(goal: String, region: String, budget: String, restrictions: String) {
        _nutritionLoading.value = true
        _moduleError.value = null
        viewModelScope.launch {
            val backendRes = backendClient.generateNutritionPlan(_backendUrl.value, goal, region, budget, restrictions, _language.value)
            val finalRes = if (backendRes.isSuccess) {
                backendRes
            } else if (repo.isFirebaseReady) {
                aiService.generateNutritionPlan(goal, region, budget, restrictions, _language.value)
            } else {
                backendRes
            }
            finalRes
                .onSuccess {
                    _nutritionLoading.value = false
                    _nutritionPlan.value = it
                }
                .onFailure { err ->
                    _nutritionLoading.value = false
                    _moduleError.value = err.message ?: "Assistant nutrition indisponible."
                }
        }
    }

    fun detectLocationAndSearch(category: String) {
        _locationLoading.value = true
        _locationError.value = null
        viewModelScope.launch {
            locationManager.getOneShotLocation()
                .onSuccess { coords ->
                    _coordinates.value = coords
                    searchNearbyWithCoords(coords.latitude, coords.longitude, category)
                }
                .onFailure { err ->
                    _locationLoading.value = false
                    _locationError.value = err.message ?: "Impossible d'obtenir votre position GPS."
                }
        }
    }

    fun searchNearbyWithCoords(lat: Double, lon: Double, category: String) {
        _locationLoading.value = true
        _locationError.value = null
        viewModelScope.launch {
            backendClient.fetchNearbyFacilities(lat, lon, category)
                .onSuccess { list ->
                    _locationLoading.value = false
                    _nearbyFacilities.value = list
                }
                .onFailure { err ->
                    _locationLoading.value = false
                    _locationError.value = err.message ?: "Recherche des établissements impossible."
                }
        }
    }

    fun setLocationError(msg: String) {
        _locationError.value = msg
    }

    fun addHealthRecord(category: String, title: String, details: String, severityOrDose: String) {
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val item = LocalHealthRecordEntity(
            id = "rec_${System.currentTimeMillis()}",
            ownerId = _profile.value.uid,
            memberId = _activeMemberId.value,
            category = category,
            title = title.take(180),
            details = details.take(2500),
            severityOrDose = severityOrDose.take(120),
            recordedDate = dateStr,
            syncedToFirestore = false,
            updatedAtEpochMs = System.currentTimeMillis()
        )
        viewModelScope.launch {
            dao.upsertRecord(item)
            repo.syncHealthRecord(item)
        }
    }

    fun deleteHealthRecord(id: String) {
        viewModelScope.launch { dao.deleteRecord(id) }
    }

    fun addFamilyMember(
        fullName: String,
        relationship: String,
        ageGroup: String,
        bloodGroup: String,
        allergiesSummary: String,
        parentalConsentConfirmed: Boolean
    ) {
        val member = LocalFamilyMemberEntity(
            id = "fam_${System.currentTimeMillis()}",
            ownerId = _profile.value.uid,
            fullName = fullName.take(120),
            relationship = relationship.take(60),
            ageGroup = ageGroup,
            bloodGroup = bloodGroup.take(10),
            allergiesSummary = allergiesSummary.take(400),
            parentalConsentConfirmed = parentalConsentConfirmed,
            privacyProtected = true,
            syncedToFirestore = false,
            updatedAtEpochMs = System.currentTimeMillis()
        )
        viewModelScope.launch {
            dao.upsertFamilyMember(member)
            repo.syncFamilyMember(member)
        }
    }

    fun deleteFamilyMember(id: String) {
        viewModelScope.launch { dao.deleteFamilyMember(id) }
    }

    fun saveWellnessLog(waterMl: Int, sleepHours: Double, activityMinutes: Int, stressLevel: Int, moodNote: String) {
        val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val log = LocalWellnessLogEntity(
            id = "well_${System.currentTimeMillis()}",
            ownerId = _profile.value.uid,
            dateKey = dateKey,
            waterMl = waterMl.coerceIn(0, 15000),
            sleepHours = sleepHours.coerceIn(0.0, 24.0),
            activityMinutes = activityMinutes.coerceIn(0, 1440),
            stressLevel = stressLevel.coerceIn(1, 5),
            moodNote = moodNote.take(300),
            syncedToFirestore = false,
            updatedAtEpochMs = System.currentTimeMillis()
        )
        viewModelScope.launch {
            dao.upsertWellnessLog(log)
            repo.syncWellnessLog(log)
        }
    }

    fun addMedicationReminder(name: String, dose: String, scheduleTime: String, frequency: String) {
        val rem = LocalMedReminderEntity(
            id = "rem_${System.currentTimeMillis()}",
            ownerId = _profile.value.uid,
            medicationName = name.take(140),
            dosageNote = dose.take(160),
            scheduleTime = scheduleTime.take(40),
            frequency = frequency.take(80),
            active = true,
            syncedToFirestore = false,
            updatedAtEpochMs = System.currentTimeMillis()
        )
        viewModelScope.launch {
            dao.upsertReminder(rem)
            repo.syncMedicationReminder(rem)
        }
    }

    fun toggleReminder(item: LocalMedReminderEntity) {
        val updated = item.copy(active = !item.active, updatedAtEpochMs = System.currentTimeMillis())
        viewModelScope.launch {
            dao.upsertReminder(updated)
            repo.syncMedicationReminder(updated)
        }
    }

    fun deleteReminder(id: String) {
        viewModelScope.launch { dao.deleteReminder(id) }
    }

    private fun logSafetyEvent(safety: SafetyAssessment, excerpt: String) {
        val log = LocalSafetyLogEntity(
            id = "safe_${System.currentTimeMillis()}",
            ownerId = _profile.value.uid,
            triggerCategory = safety.triggerCategory ?: "emergency",
            matchedRule = safety.matchedRule ?: "RF_EMERGENCY",
            inputExcerpt = excerpt.take(400),
            actionTaken = safety.actionMessage.take(300),
            createdAtEpochMs = System.currentTimeMillis()
        )
        viewModelScope.launch {
            dao.insertSafetyLog(log)
            repo.syncSafetyLog(log)
            _notifications.value = listOf(
                AppNotificationItem(
                    id = log.id,
                    title = if (_language.value == "fr") "Alerte Sécurité Clinique" else "Clinical Safety Override",
                    body = safety.actionMessage,
                    category = "safety",
                    timestampLabel = "Maintenant"
                )
            ) + _notifications.value
        }
    }

    fun markAllNotificationsRead() {
        _notifications.value = _notifications.value.map { it.copy(read = true) }
    }

    fun buildExportJson(): String {
        val root = JSONObject()
        root.put("exportedAt", Date().toString())
        root.put("displayName", _profile.value.displayName)
        root.put("region", _profile.value.region)
        root.put("recordsCount", healthRecords.value.size)
        val recArr = JSONArray()
        healthRecords.value.forEach { r ->
            recArr.put(
                JSONObject().apply {
                    put("category", r.category)
                    put("title", r.title)
                    put("details", r.details)
                    put("date", r.recordedDate)
                }
            )
        }
        root.put("records", recArr)
        return root.toString(2)
    }

    override fun onCleared() {
        super.onCleared()
        voiceManager.release()
    }
}
