package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.BaisiUiState
import com.example.ui.BaisiViewModel
import com.example.ui.components.*
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.*
import java.util.UUID

@Composable
fun SchoolDashboardScreen(
    user: UserEntity,
    state: BaisiUiState,
    vm: BaisiViewModel,
    onEditProfile: () -> Unit,
    onOpenConversation: (ConversationEntity) -> Unit,
    onSignOut: () -> Unit
) {
    val s = LocalAppStrings.current
    var tab by remember { mutableIntStateOf(0) }
    var showPostDialog by remember { mutableStateOf(false) }
    var interviewTarget by remember { mutableStateOf<Pair<TeacherProfileEntity, VacancyEntity?>?>(null) }
    var showPolicies by remember { mutableStateOf(false) }

    val schoolProfile = state.allSchools.firstOrNull { it.userId == user.id }
    val isVerified = schoolProfile?.verificationStatus == VerificationStatus.APPROVED
    val myVacancies by vm.repo.observeSchoolVacancies(user.id).collectAsState(initial = emptyList())
    val myApplications by vm.repo.observeSchoolApplications(user.id).collectAsState(initial = emptyList())
    val shortlisted by vm.repo.observeShortlistedBySchool(user.id).collectAsState(initial = emptyList())
    val myInterviews by vm.repo.observeSchoolInterviews(user.id).collectAsState(initial = emptyList())
    val myConversations by vm.repo.observeUserConversations(user.id).collectAsState(initial = emptyList())
    val myPayments by vm.repo.observeUserPayments(user.id).collectAsState(initial = emptyList())
    val membership = state.allMemberships.firstOrNull { it.userId == user.id }

    val shortlistedIds = remember(shortlisted) { shortlisted.map { it.teacherId }.toSet() }
    var teacherBlockFilter by remember { mutableStateOf(s.allBlocks) }
    var teacherQuery by remember { mutableStateOf("") }

    val filteredTeachers = remember(state.allTeachers, teacherBlockFilter, teacherQuery, state.allTeacherSubjects) {
        state.allTeachers.filter { t ->
            val tSubs = state.allTeacherSubjects.filter { it.teacherId == t.userId }.map { it.subject }
            val qOk = teacherQuery.isBlank() ||
                t.fullName.contains(teacherQuery, true) ||
                t.highestQualification.contains(teacherQuery, true) ||
                tSubs.any { it.contains(teacherQuery, true) }
            val bOk = teacherBlockFilter == s.allBlocks || teacherBlockFilter == "All Blocks" || t.block.equals(teacherBlockFilter, true)
            qOk && bOk
        }
    }

    val navItems = listOf(
        Triple(0, s.navHome, Icons.Filled.Dashboard),
        Triple(1, s.navVacancies, Icons.Filled.PostAdd),
        Triple(2, s.navTeachers, Icons.Filled.Groups),
        Triple(3, s.navMessages, Icons.Filled.Forum),
        Triple(4, s.navMembership, Icons.Filled.WorkspacePremium)
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 680.dp
        val content: @Composable (Modifier) -> Unit = { mod ->
            when (tab) {
                0 -> LazyColumn(modifier = mod.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    item {
                        ElevatedCard(shape = RoundedCornerShape(20.dp), colors = CardDefaults.elevatedCardColors(containerColor = NavyPrimary)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(schoolProfile?.schoolName ?: user.fullName, style = MaterialTheme.typography.titleLarge, color = PureWhite, modifier = Modifier.weight(1f))
                                    StatusBadge(
                                        text = if (isVerified) s.verificationApproved else s.verificationPending,
                                        containerColor = if (isVerified) VerifiedGreen else PendingAmber,
                                        contentColor = PureWhite
                                    )
                                }
                                Text("${schoolProfile?.block ?: "Purnia"} • Principal: ${schoolProfile?.principalName ?: user.fullName}", style = MaterialTheme.typography.bodySmall, color = SkyBright)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = onEditProfile, colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite), border = BorderStroke(1.dp, SkyBright)) {
                                        Text(s.schoolProfile)
                                    }
                                    OutlinedButton(onClick = onSignOut, colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite), border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.4f))) {
                                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(s.signOut)
                                    }
                                }
                            }
                        }
                    }
                    if (!isVerified) {
                        item {
                            Surface(color = PendingAmberBg, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, PendingAmber.copy(alpha = 0.4f))) {
                                Text(s.verificationRequiredNote, style = MaterialTheme.typography.bodySmall, color = PendingAmber, modifier = Modifier.padding(14.dp))
                            }
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatMetricCard(s.navVacancies, myVacancies.size.toString(), Icons.Filled.Work, SkyPrimary, Modifier.weight(1f))
                            StatMetricCard(s.receivedApplications, myApplications.size.toString(), Icons.Filled.Inbox, VerifiedGreen, Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatMetricCard(s.shortlisted, shortlisted.size.toString(), Icons.Filled.Star, NavyPrimary, Modifier.weight(1f))
                            StatMetricCard(s.interviews, myInterviews.size.toString(), Icons.Filled.Event, PendingAmber, Modifier.weight(1f))
                        }
                    }
                    item {
                        Text(s.receivedApplications, style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                    }
                    if (myApplications.isEmpty()) {
                        item { EmptyStateCard("No Applications Yet", "Applications from qualified Purnia teachers will appear here.", showArtwork = false) }
                    } else {
                        items(myApplications, key = { it.id }) { app ->
                            val teacher = state.allTeachers.firstOrNull { it.userId == app.teacherId }
                            val vac = myVacancies.firstOrNull { it.id == app.vacancyId }
                            OutlinedCard(shape = RoundedCornerShape(16.dp)) {
                                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(teacher?.fullName ?: "Teacher", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                            Text("${vac?.jobTitle ?: ""} • ${teacher?.block ?: ""}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                        }
                                        MatchScoreChip(app.matchScore)
                                    }
                                    StatusBadge(app.status, SkyContainer, NavyPrimary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { vm.updateApplicationStatus(app, ApplicationStatus.SHORTLISTED, schoolProfile?.schoolName ?: user.fullName) },
                                            modifier = Modifier.weight(1f)
                                        ) { Text(s.shortlist, maxLines = 1) }
                                        OutlinedButton(
                                            onClick = { vm.updateApplicationStatus(app, ApplicationStatus.REJECTED, schoolProfile?.schoolName ?: user.fullName) },
                                            modifier = Modifier.weight(1f)
                                        ) { Text(s.reject, maxLines = 1) }
                                    }
                                    if (teacher != null) {
                                        OutlinedButton(
                                            onClick = { interviewTarget = teacher to vac },
                                            modifier = Modifier.fillMaxWidth()
                                        ) { Text(s.inviteInterview) }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> LazyColumn(modifier = mod.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Button(
                            onClick = {
                                if (!isVerified) vm.showMessage(s.verificationRequiredNote, true)
                                else showPostDialog = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = if (isVerified) NavyPrimary else TextSecondary),
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("post_vacancy_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(s.postNewVacancy)
                        }
                    }
                    if (myVacancies.isEmpty()) {
                        item { EmptyStateCard(s.emptyVacanciesTitle, s.emptyVacanciesBody) }
                    } else {
                        items(myVacancies, key = { it.id }) { v ->
                            OutlinedCard(shape = RoundedCornerShape(16.dp)) {
                                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(v.jobTitle, style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                                        StatusBadge(
                                            v.status,
                                            if (v.status == VacancyStatus.OPEN) VerifiedGreenBg else RejectedRedBg,
                                            if (v.status == VacancyStatus.OPEN) VerifiedGreen else RejectedRed
                                        )
                                    }
                                    Text("${v.subject} • Classes ${v.requiredClasses} • ${v.schoolBlock}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    Text("${MatchingEngine.formatInr(v.minSalaryMonthly)} – ${MatchingEngine.formatInr(v.maxSalaryMonthly)} / mo", style = MaterialTheme.typography.labelLarge, color = VerifiedGreen)
                                    Text("Deadline: ${formatDateShort(v.deadlineMillis)}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
                2 -> Column(modifier = mod.fillMaxSize()) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = teacherQuery,
                            onValueChange = { teacherQuery = it },
                            placeholder = { Text("Search name, subject, qualification…") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        SelectorDropdown(
                            label = s.block,
                            selected = teacherBlockFilter,
                            options = listOf(s.allBlocks) + state.localities.map { it.blockName },
                            onSelected = { teacherBlockFilter = it }
                        )
                    }
                    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (filteredTeachers.isEmpty()) {
                            item { EmptyStateCard(s.emptyTeachersTitle, s.emptyTeachersBody) }
                        } else {
                            items(filteredTeachers, key = { it.userId }) { t ->
                                val tSubs = state.allTeacherSubjects.filter { it.teacherId == t.userId }.map { it.subject }
                                val tClasses = state.allTeacherClasses.filter { it.teacherId == t.userId }.map { it.classRange }
                                val isShort = t.userId in shortlistedIds
                                val bestMatch = myVacancies.firstOrNull { it.status == VacancyStatus.OPEN }?.let {
                                    MatchingEngine.calculateMatch(t, tSubs, tClasses, it)
                                }
                                ElevatedCard(shape = RoundedCornerShape(18.dp)) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                                            Column(Modifier.weight(1f)) {
                                                Text(t.fullName, style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                                                Text("${t.highestQualification} • ${t.experienceYears} yrs • ${t.block}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                            }
                                            if (bestMatch != null) MatchScoreChip(bestMatch.totalPercent)
                                        }
                                        if (tSubs.isNotEmpty()) Text("Subjects: ${tSubs.joinToString()}", style = MaterialTheme.typography.bodySmall)
                                        if (t.expectedSalary > 0) Text("Expected: ${MatchingEngine.formatInr(t.expectedSalary)}/mo (${if (t.isNegotiable) s.negotiable else s.nonNegotiable})", style = MaterialTheme.typography.labelMedium, color = VerifiedGreen)
                                        if (t.privacyHideContact) {
                                            Text(s.privacyProtectedNote, style = MaterialTheme.typography.labelSmall, color = SkyPrimary)
                                        } else {
                                            Text("Mobile: ${t.mobile}", style = MaterialTheme.typography.labelSmall, color = NavyPrimary)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(onClick = { vm.toggleShortlist(user.id, t.userId, isShort) }, modifier = Modifier.weight(1f)) {
                                                Text(if (isShort) s.shortlisted else s.shortlist, maxLines = 1)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    vm.openConversation(
                                                        teacherId = t.userId,
                                                        teacherName = t.fullName,
                                                        schoolId = user.id,
                                                        schoolName = schoolProfile?.schoolName ?: user.fullName,
                                                        initialMessage = "Hello ${t.fullName}, we would like to connect regarding a teaching opportunity.",
                                                        senderId = user.id,
                                                        senderName = schoolProfile?.schoolName ?: user.fullName,
                                                        onReady = onOpenConversation
                                                    )
                                                },
                                                modifier = Modifier.weight(1f)
                                            ) { Text(s.contactRequest, maxLines = 1) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                3 -> LazyColumn(modifier = mod.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item { Text("Messages & Interviews", style = MaterialTheme.typography.titleMedium, color = NavyPrimary) }
                    if (myConversations.isEmpty()) item { EmptyStateCard(s.emptyMessagesTitle, "Start a conversation with a teacher from the Teachers tab.", showArtwork = false) }
                    else items(myConversations, key = { it.id }) { c ->
                        OutlinedCard(modifier = Modifier.fillMaxWidth().clickable { onOpenConversation(c) }, shape = RoundedCornerShape(14.dp)) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(c.teacherName, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                    Text(c.lastMessageText.ifBlank { "Open conversation" }, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1)
                                }
                                StatusBadge(if (c.contactApproved) "Contact OK" else "Private", SkyContainer, NavyPrimary)
                            }
                        }
                    }
                    if (myInterviews.isNotEmpty()) {
                        item { Text(s.interviews, style = MaterialTheme.typography.titleMedium, color = NavyPrimary) }
                        items(myInterviews, key = { it.id }) { inv ->
                            OutlinedCard(shape = RoundedCornerShape(14.dp)) {
                                Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                                    Text("${inv.teacherName} • ${inv.status}", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                    Text("${inv.scheduledDateText} • ${inv.venueOrMode}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
                else -> MembershipAndPaymentContent(
                    user = user,
                    membership = membership,
                    payments = myPayments,
                    ownerQrUri = state.ownerQrUri,
                    membershipPriceInr = state.membershipPriceInr,
                    paymentGateway = vm.paymentGateway,
                    onSubmitPayment = { amt, utr, dt, uri -> vm.submitPayment(user, amt, utr, dt, uri) },
                    onShowMessage = vm::showMessage,
                    onOpenPolicies = { showPolicies = true },
                    modifier = mod
                )
            }
        }

        Scaffold(
            topBar = {
                BaisiTopBar(
                    title = schoolProfile?.schoolName ?: s.brandShort,
                    subtitle = if (isVerified) s.verificationApproved else s.verificationPending,
                    currentLanguage = state.language,
                    onLanguageSelect = vm::setLanguage
                )
            },
            bottomBar = {
                if (!isWide) {
                    NavigationBar(containerColor = PureWhite) {
                        navItems.forEach { (idx, label, icon) ->
                            NavigationBarItem(
                                selected = tab == idx,
                                onClick = { tab = idx },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("school_nav_$idx")
                            )
                        }
                    }
                }
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { padding ->
            if (isWide) {
                Row(modifier = Modifier.fillMaxSize().padding(padding)) {
                    NavigationRail(containerColor = PureWhite) {
                        navItems.forEach { (idx, label, icon) ->
                            NavigationRailItem(selected = tab == idx, onClick = { tab = idx }, icon = { Icon(icon, contentDescription = label) }, label = { Text(label, maxLines = 1) })
                        }
                    }
                    content(Modifier.weight(1f))
                }
            } else {
                content(Modifier.padding(padding))
            }
        }
    }

    if (showPostDialog && schoolProfile != null) {
        PostVacancyDialog(
            school = schoolProfile,
            localities = state.localities,
            onDismiss = { showPostDialog = false },
            onPublish = { vac ->
                vm.publishVacancy(vac) { showPostDialog = false }
            }
        )
    }
    interviewTarget?.let { (teacher, vac) ->
        InterviewInviteDialog(
            teacherName = teacher.fullName,
            onDismiss = { interviewTarget = null },
            onSend = { dateText, venue, msg ->
                vm.sendInterviewInvite(
                    InterviewInvitationEntity(
                        id = "int_${UUID.randomUUID().toString().take(10)}",
                        vacancyId = vac?.id.orEmpty(),
                        schoolId = user.id,
                        schoolName = schoolProfile?.schoolName ?: user.fullName,
                        teacherId = teacher.userId,
                        teacherName = teacher.fullName,
                        scheduledDateText = dateText,
                        venueOrMode = venue,
                        message = msg
                    )
                )
                interviewTarget = null
            }
        )
    }
    if (showPolicies) PoliciesComplianceDialog { showPolicies = false }
}

@Composable
private fun PostVacancyDialog(
    school: SchoolProfileEntity,
    localities: List<LocalityEntity>,
    onDismiss: () -> Unit,
    onPublish: (VacancyEntity) -> Unit
) {
    val s = LocalAppStrings.current
    val blocks = remember(localities) { localities.map { it.blockName }.ifEmpty { BaisiDatabase.INITIAL_PURNIA_BLOCKS } }
    var jobTitle by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf(SUBJECT_OPTIONS.first()) }
    var classes by remember { mutableStateOf("6–8") }
    var teachersNeeded by remember { mutableStateOf("1") }
    var minQual by remember { mutableStateOf("Graduate") }
    var expYears by remember { mutableStateOf("1") }
    var minSalary by remember { mutableStateOf("") }
    var maxSalary by remember { mutableStateOf("") }
    var medium by remember { mutableStateOf("Both") }
    var employment by remember { mutableStateOf("Full-time") }
    var block by remember { mutableStateOf(school.block) }
    var deadlineDays by remember { mutableStateOf("15") }
    var desc by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.postNewVacancy) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = jobTitle, onValueChange = { jobTitle = it }, label = { Text(s.jobTitle) }, singleLine = true)
                SelectorDropdown(label = "Subject", selected = subject, options = SUBJECT_OPTIONS, onSelected = { subject = it })
                SelectorDropdown(label = "Classes", selected = classes, options = CLASS_OPTIONS, onSelected = { classes = it })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = minSalary, onValueChange = { minSalary = it.filter(Char::isDigit).take(6) }, label = { Text("Min ₹*") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = maxSalary, onValueChange = { maxSalary = it.filter(Char::isDigit).take(6) }, label = { Text("Max ₹*") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                }
                SelectorDropdown(label = s.minQualification, selected = minQual, options = QUALIFICATION_OPTIONS, onSelected = { minQual = it })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = expYears, onValueChange = { expYears = it.filter(Char::isDigit).take(2) }, label = { Text("Exp Yrs") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = teachersNeeded, onValueChange = { teachersNeeded = it.filter(Char::isDigit).take(2) }, label = { Text("Seats") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                }
                SelectorDropdown(label = s.teachingMedium, selected = medium, options = MEDIUM_OPTIONS, onSelected = { medium = it })
                SelectorDropdown(label = s.employmentPreference, selected = employment, options = EMPLOYMENT_OPTIONS, onSelected = { employment = it })
                SelectorDropdown(label = s.block, selected = block, options = blocks, onSelected = { block = it })
                OutlinedTextField(value = deadlineDays, onValueChange = { deadlineDays = it.filter(Char::isDigit).take(3) }, label = { Text(s.deadlineDays) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, minLines = 2)
                if (error != null) Text(error!!, color = RejectedRed, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                val minS = minSalary.toIntOrNull() ?: 0
                val maxS = maxSalary.toIntOrNull() ?: 0
                val days = (deadlineDays.toLongOrNull() ?: 15L).coerceIn(1L, 180L)
                when {
                    jobTitle.isBlank() -> error = "Job title is required."
                    minS <= 0 || maxS <= 0 -> error = s.salaryRequiredError
                    maxS < minS -> error = "Max salary must be ≥ Min salary."
                    else -> {
                        error = null
                        onPublish(
                            VacancyEntity(
                                id = "vac_${UUID.randomUUID().toString().take(10)}",
                                schoolId = school.userId,
                                schoolName = school.schoolName,
                                schoolBlock = block,
                                schoolDistrict = school.district,
                                jobTitle = jobTitle.trim(),
                                subject = subject,
                                requiredClasses = classes,
                                teachersRequired = (teachersNeeded.toIntOrNull() ?: 1).coerceAtLeast(1),
                                minQualification = minQual,
                                requiredExperienceYears = expYears.toIntOrNull() ?: 0,
                                minSalaryMonthly = minS,
                                maxSalaryMonthly = maxS,
                                employmentType = employment,
                                teachingMedium = medium,
                                schoolAddress = school.fullAddress,
                                jobDescription = desc.trim(),
                                deadlineMillis = System.currentTimeMillis() + days * 24L * 60L * 60L * 1000L
                            )
                        )
                    }
                }
            }) { Text("Publish") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } }
    )
}

@Composable
private fun InterviewInviteDialog(
    teacherName: String,
    onDismiss: () -> Unit,
    onSend: (dateText: String, venue: String, message: String) -> Unit
) {
    var dateText by remember { mutableStateOf("Tomorrow, 10:30 AM") }
    var venue by remember { mutableStateOf("School Campus") }
    var message by remember { mutableStateOf("Please bring original qualification documents.") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Invite $teacherName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = dateText, onValueChange = { dateText = it }, label = { Text("Date & Time") }, singleLine = true)
                OutlinedTextField(value = venue, onValueChange = { venue = it }, label = { Text("Venue / Mode") }, singleLine = true)
                OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Message") }, minLines = 2)
            }
        },
        confirmButton = { Button(onClick = { onSend(dateText, venue, message) }) { Text("Send Invite") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
