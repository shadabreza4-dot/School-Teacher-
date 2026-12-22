package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class BaisiUiState(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val activeUser: UserEntity? = null,
    val isLoadingSession: Boolean = true,
    val selectedRoleForAuth: String = UserRoles.TEACHER,
    val ownerQrUri: String? = null,
    val membershipPriceInr: Int = OwnerPaymentConfig.DEFAULT_AMOUNT_INR,
    val allUsers: List<UserEntity> = emptyList(),
    val allTeachers: List<TeacherProfileEntity> = emptyList(),
    val allTeacherSubjects: List<TeacherSubjectEntity> = emptyList(),
    val allTeacherClasses: List<TeacherClassEntity> = emptyList(),
    val allSchools: List<SchoolProfileEntity> = emptyList(),
    val allVacancies: List<VacancyEntity> = emptyList(),
    val allApplications: List<JobApplicationEntity> = emptyList(),
    val allMemberships: List<MembershipEntity> = emptyList(),
    val allPayments: List<PaymentEntity> = emptyList(),
    val allComplaints: List<ComplaintEntity> = emptyList(),
    val adminLogs: List<AdminLogEntity> = emptyList(),
    val localities: List<LocalityEntity> = emptyList(),
    val feedbackMessage: String? = null,
    val feedbackIsError: Boolean = false
)

class BaisiViewModel(application: Application) : AndroidViewModel(application) {
    private val db = BaisiDatabase.getInstance(application)
    val repo = BaisiRepository(db.dao())
    private val prefs = PreferencesRepository(application)
    val paymentGateway: PaymentGateway = OwnerUpiQrPaymentGateway()

    private val _selectedRoleForAuth = MutableStateFlow(UserRoles.TEACHER)
    private val _feedback = MutableStateFlow<Pair<String, Boolean>?>(null)

    private val _coreState = combine(
        prefs.languageFlow,
        prefs.activeUserIdFlow,
        prefs.ownerQrUriFlow,
        prefs.membershipPriceFlow,
        _selectedRoleForAuth
    ) { lang, userId, qrUri, price, role ->
        CorePrefs(lang, userId, qrUri, price, role)
    }

    private val _dbPart1 = combine(
        repo.allUsers,
        repo.allTeachers,
        repo.allTeacherSubjects,
        repo.allTeacherClasses,
        repo.allSchools
    ) { users, teachers, subs, classes, schools ->
        DbPart1(users, teachers, subs, classes, schools)
    }

    private val _dbPart2 = combine(
        repo.allVacancies,
        repo.allApplications,
        repo.allMemberships,
        repo.allPayments,
        repo.activeLocalities
    ) { vacs, apps, mems, pays, locs ->
        DbPart2(vacs, apps, mems, pays, locs)
    }

    private val _dbPart3 = combine(
        repo.allComplaints,
        repo.adminLogs,
        _feedback
    ) { complaints, logs, fb ->
        Triple(complaints, logs, fb)
    }

    val uiState: StateFlow<BaisiUiState> = combine(
        _coreState,
        _dbPart1,
        _dbPart2,
        _dbPart3
    ) { core, p1, p2, p3 ->
        val activeUser = p1.users.firstOrNull { it.id == core.activeUserId }
        BaisiUiState(
            language = core.language,
            activeUser = activeUser,
            isLoadingSession = false,
            selectedRoleForAuth = core.selectedRole,
            ownerQrUri = core.ownerQrUri,
            membershipPriceInr = core.membershipPrice,
            allUsers = p1.users,
            allTeachers = p1.teachers,
            allTeacherSubjects = p1.subjects,
            allTeacherClasses = p1.classes,
            allSchools = p1.schools,
            allVacancies = p2.vacancies,
            allApplications = p2.applications,
            allMemberships = p2.memberships,
            allPayments = p2.payments,
            allComplaints = p3.first,
            adminLogs = p3.second,
            localities = p2.localities,
            feedbackMessage = p3.third?.first,
            feedbackIsError = p3.third?.second ?: false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = BaisiUiState()
    )

    init {
        viewModelScope.launch {
            repo.closeExpiredVacancies()
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { prefs.setLanguage(language) }
    }

    fun toggleLanguage() {
        val next = if (uiState.value.language == AppLanguage.ENGLISH) AppLanguage.HINDI else AppLanguage.ENGLISH
        setLanguage(next)
    }

    fun selectRoleForAuth(role: String) {
        _selectedRoleForAuth.value = role
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    fun showMessage(msg: String, isError: Boolean = false) {
        _feedback.value = msg to isError
    }

    fun authenticate(
        fullName: String,
        mobile: String,
        email: String,
        role: String,
        isLogin: Boolean,
        onSuccess: (UserEntity, Boolean) -> Unit
    ) {
        viewModelScope.launch {
            when (val res = repo.registerOrLoginUser(fullName, mobile, email, role, isLogin)) {
                is DomainResult.Success -> {
                    prefs.setActiveSession(res.data.id, res.data.role)
                    val needsProfile = when (role) {
                        UserRoles.TEACHER -> uiState.value.allTeachers.none { it.userId == res.data.id }
                        UserRoles.SCHOOL -> uiState.value.allSchools.none { it.userId == res.data.id }
                        else -> false
                    }
                    onSuccess(res.data, needsProfile)
                }
                is DomainResult.Error -> showMessage(res.message, true)
            }
        }
    }

    fun signOut(onDone: () -> Unit) {
        viewModelScope.launch {
            prefs.clearSession()
            onDone()
        }
    }

    fun saveTeacherProfile(
        profile: TeacherProfileEntity,
        subjects: List<String>,
        classes: List<String>,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repo.saveTeacherProfile(profile, subjects, classes)
            showMessage(if (uiState.value.language == AppLanguage.HINDI) "प्रोफ़ाइल सेव हो गई" else "Profile saved successfully")
            onSaved()
        }
    }

    fun saveSchoolProfile(profile: SchoolProfileEntity, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            repo.saveSchoolProfile(profile)
            showMessage(
                if (uiState.value.language == AppLanguage.HINDI)
                    "स्कूल प्रोफ़ाइल सेव हो गई। सत्यापन के बाद रिक्तियाँ प्रकाशित की जा सकेंगी।"
                else "School profile saved. Pending Super Admin verification."
            )
            onSaved()
        }
    }

    fun publishVacancy(vacancy: VacancyEntity, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            when (val res = repo.publishVacancy(vacancy)) {
                is DomainResult.Success -> {
                    showMessage(if (uiState.value.language == AppLanguage.HINDI) "रिक्ति प्रकाशित हो गई" else "Vacancy published")
                    onSaved()
                }
                is DomainResult.Error -> showMessage(res.message, true)
            }
        }
    }

    fun applyForVacancy(vacancy: VacancyEntity, teacherId: String, teacherName: String, matchScore: Int) {
        viewModelScope.launch {
            when (val res = repo.applyForVacancy(vacancy, teacherId, teacherName, matchScore)) {
                is DomainResult.Success -> showMessage(if (uiState.value.language == AppLanguage.HINDI) "आवेदन सफलतापूर्वक जमा हुआ" else "Application submitted")
                is DomainResult.Error -> showMessage(res.message, true)
            }
        }
    }

    fun toggleSaveJob(teacherId: String, vacancyId: String, saved: Boolean) {
        viewModelScope.launch { repo.toggleSaveJob(teacherId, vacancyId, saved) }
    }

    fun toggleShortlist(schoolId: String, teacherId: String, shortlisted: Boolean) {
        viewModelScope.launch {
            repo.toggleShortlist(schoolId, teacherId, shortlisted)
            showMessage(if (!shortlisted) "Teacher shortlisted" else "Removed from shortlist")
        }
    }

    fun updateApplicationStatus(app: JobApplicationEntity, status: String, schoolName: String) {
        viewModelScope.launch {
            repo.updateApplicationStatus(app, status, schoolName)
            showMessage("Status updated to $status")
        }
    }

    fun sendInterviewInvite(invite: InterviewInvitationEntity) {
        viewModelScope.launch {
            repo.sendInterviewInvite(invite)
            showMessage("Interview invitation sent")
        }
    }

    fun respondToInterview(interviewId: String, status: String) {
        viewModelScope.launch {
            repo.respondToInterview(interviewId, status)
            showMessage("Interview $status")
        }
    }

    fun openConversation(
        teacherId: String,
        teacherName: String,
        schoolId: String,
        schoolName: String,
        initialMessage: String? = null,
        senderId: String? = null,
        senderName: String? = null,
        onReady: (ConversationEntity) -> Unit
    ) {
        viewModelScope.launch {
            val convo = repo.ensureConversation(teacherId, teacherName, schoolId, schoolName, initialMessage, senderId, senderName)
            onReady(convo)
        }
    }

    fun sendMessage(convo: ConversationEntity, senderId: String, senderName: String, body: String) {
        viewModelScope.launch { repo.sendMessage(convo, senderId, senderName, body) }
    }

    fun approveContact(conversationId: String, approved: Boolean) {
        viewModelScope.launch { repo.approveContact(conversationId, approved) }
    }

    fun blockConversation(conversationId: String, blocked: Boolean) {
        viewModelScope.launch { repo.blockConversation(conversationId, blocked) }
    }

    fun submitPayment(
        user: UserEntity,
        amountInr: Int,
        utrNumber: String,
        dateText: String,
        screenshotUri: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            when (val res = repo.submitPayment(user.id, user.fullName, user.role, amountInr, utrNumber, dateText, screenshotUri)) {
                is DomainResult.Success -> {
                    showMessage(
                        if (uiState.value.language == AppLanguage.HINDI)
                            "भुगतान विवरण जमा हुआ (स्थिति: लंबित)। एडमिन सत्यापन के बाद सदस्यता सक्रिय होगी।"
                        else "Payment submitted (Pending verification). Membership activates after admin approval."
                    )
                    onDone()
                }
                is DomainResult.Error -> showMessage(res.message, true)
            }
        }
    }

    fun adminVerifySchool(adminId: String, schoolId: String, status: String, remarks: String) {
        viewModelScope.launch {
            repo.adminVerifySchool(adminId, schoolId, status, remarks)
            showMessage("School status updated to $status")
        }
    }

    fun adminSetUserStatus(adminId: String, userId: String, status: String) {
        viewModelScope.launch {
            repo.adminSetUserStatus(adminId, userId, status)
            showMessage("User status updated to $status")
        }
    }

    fun adminVerifyPayment(adminId: String, payment: PaymentEntity, approve: Boolean, reason: String) {
        viewModelScope.launch {
            repo.adminVerifyPayment(adminId, payment, approve, reason)
            showMessage(if (approve) "Payment verified & 30-day membership activated" else "Payment rejected")
        }
    }

    fun adminModerateVacancy(adminId: String, vacancyId: String, status: String, approved: Boolean) {
        viewModelScope.launch {
            repo.adminModerateVacancy(adminId, vacancyId, status, approved)
            showMessage("Vacancy updated")
        }
    }

    fun adminAddLocality(adminId: String, district: String, blockName: String) {
        viewModelScope.launch {
            repo.adminAddLocality(adminId, district, blockName)
            showMessage("Locality added")
        }
    }

    fun adminDeleteLocality(adminId: String, locality: LocalityEntity) {
        viewModelScope.launch {
            repo.adminDeleteLocality(adminId, locality)
            showMessage("Locality removed")
        }
    }

    fun setOwnerQrUri(uri: String?) {
        viewModelScope.launch {
            prefs.setOwnerQrUri(uri)
            showMessage("Original owner QR image updated")
        }
    }

    fun setMembershipPrice(priceInr: Int) {
        viewModelScope.launch {
            prefs.setMembershipPrice(priceInr)
            showMessage("Membership price updated to ₹$priceInr")
        }
    }

    fun submitComplaint(user: UserEntity, subject: String, details: String) {
        viewModelScope.launch {
            repo.submitComplaint(user.id, user.fullName, subject, details)
            showMessage("Complaint submitted to Super Admin")
        }
    }

    fun resolveComplaint(adminId: String, id: String, note: String) {
        viewModelScope.launch {
            repo.resolveComplaint(adminId, id, note)
            showMessage("Complaint resolved")
        }
    }

    fun markNotificationsRead(userId: String) {
        viewModelScope.launch { repo.markNotificationsRead(userId) }
    }

    fun deleteAccount(userId: String, onDone: () -> Unit) {
        viewModelScope.launch {
            repo.deleteAccount(userId)
            prefs.clearSession()
            showMessage("Account permanently deleted from this device")
            onDone()
        }
    }

    fun subjectsFor(teacherId: String): List<String> =
        uiState.value.allTeacherSubjects.filter { it.teacherId == teacherId }.map { it.subject }

    fun classesFor(teacherId: String): List<String> =
        uiState.value.allTeacherClasses.filter { it.teacherId == teacherId }.map { it.classRange }

    fun membershipFor(userId: String): MembershipEntity? =
        uiState.value.allMemberships.firstOrNull { it.userId == userId }

    fun isMembershipActive(userId: String): Boolean {
        val m = membershipFor(userId) ?: return false
        return m.status == "ACTIVE" && m.expiryDateMillis > System.currentTimeMillis()
    }

    private data class CorePrefs(
        val language: AppLanguage,
        val activeUserId: String?,
        val ownerQrUri: String?,
        val membershipPrice: Int,
        val selectedRole: String
    )

    private data class DbPart1(
        val users: List<UserEntity>,
        val teachers: List<TeacherProfileEntity>,
        val subjects: List<TeacherSubjectEntity>,
        val classes: List<TeacherClassEntity>,
        val schools: List<SchoolProfileEntity>
    )

    private data class DbPart2(
        val vacancies: List<VacancyEntity>,
        val applications: List<JobApplicationEntity>,
        val memberships: List<MembershipEntity>,
        val payments: List<PaymentEntity>,
        val localities: List<LocalityEntity>
    )
}
