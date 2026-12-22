package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        UserEntity::class,
        TeacherProfileEntity::class,
        SchoolProfileEntity::class,
        SchoolVerificationEntity::class,
        TeacherQualificationEntity::class,
        TeacherSubjectEntity::class,
        TeacherClassEntity::class,
        VacancyEntity::class,
        JobApplicationEntity::class,
        SavedJobEntity::class,
        ShortlistedTeacherEntity::class,
        InterviewInvitationEntity::class,
        ConversationEntity::class,
        MessageEntity::class,
        MembershipPlanEntity::class,
        MembershipEntity::class,
        PaymentEntity::class,
        NotificationEntity::class,
        ComplaintEntity::class,
        AdminLogEntity::class,
        LocalityEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class BaisiDatabase : RoomDatabase() {
    abstract fun dao(): BaisiDao

    companion object {
        @Volatile
        private var INSTANCE: BaisiDatabase? = null

        val INITIAL_PURNIA_BLOCKS = listOf(
            "Baisi",
            "Amour",
            "Dagarua",
            "Purnia",
            "Kasba",
            "Banmankhi",
            "Dhamdaha",
            "Rupauli",
            "Bhawanipur",
            "Barhara Kothi",
            "Jalalgarh",
            "Srinagar",
            "Krityanand Nagar"
        )

        fun getInstance(context: Context): BaisiDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    BaisiDatabase::class.java,
                    "baisi_teacher_connect.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                CoroutineScope(Dispatchers.IO).launch {
                    seedStructuralReferenceData(instance.dao())
                }
                instance
            }
        }

        // Only seeds structural reference data (13 Purnia blocks & 2 membership plans).
        // Zero fake users, zero fake schools, zero fake vacancies, zero fake payments.
        suspend fun seedStructuralReferenceData(dao: BaisiDao) {
            dao.insertLocalitiesIgnore(
                INITIAL_PURNIA_BLOCKS.map { block ->
                    LocalityEntity(district = "Purnia", state = "Bihar", blockName = block, isActive = true)
                }
            )
            dao.insertMembershipPlansIgnore(
                listOf(
                    MembershipPlanEntity(
                        id = "plan_teacher_30d",
                        role = UserRoles.TEACHER,
                        titleEn = "Teacher Premium Membership",
                        titleHi = "शिक्षक प्रीमियम सदस्यता",
                        priceInr = 199,
                        validityDays = 30
                    ),
                    MembershipPlanEntity(
                        id = "plan_school_30d",
                        role = UserRoles.SCHOOL,
                        titleEn = "School Premium Membership",
                        titleHi = "स्कूल प्रीमियम सदस्यता",
                        priceInr = 199,
                        validityDays = 30
                    )
                )
            )
        }
    }
}
