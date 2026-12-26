package com.medira.app.data.remote

import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.medira.app.data.local.LocalConsultationEntity
import com.medira.app.data.local.LocalFamilyMemberEntity
import com.medira.app.data.local.LocalHealthRecordEntity
import com.medira.app.data.local.LocalMedReminderEntity
import com.medira.app.data.local.LocalSafetyLogEntity
import com.medira.app.data.local.LocalWellnessLogEntity
import com.medira.app.domain.model.UserProfile
import kotlinx.coroutines.tasks.await

class FirestoreMediraRepository {
    companion object {
        private const val DATABASE_ID = "ai-studio-b3ec4c7f-f219-449d-923c-8cbdae286780"
    }

    val isFirebaseReady: Boolean
        get() = runCatching { FirebaseApp.getInstance() }.isSuccess

    private var cachedDb: FirebaseFirestore? = null

    private fun safeAuth(): FirebaseAuth? = runCatching {
        FirebaseApp.getInstance()
        FirebaseAuth.getInstance()
    }.getOrNull()

    private fun safeDb(): FirebaseFirestore? = runCatching {
        cachedDb?.let { return@runCatching it }
        val db = FirebaseFirestore.getInstance(FirebaseApp.getInstance(), DATABASE_ID)
        runCatching {
            db.firestoreSettings = FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                .build()
        }
        cachedDb = db
        db
    }.getOrNull()

    fun currentUid(): String? = safeAuth()?.currentUser?.uid
    fun currentEmail(): String? = safeAuth()?.currentUser?.email
    fun currentDisplayName(): String? = safeAuth()?.currentUser?.displayName

    suspend fun signInWithEmail(email: String, password: String): Result<String> = runCatching {
        val auth = safeAuth() ?: error("Firebase non configuré : ajoutez app/google-services.json.")
        val res = auth.signInWithEmailAndPassword(email.trim(), password).await()
        res.user?.uid ?: error("Authentification échouée.")
    }

    suspend fun registerWithEmail(name: String, email: String, password: String): Result<String> = runCatching {
        val auth = safeAuth() ?: error("Firebase non configuré : ajoutez app/google-services.json.")
        val res = auth.createUserWithEmailAndPassword(email.trim(), password).await()
        val user = res.user ?: error("Création de compte impossible.")
        if (name.isNotBlank()) {
            user.updateProfile(
                UserProfileChangeRequest.Builder().setDisplayName(name.trim().take(120)).build()
            ).await()
        }
        user.uid
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> = runCatching {
        val auth = safeAuth() ?: error("Firebase non configuré : ajoutez app/google-services.json.")
        auth.sendPasswordResetEmail(email.trim()).await()
    }

    fun signOut() {
        safeAuth()?.signOut()
    }

    suspend fun saveUserProfile(profile: UserProfile): Result<Unit> = runCatching {
        val db = safeDb() ?: return@runCatching
        val uid = currentUid() ?: return@runCatching
        val docRef = db.collection("users").document(uid)
        val snap = docRef.get().await()
        if (!snap.exists()) {
            val createPayload = hashMapOf(
                "uid" to uid,
                "displayName" to profile.displayName.take(120).ifBlank { "MEDIRA Member" },
                "email" to profile.email.take(200),
                "language" to profile.language,
                "planTier" to "free",
                "region" to profile.region.take(120),
                "bloodGroup" to profile.bloodGroup.take(10),
                "sex" to profile.sex,
                "birthYear" to profile.birthYear,
                "heightCm" to profile.heightCm,
                "weightKg" to profile.weightKg,
                "emergencyContact" to profile.emergencyContact.take(160),
                "consentAccepted" to profile.consentAccepted,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(createPayload).await()
        } else {
            val updatePayload = hashMapOf<String, Any>(
                "displayName" to profile.displayName.take(120).ifBlank { "MEDIRA Member" },
                "language" to profile.language,
                "region" to profile.region.take(120),
                "bloodGroup" to profile.bloodGroup.take(10),
                "sex" to profile.sex,
                "birthYear" to profile.birthYear,
                "heightCm" to profile.heightCm,
                "weightKg" to profile.weightKg,
                "emergencyContact" to profile.emergencyContact.take(160),
                "consentAccepted" to profile.consentAccepted,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updatePayload).await()
        }
    }

    suspend fun syncConsultation(item: LocalConsultationEntity): Result<Unit> = runCatching {
        val db = safeDb() ?: return@runCatching
        val uid = currentUid() ?: return@runCatching
        val payload = hashMapOf(
            "id" to item.id,
            "ownerId" to uid,
            "memberId" to item.memberId,
            "memberName" to item.memberName.take(120),
            "language" to item.language,
            "chiefComplaint" to item.chiefComplaint.take(500),
            "severity" to item.severity,
            "duration" to item.duration.take(120),
            "emergencyFlagged" to item.emergencyFlagged,
            "triageLevel" to item.triageLevel,
            "summary" to item.summary.take(2000),
            "possibleCauses" to item.possibleCauses.take(1500),
            "nextSteps" to item.nextSteps.take(1500),
            "uncertaintyNote" to item.uncertaintyNote.take(800),
            "status" to item.status,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("users").document(uid).collection("consultations").document(item.id).set(payload).await()
    }

    suspend fun syncHealthRecord(item: LocalHealthRecordEntity): Result<Unit> = runCatching {
        val db = safeDb() ?: return@runCatching
        val uid = currentUid() ?: return@runCatching
        val payload = hashMapOf(
            "id" to item.id,
            "ownerId" to uid,
            "memberId" to item.memberId,
            "category" to item.category,
            "title" to item.title.take(180),
            "details" to item.details.take(2500),
            "severityOrDose" to item.severityOrDose.take(120),
            "recordedDate" to item.recordedDate.take(40),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("users").document(uid).collection("records").document(item.id).set(payload).await()
    }

    suspend fun syncFamilyMember(item: LocalFamilyMemberEntity): Result<Unit> = runCatching {
        val db = safeDb() ?: return@runCatching
        val uid = currentUid() ?: return@runCatching
        val payload = hashMapOf(
            "id" to item.id,
            "ownerId" to uid,
            "fullName" to item.fullName.take(120),
            "relationship" to item.relationship.take(60),
            "ageGroup" to item.ageGroup,
            "bloodGroup" to item.bloodGroup.take(10),
            "allergiesSummary" to item.allergiesSummary.take(400),
            "parentalConsentConfirmed" to item.parentalConsentConfirmed,
            "privacyProtected" to item.privacyProtected,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("users").document(uid).collection("familyMembers").document(item.id).set(payload).await()
    }

    suspend fun syncWellnessLog(item: LocalWellnessLogEntity): Result<Unit> = runCatching {
        val db = safeDb() ?: return@runCatching
        val uid = currentUid() ?: return@runCatching
        val payload = hashMapOf(
            "id" to item.id,
            "ownerId" to uid,
            "dateKey" to item.dateKey.take(20),
            "waterMl" to item.waterMl,
            "sleepHours" to item.sleepHours,
            "activityMinutes" to item.activityMinutes,
            "stressLevel" to item.stressLevel,
            "moodNote" to item.moodNote.take(300),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("users").document(uid).collection("wellnessLogs").document(item.id).set(payload).await()
    }

    suspend fun syncMedicationReminder(item: LocalMedReminderEntity): Result<Unit> = runCatching {
        val db = safeDb() ?: return@runCatching
        val uid = currentUid() ?: return@runCatching
        val payload = hashMapOf(
            "id" to item.id,
            "ownerId" to uid,
            "medicationName" to item.medicationName.take(140),
            "dosageNote" to item.dosageNote.take(160),
            "scheduleTime" to item.scheduleTime.take(40),
            "frequency" to item.frequency.take(80),
            "active" to item.active,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("users").document(uid).collection("medReminders").document(item.id).set(payload).await()
    }

    suspend fun syncSafetyLog(item: LocalSafetyLogEntity): Result<Unit> = runCatching {
        val db = safeDb() ?: return@runCatching
        val uid = currentUid() ?: return@runCatching
        val payload = hashMapOf(
            "id" to item.id,
            "ownerId" to uid,
            "triggerCategory" to item.triggerCategory.take(100),
            "matchedRule" to item.matchedRule.take(200),
            "inputExcerpt" to item.inputExcerpt.take(400),
            "actionTaken" to item.actionTaken.take(300),
            "createdAt" to FieldValue.serverTimestamp()
        )
        db.collection("users").document(uid).collection("safetyLogs").document(item.id).set(payload).await()
    }
}
