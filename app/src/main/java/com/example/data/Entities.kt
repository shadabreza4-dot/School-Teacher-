package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object UserRoles {
    const val TEACHER = "TEACHER"
    const val SCHOOL = "SCHOOL"
    const val SUPER_ADMIN = "SUPER_ADMIN"
}

object VerificationStatus {
    const val PENDING = "PENDING"
    const val APPROVED = "APPROVED"
    const val REJECTED = "REJECTED"
    const val SUSPENDED = "SUSPENDED"
}

object PaymentStatus {
    const val PENDING = "PENDING"
    const val VERIFIED = "VERIFIED"
    const val REJECTED = "REJECTED"
}

object VacancyStatus {
    const val OPEN = "OPEN"
    const val CLOSED = "CLOSED"
    const val REMOVED = "REMOVED"
}

object ApplicationStatus {
    const val APPLIED = "APPLIED"
    const val SHORTLISTED = "SHORTLISTED"
    const val REJECTED = "REJECTED"
    const val INTERVIEW_INVITED = "INTERVIEW_INVITED"
}

// 1. users
@Entity(tableName = "users", indices = [Index(value = ["mobile"], unique = true)])
data class UserEntity(
    @PrimaryKey val id: String,
    val fullName: String,
    val mobile: String,
    val email: String = "",
    val role: String,
    val accountStatus: String = VerificationStatus.APPROVED,
    val otpVerified: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

// 2. teacher_profiles
@Entity(
    tableName = "teacher_profiles",
    foreignKeys = [ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["userId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("userId", unique = true)]
)
data class TeacherProfileEntity(
    @PrimaryKey val userId: String,
    val fullName: String,
    val mobile: String,
    val email: String = "",
    val photoUri: String = "",
    val villageTown: String = "",
    val block: String = "Baisi",
    val district: String = "Purnia",
    val highestQualification: String = "Graduate",
    val graduationSubject: String = "",
    val postGraduateQualification: String = "",
    val hasBEd: Boolean = false,
    val hasDElEd: Boolean = false,
    val hasCTET: Boolean = false,
    val hasBTET: Boolean = false,
    val otherCertifications: String = "",
    val experienceYears: Int = 0,
    val previousSchool: String = "",
    val teachingMedium: String = "Both", // Hindi / English / Both
    val employmentPreference: String = "Full-time", // Full-time / Part-time / Home Tuition
    val availability: String = "Immediate",
    val expectedSalary: Int = 0,
    val minAcceptableSalary: Int = 0,
    val isNegotiable: Boolean = true,
    val resumeUri: String = "",
    val resumeName: String = "",
    val certificatesUri: String = "",
    val privacyHideContact: Boolean = true,
    val docsVerified: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

// 3. school_profiles
@Entity(
    tableName = "school_profiles",
    foreignKeys = [ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["userId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("userId", unique = true)]
)
data class SchoolProfileEntity(
    @PrimaryKey val userId: String,
    val schoolName: String,
    val logoUri: String = "",
    val principalName: String,
    val mobile: String,
    val email: String = "",
    val fullAddress: String = "",
    val villageTown: String = "",
    val block: String = "Baisi",
    val district: String = "Purnia",
    val schoolType: String = "Private Co-Ed",
    val website: String = "",
    val affiliationDetails: String = "",
    val description: String = "",
    val verificationStatus: String = VerificationStatus.PENDING,
    val updatedAt: Long = System.currentTimeMillis()
)

// 4. school_verifications
@Entity(tableName = "school_verifications", indices = [Index("schoolId")])
data class SchoolVerificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val schoolId: String,
    val status: String,
    val reviewedBy: String = "",
    val remarks: String = "",
    val reviewedAt: Long = System.currentTimeMillis()
)

// 5. teacher_qualifications
@Entity(tableName = "teacher_qualifications", indices = [Index("teacherId")])
data class TeacherQualificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val teacherId: String,
    val qualificationName: String,
    val institution: String = "",
    val year: String = ""
)

// 6. teacher_subjects
@Entity(tableName = "teacher_subjects", indices = [Index("teacherId")])
data class TeacherSubjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val teacherId: String,
    val subject: String
)

// 7. teacher_classes
@Entity(tableName = "teacher_classes", indices = [Index("teacherId")])
data class TeacherClassEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val teacherId: String,
    val classRange: String
)

// 8. vacancies
@Entity(tableName = "vacancies", indices = [Index("schoolId"), Index("schoolBlock")])
data class VacancyEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    val schoolName: String,
    val schoolBlock: String,
    val schoolDistrict: String = "Purnia",
    val jobTitle: String,
    val subject: String,
    val requiredClasses: String,
    val teachersRequired: Int = 1,
    val minQualification: String,
    val preferredQualification: String = "",
    val requiredExperienceYears: Int = 0,
    val minSalaryMonthly: Int,
    val maxSalaryMonthly: Int,
    val employmentType: String = "Full-time",
    val teachingMedium: String = "Both",
    val schoolAddress: String = "",
    val jobDescription: String = "",
    val deadlineMillis: Long,
    val status: String = VacancyStatus.OPEN,
    val adminApproved: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

// 9. job_applications
@Entity(
    tableName = "job_applications",
    indices = [Index(value = ["vacancyId", "teacherId"], unique = true), Index("teacherId"), Index("schoolId")]
)
data class JobApplicationEntity(
    @PrimaryKey val id: String,
    val vacancyId: String,
    val schoolId: String,
    val teacherId: String,
    val status: String = ApplicationStatus.APPLIED,
    val matchScore: Int = 0,
    val coverNote: String = "",
    val appliedAt: Long = System.currentTimeMillis()
)

// 10. saved_jobs
@Entity(tableName = "saved_jobs", primaryKeys = ["teacherId", "vacancyId"])
data class SavedJobEntity(
    val teacherId: String,
    val vacancyId: String,
    val savedAt: Long = System.currentTimeMillis()
)

// 11. shortlisted_teachers
@Entity(tableName = "shortlisted_teachers", primaryKeys = ["schoolId", "teacherId"])
data class ShortlistedTeacherEntity(
    val schoolId: String,
    val teacherId: String,
    val contactAuthorized: Boolean = false,
    val shortlistedAt: Long = System.currentTimeMillis()
)

// 12. interview_invitations
@Entity(tableName = "interview_invitations", indices = [Index("teacherId"), Index("schoolId")])
data class InterviewInvitationEntity(
    @PrimaryKey val id: String,
    val vacancyId: String,
    val schoolId: String,
    val schoolName: String,
    val teacherId: String,
    val teacherName: String,
    val scheduledDateText: String,
    val venueOrMode: String,
    val message: String = "",
    val status: String = "INVITED", // INVITED / ACCEPTED / DECLINED
    val createdAt: Long = System.currentTimeMillis()
)

// 13. conversations
@Entity(tableName = "conversations", indices = [Index("teacherId"), Index("schoolId")])
data class ConversationEntity(
    @PrimaryKey val id: String,
    val teacherId: String,
    val teacherName: String,
    val schoolId: String,
    val schoolName: String,
    val contactApproved: Boolean = false,
    val isBlocked: Boolean = false,
    val lastMessageText: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

// 14. messages
@Entity(tableName = "messages", indices = [Index("conversationId")])
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val senderId: String,
    val senderName: String,
    val body: String,
    val sentAt: Long = System.currentTimeMillis()
)

// 15. membership_plans
@Entity(tableName = "membership_plans")
data class MembershipPlanEntity(
    @PrimaryKey val id: String,
    val role: String,
    val titleEn: String,
    val titleHi: String,
    val priceInr: Int,
    val validityDays: Int = 30
)

// 16. memberships
@Entity(tableName = "memberships", indices = [Index("userId")])
data class MembershipEntity(
    @PrimaryKey val userId: String,
    val role: String,
    val planId: String,
    val status: String, // ACTIVE / EXPIRED
    val startDateMillis: Long,
    val expiryDateMillis: Long,
    val updatedAt: Long = System.currentTimeMillis()
)

// 17. payments (unique UTR constraint prevents duplicate UTR submissions!)
@Entity(tableName = "payments", indices = [Index(value = ["utrNumber"], unique = true), Index("userId")])
data class PaymentEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val userName: String,
    val userRole: String,
    val planId: String,
    val amountInr: Int,
    val utrNumber: String,
    val paymentDateText: String,
    val screenshotUri: String = "",
    val status: String = PaymentStatus.PENDING, // PENDING / VERIFIED / REJECTED
    val rejectionReason: String = "",
    val verifiedBy: String = "",
    val submittedAt: Long = System.currentTimeMillis(),
    val verifiedAt: Long? = null
)

// 18. notifications
@Entity(tableName = "notifications", indices = [Index("userId")])
data class NotificationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val body: String,
    val type: String, // VACANCY / APPLICATION / INTERVIEW / PAYMENT / MEMBERSHIP / SYSTEM
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

// 19. complaints
@Entity(tableName = "complaints")
data class ComplaintEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val userName: String,
    val subject: String,
    val details: String,
    val status: String = "OPEN", // OPEN / RESOLVED
    val resolutionNote: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

// 20. admin_logs
@Entity(tableName = "admin_logs")
data class AdminLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val adminId: String,
    val action: String,
    val targetId: String,
    val details: String,
    val createdAt: Long = System.currentTimeMillis()
)

// 21. localities (Purnia district blocks — scalable to all Bihar districts!)
@Entity(tableName = "localities", indices = [Index(value = ["district", "blockName"], unique = true)])
data class LocalityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val district: String = "Purnia",
    val state: String = "Bihar",
    val blockName: String,
    val isActive: Boolean = true
)
