package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.BaisiUiState
import com.example.ui.BaisiViewModel
import com.example.ui.components.*
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.*

@Composable
fun TeacherDashboardScreen(
    user: UserEntity,
    state: BaisiUiState,
    vm: BaisiViewModel,
    onEditProfile: () -> Unit,
    onOpenVacancy: (VacancyEntity, MatchBreakdown?) -> Unit,
    onOpenConversation: (ConversationEntity) -> Unit,
    onSignOut: () -> Unit
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var showPolicies by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showComplaintDialog by remember { mutableStateOf(false) }

    val teacherProfile = state.allTeachers.firstOrNull { it.userId == user.id }
    val teacherSubjects = remember(state.allTeacherSubjects, user.id) {
        state.allTeacherSubjects.filter { it.teacherId == user.id }.map { it.subject }
    }
    val teacherClasses = remember(state.allTeacherClasses, user.id) {
        state.allTeacherClasses.filter { it.teacherId == user.id }.map { it.classRange }
    }
    val savedJobs by vm.repo.observeSavedJobs(user.id).collectAsState(initial = emptyList())
    val myApplications by vm.repo.observeTeacherApplications(user.id).collectAsState(initial = emptyList())
    val myInterviews by vm.repo.observeTeacherInterviews(user.id).collectAsState(initial = emptyList())
    val myConversations by vm.repo.observeUserConversations(user.id).collectAsState(initial = emptyList())
    val myNotifications by vm.repo.observeNotifications(user.id).collectAsState(initial = emptyList())
    val myPayments by vm.repo.observeUserPayments(user.id).collectAsState(initial = emptyList())
    val membership = state.allMemberships.firstOrNull { it.userId == user.id }

    val savedIds = remember(savedJobs) { savedJobs.map { it.vacancyId }.toSet() }
    val appliedIds = remember(myApplications) { myApplications.map { it.vacancyId }.toSet() }

    val openVacancies = remember(state.allVacancies) {
        val now = System.currentTimeMillis()
        state.allVacancies.filter { it.status == VacancyStatus.OPEN && it.adminApproved && it.deadlineMillis >= now }
    }

    val matchedVacancies = remember(openVacancies, teacherProfile, teacherSubjects, teacherClasses) {
        openVacancies.map { v ->
            val match = if (teacherProfile != null) {
                MatchingEngine.calculateMatch(teacherProfile, teacherSubjects, teacherClasses, v)
            } else null
            v to match
        }.sortedByDescending { it.second?.totalPercent ?: 0 }
    }

    // Filters
    var filterQuery by remember { mutableStateOf("") }
    var filterBlock by remember { mutableStateOf(s.allBlocks) }
    var filterSubject by remember { mutableStateOf("All") }
    var filterMedium by remember { mutableStateOf("All") }
    var filterEmployment by remember { mutableStateOf("All") }

    val filteredJobs = remember(matchedVacancies, filterQuery, filterBlock, filterSubject, filterMedium, filterEmployment) {
        matchedVacancies.filter { (v, _) ->
            val qOk = filterQuery.isBlank() ||
                v.jobTitle.contains(filterQuery, true) ||
                v.schoolName.contains(filterQuery, true) ||
                v.subject.contains(filterQuery, true)
            val bOk = filterBlock == s.allBlocks || filterBlock == "All Blocks" || v.schoolBlock.equals(filterBlock, true)
            val sOk = filterSubject == "All" || v.subject.equals(filterSubject, true)
            val mOk = filterMedium == "All" || v.teachingMedium.equals(filterMedium, true) || v.teachingMedium.equals("Both", true)
            val eOk = filterEmployment == "All" || v.employmentType.equals(filterEmployment, true)
            qOk && bOk && sOk && mOk && eOk
        }
    }

    val navItems = listOf(
        Triple(0, s.navHome, Icons.Filled.Home),
        Triple(1, s.navJobs, Icons.Filled.Work),
        Triple(2, s.navActivity, Icons.Filled.Inbox),
        Triple(3, s.navMembership, Icons.Filled.WorkspacePremium),
        Triple(4, s.navProfile, Icons.Filled.Person)
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 680.dp
        val content: @Composable (Modifier) -> Unit = { mod ->
            when (tab) {
                0 -> TeacherHomeTab(
                    user = user,
                    profile = teacherProfile,
                    membership = membership,
                    openCount = openVacancies.size,
                    appliedCount = myApplications.size,
                    savedCount = savedJobs.size,
                    interviewCount = myInterviews.size,
                    recommended = matchedVacancies.take(5),
                    savedIds = savedIds,
                    appliedIds = appliedIds,
                    onEditProfile = onEditProfile,
                    onExploreJobs = { tab = 1 },
                    onOpenMembership = { tab = 3 },
                    onOpenVacancy = onOpenVacancy,
                    onToggleSave = { v -> vm.toggleSaveJob(user.id, v.id, v.id in savedIds) },
                    onShare = { v -> shareVacancyText(context, v) },
                    modifier = mod
                )
                1 -> Column(modifier = mod.fillMaxSize()) {
                    // Search & Filters Header
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = filterQuery,
                            onValueChange = { filterQuery = it },
                            placeholder = { Text("${s.search} subject, school, title…") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("teacher_job_search")
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = filterBlock != s.allBlocks && filterBlock != "All Blocks",
                                    onClick = {
                                        val nextIdx = (listOf(s.allBlocks) + state.localities.map { it.blockName }).let { list ->
                                            val cur = list.indexOf(filterBlock)
                                            list[(cur + 1) % list.size]
                                        }
                                        filterBlock = nextIdx
                                    },
                                    label = { Text(filterBlock) }
                                )
                            }
                            item {
                                FilterChip(
                                    selected = filterSubject != "All",
                                    onClick = {
                                        val list = listOf("All") + SUBJECT_OPTIONS
                                        filterSubject = list[(list.indexOf(filterSubject) + 1) % list.size]
                                    },
                                    label = { Text("Subj: $filterSubject") }
                                )
                            }
                            item {
                                FilterChip(
                                    selected = filterMedium != "All",
                                    onClick = {
                                        val list = listOf("All") + MEDIUM_OPTIONS
                                        filterMedium = list[(list.indexOf(filterMedium) + 1) % list.size]
                                    },
                                    label = { Text("Med: $filterMedium") }
                                )
                            }
                            item {
                                FilterChip(
                                    selected = filterEmployment != "All",
                                    onClick = {
                                        val list = listOf("All") + EMPLOYMENT_OPTIONS
                                        filterEmployment = list[(list.indexOf(filterEmployment) + 1) % list.size]
                                    },
                                    label = { Text(filterEmployment) }
                                )
                            }
                        }
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (filteredJobs.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = s.emptyVacanciesTitle,
                                    body = s.emptyVacanciesBody
                                )
                            }
                        } else {
                            items(filteredJobs, key = { it.first.id }) { (v, m) ->
                                VacancyCardItem(
                                    vacancy = v,
                                    match = m,
                                    isSaved = v.id in savedIds,
                                    hasApplied = v.id in appliedIds,
                                    onClick = { onOpenVacancy(v, m) },
                                    onToggleSave = { vm.toggleSaveJob(user.id, v.id, v.id in savedIds) },
                                    onShare = { shareVacancyText(context, v) }
                                )
                            }
                        }
                    }
                }
                2 -> TeacherActivityTab(
                    savedVacancies = matchedVacancies.filter { it.first.id in savedIds },
                    applications = myApplications,
                    allVacancies = state.allVacancies,
                    interviews = myInterviews,
                    conversations = myConversations,
                    notifications = myNotifications,
                    onOpenVacancy = onOpenVacancy,
                    onRespondInterview = { id, st -> vm.respondToInterview(id, st) },
                    onOpenConversation = onOpenConversation,
                    onMarkRead = { vm.markNotificationsRead(user.id) },
                    modifier = mod
                )
                3 -> MembershipAndPaymentContent(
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
                else -> TeacherProfileTab(
                    user = user,
                    profile = teacherProfile,
                    subjects = teacherSubjects,
                    classes = teacherClasses,
                    onEditProfile = onEditProfile,
                    onRaiseComplaint = { showComplaintDialog = true },
                    onOpenPolicies = { showPolicies = true },
                    onDeleteAccount = { showDeleteDialog = true },
                    onSignOut = onSignOut,
                    modifier = mod
                )
            }
        }

        Scaffold(
            topBar = {
                BaisiTopBar(
                    title = s.brandShort,
                    subtitle = "${s.roleTeacherTitle} • ${teacherProfile?.block ?: "Purnia"}",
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
                                modifier = Modifier.testTag("teacher_nav_$idx")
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
                            NavigationRailItem(
                                selected = tab == idx,
                                onClick = { tab = idx },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label, maxLines = 1) }
                            )
                        }
                    }
                    content(Modifier.weight(1f))
                }
            } else {
                content(Modifier.padding(padding))
            }
        }
    }

    if (showPolicies) PoliciesComplianceDialog { showPolicies = false }
    if (showComplaintDialog) {
        ComplaintDialog(
            onDismiss = { showComplaintDialog = false },
            onSubmit = { subj, desc ->
                vm.submitComplaint(user, subj, desc)
                showComplaintDialog = false
            }
        )
    }
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(s.deleteAccount) },
            text = { Text(s.deleteAccountConfirm) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    vm.deleteAccount(user.id, onSignOut)
                }) { Text(s.delete, color = RejectedRed) }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text(s.cancel) } }
        )
    }
}

@Composable
private fun TeacherHomeTab(
    user: UserEntity,
    profile: TeacherProfileEntity?,
    membership: MembershipEntity?,
    openCount: Int,
    appliedCount: Int,
    savedCount: Int,
    interviewCount: Int,
    recommended: List<Pair<VacancyEntity, MatchBreakdown?>>,
    savedIds: Set<String>,
    appliedIds: Set<String>,
    onEditProfile: () -> Unit,
    onExploreJobs: () -> Unit,
    onOpenMembership: () -> Unit,
    onOpenVacancy: (VacancyEntity, MatchBreakdown?) -> Unit,
    onToggleSave: (VacancyEntity) -> Unit,
    onShare: (VacancyEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val isActivePlan = membership != null && membership.status == "ACTIVE" && membership.expiryDateMillis > System.currentTimeMillis()
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ElevatedCard(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = NavyPrimary)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Namaste, ${profile?.fullName ?: user.fullName}",
                        style = MaterialTheme.typography.titleLarge,
                        color = PureWhite
                    )
                    Text(
                        "${profile?.highestQualification ?: "Profile Incomplete"} • ${profile?.block ?: "Purnia"}, Bihar",
                        style = MaterialTheme.typography.bodySmall,
                        color = SkyBright
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusBadge(
                            text = if (isActivePlan) "Premium Active" else "Free Account",
                            containerColor = if (isActivePlan) VerifiedGreen else SkyBright,
                            contentColor = if (isActivePlan) PureWhite else NavyDeep
                        )
                        if (profile == null) {
                            TextButton(onClick = onEditProfile) {
                                Text("Complete Profile →", color = PureWhite)
                            }
                        }
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatMetricCard(s.activeVacancies, openCount.toString(), Icons.Filled.Work, SkyPrimary, Modifier.weight(1f))
                StatMetricCard(s.appliedJobs, appliedCount.toString(), Icons.Filled.Send, VerifiedGreen, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatMetricCard(s.savedJobs, savedCount.toString(), Icons.Filled.Bookmark, NavyPrimary, Modifier.weight(1f))
                StatMetricCard(s.interviews, interviewCount.toString(), Icons.Filled.Event, PendingAmber, Modifier.weight(1f))
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(s.recommendedJobs, style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                TextButton(onClick = onExploreJobs) { Text(s.findJobs) }
            }
        }
        if (recommended.isEmpty()) {
            item {
                EmptyStateCard(
                    title = s.emptyVacanciesTitle,
                    body = s.emptyVacanciesBody,
                    actionLabel = s.renewMembership,
                    onAction = onOpenMembership
                )
            }
        } else {
            items(recommended, key = { it.first.id }) { (v, m) ->
                VacancyCardItem(
                    vacancy = v,
                    match = m,
                    isSaved = v.id in savedIds,
                    hasApplied = v.id in appliedIds,
                    onClick = { onOpenVacancy(v, m) },
                    onToggleSave = { onToggleSave(v) },
                    onShare = { onShare(v) }
                )
            }
        }
    }
}

@Composable
fun VacancyCardItem(
    vacancy: VacancyEntity,
    match: MatchBreakdown?,
    isSaved: Boolean,
    hasApplied: Boolean,
    onClick: () -> Unit,
    onToggleSave: () -> Unit,
    onShare: () -> Unit
) {
    val s = LocalAppStrings.current
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("vacancy_card_${vacancy.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = PureWhite),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(vacancy.jobTitle, style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                    Text(vacancy.schoolName, style = MaterialTheme.typography.bodySmall, color = SkyPrimary, fontWeight = FontWeight.SemiBold)
                }
                if (match != null) MatchScoreChip(match.totalPercent)
            }
            Text(
                "${vacancy.subject} • Classes ${vacancy.requiredClasses} • ${vacancy.schoolBlock}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Surface(color = VerifiedGreenBg, shape = RoundedCornerShape(8.dp)) {
                Text(
                    text = "${MatchingEngine.formatInr(vacancy.minSalaryMonthly)} – ${MatchingEngine.formatInr(vacancy.maxSalaryMonthly)} / month",
                    style = MaterialTheme.typography.labelMedium,
                    color = VerifiedGreen,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            if (match != null) {
                Text(
                    text = if (s.language == AppLanguage.HINDI) match.salaryLabelHi else match.salaryLabelEn,
                    style = MaterialTheme.typography.labelSmall,
                    color = NavyContainer
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                StatusBadge(
                    text = if (hasApplied) s.appliedLabel else vacancy.employmentType,
                    containerColor = if (hasApplied) VerifiedGreenBg else SkyContainer,
                    contentColor = if (hasApplied) VerifiedGreen else NavyPrimary
                )
                Row {
                    IconButton(onClick = onToggleSave) {
                        Icon(if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder, contentDescription = s.saveJob, tint = NavyPrimary)
                    }
                    IconButton(onClick = onShare) {
                        Icon(Icons.Filled.Share, contentDescription = s.shareJob, tint = SkyPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun TeacherActivityTab(
    savedVacancies: List<Pair<VacancyEntity, MatchBreakdown?>>,
    applications: List<JobApplicationEntity>,
    allVacancies: List<VacancyEntity>,
    interviews: List<InterviewInvitationEntity>,
    conversations: List<ConversationEntity>,
    notifications: List<NotificationEntity>,
    onOpenVacancy: (VacancyEntity, MatchBreakdown?) -> Unit,
    onRespondInterview: (String, String) -> Unit,
    onOpenConversation: (ConversationEntity) -> Unit,
    onMarkRead: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    var subTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(s.appliedJobs, s.savedJobs, s.interviews, s.navMessages, s.notifications)

    Column(modifier = modifier.fillMaxSize()) {
        PrimaryScrollableTabRow(selectedTabIndex = subTab, edgePadding = 12.dp, containerColor = PureWhite) {
            tabs.forEachIndexed { idx, title ->
                Tab(selected = subTab == idx, onClick = { subTab = idx }, text = { Text(title, maxLines = 1) })
            }
        }
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (subTab) {
                0 -> if (applications.isEmpty()) item { EmptyStateCard(s.appliedJobs, "Your submitted job applications and live status appear here.", showArtwork = false) }
                else items(applications, key = { it.id }) { app ->
                    val vac = allVacancies.firstOrNull { it.id == app.vacancyId }
                    OutlinedCard(shape = RoundedCornerShape(14.dp)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(vac?.jobTitle ?: "Vacancy", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                StatusBadge(app.status, SkyContainer, NavyPrimary)
                            }
                            Text("${vac?.schoolName ?: ""} • Match: ${app.matchScore}%", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
                1 -> if (savedVacancies.isEmpty()) item { EmptyStateCard(s.savedJobs, "Save vacancies to revisit them later.", showArtwork = false) }
                else items(savedVacancies, key = { it.first.id }) { (v, m) ->
                    VacancyCardItem(v, m, true, false, { onOpenVacancy(v, m) }, {}, {})
                }
                2 -> if (interviews.isEmpty()) item { EmptyStateCard(s.interviews, "School interview invitations will appear here.", showArtwork = false) }
                else items(interviews, key = { it.id }) { inv ->
                    OutlinedCard(shape = RoundedCornerShape(14.dp)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(inv.schoolName, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                StatusBadge(inv.status, PendingAmberBg, PendingAmber)
                            }
                            Text("${inv.scheduledDateText} • ${inv.venueOrMode}", style = MaterialTheme.typography.bodySmall)
                            if (inv.message.isNotBlank()) Text(inv.message, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            if (inv.status == "INVITED") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { onRespondInterview(inv.id, "ACCEPTED") }, modifier = Modifier.weight(1f)) { Text("Accept") }
                                    OutlinedButton(onClick = { onRespondInterview(inv.id, "DECLINED") }, modifier = Modifier.weight(1f)) { Text("Decline") }
                                }
                            }
                        }
                    }
                }
                3 -> if (conversations.isEmpty()) item { EmptyStateCard(s.emptyMessagesTitle, "Schools can message you after you apply or approve contact.", showArtwork = false) }
                else items(conversations, key = { it.id }) { c ->
                    OutlinedCard(modifier = Modifier.fillMaxWidth().clickable { onOpenConversation(c) }, shape = RoundedCornerShape(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.schoolName, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                Text(c.lastMessageText.ifBlank { "Tap to open chat" }, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1)
                            }
                            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = SkyPrimary)
                        }
                    }
                }
                else -> {
                    if (notifications.isNotEmpty()) {
                        item {
                            TextButton(onClick = onMarkRead) { Text("Mark all as read") }
                        }
                    }
                    if (notifications.isEmpty()) item { EmptyStateCard(s.emptyNotificationsTitle, "Updates on matching vacancies, interviews, and payments appear here.", showArtwork = false) }
                    else items(notifications, key = { it.id }) { n ->
                        Surface(
                            color = if (n.isRead) PureWhite else SkyContainer,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SurfaceOutline)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(n.title, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                Text(n.body, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TeacherProfileTab(
    user: UserEntity,
    profile: TeacherProfileEntity?,
    subjects: List<String>,
    classes: List<String>,
    onEditProfile: () -> Unit,
    onRaiseComplaint: () -> Unit,
    onOpenPolicies: () -> Unit,
    onDeleteAccount: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    LazyColumn(modifier = modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            ElevatedCard(shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(modifier = Modifier.size(56.dp), shape = CircleShape, color = SkyContainer) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(user.fullName.take(1).uppercase(), style = MaterialTheme.typography.headlineSmall, color = NavyPrimary)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile?.fullName ?: user.fullName, style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                            Text("${user.mobile} • ${profile?.block ?: "Purnia"}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        StatusBadge(
                            if (profile?.privacyHideContact != false) "Private" else "Visible",
                            SkyContainer,
                            NavyPrimary
                        )
                    }
                    if (profile != null) {
                        Text("${profile.highestQualification} • Exp: ${profile.experienceYears} yrs • ${profile.teachingMedium}", style = MaterialTheme.typography.bodySmall)
                        if (subjects.isNotEmpty()) Text("Subjects: ${subjects.joinToString()}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        if (classes.isNotEmpty()) Text("Classes: ${classes.joinToString()}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        if (profile.expectedSalary > 0) Text("Expected Salary: ${MatchingEngine.formatInr(profile.expectedSalary)}/mo", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = VerifiedGreen)
                    }
                    Button(onClick = onEditProfile, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (profile == null) "Complete Profile" else "${s.edit} ${s.myProfile}")
                    }
                }
            }
        }
        item {
            OutlinedCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onRaiseComplaint), shape = RoundedCornerShape(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.SupportAgent, contentDescription = null, tint = SkyPrimary)
                    Text(s.raiseComplaint, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                }
            }
        }
        item {
            OutlinedCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenPolicies), shape = RoundedCornerShape(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Policy, contentDescription = null, tint = NavyPrimary)
                    Text(s.policiesTitle, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                }
            }
        }
        item {
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(s.signOut)
            }
        }
        item {
            TextButton(onClick = onDeleteAccount, modifier = Modifier.fillMaxWidth()) {
                Text(s.deleteAccount, color = RejectedRed)
            }
        }
    }
}

@Composable
fun ComplaintDialog(onDismiss: () -> Unit, onSubmit: (subject: String, details: String) -> Unit) {
    var subject by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Raise Complaint / Support Ticket") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true)
                OutlinedTextField(value = details, onValueChange = { details = it }, label = { Text("Details") }, minLines = 3)
            }
        },
        confirmButton = {
            Button(onClick = { if (subject.isNotBlank()) onSubmit(subject, details) }) { Text("Submit") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

fun shareVacancyText(context: android.content.Context, vacancy: VacancyEntity) {
    val text = "${vacancy.jobTitle} at ${vacancy.schoolName}\n" +
        "Location: ${vacancy.schoolBlock}, ${vacancy.schoolDistrict}\n" +
        "Subject: ${vacancy.subject} | Classes: ${vacancy.requiredClasses}\n" +
        "Salary: ₹${vacancy.minSalaryMonthly}–₹${vacancy.maxSalaryMonthly}/month\n" +
        "Shared via Baisi Teacher Connect"
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    try {
        context.startActivity(Intent.createChooser(intent, "Share Vacancy"))
    } catch (_: Exception) {}
}
