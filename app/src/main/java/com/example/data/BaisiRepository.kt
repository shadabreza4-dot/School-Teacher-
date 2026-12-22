package com.example.data

import kotlinx.coroutines.flow.Flow
import java.util.UUID

sealed class DomainResult<out T> {
    data class Success<T>(val data: T) : DomainResult<T>()
    data class Error(val message: String) : DomainResult<Nothing>()
}

class BaisiRepository(private val dao: BaisiDao) {

    // Reactive streams
    val allUsers: Flow<List<UserEntity>> = dao.observeAllUsers()
    val allTeachers: Flow<List<TeacherProfileEntity>> = dao.observeAllTeachers()
    val allTeacherSubjects: Flow<List<TeacherSubjectEntity>> = dao.observeAllTeacherSubjects()
    val allTeacherClasses: Flow<List<TeacherClassEntity>> = dao.observeAllTeacherClasses()
    val allSchools: Flow<List<SchoolProfileEntity>> = dao.observeAllSchools()
    val allVacancies: Flow<List<VacancyEntity>> = dao.observeAllVacancies()
    val allApplications: Flow<List<JobApplicationEntity>> = dao.observeAllApplications()
    val allMemberships: Flow<List<MembershipEntity>> = dao.observeAllMemberships()
    val allPayments: Flow<List<PaymentEntity>> = dao.observeAllPayments()
    val allComplaints: Flow<List<ComplaintEntity>> = dao.observeAllComplaints()
    val adminLogs: Flow<List<AdminLogEntity>> = dao.observeAdminLogs()
    val activeLocalities: Flow<List<LocalityEntity>> = dao.observeActiveLocalities()
    val allLocalities: Flow<List<LocalityEntity>> = dao.observeAllLocalities()
    val membershipPlans: Flow<List<MembershipPlanEntity>> = dao.observeMembershipPlans()

    fun observeUser(id: String) = dao.observeUser(id)
    fun observeTeacherProfile(id: String) = dao.observeTeacherProfile(id)
    fun observeSchoolProfile(id: String) = dao.observeSchoolProfile(id)
    fun observeSavedJobs(teacherId: String) = dao.observeSavedJobs(teacherId)
    fun observeTeacherApplications(teacherId: String) = dao.observeTeacherApplications(teacherId)
    fun observeSchoolApplications(schoolId: String) = dao.observeSchoolApplications(schoolId)
    fun observeSchoolVacancies(schoolId: String) = dao.observeSchoolVacancies(schoolId)
    fun observeShortlistedBySchool(schoolId: String) = dao.observeShortlistedBySchool(schoolId)
    fun observeTeacherInterviews(teacherId: String) = dao.observeTeacherInterviews(teacherId)
    fun observeSchoolInterviews(schoolId: String) = dao.observeSchoolInterviews(schoolId)
    fun observeUserConversations(userId: String) = dao.observeUserConversations(userId)
    fun observeMessages(conversationId: String) = dao.observeMessages(conversationId)
    fun observeMembership(userId: String) = dao.observeMembership(userId)
    fun observeUserPayments(userId: String) = dao.observeUserPayments(userId)
    fun observeNotifications(userId: String) = dao.observeNotifications(userId)

    suspend fun closeExpiredVacancies() {
        dao.closeExpiredVacancies(System.currentTimeMillis())
    }

    suspend fun registerOrLoginUser(
        fullName: String,
        mobile: String,
        email: String,
        role: String,
        isLogin: Boolean
    ): DomainResult<UserEntity> {
        val cleanMobile = mobile.filter { it.isDigit() }
        if (cleanMobile.length != 10) return DomainResult.Error("Please enter a valid 10-digit mobile number.")
        val existing = dao.getUserByMobileAndRole(cleanMobile, role)
        if (isLogin) {
            return if (existing != null) {
                if (existing.accountStatus == VerificationStatus.SUSPENDED) {
                    DomainResult.Error("This account is suspended. Contact Super Admin.")
                } else DomainResult.Success(existing)
            } else {
                DomainResult.Error("No $role account found for this mobile number. Please register first.")
            }
        }
        if (existing != null) {
            return DomainResult.Success(existing)
        }
        if (fullName.trim().length < 2) return DomainResult.Error("Please enter your full name.")
        val newUser = UserEntity(
            id = "usr_${UUID.randomUUID().toString().take(12)}",
            fullName = fullName.trim(),
            mobile = cleanMobile,
            email = email.trim(),
            role = role,
            accountStatus = VerificationStatus.APPROVED,
            otpVerified = true
        )
        dao.upsertUser(newUser)
        dao.insertNotification(
            NotificationEntity(
                id = "ntf_${UUID.randomUUID().toString().take(10)}",
                userId = newUser.id,
                title = "Welcome to Baisi Teacher Connect",
                body = if (role == UserRoles.SCHOOL)
                    "Complete your school profile. Super Admin verification is required before publishing vacancies."
                else
                    "Complete your profile with subjects, classes & expected salary for accurate smart matching.",
                type = "SYSTEM"
            )
        )
        return DomainResult.Success(newUser)
    }

    suspend fun saveTeacherProfile(
        profile: TeacherProfileEntity,
        subjects: List<String>,
        classes: List<String>
    ) {
        dao.upsertTeacherProfile(profile.copy(updatedAt = System.currentTimeMillis()))
        dao.clearTeacherSubjects(profile.userId)
        if (subjects.isNotEmpty()) {
            dao.insertTeacherSubjects(subjects.map { TeacherSubjectEntity(teacherId = profile.userId, subject = it) })
        }
        dao.clearTeacherClasses(profile.userId)
        if (classes.isNotEmpty()) {
            dao.insertTeacherClasses(classes.map { TeacherClassEntity(teacherId = profile.userId, classRange = it) })
        }
    }

    suspend fun saveSchoolProfile(profile: SchoolProfileEntity) {
        dao.upsertSchoolProfile(profile.copy(updatedAt = System.currentTimeMillis()))
        val existing = dao.getSchoolProfile(profile.userId)
        if (existing == null || existing.verificationStatus == VerificationStatus.PENDING) {
            dao.insertSchoolVerification(
                SchoolVerificationEntity(
                    schoolId = profile.userId,
                    status = profile.verificationStatus,
                    remarks = "Submitted for Super Admin review"
                )
            )
        }
    }

    suspend fun publishVacancy(vacancy: VacancyEntity): DomainResult<Unit> {
        val school = dao.getSchoolProfile(vacancy.schoolId)
            ?: return DomainResult.Error("Complete your school profile first.")
        if (school.verificationStatus != VerificationStatus.APPROVED) {
            return DomainResult.Error("Your school must be verified by Super Admin before publishing vacancies.")
        }
        if (vacancy.minSalaryMonthly <= 0 || vacancy.maxSalaryMonthly <= 0) {
            return DomainResult.Error("Both minimum and maximum monthly salary are mandatory.")
        }
        if (vacancy.maxSalaryMonthly < vacancy.minSalaryMonthly) {
            return DomainResult.Error("Maximum salary must be greater than or equal to minimum salary.")
        }
        if (vacancy.jobTitle.isBlank() || vacancy.subject.isBlank()) {
            return DomainResult.Error("Job title and subject are required.")
        }
        dao.upsertVacancy(vacancy)
        return DomainResult.Success(Unit)
    }

    suspend fun applyForVacancy(
        vacancy: VacancyEntity,
        teacherId: String,
        teacherName: String,
        matchScore: Int,
        coverNote: String = ""
    ): DomainResult<Unit> {
        return try {
            dao.insertApplication(
                JobApplicationEntity(
                    id = "app_${UUID.randomUUID().toString().take(12)}",
                    vacancyId = vacancy.id,
                    schoolId = vacancy.schoolId,
                    teacherId = teacherId,
                    status = ApplicationStatus.APPLIED,
                    matchScore = matchScore,
                    coverNote = coverNote.trim()
                )
            )
            dao.insertNotification(
                NotificationEntity(
                    id = "ntf_${UUID.randomUUID().toString().take(10)}",
                    userId = vacancy.schoolId,
                    title = "New Application Received",
                    body = "$teacherName applied for ${vacancy.jobTitle} ($matchScore% match).",
                    type = "APPLICATION"
                )
            )
            DomainResult.Success(Unit)
        } catch (_: Exception) {
            DomainResult.Error("You have already applied to this vacancy.")
        }
    }

    suspend fun toggleSaveJob(teacherId: String, vacancyId: String, currentlySaved: Boolean) {
        if (currentlySaved) dao.removeSavedJob(SavedJobEntity(teacherId, vacancyId))
        else dao.saveJob(SavedJobEntity(teacherId, vacancyId))
    }

    suspend fun toggleShortlist(schoolId: String, teacherId: String, currentlyShortlisted: Boolean) {
        if (currentlyShortlisted) dao.removeShortlist(schoolId, teacherId)
        else {
            dao.upsertShortlist(ShortlistedTeacherEntity(schoolId, teacherId, contactAuthorized = false))
            dao.insertNotification(
                NotificationEntity(
                    id = "ntf_${UUID.randomUUID().toString().take(10)}",
                    userId = teacherId,
                    title = "You Were Shortlisted",
                    body = "A school in Purnia district shortlisted your profile.",
                    type = "APPLICATION"
                )
            )
        }
    }

    suspend fun updateApplicationStatus(app: JobApplicationEntity, status: String, schoolName: String) {
        dao.updateApplicationStatus(app.id, status)
        val msg = when (status) {
            ApplicationStatus.SHORTLISTED -> "$schoolName shortlisted your application."
            ApplicationStatus.REJECTED -> "$schoolName updated your application status to Rejected."
            ApplicationStatus.INTERVIEW_INVITED -> "$schoolName invited you for an interview."
            else -> "Application updated."
        }
        dao.insertNotification(
            NotificationEntity(
                id = "ntf_${UUID.randomUUID().toString().take(10)}",
                userId = app.teacherId,
                title = "Application Update",
                body = msg,
                type = "APPLICATION"
            )
        )
    }

    suspend fun sendInterviewInvite(invite: InterviewInvitationEntity) {
        dao.upsertInterview(invite)
        dao.insertNotification(
            NotificationEntity(
                id = "ntf_${UUID.randomUUID().toString().take(10)}",
                userId = invite.teacherId,
                title = "Interview Invitation",
                body = "${invite.schoolName} invited you on ${invite.scheduledDateText} (${invite.venueOrMode}).",
                type = "INTERVIEW"
            )
        )
    }

    suspend fun respondToInterview(interviewId: String, status: String) {
        dao.updateInterviewStatus(interviewId, status)
    }

    suspend fun ensureConversation(
        teacherId: String,
        teacherName: String,
        schoolId: String,
        schoolName: String,
        initialMessage: String? = null,
        senderId: String? = null,
        senderName: String? = null
    ): ConversationEntity {
        val existing = dao.getConversation(teacherId, schoolId)
        val convo = existing ?: ConversationEntity(
            id = "convo_${UUID.randomUUID().toString().take(10)}",
            teacherId = teacherId,
            teacherName = teacherName,
            schoolId = schoolId,
            schoolName = schoolName,
            lastMessageText = initialMessage.orEmpty()
        ).also { dao.upsertConversation(it) }

        if (!initialMessage.isNullOrBlank() && senderId != null && senderName != null) {
            sendMessage(convo, senderId, senderName, initialMessage)
        }
        return convo
    }

    suspend fun sendMessage(convo: ConversationEntity, senderId: String, senderName: String, body: String) {
        if (convo.isBlocked || body.isBlank()) return
        dao.insertMessage(
            MessageEntity(
                id = "msg_${UUID.randomUUID().toString().take(10)}",
                conversationId = convo.id,
                senderId = senderId,
                senderName = senderName,
                body = body.trim()
            )
        )
        dao.upsertConversation(convo.copy(lastMessageText = body.trim(), updatedAt = System.currentTimeMillis()))
    }

    suspend fun approveContact(conversationId: String, approved: Boolean) {
        dao.updateConversationContactApproved(conversationId, approved)
    }

    suspend fun blockConversation(conversationId: String, blocked: Boolean) {
        dao.updateConversationBlocked(conversationId, blocked)
    }

    // Payments — strictly checks duplicate UTR, keeps PENDING until Super Admin verifies!
    suspend fun submitPayment(
        userId: String,
        userName: String,
        userRole: String,
        amountInr: Int,
        utrNumber: String,
        paymentDateText: String,
        screenshotUri: String
    ): DomainResult<Unit> {
        val cleanUtr = utrNumber.trim().uppercase()
        if (cleanUtr.length < 8) {
            return DomainResult.Error("Please enter a valid UTR / UPI Transaction ID (at least 8 characters).")
        }
        if (amountInr <= 0) {
            return DomainResult.Error("Please enter a valid payment amount.")
        }
        if (dao.countPaymentsWithUtr(cleanUtr) > 0) {
            return DomainResult.Error("This UTR number has already been submitted. Duplicate UTRs are blocked.")
        }
        return try {
            dao.insertPayment(
                PaymentEntity(
                    id = "pay_${UUID.randomUUID().toString().take(10)}",
                    userId = userId,
                    userName = userName,
                    userRole = userRole,
                    planId = if (userRole == UserRoles.SCHOOL) "plan_school_30d" else "plan_teacher_30d",
                    amountInr = amountInr,
                    utrNumber = cleanUtr,
                    paymentDateText = paymentDateText.trim(),
                    screenshotUri = screenshotUri,
                    status = PaymentStatus.PENDING
                )
            )
            dao.insertNotification(
                NotificationEntity(
                    id = "ntf_${UUID.randomUUID().toString().take(10)}",
                    userId = userId,
                    title = "Payment Submitted for Verification",
                    body = "UTR $cleanUtr is Pending Super Admin verification. Membership activates only after approval.",
                    type = "PAYMENT"
                )
            )
            DomainResult.Success(Unit)
        } catch (_: Exception) {
            DomainResult.Error("Duplicate UTR detected or payment submission failed.")
        }
    }

    // Admin actions with full Audit Log
    suspend fun adminVerifySchool(adminId: String, schoolId: String, status: String, remarks: String) {
        dao.updateSchoolVerificationStatus(schoolId, status)
        dao.insertSchoolVerification(
            SchoolVerificationEntity(
                schoolId = schoolId,
                status = status,
                reviewedBy = adminId,
                remarks = remarks
            )
        )
        dao.insertAdminLog(
            AdminLogEntity(
                adminId = adminId,
                action = "SCHOOL_$status",
                targetId = schoolId,
                details = remarks.ifBlank { "Updated school verification to $status" }
            )
        )
        dao.insertNotification(
            NotificationEntity(
                id = "ntf_${UUID.randomUUID().toString().take(10)}",
                userId = schoolId,
                title = "School Verification: $status",
                body = if (status == VerificationStatus.APPROVED)
                    "Your school is verified! You can now publish vacancies."
                else "Verification updated: $remarks",
                type = "SYSTEM"
            )
        )
    }

    suspend fun adminSetUserStatus(adminId: String, userId: String, status: String) {
        dao.updateUserStatus(userId, status)
        dao.insertAdminLog(
            AdminLogEntity(
                adminId = adminId,
                action = "USER_$status",
                targetId = userId,
                details = "Account status set to $status"
            )
        )
    }

    suspend fun adminVerifyPayment(adminId: String, payment: PaymentEntity, approve: Boolean, reason: String) {
        val now = System.currentTimeMillis()
        val updated = payment.copy(
            status = if (approve) PaymentStatus.VERIFIED else PaymentStatus.REJECTED,
            rejectionReason = if (approve) "" else reason.trim(),
            verifiedBy = adminId,
            verifiedAt = now
        )
        dao.updatePayment(updated)
        if (approve) {
            // Exact 30 days validity from verification timestamp
            val expiry = now + OwnerPaymentConfig.THIRTY_DAYS_MILLIS
            dao.upsertMembership(
                MembershipEntity(
                    userId = payment.userId,
                    role = payment.userRole,
                    planId = payment.planId,
                    status = "ACTIVE",
                    startDateMillis = now,
                    expiryDateMillis = expiry
                )
            )
            dao.insertNotification(
                NotificationEntity(
                    id = "ntf_${UUID.randomUUID().toString().take(10)}",
                    userId = payment.userId,
                    title = "Payment Verified — Membership Active",
                    body = "UTR ${payment.utrNumber} verified. Premium membership is active for exactly 30 days.",
                    type = "PAYMENT"
                )
            )
        } else {
            dao.insertNotification(
                NotificationEntity(
                    id = "ntf_${UUID.randomUUID().toString().take(10)}",
                    userId = payment.userId,
                    title = "Payment Rejected",
                    body = "UTR ${payment.utrNumber} rejected: ${reason.ifBlank { "Please verify transaction ID" }}",
                    type = "PAYMENT"
                )
            )
        }
        dao.insertAdminLog(
            AdminLogEntity(
                adminId = adminId,
                action = if (approve) "PAYMENT_VERIFIED" else "PAYMENT_REJECTED",
                targetId = payment.id,
                details = "UTR ${payment.utrNumber} (₹${payment.amountInr}) ${if (approve) "approved — 30-day plan activated" else "rejected: $reason"}"
            )
        )
    }

    suspend fun adminModerateVacancy(adminId: String, vacancyId: String, status: String, approved: Boolean) {
        dao.updateVacancyModeration(vacancyId, status, approved)
        dao.insertAdminLog(
            AdminLogEntity(
                adminId = adminId,
                action = "VACANCY_$status",
                targetId = vacancyId,
                details = "Vacancy moderation status updated to $status"
            )
        )
    }

    suspend fun adminAddLocality(adminId: String, district: String, blockName: String) {
        if (blockName.isBlank()) return
        dao.upsertLocality(LocalityEntity(district = district.trim().ifBlank { "Purnia" }, blockName = blockName.trim()))
        dao.insertAdminLog(
            AdminLogEntity(
                adminId = adminId,
                action = "LOCALITY_ADDED",
                targetId = blockName.trim(),
                details = "Added $blockName in ${district.trim()}"
            )
        )
    }

    suspend fun adminDeleteLocality(adminId: String, locality: LocalityEntity) {
        dao.deleteLocality(locality.id)
        dao.insertAdminLog(
            AdminLogEntity(
                adminId = adminId,
                action = "LOCALITY_REMOVED",
                targetId = locality.blockName,
                details = "Removed ${locality.blockName} (${locality.district})"
            )
        )
    }

    suspend fun submitComplaint(userId: String, userName: String, subject: String, details: String) {
        dao.insertComplaint(
            ComplaintEntity(
                id = "cmp_${UUID.randomUUID().toString().take(10)}",
                userId = userId,
                userName = userName,
                subject = subject.trim(),
                details = details.trim()
            )
        )
    }

    suspend fun resolveComplaint(adminId: String, id: String, note: String) {
        dao.resolveComplaint(id, "RESOLVED", note.trim())
        dao.insertAdminLog(
            AdminLogEntity(
                adminId = adminId,
                action = "COMPLAINT_RESOLVED",
                targetId = id,
                details = note.trim()
            )
        )
    }

    suspend fun markNotificationsRead(userId: String) = dao.markAllNotificationsRead(userId)

    suspend fun deleteAccount(userId: String) {
        dao.deleteUserById(userId)
    }
}
