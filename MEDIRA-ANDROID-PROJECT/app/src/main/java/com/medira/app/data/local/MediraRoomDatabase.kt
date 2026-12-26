package com.medira.app.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "chat_messages")
data class LocalChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val isUser: Boolean,
    val text: String,
    val timestampMs: Long
)

@Entity(tableName = "consultations")
data class LocalConsultationEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val memberId: String,
    val memberName: String,
    val language: String,
    val chiefComplaint: String,
    val severity: String,
    val duration: String,
    val emergencyFlagged: Boolean,
    val triageLevel: String,
    val summary: String,
    val possibleCauses: String,
    val nextSteps: String,
    val uncertaintyNote: String,
    val status: String,
    val syncedToFirestore: Boolean,
    val updatedAtEpochMs: Long
)

@Entity(tableName = "health_records")
data class LocalHealthRecordEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val memberId: String,
    val category: String,
    val title: String,
    val details: String,
    val severityOrDose: String,
    val recordedDate: String,
    val syncedToFirestore: Boolean,
    val updatedAtEpochMs: Long
)

@Entity(tableName = "family_members")
data class LocalFamilyMemberEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val fullName: String,
    val relationship: String,
    val ageGroup: String,
    val bloodGroup: String,
    val allergiesSummary: String,
    val parentalConsentConfirmed: Boolean,
    val privacyProtected: Boolean,
    val syncedToFirestore: Boolean,
    val updatedAtEpochMs: Long
)

@Entity(tableName = "wellness_logs")
data class LocalWellnessLogEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val dateKey: String,
    val waterMl: Int,
    val sleepHours: Double,
    val activityMinutes: Int,
    val stressLevel: Int,
    val moodNote: String,
    val syncedToFirestore: Boolean,
    val updatedAtEpochMs: Long
)

@Entity(tableName = "med_reminders")
data class LocalMedReminderEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val medicationName: String,
    val dosageNote: String,
    val scheduleTime: String,
    val frequency: String,
    val active: Boolean,
    val syncedToFirestore: Boolean,
    val updatedAtEpochMs: Long
)

@Entity(tableName = "safety_logs")
data class LocalSafetyLogEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val triggerCategory: String,
    val matchedRule: String,
    val inputExcerpt: String,
    val actionTaken: String,
    val createdAtEpochMs: Long
)

@Dao
interface MediraLocalDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestampMs ASC, rowId ASC")
    fun observeChatMessages(): Flow<List<LocalChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(item: LocalChatMessageEntity)

    @Query("DELETE FROM chat_messages")
    suspend fun clearChatMessages()

    @Query("SELECT * FROM consultations ORDER BY updatedAtEpochMs DESC")
    fun observeConsultations(): Flow<List<LocalConsultationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConsultation(item: LocalConsultationEntity)

    @Query("SELECT * FROM health_records ORDER BY updatedAtEpochMs DESC")
    fun observeRecords(): Flow<List<LocalHealthRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecord(item: LocalHealthRecordEntity)

    @Query("DELETE FROM health_records WHERE id = :id")
    suspend fun deleteRecord(id: String)

    @Query("SELECT * FROM family_members ORDER BY updatedAtEpochMs DESC")
    fun observeFamilyMembers(): Flow<List<LocalFamilyMemberEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFamilyMember(item: LocalFamilyMemberEntity)

    @Query("DELETE FROM family_members WHERE id = :id")
    suspend fun deleteFamilyMember(id: String)

    @Query("SELECT * FROM wellness_logs ORDER BY updatedAtEpochMs DESC")
    fun observeWellnessLogs(): Flow<List<LocalWellnessLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWellnessLog(item: LocalWellnessLogEntity)

    @Query("SELECT * FROM med_reminders ORDER BY scheduleTime ASC")
    fun observeReminders(): Flow<List<LocalMedReminderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReminder(item: LocalMedReminderEntity)

    @Query("DELETE FROM med_reminders WHERE id = :id")
    suspend fun deleteReminder(id: String)

    @Query("SELECT * FROM safety_logs ORDER BY createdAtEpochMs DESC")
    fun observeSafetyLogs(): Flow<List<LocalSafetyLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSafetyLog(item: LocalSafetyLogEntity)
}

@Database(
    entities = [
        LocalChatMessageEntity::class,
        LocalConsultationEntity::class,
        LocalHealthRecordEntity::class,
        LocalFamilyMemberEntity::class,
        LocalWellnessLogEntity::class,
        LocalMedReminderEntity::class,
        LocalSafetyLogEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class MediraRoomDatabase : RoomDatabase() {
    abstract fun mediraDao(): MediraLocalDao

    companion object {
        @Volatile
        private var instance: MediraRoomDatabase? = null

        fun getInstance(context: Context): MediraRoomDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MediraRoomDatabase::class.java,
                    "medira_offline.db"
                ).fallbackToDestructiveMigration().build().also { instance = it }
            }
        }
    }
}
