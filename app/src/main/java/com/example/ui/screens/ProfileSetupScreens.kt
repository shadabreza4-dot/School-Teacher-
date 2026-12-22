package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.*
import com.example.ui.components.BaisiTopBar
import com.example.ui.components.SelectorDropdown
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.*

val SUBJECT_OPTIONS = listOf(
    "Mathematics", "Science", "English", "Hindi", "Social Science",
    "Physics", "Chemistry", "Biology", "Computer Science", "Sanskrit",
    "Urdu", "Accountancy", "Economics", "Primary All Subjects"
)

val CLASS_OPTIONS = listOf("Nursery–UKG", "1–5", "6–8", "9–10", "11–12")
val QUALIFICATION_OPTIONS = listOf("12th Pass", "D.El.Ed", "Graduate", "B.Ed", "Postgraduate", "M.Ed", "Ph.D")
val MEDIUM_OPTIONS = listOf("Both", "Hindi", "English")
val EMPLOYMENT_OPTIONS = listOf("Full-time", "Part-time", "Home Tuition")
val SCHOOL_TYPE_OPTIONS = listOf("Private Co-Ed", "CBSE Affiliated", "Bihar Board Private", "ICSE", "Play School / Pre-Primary", "Girls School")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeacherProfileSetupScreen(
    user: UserEntity,
    existingProfile: TeacherProfileEntity?,
    existingSubjects: List<String>,
    existingClasses: List<String>,
    localities: List<LocalityEntity>,
    language: AppLanguage,
    onLanguageSelect: (AppLanguage) -> Unit,
    onBack: (() -> Unit)?,
    onSave: (TeacherProfileEntity, List<String>, List<String>) -> Unit
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val blocks = remember(localities) { localities.map { it.blockName }.ifEmpty { BaisiDatabase.INITIAL_PURNIA_BLOCKS } }

    var fullName by remember(existingProfile) { mutableStateOf(existingProfile?.fullName ?: user.fullName) }
    var email by remember(existingProfile) { mutableStateOf(existingProfile?.email ?: user.email) }
    var photoUri by remember(existingProfile) { mutableStateOf(existingProfile?.photoUri.orEmpty()) }
    var villageTown by remember(existingProfile) { mutableStateOf(existingProfile?.villageTown.orEmpty()) }
    var block by remember(existingProfile) { mutableStateOf(existingProfile?.block ?: blocks.first()) }
    var highestQual by remember(existingProfile) { mutableStateOf(existingProfile?.highestQualification ?: "Graduate") }
    var gradSubject by remember(existingProfile) { mutableStateOf(existingProfile?.graduationSubject.orEmpty()) }
    var pgQual by remember(existingProfile) { mutableStateOf(existingProfile?.postGraduateQualification.orEmpty()) }
    var hasBEd by remember(existingProfile) { mutableStateOf(existingProfile?.hasBEd ?: false) }
    var hasDElEd by remember(existingProfile) { mutableStateOf(existingProfile?.hasDElEd ?: false) }
    var hasCTET by remember(existingProfile) { mutableStateOf(existingProfile?.hasCTET ?: false) }
    var hasBTET by remember(existingProfile) { mutableStateOf(existingProfile?.hasBTET ?: false) }
    var otherCerts by remember(existingProfile) { mutableStateOf(existingProfile?.otherCertifications.orEmpty()) }
    var selectedSubjects by remember(existingSubjects) { mutableStateOf(existingSubjects.toSet()) }
    var selectedClasses by remember(existingClasses) { mutableStateOf(existingClasses.toSet()) }
    var experienceYears by remember(existingProfile) { mutableStateOf((existingProfile?.experienceYears ?: 0).toString()) }
    var previousSchool by remember(existingProfile) { mutableStateOf(existingProfile?.previousSchool.orEmpty()) }
    var medium by remember(existingProfile) { mutableStateOf(existingProfile?.teachingMedium ?: "Both") }
    var employment by remember(existingProfile) { mutableStateOf(existingProfile?.employmentPreference ?: "Full-time") }
    var availability by remember(existingProfile) { mutableStateOf(existingProfile?.availability ?: "Immediate") }
    var expectedSalary by remember(existingProfile) { mutableStateOf(if ((existingProfile?.expectedSalary ?: 0) > 0) existingProfile!!.expectedSalary.toString() else "") }
    var minSalary by remember(existingProfile) { mutableStateOf(if ((existingProfile?.minAcceptableSalary ?: 0) > 0) existingProfile!!.minAcceptableSalary.toString() else "") }
    var negotiable by remember(existingProfile) { mutableStateOf(existingProfile?.isNegotiable ?: true) }
    var resumeUri by remember(existingProfile) { mutableStateOf(existingProfile?.resumeUri.orEmpty()) }
    var resumeName by remember(existingProfile) { mutableStateOf(existingProfile?.resumeName.orEmpty()) }
    var hideContact by remember(existingProfile) { mutableStateOf(existingProfile?.privacyHideContact ?: true) }

    // Zero-permission Photo Picker (Play Policy compliant!)
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {}
            photoUri = uri.toString()
        }
    }

    // Zero-permission SAF Document Picker for Resume/CV
    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {}
            resumeUri = uri.toString()
            resumeName = uri.lastPathSegment?.substringAfterLast('/') ?: "Resume_Document"
        }
    }

    Scaffold(
        topBar = {
            BaisiTopBar(
                title = s.myProfile,
                subtitle = s.roleTeacherTitle,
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
                .padding(16.dp)
                .widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Photo + Personal Card
            ElevatedCard(shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (photoUri.isNotBlank()) {
                            AsyncImage(
                                model = photoUri,
                                contentDescription = fullName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(64.dp).clip(CircleShape)
                            )
                        } else {
                            Surface(
                                modifier = Modifier.size(64.dp),
                                shape = CircleShape,
                                color = SkyContainer
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(fullName.take(1).uppercase(), style = MaterialTheme.typography.headlineMedium, color = NavyPrimary)
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Profile Photo")
                        }
                    }
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text(s.fullName) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text(s.emailOptional) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = villageTown, onValueChange = { villageTown = it }, label = { Text(s.villageTown) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    SelectorDropdown(label = s.block, selected = block, options = blocks, onSelected = { block = it })
                }
            }

            // Qualifications Card
            ElevatedCard(shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(s.highestQualification, style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                    SelectorDropdown(label = s.highestQualification, selected = highestQual, options = QUALIFICATION_OPTIONS, onSelected = { highestQual = it })
                    OutlinedTextField(value = gradSubject, onValueChange = { gradSubject = it }, label = { Text(s.graduationSubject) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = pgQual, onValueChange = { pgQual = it }, label = { Text(s.postGraduation) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(selected = hasBEd, onClick = { hasBEd = !hasBEd }, label = { Text("B.Ed") })
                        FilterChip(selected = hasDElEd, onClick = { hasDElEd = !hasDElEd }, label = { Text("D.El.Ed") })
                        FilterChip(selected = hasCTET, onClick = { hasCTET = !hasCTET }, label = { Text("CTET") })
                        FilterChip(selected = hasBTET, onClick = { hasBTET = !hasBTET }, label = { Text("BTET") })
                    }
                    OutlinedTextField(value = otherCerts, onValueChange = { otherCerts = it }, label = { Text("Other Certifications") }, modifier = Modifier.fillMaxWidth())
                }
            }

            // Teaching Info Card
            ElevatedCard(shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(s.subjectsLabel, style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SUBJECT_OPTIONS.forEach { subj ->
                            val sel = subj in selectedSubjects
                            FilterChip(
                                selected = sel,
                                onClick = { selectedSubjects = if (sel) selectedSubjects - subj else selectedSubjects + subj },
                                label = { Text(subj, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Text(s.classesLabel, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CLASS_OPTIONS.forEach { cls ->
                            val sel = cls in selectedClasses
                            FilterChip(
                                selected = sel,
                                onClick = { selectedClasses = if (sel) selectedClasses - cls else selectedClasses + cls },
                                label = { Text(cls, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = experienceYears,
                            onValueChange = { experienceYears = it.filter(Char::isDigit).take(2) },
                            label = { Text(s.experienceYears) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = availability,
                            onValueChange = { availability = it },
                            label = { Text(s.availability) },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    OutlinedTextField(value = previousSchool, onValueChange = { previousSchool = it }, label = { Text(s.previousSchool) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    SelectorDropdown(label = s.teachingMedium, selected = medium, options = MEDIUM_OPTIONS, onSelected = { medium = it })
                    SelectorDropdown(label = s.employmentPreference, selected = employment, options = EMPLOYMENT_OPTIONS, onSelected = { employment = it })
                }
            }

            // Salary & Documents & Privacy Card
            ElevatedCard(shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(s.expectedSalary, style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = expectedSalary,
                            onValueChange = { expectedSalary = it.filter(Char::isDigit).take(6) },
                            label = { Text("Expected ₹") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = minSalary,
                            onValueChange = { minSalary = it.filter(Char::isDigit).take(6) },
                            label = { Text("Min ₹") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = negotiable, onClick = { negotiable = true }, label = { Text(s.negotiable) })
                        FilterChip(selected = !negotiable, onClick = { negotiable = false }, label = { Text(s.nonNegotiable) })
                    }

                    HorizontalDivider()

                    OutlinedButton(
                        onClick = { docPicker.launch(arrayOf("application/pdf", "image/*")) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.AttachFile, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (resumeName.isNotBlank()) "Attached: $resumeName" else "${s.uploadDocument} (${s.resumeLabel})")
                    }

                    Surface(color = SkyContainer, shape = RoundedCornerShape(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(18.dp))
                                Text(s.hideContactUntilApproved, style = MaterialTheme.typography.bodySmall, color = NavyPrimary)
                            }
                            Switch(checked = hideContact, onCheckedChange = { hideContact = it })
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val profile = TeacherProfileEntity(
                        userId = user.id,
                        fullName = fullName.trim().ifBlank { user.fullName },
                        mobile = user.mobile,
                        email = email.trim(),
                        photoUri = photoUri,
                        villageTown = villageTown.trim(),
                        block = block,
                        district = "Purnia",
                        highestQualification = highestQual,
                        graduationSubject = gradSubject.trim(),
                        postGraduateQualification = pgQual.trim(),
                        hasBEd = hasBEd,
                        hasDElEd = hasDElEd,
                        hasCTET = hasCTET,
                        hasBTET = hasBTET,
                        otherCertifications = otherCerts.trim(),
                        experienceYears = experienceYears.toIntOrNull() ?: 0,
                        previousSchool = previousSchool.trim(),
                        teachingMedium = medium,
                        employmentPreference = employment,
                        availability = availability.trim().ifBlank { "Immediate" },
                        expectedSalary = expectedSalary.toIntOrNull() ?: 0,
                        minAcceptableSalary = minSalary.toIntOrNull() ?: 0,
                        isNegotiable = negotiable,
                        resumeUri = resumeUri,
                        resumeName = resumeName,
                        privacyHideContact = hideContact,
                        docsVerified = existingProfile?.docsVerified ?: false
                    )
                    onSave(profile, selectedSubjects.toList(), selectedClasses.toList())
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_teacher_profile_button")
            ) {
                Text(s.save, style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun SchoolProfileSetupScreen(
    user: UserEntity,
    existingProfile: SchoolProfileEntity?,
    localities: List<LocalityEntity>,
    language: AppLanguage,
    onLanguageSelect: (AppLanguage) -> Unit,
    onBack: (() -> Unit)?,
    onSave: (SchoolProfileEntity) -> Unit
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val blocks = remember(localities) { localities.map { it.blockName }.ifEmpty { BaisiDatabase.INITIAL_PURNIA_BLOCKS } }

    var schoolName by remember(existingProfile) { mutableStateOf(existingProfile?.schoolName.orEmpty()) }
    var logoUri by remember(existingProfile) { mutableStateOf(existingProfile?.logoUri.orEmpty()) }
    var principalName by remember(existingProfile) { mutableStateOf(existingProfile?.principalName ?: user.fullName) }
    var email by remember(existingProfile) { mutableStateOf(existingProfile?.email ?: user.email) }
    var fullAddress by remember(existingProfile) { mutableStateOf(existingProfile?.fullAddress.orEmpty()) }
    var villageTown by remember(existingProfile) { mutableStateOf(existingProfile?.villageTown.orEmpty()) }
    var block by remember(existingProfile) { mutableStateOf(existingProfile?.block ?: blocks.first()) }
    var schoolType by remember(existingProfile) { mutableStateOf(existingProfile?.schoolType ?: SCHOOL_TYPE_OPTIONS.first()) }
    var website by remember(existingProfile) { mutableStateOf(existingProfile?.website.orEmpty()) }
    var affiliation by remember(existingProfile) { mutableStateOf(existingProfile?.affiliationDetails.orEmpty()) }
    var description by remember(existingProfile) { mutableStateOf(existingProfile?.description.orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {}
            logoUri = uri.toString()
        }
    }

    Scaffold(
        topBar = {
            BaisiTopBar(
                title = s.schoolProfile,
                subtitle = existingProfile?.verificationStatus ?: VerificationStatus.PENDING,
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
                .padding(16.dp)
                .widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                color = PendingAmberBg,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, PendingAmber.copy(alpha = 0.35f))
            ) {
                Text(
                    text = s.verificationRequiredNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = PendingAmber,
                    modifier = Modifier.padding(14.dp)
                )
            }

            ElevatedCard(shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (logoUri.isNotBlank()) {
                            AsyncImage(
                                model = logoUri,
                                contentDescription = schoolName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(14.dp))
                            )
                        } else {
                            Surface(modifier = Modifier.size(64.dp), shape = RoundedCornerShape(14.dp), color = SkyContainer) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(schoolName.take(1).uppercase().ifBlank { "S" }, style = MaterialTheme.typography.headlineMedium, color = NavyPrimary)
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("School Logo")
                        }
                    }

                    OutlinedTextField(value = schoolName, onValueChange = { schoolName = it }, label = { Text(s.schoolName) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = principalName, onValueChange = { principalName = it }, label = { Text(s.principalName) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text(s.email) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    SelectorDropdown(label = s.schoolType, selected = schoolType, options = SCHOOL_TYPE_OPTIONS, onSelected = { schoolType = it })
                    SelectorDropdown(label = s.block, selected = block, options = blocks, onSelected = { block = it })
                    OutlinedTextField(value = villageTown, onValueChange = { villageTown = it }, label = { Text(s.villageTown) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = fullAddress, onValueChange = { fullAddress = it }, label = { Text("Full Address") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = affiliation, onValueChange = { affiliation = it }, label = { Text(s.affiliationDetails) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = website, onValueChange = { website = it }, label = { Text(s.websiteOptional) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text(s.schoolDescription) }, minLines = 3, modifier = Modifier.fillMaxWidth())
                }
            }

            if (validationError != null) {
                Text(validationError!!, color = RejectedRed, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    if (schoolName.trim().length < 2 || principalName.trim().length < 2) {
                        validationError = "School name and Principal/Director name are required."
                    } else {
                        validationError = null
                        onSave(
                            SchoolProfileEntity(
                                userId = user.id,
                                schoolName = schoolName.trim(),
                                logoUri = logoUri,
                                principalName = principalName.trim(),
                                mobile = user.mobile,
                                email = email.trim(),
                                fullAddress = fullAddress.trim(),
                                villageTown = villageTown.trim(),
                                block = block,
                                district = "Purnia",
                                schoolType = schoolType,
                                website = website.trim(),
                                affiliationDetails = affiliation.trim(),
                                description = description.trim(),
                                verificationStatus = existingProfile?.verificationStatus ?: VerificationStatus.PENDING
                            )
                        )
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_school_profile_button")
            ) {
                Text(s.save, style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
