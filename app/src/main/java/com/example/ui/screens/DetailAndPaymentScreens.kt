package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.*
import com.example.ui.components.BaisiTopBar
import com.example.ui.components.MatchScoreChip
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatDateShort
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun VacancyDetailScreen(
    vacancy: VacancyEntity,
    matchBreakdown: MatchBreakdown?,
    isSaved: Boolean,
    hasApplied: Boolean,
    language: AppLanguage,
    onLanguageSelect: (AppLanguage) -> Unit,
    onBack: () -> Unit,
    onApply: () -> Unit,
    onToggleSave: () -> Unit,
    onShare: () -> Unit
) {
    val s = LocalAppStrings.current
    val isClosed = vacancy.status != VacancyStatus.OPEN || vacancy.deadlineMillis < System.currentTimeMillis()

    Scaffold(
        topBar = {
            BaisiTopBar(
                title = vacancy.jobTitle,
                subtitle = vacancy.schoolName,
                currentLanguage = language,
                onLanguageSelect = onLanguageSelect,
                onBackClick = onBack
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ElevatedCard(shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(vacancy.jobTitle, style = MaterialTheme.typography.headlineSmall, color = NavyPrimary)
                            Text(vacancy.schoolName, style = MaterialTheme.typography.titleSmall, color = SkyPrimary)
                        }
                        if (matchBreakdown != null) {
                            MatchScoreChip(percent = matchBreakdown.totalPercent)
                        }
                    }

                    // Mandatory Transparent Salary Banner
                    Surface(
                        color = VerifiedGreenBg,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, VerifiedGreen.copy(alpha = 0.28f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Monthly Salary", style = MaterialTheme.typography.labelMedium, color = VerifiedGreen)
                            Text(
                                "${MatchingEngine.formatInr(vacancy.minSalaryMonthly)} – ${MatchingEngine.formatInr(vacancy.maxSalaryMonthly)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = VerifiedGreen
                            )
                        }
                    }

                    DetailRow("Subject", vacancy.subject)
                    DetailRow("Classes", vacancy.requiredClasses)
                    DetailRow("Teachers Needed", vacancy.teachersRequired.toString())
                    DetailRow("Min Qualification", vacancy.minQualification)
                    if (vacancy.preferredQualification.isNotBlank()) DetailRow("Preferred", vacancy.preferredQualification)
                    DetailRow("Experience", "${vacancy.requiredExperienceYears}+ yrs")
                    DetailRow("Employment", vacancy.employmentType)
                    DetailRow("Medium", vacancy.teachingMedium)
                    DetailRow("Location", "${vacancy.schoolBlock}, ${vacancy.schoolDistrict}")
                    if (vacancy.schoolAddress.isNotBlank()) DetailRow("Address", vacancy.schoolAddress)
                    DetailRow("Deadline", formatDateShort(vacancy.deadlineMillis))
                    if (vacancy.jobDescription.isNotBlank()) {
                        HorizontalDivider()
                        Text(vacancy.jobDescription, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            if (matchBreakdown != null) {
                ElevatedCard(shape = RoundedCornerShape(20.dp)) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(s.matchScoreTitle, style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                        Text(
                            if (language == AppLanguage.HINDI) matchBreakdown.summaryHi else matchBreakdown.summaryEn,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = SkyPrimary
                        )
                        ScoreBarRow("Subject", matchBreakdown.subjectScore, 25)
                        ScoreBarRow("Classes", matchBreakdown.classScore, 15)
                        ScoreBarRow("Qualification", matchBreakdown.qualificationScore, 15)
                        ScoreBarRow("Experience", matchBreakdown.experienceScore, 10)
                        ScoreBarRow("Salary", matchBreakdown.salaryScore, 15)
                        ScoreBarRow("Location (Block)", matchBreakdown.locationScore, 10)
                        ScoreBarRow("Medium", matchBreakdown.mediumScore, 5)
                        ScoreBarRow("Availability", matchBreakdown.availabilityScore, 5)
                        Surface(color = PendingAmberBg, shape = RoundedCornerShape(10.dp)) {
                            Text(
                                text = s.matchDisclaimer,
                                style = MaterialTheme.typography.labelSmall,
                                color = PendingAmber,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onApply,
                    enabled = !hasApplied && !isClosed,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                    modifier = Modifier.weight(1f).height(50.dp).testTag("vacancy_apply_button")
                ) {
                    Text(if (hasApplied) s.appliedLabel else if (isClosed) "Closed" else s.applyNow)
                }
                OutlinedButton(
                    onClick = onToggleSave,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(50.dp).testTag("vacancy_save_button")
                ) {
                    Icon(if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder, contentDescription = s.saveJob)
                }
                OutlinedButton(
                    onClick = onShare,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(50.dp).testTag("vacancy_share_button")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = s.shareJob)
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun ScoreBarRow(label: String, score: Int, max: Int) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(100.dp))
        LinearProgressIndicator(
            progress = { (score.toFloat() / max.toFloat()).coerceIn(0f, 1f) },
            modifier = Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(50)),
            color = SkyPrimary,
            trackColor = SkyContainer
        )
        Text("$score/$max", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = NavyPrimary)
    }
}

@Composable
fun MembershipAndPaymentContent(
    user: UserEntity,
    membership: MembershipEntity?,
    payments: List<PaymentEntity>,
    ownerQrUri: String?,
    membershipPriceInr: Int,
    paymentGateway: PaymentGateway,
    onSubmitPayment: (amount: Int, utr: String, dateText: String, screenshotUri: String) -> Unit,
    onShowMessage: (String, Boolean) -> Unit,
    onOpenPolicies: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val isActive = membership != null && membership.status == "ACTIVE" && membership.expiryDateMillis > System.currentTimeMillis()
    val isExpired = membership != null && membership.expiryDateMillis <= System.currentTimeMillis()

    var utrInput by remember { mutableStateOf("") }
    var amountInput by remember(membershipPriceInr) { mutableStateOf(membershipPriceInr.toString()) }
    var dateInput by remember {
        mutableStateOf(SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date()))
    }
    var screenshotUri by remember { mutableStateOf("") }

    val screenshotPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {}
            screenshotUri = uri.toString()
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Active Plan Card
        item {
            ElevatedCard(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = NavyPrimary)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (user.role == UserRoles.SCHOOL) s.premiumSchool else s.premiumTeacher,
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite
                        )
                        StatusBadge(
                            text = when {
                                isActive -> s.activeStatus
                                isExpired -> s.expiredStatus
                                else -> s.inactiveStatus
                            },
                            containerColor = when {
                                isActive -> VerifiedGreen
                                isExpired -> RejectedRed
                                else -> SkyBright
                            },
                            contentColor = if (isActive || isExpired) PureWhite else NavyDeep
                        )
                    }
                    Text(
                        "₹$membershipPriceInr  •  ${s.validity30Days}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = PureWhite,
                        fontWeight = FontWeight.Bold
                    )
                    if (membership != null) {
                        Text(
                            "${s.startDate}: ${formatDateShort(membership.startDateMillis)}  •  ${s.expiryDate}: ${formatDateShort(membership.expiryDateMillis)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SkyBright
                        )
                    }
                    Text(s.noAutoRenewNote, style = MaterialTheme.typography.labelSmall, color = TextOnDarkMuted)
                }
            }
        }

        // Exact Owner UPI QR & Details Card (NEVER generates a fake QR!)
        item {
            ElevatedCard(shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(s.ownerPaymentDetails, style = MaterialTheme.typography.titleMedium, color = NavyPrimary)

                    // Original QR Container — preserves white space & aspect ratio with zero cropping
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = PureWhite,
                        border = BorderStroke(1.dp, SurfaceOutline)
                    ) {
                        if (!ownerQrUri.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                AsyncImage(
                                    model = ownerQrUri,
                                    contentDescription = "Owner Google Pay QR Code",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 210.dp, max = 300.dp)
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.QrCode2, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(56.dp))
                                Text(s.qrPlaceholderTitle, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                Text(s.qrPlaceholderDesc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }

                    DetailRow(s.accountNameLabel, OwnerPaymentConfig.ACCOUNT_NAME)
                    DetailRow(s.upiIdLabel, OwnerPaymentConfig.UPI_ID)
                    DetailRow("Membership Amount", "₹$membershipPriceInr (${s.validity30Days})")

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("UPI ID", OwnerPaymentConfig.UPI_ID))
                                onShowMessage(s.upiCopied, false)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("copy_upi_button")
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.copyUpiId, maxLines = 1)
                        }
                        Button(
                            onClick = {
                                val uri = paymentGateway.buildDeepLinkUri(membershipPriceInr, "BaisiTeacherConnect30d")
                                try {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                } catch (_: Exception) {
                                    onShowMessage("No UPI app detected on this device. Copy UPI ID to pay manually.", true)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SkyPrimary),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("pay_upi_intent_button")
                        ) {
                            Text(s.payViaUpiApp, maxLines = 1)
                        }
                    }

                    Surface(color = PendingAmberBg, shape = RoundedCornerShape(10.dp)) {
                        Text(
                            text = "${s.securityNoPinNote}\n${s.paymentPendingNote}",
                            style = MaterialTheme.typography.labelSmall,
                            color = PendingAmber,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }

        // UTR Submission Form
        item {
            ElevatedCard(shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(s.submitPaymentDetails, style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                    OutlinedTextField(
                        value = utrInput,
                        onValueChange = { utrInput = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(24) },
                        label = { Text(s.utrNumber) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("utr_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = amountInput,
                            onValueChange = { amountInput = it.filter(Char::isDigit).take(6) },
                            label = { Text(s.amountPaid) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = dateInput,
                            onValueChange = { dateInput = it },
                            label = { Text(s.paymentDate) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedButton(
                        onClick = { screenshotPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (screenshotUri.isNotBlank()) "Screenshot Attached" else s.uploadScreenshot)
                    }
                    Button(
                        onClick = {
                            onSubmitPayment(
                                amountInput.toIntOrNull() ?: membershipPriceInr,
                                utrInput,
                                dateInput,
                                screenshotUri
                            )
                            utrInput = ""
                            screenshotUri = ""
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_payment_button")
                    ) {
                        Text(s.submitPaymentDetails)
                    }
                    TextButton(onClick = onOpenPolicies, modifier = Modifier.align(Alignment.End)) {
                        Text("Play Billing & Refund Policy")
                    }
                }
            }
        }

        // Payment History & Receipts
        item {
            Text("Payment History & Receipts", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
        }
        if (payments.isEmpty()) {
            item {
                Text(s.emptyPaymentsTitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
        } else {
            items(payments, key = { it.id }) { pay ->
                val (bg, fg, label) = when (pay.status) {
                    PaymentStatus.VERIFIED -> Triple(VerifiedGreenBg, VerifiedGreen, s.statusVerified)
                    PaymentStatus.REJECTED -> Triple(RejectedRedBg, RejectedRed, s.statusRejected)
                    else -> Triple(PendingAmberBg, PendingAmber, s.statusPending)
                }
                OutlinedCard(shape = RoundedCornerShape(14.dp)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("UTR: ${pay.utrNumber}", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                            StatusBadge(text = label, containerColor = bg, contentColor = fg)
                        }
                        Text("Amount: ₹${pay.amountInr}  •  Date: ${pay.paymentDateText}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        if (pay.rejectionReason.isNotBlank()) {
                            Text("Reason: ${pay.rejectionReason}", style = MaterialTheme.typography.labelSmall, color = RejectedRed)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ConversationThreadScreen(
    conversation: ConversationEntity,
    currentUser: UserEntity,
    messages: List<MessageEntity>,
    language: AppLanguage,
    onLanguageSelect: (AppLanguage) -> Unit,
    onBack: () -> Unit,
    onSendMessage: (String) -> Unit,
    onApproveContact: (Boolean) -> Unit,
    onBlock: (Boolean) -> Unit
) {
    val s = LocalAppStrings.current
    var draft by remember { mutableStateOf("") }
    val otherName = if (currentUser.id == conversation.teacherId) conversation.schoolName else conversation.teacherName

    Scaffold(
        topBar = {
            BaisiTopBar(
                title = otherName,
                subtitle = if (conversation.contactApproved) "Contact Approved" else "Privacy Protected",
                currentLanguage = language,
                onLanguageSelect = onLanguageSelect,
                onBackClick = onBack,
                actions = {
                    IconButton(onClick = { onBlock(!conversation.isBlocked) }) {
                        Icon(
                            if (conversation.isBlocked) Icons.Filled.LockOpen else Icons.Filled.Block,
                            contentDescription = "Block / Unblock",
                            tint = PureWhite
                        )
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (currentUser.id == conversation.teacherId && !conversation.contactApproved) {
                Surface(color = SkyContainer, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Allow school to view your contact info?", style = MaterialTheme.typography.labelMedium, color = NavyPrimary, modifier = Modifier.weight(1f))
                        TextButton(onClick = { onApproveContact(true) }) { Text(s.approve) }
                    }
                }
            }
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    val mine = msg.senderId == currentUser.id
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = if (mine) Alignment.CenterEnd else Alignment.CenterStart) {
                        Surface(
                            color = if (mine) NavyPrimary else PureWhite,
                            shape = RoundedCornerShape(14.dp),
                            border = if (mine) null else BorderStroke(1.dp, SurfaceOutline)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp).widthIn(max = 280.dp)) {
                                Text(msg.body, style = MaterialTheme.typography.bodyMedium, color = if (mine) PureWhite else TextPrimary)
                                Text(
                                    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(msg.sentAt)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (mine) TextOnDarkMuted else TextSecondary
                                )
                            }
                        }
                    }
                }
            }
            Surface(color = PureWhite, tonalElevation = 4.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text(if (conversation.isBlocked) "Blocked" else "Write a message…") },
                        enabled = !conversation.isBlocked,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(24.dp),
                        singleLine = true
                    )
                    FilledIconButton(
                        onClick = {
                            if (draft.isNotBlank()) {
                                onSendMessage(draft)
                                draft = ""
                            }
                        },
                        enabled = !conversation.isBlocked && draft.isNotBlank(),
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = NavyPrimary),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = PureWhite)
                    }
                }
            }
        }
    }
}

@Composable
fun PoliciesComplianceDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Policies, Privacy & Play Compliance") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("1. Privacy & Data Protection", fontWeight = FontWeight.Bold)
                Text("Personal phone numbers and emails remain masked until a user explicitly grants contact permission. Users may permanently delete their account at any time.", style = MaterialTheme.typography.bodySmall)
                Text("2. Membership & Refund Policy", fontWeight = FontWeight.Bold)
                Text("Registration is free. Optional Premium membership is ₹199 for exactly 30 days with no auto-renewal. Payments activate strictly after manual UTR verification. Disputes can be filed under Complaints & Grievance Support.", style = MaterialTheme.typography.bodySmall)
                Text("3. Google Play Billing Notice", fontWeight = FontWeight.Bold)
                Text("Before publishing on Google Play, review current Play Store billing policies and Indian regulations for digital subscriptions. External UPI QR payments may require Google Play Billing depending on distribution model.", style = MaterialTheme.typography.bodySmall)
                Text("4. Smart Matching Disclaimer", fontWeight = FontWeight.Bold)
                Text("Match scores reflect compatibility across subject, class, qualification, experience, salary, block, medium, and availability. Scores do not guarantee employment.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
