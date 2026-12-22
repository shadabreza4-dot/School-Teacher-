package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppLanguage
import com.example.data.UserRoles
import com.example.ui.components.BaisiTopBar
import com.example.ui.components.LanguageSwitcherPill
import com.example.ui.components.LocalModeNoticeStrip
import com.example.ui.components.StatusBadge
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.*
import kotlin.random.Random

@Composable
fun WelcomeScreen(
    language: AppLanguage,
    onLanguageSelect: (AppLanguage) -> Unit,
    onRoleSelected: (String) -> Unit
) {
    val s = LocalAppStrings.current
    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(scroll)
    ) {
        // Full-bleed Navy Blue + Illustrated Courtyard Hero Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(310.dp)
                .background(NavyPrimary)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_welcome_hero),
                contentDescription = s.brandName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                NavyDeep.copy(alpha = 0.82f),
                                NavyPrimary.copy(alpha = 0.58f),
                                NavyDeep.copy(alpha = 0.94f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_baisi_logo),
                            contentDescription = s.brandName,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Surface(
                            color = SkyBright.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, SkyBright.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = SkyBright, modifier = Modifier.size(13.dp))
                                Text(s.districtBadge, style = MaterialTheme.typography.labelSmall, color = PureWhite)
                            }
                        }
                    }
                    LanguageSwitcherPill(
                        currentLanguage = language,
                        onSelect = onLanguageSelect,
                        onDarkBackground = true
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = s.brandName,
                        style = MaterialTheme.typography.headlineLarge,
                        color = PureWhite
                    )
                    Text(
                        text = s.tagline,
                        style = MaterialTheme.typography.titleSmall,
                        color = SkyBright,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = s.welcomeSubheading,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextOnDarkMuted
                    )
                }
            }
        }

        // Role Selection Body
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 20.dp, vertical = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = s.chooseRole,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                StatusBadge(
                    text = s.freeRegistrationBadge,
                    containerColor = VerifiedGreenBg,
                    contentColor = VerifiedGreen,
                    icon = Icons.Filled.CheckCircle
                )
            }

            RoleEntryCard(
                title = s.roleTeacherTitle,
                description = s.roleTeacherDesc,
                icon = Icons.Filled.School,
                accentColor = SkyPrimary,
                badgeText = "₹199 / 30d Premium",
                testTag = "role_card_teacher",
                onClick = { onRoleSelected(UserRoles.TEACHER) }
            )

            RoleEntryCard(
                title = s.roleSchoolTitle,
                description = s.roleSchoolDesc,
                icon = Icons.Filled.Apartment,
                accentColor = NavyPrimary,
                badgeText = s.verificationPending,
                testTag = "role_card_school",
                onClick = { onRoleSelected(UserRoles.SCHOOL) }
            )

            RoleEntryCard(
                title = s.roleAdminTitle,
                description = s.roleAdminDesc,
                icon = Icons.Filled.AdminPanelSettings,
                accentColor = NavyContainer,
                badgeText = "RBAC Protected",
                testTag = "role_card_admin",
                onClick = { onRoleSelected(UserRoles.SUPER_ADMIN) }
            )

            Spacer(Modifier.height(4.dp))
            LocalModeNoticeStrip()
        }
    }
}

@Composable
private fun RoleEntryCard(
    title: String,
    description: String,
    icon: ImageVector,
    accentColor: Color,
    badgeText: String,
    testTag: String,
    onClick: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(accentColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accentColor, modifier = Modifier.size(28.dp))
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    StatusBadge(
                        text = badgeText,
                        containerColor = SkyContainer,
                        contentColor = NavyPrimary
                    )
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = SkyPrimary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun AuthScreen(
    role: String,
    language: AppLanguage,
    onLanguageSelect: (AppLanguage) -> Unit,
    onBack: () -> Unit,
    onAuthenticate: (fullName: String, mobile: String, email: String, role: String, isLogin: Boolean) -> Unit
) {
    val s = LocalAppStrings.current
    var isLoginTab by remember { mutableStateOf(false) }
    var fullName by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var generatedOtp by remember { mutableStateOf<String?>(null) }
    var otpInput by remember { mutableStateOf("") }
    var otpError by remember { mutableStateOf<String?>(null) }

    val roleLabel = when (role) {
        UserRoles.SCHOOL -> s.roleSchoolTitle
        UserRoles.SUPER_ADMIN -> s.roleAdminTitle
        else -> s.roleTeacherTitle
    }

    Scaffold(
        topBar = {
            BaisiTopBar(
                title = roleLabel,
                subtitle = s.brandShort,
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
                .padding(20.dp)
                .widthIn(max = 560.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Segmented Register / Login tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(4.dp)
            ) {
                listOf(false to s.register, true to s.login).forEach { (loginFlag, label) ->
                    val selected = isLoginTab == loginFlag
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) NavyPrimary else Color.Transparent)
                            .clickable {
                                isLoginTab = loginFlag
                                generatedOtp = null
                                otpError = null
                            }
                            .padding(vertical = 12.dp)
                            .testTag(if (loginFlag) "auth_tab_login" else "auth_tab_register"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) PureWhite else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            ElevatedCard(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (!isLoginTab) {
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            label = { Text(s.fullName) },
                            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_name_input")
                        )
                    }

                    OutlinedTextField(
                        value = mobile,
                        onValueChange = { if (it.length <= 10) mobile = it.filter(Char::isDigit) },
                        label = { Text(s.mobileNumber) },
                        leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                        placeholder = { Text("10-digit mobile number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_mobile_input")
                    )

                    if (!isLoginTab) {
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text(s.emailOptional) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Surface(
                        color = SkyContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(18.dp))
                            Text(
                                text = s.otpNotice,
                                style = MaterialTheme.typography.bodySmall,
                                color = NavyPrimary
                            )
                        }
                    }

                    if (generatedOtp == null) {
                        Button(
                            onClick = {
                                if (mobile.length != 10) {
                                    otpError = "Enter a valid 10-digit mobile number."
                                } else if (!isLoginTab && fullName.trim().length < 2) {
                                    otpError = "Enter your full name."
                                } else {
                                    otpError = null
                                    val code = Random.nextInt(100000, 999999).toString()
                                    generatedOtp = code
                                    otpInput = ""
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("send_otp_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
                        ) {
                            Text(s.sendOtp, style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        Surface(
                            color = VerifiedGreenBg,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, VerifiedGreen.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = VerifiedGreen, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Local Verification Code: $generatedOtp",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = VerifiedGreen
                                )
                            }
                        }

                        OutlinedTextField(
                            value = otpInput,
                            onValueChange = { if (it.length <= 6) otpInput = it.filter(Char::isDigit) },
                            label = { Text(s.otpCode) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("otp_input")
                        )

                        Button(
                            onClick = {
                                if (otpInput == generatedOtp) {
                                    otpError = null
                                    onAuthenticate(fullName, mobile, email, role, isLoginTab)
                                } else {
                                    otpError = "Verification code does not match. Please enter $generatedOtp."
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("verify_otp_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SkyPrimary)
                        ) {
                            Text(s.verifyOtp, style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    if (otpError != null) {
                        Text(
                            text = otpError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = RejectedRed
                        )
                    }
                }
            }
        }
    }
}
