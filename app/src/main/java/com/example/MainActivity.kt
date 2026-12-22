package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.*
import com.example.ui.BaisiViewModel
import com.example.ui.localization.EnglishStrings
import com.example.ui.localization.HindiStrings
import com.example.ui.localization.LocalAppStrings
import com.example.ui.screens.*
import com.example.ui.theme.BaisiTeacherConnectTheme
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RejectedRed
import com.example.ui.theme.VerifiedGreen

private sealed class AppRoute {
    data object Welcome : AppRoute()
    data class Auth(val role: String) : AppRoute()
    data object TeacherSetup : AppRoute()
    data object SchoolSetup : AppRoute()
    data object Dashboard : AppRoute()
    data class VacancyDetail(val vacancy: VacancyEntity, val match: MatchBreakdown?) : AppRoute()
    data class Conversation(val conversation: ConversationEntity) : AppRoute()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: BaisiViewModel = viewModel()
            val state by vm.uiState.collectAsStateWithLifecycle()
            val strings = if (state.language == AppLanguage.HINDI) HindiStrings else EnglishStrings

            CompositionLocalProvider(LocalAppStrings provides strings) {
                BaisiTeacherConnectTheme(isHindi = state.language == AppLanguage.HINDI) {
                    BaisiAppRoot(vm = vm, state = state)
                }
            }
        }
    }
}

@Composable
private fun BaisiAppRoot(
    vm: BaisiViewModel,
    state: com.example.ui.BaisiUiState
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var currentRoute by remember { mutableStateOf<AppRoute>(AppRoute.Welcome) }

    // Synchronize initial route once session restores from DataStore
    LaunchedEffect(state.isLoadingSession, state.activeUser?.id) {
        if (!state.isLoadingSession) {
            if (state.activeUser != null && (currentRoute is AppRoute.Welcome || currentRoute is AppRoute.Auth)) {
                currentRoute = AppRoute.Dashboard
            } else if (state.activeUser == null && currentRoute !is AppRoute.Welcome && currentRoute !is AppRoute.Auth) {
                currentRoute = AppRoute.Welcome
            }
        }
    }

    LaunchedEffect(state.feedbackMessage) {
        state.feedbackMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.clearFeedback()
        }
    }

    Scaffold(
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = if (state.feedbackIsError) RejectedRed else NavyPrimary,
                    contentColor = PureWhite
                )
            }
        }
    ) { outerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(outerPadding)
        ) {
            if (state.isLoadingSession) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = NavyPrimary
                )
            } else {
                when (val route = currentRoute) {
                    AppRoute.Welcome -> {
                        WelcomeScreen(
                            language = state.language,
                            onLanguageSelect = vm::setLanguage,
                            onRoleSelected = { role ->
                                vm.selectRoleForAuth(role)
                                currentRoute = AppRoute.Auth(role)
                            }
                        )
                    }

                    is AppRoute.Auth -> {
                        BackHandler { currentRoute = AppRoute.Welcome }
                        AuthScreen(
                            role = route.role,
                            language = state.language,
                            onLanguageSelect = vm::setLanguage,
                            onBack = { currentRoute = AppRoute.Welcome },
                            onAuthenticate = { fullName, mobile, email, role, isLogin ->
                                vm.authenticate(fullName, mobile, email, role, isLogin) { user, needsProfile ->
                                    currentRoute = when {
                                        needsProfile && user.role == UserRoles.TEACHER -> AppRoute.TeacherSetup
                                        needsProfile && user.role == UserRoles.SCHOOL -> AppRoute.SchoolSetup
                                        else -> AppRoute.Dashboard
                                    }
                                }
                            }
                        )
                    }

                    AppRoute.TeacherSetup -> {
                        val user = state.activeUser
                        if (user == null) {
                            currentRoute = AppRoute.Welcome
                        } else {
                            BackHandler { currentRoute = AppRoute.Dashboard }
                            val existing = state.allTeachers.firstOrNull { it.userId == user.id }
                            TeacherProfileSetupScreen(
                                user = user,
                                existingProfile = existing,
                                existingSubjects = vm.subjectsFor(user.id),
                                existingClasses = vm.classesFor(user.id),
                                localities = state.localities,
                                language = state.language,
                                onLanguageSelect = vm::setLanguage,
                                onBack = { currentRoute = AppRoute.Dashboard },
                                onSave = { profile, subjects, classes ->
                                    vm.saveTeacherProfile(profile, subjects, classes) {
                                        currentRoute = AppRoute.Dashboard
                                    }
                                }
                            )
                        }
                    }

                    AppRoute.SchoolSetup -> {
                        val user = state.activeUser
                        if (user == null) {
                            currentRoute = AppRoute.Welcome
                        } else {
                            BackHandler { currentRoute = AppRoute.Dashboard }
                            val existing = state.allSchools.firstOrNull { it.userId == user.id }
                            SchoolProfileSetupScreen(
                                user = user,
                                existingProfile = existing,
                                localities = state.localities,
                                language = state.language,
                                onLanguageSelect = vm::setLanguage,
                                onBack = { currentRoute = AppRoute.Dashboard },
                                onSave = { profile ->
                                    vm.saveSchoolProfile(profile) {
                                        currentRoute = AppRoute.Dashboard
                                    }
                                }
                            )
                        }
                    }

                    AppRoute.Dashboard -> {
                        val user = state.activeUser
                        if (user == null) {
                            WelcomeScreen(
                                language = state.language,
                                onLanguageSelect = vm::setLanguage,
                                onRoleSelected = { role ->
                                    vm.selectRoleForAuth(role)
                                    currentRoute = AppRoute.Auth(role)
                                }
                            )
                        } else {
                            when (user.role) {
                                UserRoles.SCHOOL -> SchoolDashboardScreen(
                                    user = user,
                                    state = state,
                                    vm = vm,
                                    onEditProfile = { currentRoute = AppRoute.SchoolSetup },
                                    onOpenConversation = { c -> currentRoute = AppRoute.Conversation(c) },
                                    onSignOut = { vm.signOut { currentRoute = AppRoute.Welcome } }
                                )

                                UserRoles.SUPER_ADMIN -> AdminDashboardScreen(
                                    adminUser = user,
                                    state = state,
                                    vm = vm,
                                    onSignOut = { vm.signOut { currentRoute = AppRoute.Welcome } }
                                )

                                else -> TeacherDashboardScreen(
                                    user = user,
                                    state = state,
                                    vm = vm,
                                    onEditProfile = { currentRoute = AppRoute.TeacherSetup },
                                    onOpenVacancy = { v, m -> currentRoute = AppRoute.VacancyDetail(v, m) },
                                    onOpenConversation = { c -> currentRoute = AppRoute.Conversation(c) },
                                    onSignOut = { vm.signOut { currentRoute = AppRoute.Welcome } }
                                )
                            }
                        }
                    }

                    is AppRoute.VacancyDetail -> {
                        val user = state.activeUser
                        BackHandler { currentRoute = AppRoute.Dashboard }
                        if (user == null) {
                            currentRoute = AppRoute.Welcome
                        } else {
                            val savedJobs by vm.repo.observeSavedJobs(user.id).collectAsState(initial = emptyList())
                            val apps by vm.repo.observeTeacherApplications(user.id).collectAsState(initial = emptyList())
                            val isSaved = savedJobs.any { it.vacancyId == route.vacancy.id }
                            val hasApplied = apps.any { it.vacancyId == route.vacancy.id }
                            VacancyDetailScreen(
                                vacancy = route.vacancy,
                                matchBreakdown = route.match,
                                isSaved = isSaved,
                                hasApplied = hasApplied,
                                language = state.language,
                                onLanguageSelect = vm::setLanguage,
                                onBack = { currentRoute = AppRoute.Dashboard },
                                onApply = {
                                    vm.applyForVacancy(
                                        vacancy = route.vacancy,
                                        teacherId = user.id,
                                        teacherName = user.fullName,
                                        matchScore = route.match?.totalPercent ?: 0
                                    )
                                },
                                onToggleSave = { vm.toggleSaveJob(user.id, route.vacancy.id, isSaved) },
                                onShare = { shareVacancyText(context, route.vacancy) }
                            )
                        }
                    }

                    is AppRoute.Conversation -> {
                        val user = state.activeUser
                        BackHandler { currentRoute = AppRoute.Dashboard }
                        if (user == null) {
                            currentRoute = AppRoute.Welcome
                        } else {
                            val msgs by vm.repo.observeMessages(route.conversation.id).collectAsState(initial = emptyList())
                            ConversationThreadScreen(
                                conversation = route.conversation,
                                currentUser = user,
                                messages = msgs,
                                language = state.language,
                                onLanguageSelect = vm::setLanguage,
                                onBack = { currentRoute = AppRoute.Dashboard },
                                onSendMessage = { text -> vm.sendMessage(route.conversation, user.id, user.fullName, text) },
                                onApproveContact = { approved ->
                                    vm.approveContact(route.conversation.id, approved)
                                    currentRoute = AppRoute.Conversation(route.conversation.copy(contactApproved = approved))
                                },
                                onBlock = { blocked ->
                                    vm.blockConversation(route.conversation.id, blocked)
                                    currentRoute = AppRoute.Conversation(route.conversation.copy(isBlocked = blocked))
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
