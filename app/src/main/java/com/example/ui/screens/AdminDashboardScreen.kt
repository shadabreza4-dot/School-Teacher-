package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.*
import com.example.ui.BaisiUiState
import com.example.ui.BaisiViewModel
import com.example.ui.components.*
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.*

@Composable
fun AdminDashboardScreen(
    adminUser: UserEntity,
    state: BaisiUiState,
    vm: BaisiViewModel,
    onSignOut: () -> Unit
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var rejectTarget by remember { mutableStateOf<PaymentEntity?>(null) }
    var showPolicies by remember { mutableStateOf(false) }

    val qrPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {}
            vm.setOwnerQrUri(uri.toString())
        }
    }

    val now = System.currentTimeMillis()
    val activePlans = state.allMemberships.count { it.status == "ACTIVE" && it.expiryDateMillis > now }
    val expiredPlans = state.allMemberships.count { it.expiryDateMillis <= now }
    val verifiedRevenue = state.allPayments.filter { it.status == PaymentStatus.VERIFIED }.sumOf { it.amountInr }
    val pendingPayments = state.allPayments.filter { it.status == PaymentStatus.PENDING }
    val openVacancies = state.allVacancies.count { it.status == VacancyStatus.OPEN && it.deadlineMillis >= now }

    val navItems = listOf(
        Triple(0, s.navOverview, Icons.Filled.Dashboard),
        Triple(1, s.navUsers, Icons.Filled.People),
        Triple(2, s.navVacancies, Icons.Filled.Work),
        Triple(3, s.navPayments, Icons.Filled.Payments),
        Triple(4, s.navMore, Icons.Filled.Tune)
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 680.dp
        val content: @Composable (Modifier) -> Unit = { mod ->
            when (tab) {
                0 -> LazyColumn(modifier = mod.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        ElevatedCard(shape = RoundedCornerShape(20.dp), colors = CardDefaults.elevatedCardColors(containerColor = NavyPrimary)) {
                            Row(modifier = Modifier.fillMaxWidth().padding(18.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.adminPanelTitle, style = MaterialTheme.typography.titleLarge, color = PureWhite)
                                    Text("Purnia District Recruitment Operations", style = MaterialTheme.typography.bodySmall, color = SkyBright)
                                }
                                IconButton(onClick = onSignOut) {
                                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = s.signOut, tint = PureWhite)
                                }
                            }
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatMetricCard(s.totalTeachers, state.allTeachers.size.toString(), Icons.Filled.School, SkyPrimary, Modifier.weight(1f))
                            StatMetricCard(s.totalSchools, state.allSchools.size.toString(), Icons.Filled.Apartment, NavyPrimary, Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatMetricCard(s.activeMemberships, activePlans.toString(), Icons.Filled.WorkspacePremium, VerifiedGreen, Modifier.weight(1f))
                            StatMetricCard(s.expiredMemberships, expiredPlans.toString(), Icons.Filled.Schedule, RejectedRed, Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatMetricCard(s.totalRevenue, MatchingEngine.formatInr(verifiedRevenue), Icons.Filled.CurrencyRupee, VerifiedGreen, Modifier.weight(1f))
                            StatMetricCard(s.pendingPayments, pendingPayments.size.toString(), Icons.Filled.HourglassTop, PendingAmber, Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatMetricCard(s.activeVacancies, openVacancies.toString(), Icons.Filled.Work, SkyPrimary, Modifier.weight(1f))
                            StatMetricCard(s.totalApplications, state.allApplications.size.toString(), Icons.Filled.Assignment, NavyContainer, Modifier.weight(1f))
                        }
                    }
                    item {
                        OutlinedCard(shape = RoundedCornerShape(16.dp)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Owner Google Pay QR (${OwnerPaymentConfig.UPI_ID})", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                if (!state.ownerQrUri.isNullOrBlank()) {
                                    AsyncImage(
                                        model = state.ownerQrUri,
                                        contentDescription = "Owner QR",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxWidth().height(160.dp)
                                    )
                                }
                                Button(
                                    onClick = { qrPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Filled.QrCode2, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(s.attachOriginalQr)
                                }
                            }
                        }
                    }
                }
                1 -> LazyColumn(modifier = mod.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item { Text("School Verification (${state.allSchools.size})", style = MaterialTheme.typography.titleMedium, color = NavyPrimary) }
                    if (state.allSchools.isEmpty()) item { EmptyStateCard("No Schools Registered", "Registered schools will appear here for mandatory verification.", showArtwork = false) }
                    else items(state.allSchools, key = { it.userId }) { sc ->
                        OutlinedCard(shape = RoundedCornerShape(14.dp)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(sc.schoolName, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                    StatusBadge(
                                        sc.verificationStatus,
                                        if (sc.verificationStatus == VerificationStatus.APPROVED) VerifiedGreenBg else PendingAmberBg,
                                        if (sc.verificationStatus == VerificationStatus.APPROVED) VerifiedGreen else PendingAmber
                                    )
                                }
                                Text("${sc.principalName} • ${sc.block} • ${sc.affiliationDetails.ifBlank { sc.schoolType }}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { vm.adminVerifySchool(adminUser.id, sc.userId, VerificationStatus.APPROVED, "Verified by Super Admin") },
                                        modifier = Modifier.weight(1f)
                                    ) { Text(s.approve) }
                                    OutlinedButton(
                                        onClick = { vm.adminVerifySchool(adminUser.id, sc.userId, VerificationStatus.REJECTED, "Incomplete details") },
                                        modifier = Modifier.weight(1f)
                                    ) { Text(s.reject) }
                                }
                            }
                        }
                    }
                    item { Text("Teachers (${state.allTeachers.size})", style = MaterialTheme.typography.titleMedium, color = NavyPrimary) }
                    items(state.allTeachers, key = { it.userId }) { t ->
                        OutlinedCard(shape = RoundedCornerShape(14.dp)) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(t.fullName, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                    Text("${t.highestQualification} • ${t.block}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                TextButton(onClick = { vm.adminSetUserStatus(adminUser.id, t.userId, VerificationStatus.SUSPENDED) }) {
                                    Text(s.suspend, color = RejectedRed)
                                }
                            }
                        }
                    }
                }
                2 -> LazyColumn(modifier = mod.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (state.allVacancies.isEmpty()) item { EmptyStateCard(s.emptyVacanciesTitle, s.emptyVacanciesBody, showArtwork = false) }
                    else items(state.allVacancies, key = { it.id }) { v ->
                        OutlinedCard(shape = RoundedCornerShape(14.dp)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(v.jobTitle, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                    StatusBadge(v.status, SkyContainer, NavyPrimary)
                                }
                                Text("${v.schoolName} • ₹${v.minSalaryMonthly}–₹${v.maxSalaryMonthly}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { vm.adminModerateVacancy(adminUser.id, v.id, VacancyStatus.OPEN, true) }, modifier = Modifier.weight(1f)) { Text(s.approve) }
                                    OutlinedButton(onClick = { vm.adminModerateVacancy(adminUser.id, v.id, VacancyStatus.REMOVED, false) }, modifier = Modifier.weight(1f)) { Text(s.delete, color = RejectedRed) }
                                }
                            }
                        }
                    }
                }
                3 -> LazyColumn(modifier = mod.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item { Text("Payment UTR Verification Queue", style = MaterialTheme.typography.titleMedium, color = NavyPrimary) }
                    if (state.allPayments.isEmpty()) {
                        item { EmptyStateCard(s.emptyPaymentsTitle, "Submitted UTR payments will appear here for manual verification.", showArtwork = false) }
                    } else {
                        items(state.allPayments, key = { it.id }) { pay ->
                            val (bg, fg) = when (pay.status) {
                                PaymentStatus.VERIFIED -> VerifiedGreenBg to VerifiedGreen
                                PaymentStatus.REJECTED -> RejectedRedBg to RejectedRed
                                else -> PendingAmberBg to PendingAmber
                            }
                            ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${pay.userName} (${pay.userRole})", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                        StatusBadge(pay.status, bg, fg)
                                    }
                                    Text("UTR: ${pay.utrNumber} • ₹${pay.amountInr} • ${pay.paymentDateText}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    if (pay.screenshotUri.isNotBlank()) {
                                        AsyncImage(
                                            model = pay.screenshotUri,
                                            contentDescription = "Payment screenshot",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxWidth().height(150.dp)
                                        )
                                    }
                                    if (pay.rejectionReason.isNotBlank()) {
                                        Text("Reason: ${pay.rejectionReason}", style = MaterialTheme.typography.labelSmall, color = RejectedRed)
                                    }
                                    if (pay.status == PaymentStatus.PENDING) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { vm.adminVerifyPayment(adminUser.id, pay, approve = true, reason = "") },
                                                colors = ButtonDefaults.buttonColors(containerColor = VerifiedGreen),
                                                modifier = Modifier.weight(1f)
                                            ) { Text("Verify (30d)") }
                                            OutlinedButton(
                                                onClick = { rejectTarget = pay },
                                                modifier = Modifier.weight(1f)
                                            ) { Text(s.reject, color = RejectedRed) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> AdminMoreTab(
                    adminUser = adminUser,
                    state = state,
                    vm = vm,
                    onOpenPolicies = { showPolicies = true },
                    modifier = mod
                )
            }
        }

        Scaffold(
            topBar = {
                BaisiTopBar(
                    title = s.adminPanelTitle,
                    subtitle = adminUser.fullName,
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
                                modifier = Modifier.testTag("admin_nav_$idx")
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

    rejectTarget?.let { pay ->
        var reason by remember { mutableStateOf("UTR not found in bank statement") }
        AlertDialog(
            onDismissRequest = { rejectTarget = null },
            title = { Text("Reject UTR ${pay.utrNumber}") },
            text = {
                OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Rejection Reason") }, minLines = 2)
            },
            confirmButton = {
                Button(onClick = {
                    vm.adminVerifyPayment(adminUser.id, pay, approve = false, reason = reason)
                    rejectTarget = null
                }, colors = ButtonDefaults.buttonColors(containerColor = RejectedRed)) { Text(s.reject) }
            },
            dismissButton = { TextButton(onClick = { rejectTarget = null }) { Text(s.cancel) } }
        )
    }

    if (showPolicies) PoliciesComplianceDialog { showPolicies = false }
}

@Composable
private fun AdminMoreTab(
    adminUser: UserEntity,
    state: BaisiUiState,
    vm: BaisiViewModel,
    onOpenPolicies: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    var newDistrict by remember { mutableStateOf("Purnia") }
    var newBlock by remember { mutableStateOf("") }
    var priceInput by remember(state.membershipPriceInr) { mutableStateOf(state.membershipPriceInr.toString()) }

    LazyColumn(modifier = modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Membership Pricing (30 Days)", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = priceInput,
                            onValueChange = { priceInput = it.filter(Char::isDigit).take(5) },
                            label = { Text("Price (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            priceInput.toIntOrNull()?.let { vm.setMembershipPrice(it) }
                        }) { Text(s.save) }
                    }
                }
            }
        }
        item {
            ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.localitiesTitle, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = newDistrict, onValueChange = { newDistrict = it }, label = { Text(s.district) }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = newBlock, onValueChange = { newBlock = it }, label = { Text(s.block) }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Button(
                        onClick = {
                            if (newBlock.isNotBlank()) {
                                vm.adminAddLocality(adminUser.id, newDistrict, newBlock)
                                newBlock = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(s.addLocality) }
                }
            }
        }
        items(state.localities, key = { it.id }) { loc ->
            Surface(shape = RoundedCornerShape(10.dp), color = PureWhite, border = BorderStroke(1.dp, SurfaceOutline)) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${loc.blockName} • ${loc.district}", style = MaterialTheme.typography.bodySmall)
                    IconButton(onClick = { vm.adminDeleteLocality(adminUser.id, loc) }) {
                        Icon(Icons.Filled.Delete, contentDescription = s.delete, tint = RejectedRed, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
        item { Text("${s.complaintsTitle} (${state.allComplaints.size})", style = MaterialTheme.typography.titleMedium, color = NavyPrimary) }
        items(state.allComplaints, key = { it.id }) { c ->
            OutlinedCard(shape = RoundedCornerShape(12.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(c.subject, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                        StatusBadge(c.status, if (c.status == "RESOLVED") VerifiedGreenBg else PendingAmberBg, if (c.status == "RESOLVED") VerifiedGreen else PendingAmber)
                    }
                    Text("${c.userName}: ${c.details}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    if (c.status != "RESOLVED") {
                        TextButton(onClick = { vm.resolveComplaint(adminUser.id, c.id, "Resolved by Super Admin") }) { Text("Mark Resolved") }
                    }
                }
            }
        }
        item { Text("${s.auditLogsTitle} (${state.adminLogs.size})", style = MaterialTheme.typography.titleMedium, color = NavyPrimary) }
        items(state.adminLogs.take(20), key = { it.id }) { log ->
            Surface(shape = RoundedCornerShape(10.dp), color = SurfaceLow) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                    Text("${log.action} • ${formatDateShort(log.createdAt)}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = NavyPrimary)
                    Text(log.details, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }
        item {
            OutlinedButton(onClick = onOpenPolicies, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Policy, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(s.policiesTitle)
            }
        }
    }
}
