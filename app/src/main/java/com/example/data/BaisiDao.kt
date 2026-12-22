package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BaisiDao {
    // Users
    @Query("SELECT * FROM users ORDER BY createdAt DESC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    fun observeUser(id: String): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: String): UserEntity?

    @Query("SELECT * FROM users WHERE mobile = :mobile AND role = :role LIMIT 1")
    suspend fun getUserByMobileAndRole(mobile: String, role: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUser(user: UserEntity)

    @Query("UPDATE users SET accountStatus = :status WHERE id = :userId")
    suspend fun updateUserStatus(userId: String, status: String)

    @Query("DELETE FROM users WHERE id = :userId")
    suspend fun deleteUserById(userId: String)

    // Teacher Profiles & Qualifications/Subjects/Classes
    @Query("SELECT * FROM teacher_profiles ORDER BY updatedAt DESC")
    fun observeAllTeachers(): Flow<List<TeacherProfileEntity>>

    @Query("SELECT * FROM teacher_profiles WHERE userId = :userId LIMIT 1")
    fun observeTeacherProfile(userId: String): Flow<TeacherProfileEntity?>

    @Query("SELECT * FROM teacher_profiles WHERE userId = :userId LIMIT 1")
    suspend fun getTeacherProfile(userId: String): TeacherProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTeacherProfile(profile: TeacherProfileEntity)

    @Query("UPDATE teacher_profiles SET docsVerified = :verified WHERE userId = :teacherId")
    suspend fun updateTeacherDocsVerified(teacherId: String, verified: Boolean)

    @Query("SELECT * FROM teacher_subjects WHERE teacherId = :teacherId")
    fun observeTeacherSubjects(teacherId: String): Flow<List<TeacherSubjectEntity>>

    @Query("SELECT * FROM teacher_subjects")
    fun observeAllTeacherSubjects(): Flow<List<TeacherSubjectEntity>>

    @Query("DELETE FROM teacher_subjects WHERE teacherId = :teacherId")
    suspend fun clearTeacherSubjects(teacherId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTeacherSubjects(items: List<TeacherSubjectEntity>)

    @Query("SELECT * FROM teacher_classes WHERE teacherId = :teacherId")
    fun observeTeacherClasses(teacherId: String): Flow<List<TeacherClassEntity>>

    @Query("SELECT * FROM teacher_classes")
    fun observeAllTeacherClasses(): Flow<List<TeacherClassEntity>>

    @Query("DELETE FROM teacher_classes WHERE teacherId = :teacherId")
    suspend fun clearTeacherClasses(teacherId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTeacherClasses(items: List<TeacherClassEntity>)

    @Query("SELECT * FROM teacher_qualifications WHERE teacherId = :teacherId")
    fun observeTeacherQualifications(teacherId: String): Flow<List<TeacherQualificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTeacherQualification(item: TeacherQualificationEntity)

    // School Profiles & Verifications
    @Query("SELECT * FROM school_profiles ORDER BY updatedAt DESC")
    fun observeAllSchools(): Flow<List<SchoolProfileEntity>>

    @Query("SELECT * FROM school_profiles WHERE userId = :userId LIMIT 1")
    fun observeSchoolProfile(userId: String): Flow<SchoolProfileEntity?>

    @Query("SELECT * FROM school_profiles WHERE userId = :userId LIMIT 1")
    suspend fun getSchoolProfile(userId: String): SchoolProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSchoolProfile(profile: SchoolProfileEntity)

    @Query("UPDATE school_profiles SET verificationStatus = :status WHERE userId = :schoolId")
    suspend fun updateSchoolVerificationStatus(schoolId: String, status: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchoolVerification(verification: SchoolVerificationEntity)

    // Vacancies
    @Query("SELECT * FROM vacancies ORDER BY createdAt DESC")
    fun observeAllVacancies(): Flow<List<VacancyEntity>>

    @Query("SELECT * FROM vacancies WHERE schoolId = :schoolId ORDER BY createdAt DESC")
    fun observeSchoolVacancies(schoolId: String): Flow<List<VacancyEntity>>

    @Query("SELECT * FROM vacancies WHERE id = :id LIMIT 1")
    fun observeVacancy(id: String): Flow<VacancyEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVacancy(vacancy: VacancyEntity)

    @Query("UPDATE vacancies SET status = 'CLOSED' WHERE status = 'OPEN' AND deadlineMillis < :nowMillis")
    suspend fun closeExpiredVacancies(nowMillis: Long)

    @Query("UPDATE vacancies SET status = :status, adminApproved = :approved WHERE id = :vacancyId")
    suspend fun updateVacancyModeration(vacancyId: String, status: String, approved: Boolean)

    @Query("DELETE FROM vacancies WHERE id = :vacancyId")
    suspend fun deleteVacancy(vacancyId: String)

    // Applications
    @Query("SELECT * FROM job_applications ORDER BY appliedAt DESC")
    fun observeAllApplications(): Flow<List<JobApplicationEntity>>

    @Query("SELECT * FROM job_applications WHERE teacherId = :teacherId ORDER BY appliedAt DESC")
    fun observeTeacherApplications(teacherId: String): Flow<List<JobApplicationEntity>>

    @Query("SELECT * FROM job_applications WHERE schoolId = :schoolId ORDER BY appliedAt DESC")
    fun observeSchoolApplications(schoolId: String): Flow<List<JobApplicationEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertApplication(application: JobApplicationEntity)

    @Query("UPDATE job_applications SET status = :status WHERE id = :applicationId")
    suspend fun updateApplicationStatus(applicationId: String, status: String)

    // Saved Jobs
    @Query("SELECT * FROM saved_jobs WHERE teacherId = :teacherId")
    fun observeSavedJobs(teacherId: String): Flow<List<SavedJobEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveJob(savedJob: SavedJobEntity)

    @Delete
    suspend fun removeSavedJob(savedJob: SavedJobEntity)

    // Shortlisted Teachers
    @Query("SELECT * FROM shortlisted_teachers WHERE schoolId = :schoolId")
    fun observeShortlistedBySchool(schoolId: String): Flow<List<ShortlistedTeacherEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShortlist(entry: ShortlistedTeacherEntity)

    @Query("DELETE FROM shortlisted_teachers WHERE schoolId = :schoolId AND teacherId = :teacherId")
    suspend fun removeShortlist(schoolId: String, teacherId: String)

    // Interviews
    @Query("SELECT * FROM interview_invitations WHERE teacherId = :teacherId ORDER BY createdAt DESC")
    fun observeTeacherInterviews(teacherId: String): Flow<List<InterviewInvitationEntity>>

    @Query("SELECT * FROM interview_invitations WHERE schoolId = :schoolId ORDER BY createdAt DESC")
    fun observeSchoolInterviews(schoolId: String): Flow<List<InterviewInvitationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInterview(interview: InterviewInvitationEntity)

    @Query("UPDATE interview_invitations SET status = :status WHERE id = :id")
    suspend fun updateInterviewStatus(id: String, status: String)

    // Conversations & Messages
    @Query("SELECT * FROM conversations WHERE teacherId = :userId OR schoolId = :userId ORDER BY updatedAt DESC")
    fun observeUserConversations(userId: String): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE teacherId = :teacherId AND schoolId = :schoolId LIMIT 1")
    suspend fun getConversation(teacherId: String, schoolId: String): ConversationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConversation(conversation: ConversationEntity)

    @Query("UPDATE conversations SET contactApproved = :approved WHERE id = :id")
    suspend fun updateConversationContactApproved(id: String, approved: Boolean)

    @Query("UPDATE conversations SET isBlocked = :blocked WHERE id = :id")
    suspend fun updateConversationBlocked(id: String, blocked: Boolean)

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY sentAt ASC")
    fun observeMessages(conversationId: String): Flow<List<MessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity)

    // Membership Plans & Memberships
    @Query("SELECT * FROM membership_plans")
    fun observeMembershipPlans(): Flow<List<MembershipPlanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMembershipPlan(plan: MembershipPlanEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMembershipPlansIgnore(plans: List<MembershipPlanEntity>)

    @Query("SELECT * FROM memberships ORDER BY updatedAt DESC")
    fun observeAllMemberships(): Flow<List<MembershipEntity>>

    @Query("SELECT * FROM memberships WHERE userId = :userId LIMIT 1")
    fun observeMembership(userId: String): Flow<MembershipEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMembership(membership: MembershipEntity)

    // Payments
    @Query("SELECT * FROM payments ORDER BY submittedAt DESC")
    fun observeAllPayments(): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments WHERE userId = :userId ORDER BY submittedAt DESC")
    fun observeUserPayments(userId: String): Flow<List<PaymentEntity>>

    @Query("SELECT COUNT(*) FROM payments WHERE UPPER(TRIM(utrNumber)) = UPPER(TRIM(:utr))")
    suspend fun countPaymentsWithUtr(utr: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPayment(payment: PaymentEntity)

    @Update
    suspend fun updatePayment(payment: PaymentEntity)

    // Notifications
    @Query("SELECT * FROM notifications WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeNotifications(userId: String): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity)

    @Query("UPDATE notifications SET isRead = 1 WHERE userId = :userId")
    suspend fun markAllNotificationsRead(userId: String)

    // Complaints
    @Query("SELECT * FROM complaints ORDER BY createdAt DESC")
    fun observeAllComplaints(): Flow<List<ComplaintEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComplaint(complaint: ComplaintEntity)

    @Query("UPDATE complaints SET status = :status, resolutionNote = :note WHERE id = :id")
    suspend fun resolveComplaint(id: String, status: String, note: String)

    // Admin Audit Logs
    @Query("SELECT * FROM admin_logs ORDER BY createdAt DESC LIMIT 200")
    fun observeAdminLogs(): Flow<List<AdminLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAdminLog(log: AdminLogEntity)

    // Localities
    @Query("SELECT * FROM localities WHERE isActive = 1 ORDER BY district ASC, blockName ASC")
    fun observeActiveLocalities(): Flow<List<LocalityEntity>>

    @Query("SELECT * FROM localities ORDER BY district ASC, blockName ASC")
    fun observeAllLocalities(): Flow<List<LocalityEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLocalitiesIgnore(items: List<LocalityEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLocality(locality: LocalityEntity)

    @Query("DELETE FROM localities WHERE id = :id")
    suspend fun deleteLocality(id: Long)
}
