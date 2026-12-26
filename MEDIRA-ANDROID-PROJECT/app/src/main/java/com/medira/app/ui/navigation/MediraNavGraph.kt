package com.medira.app.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.medira.app.ui.screens.AiConsultationScreen
import com.medira.app.ui.screens.AuthFormScreen
import com.medira.app.ui.screens.ConsultationHistoryScreen
import com.medira.app.ui.screens.ConsultationResultsScreen
import com.medira.app.ui.screens.DailyCoachScreen
import com.medira.app.ui.screens.DashboardScreen
import com.medira.app.ui.screens.FacilityLocatorScreen
import com.medira.app.ui.screens.FamilyProfilesScreen
import com.medira.app.ui.screens.HealthProfileScreen
import com.medira.app.ui.screens.MediaAnalysisScreen
import com.medira.app.ui.screens.MedicalRecordsScreen
import com.medira.app.ui.screens.MedicationInfoScreen
import com.medira.app.ui.screens.NotificationsScreen
import com.medira.app.ui.screens.NutritionScreen
import com.medira.app.ui.screens.OnboardingScreen
import com.medira.app.ui.screens.PremiumScreen
import com.medira.app.ui.screens.SettingsPrivacyScreen
import com.medira.app.ui.screens.SplashScreen
import com.medira.app.ui.screens.SymptomAssessmentScreen
import com.medira.app.ui.screens.VoiceAssistantScreen
import com.medira.app.ui.components.MediraLogoMark
import com.medira.app.ui.theme.MediraCyan
import com.medira.app.ui.viewmodel.MediraAppViewModel

sealed class MediraRoute(val route: String) {
    data object Splash : MediraRoute("splash")
    data object Onboarding : MediraRoute("onboarding")
    data object Register : MediraRoute("register")
    data object Login : MediraRoute("login")
    data object PasswordRecovery : MediraRoute("password_recovery")
    data object HealthProfile : MediraRoute("health_profile")
    data object Dashboard : MediraRoute("dashboard")
    data object Consultation : MediraRoute("consultation")
    data object SymptomAssessment : MediraRoute("symptom_assessment")
    data object ConsultationResults : MediraRoute("consultation_results")
    data object DocumentAnalysis : MediraRoute("document_analysis")
    data object SkinAnalysis : MediraRoute("skin_analysis")
    data object VoiceAssistant : MediraRoute("voice_assistant")
    data object Nutrition : MediraRoute("nutrition")
    data object DailyCoach : MediraRoute("daily_coach")
    data object MedicationInfo : MediraRoute("medication_info")
    data object MedicalRecords : MediraRoute("medical_records")
    data object ConsultationHistory : MediraRoute("consultation_history")
    data object FamilyProfiles : MediraRoute("family_profiles")
    data object FacilityLocator : MediraRoute("facility_locator")
    data object ProfessionalDirectory : MediraRoute("professional_directory")
    data object Notifications : MediraRoute("notifications")
    data object Premium : MediraRoute("premium")
    data object SettingsPrivacy : MediraRoute("settings_privacy")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediraNavGraph(vm: MediraAppViewModel = viewModel()) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    val language by vm.language.collectAsState()
    val isAuthenticated by vm.isAuthenticated.collectAsState()
    val isDemoMode by vm.isDemoMode.collectAsState()
    val authLoading by vm.authLoading.collectAsState()
    val authMessage by vm.authMessage.collectAsState()
    val profile by vm.profile.collectAsState()
    val consultations by vm.consultations.collectAsState()
    val records by vm.healthRecords.collectAsState()
    val wellnessLogs by vm.wellnessLogs.collectAsState()
    val familyMembers by vm.familyMembers.collectAsState()
    val notifications by vm.notifications.collectAsState()

    val unreadCount = notifications.count { !it.read }

    val authRoutes = setOf(
        MediraRoute.Splash.route,
        MediraRoute.Onboarding.route,
        MediraRoute.Login.route,
        MediraRoute.Register.route,
        MediraRoute.PasswordRecovery.route
    )

    val mainTabs = setOf(
        MediraRoute.Dashboard.route,
        MediraRoute.Consultation.route,
        MediraRoute.MedicalRecords.route,
        MediraRoute.DailyCoach.route,
        MediraRoute.SettingsPrivacy.route
    )

    val bottomTabs = listOf(
        Triple(MediraRoute.Dashboard, Icons.Outlined.Home, if (language == "fr") "Accueil" else "Home"),
        Triple(MediraRoute.Consultation, Icons.Outlined.MedicalServices, if (language == "fr") "Consulter" else "Consult"),
        Triple(MediraRoute.MedicalRecords, Icons.Outlined.FavoriteBorder, if (language == "fr") "Santé" else "Health"),
        Triple(MediraRoute.DailyCoach, Icons.Outlined.Spa, if (language == "fr") "Bien-être" else "Wellness"),
        Triple(MediraRoute.SettingsPrivacy, Icons.Outlined.Person, if (language == "fr") "Profil" else "Profile")
    )

    val showChrome = currentRoute != null && currentRoute !in authRoutes
    val showBack = showChrome && currentRoute !in mainTabs

    Scaffold(
        topBar = {
            if (showChrome) {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MediraLogoMark(size = 24.dp)
                            Text(
                                text = routeTitle(currentRoute, language),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    },
                    navigationIcon = {
                        if (showBack) {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                    contentDescription = if (language == "fr") "Retour" else "Back"
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = { navController.navigate(MediraRoute.Notifications.route) }) {
                            BadgedBox(
                                badge = {
                                    if (unreadCount > 0) {
                                        Badge { Text(unreadCount.toString()) }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Notifications,
                                    contentDescription = "Notifications"
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            }
        },
        bottomBar = {
            if (showChrome) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    bottomTabs.forEach { (dest, icon, label) ->
                        val selected = currentRoute == dest.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(dest.route) {
                                    popUpTo(MediraRoute.Dashboard.route) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MediraCyan,
                                selectedTextColor = MediraCyan
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = MediraRoute.Splash.route,
            modifier = Modifier.padding(padding),
            enterTransition = { fadeIn() },
            exitTransition = { fadeOut() }
        ) {
            composable(MediraRoute.Splash.route) {
                SplashScreen(
                    language = language,
                    onFinished = {
                        val dest = if (isAuthenticated || isDemoMode) {
                            MediraRoute.Dashboard.route
                        } else {
                            MediraRoute.Onboarding.route
                        }
                        navController.navigate(dest) {
                            popUpTo(MediraRoute.Splash.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(MediraRoute.Onboarding.route) {
                OnboardingScreen(
                    language = language,
                    onLanguageChange = vm::setLanguage,
                    onLoginClick = { navController.navigate(MediraRoute.Login.route) },
                    onRegisterClick = { navController.navigate(MediraRoute.Register.route) },
                    onDemoClick = {
                        vm.enterDemoMode()
                        navController.navigate(MediraRoute.Dashboard.route) {
                            popUpTo(MediraRoute.Onboarding.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(MediraRoute.Login.route) {
                AuthFormScreen(
                    mode = "login",
                    language = language,
                    loading = authLoading,
                    message = authMessage,
                    onSubmit = { _, email, pass ->
                        vm.signInWithEmail(email, pass) {
                            navController.navigate(MediraRoute.Dashboard.route) {
                                popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
                            }
                        }
                    },
                    onSwitchMode = { target ->
                        when (target) {
                            "register" -> navController.navigate(MediraRoute.Register.route)
                            "recover" -> navController.navigate(MediraRoute.PasswordRecovery.route)
                            else -> navController.navigate(MediraRoute.Login.route)
                        }
                    },
                    onDemoClick = {
                        vm.enterDemoMode()
                        navController.navigate(MediraRoute.Dashboard.route) {
                            popUpTo(MediraRoute.Onboarding.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(MediraRoute.Register.route) {
                AuthFormScreen(
                    mode = "register",
                    language = language,
                    loading = authLoading,
                    message = authMessage,
                    onSubmit = { name, email, pass ->
                        vm.registerWithEmail(name, email, pass) {
                            navController.navigate(MediraRoute.HealthProfile.route) {
                                popUpTo(MediraRoute.Onboarding.route) { inclusive = true }
                            }
                        }
                    },
                    onSwitchMode = { target ->
                        when (target) {
                            "login" -> navController.navigate(MediraRoute.Login.route)
                            "recover" -> navController.navigate(MediraRoute.PasswordRecovery.route)
                            else -> navController.navigate(MediraRoute.Register.route)
                        }
                    },
                    onDemoClick = {
                        vm.enterDemoMode()
                        navController.navigate(MediraRoute.Dashboard.route) {
                            popUpTo(MediraRoute.Onboarding.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(MediraRoute.PasswordRecovery.route) {
                AuthFormScreen(
                    mode = "recover",
                    language = language,
                    loading = authLoading,
                    message = authMessage,
                    onSubmit = { _, email, _ ->
                        vm.sendPasswordReset(email)
                    },
                    onSwitchMode = { target ->
                        when (target) {
                            "register" -> navController.navigate(MediraRoute.Register.route)
                            else -> navController.navigate(MediraRoute.Login.route)
                        }
                    },
                    onDemoClick = {
                        vm.enterDemoMode()
                        navController.navigate(MediraRoute.Dashboard.route) {
                            popUpTo(MediraRoute.Onboarding.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(MediraRoute.HealthProfile.route) {
                HealthProfileScreen(
                    language = language,
                    profile = profile,
                    onSave = vm::saveProfile,
                    onDone = {
                        if (!navController.popBackStack()) {
                            navController.navigate(MediraRoute.Dashboard.route)
                        }
                    }
                )
            }

            composable(MediraRoute.Dashboard.route) {
                DashboardScreen(
                    language = language,
                    profile = profile,
                    consultationsCount = consultations.size,
                    recordsCount = records.size,
                    latestWaterMl = wellnessLogs.firstOrNull()?.waterMl ?: 0,
                    familyCount = familyMembers.size,
                    onNavigate = { route -> navController.navigate(route) }
                )
            }

            composable(MediraRoute.Consultation.route) {
                AiConsultationScreen(
                    vm = vm,
                    onOpenVoice = { navController.navigate(MediraRoute.VoiceAssistant.route) },
                    onOpenDocs = { navController.navigate(MediraRoute.DocumentAnalysis.route) },
                    onOpenResults = { navController.navigate(MediraRoute.ConsultationResults.route) }
                )
            }

            composable(MediraRoute.SymptomAssessment.route) {
                SymptomAssessmentScreen(
                    vm = vm,
                    onSubmitted = { navController.navigate(MediraRoute.Consultation.route) }
                )
            }

            composable(MediraRoute.ConsultationResults.route) {
                ConsultationResultsScreen(vm = vm)
            }

            composable(MediraRoute.ConsultationHistory.route) {
                ConsultationHistoryScreen(
                    vm = vm,
                    onOpenResult = { navController.navigate(MediraRoute.ConsultationResults.route) }
                )
            }

            composable(MediraRoute.DocumentAnalysis.route) {
                MediaAnalysisScreen(vm = vm, isSkin = false)
            }

            composable(MediraRoute.SkinAnalysis.route) {
                MediaAnalysisScreen(vm = vm, isSkin = true)
            }

            composable(MediraRoute.VoiceAssistant.route) {
                VoiceAssistantScreen(vm = vm)
            }

            composable(MediraRoute.Nutrition.route) {
                NutritionScreen(vm = vm)
            }

            composable(MediraRoute.DailyCoach.route) {
                DailyCoachScreen(vm = vm)
            }

            composable(MediraRoute.MedicationInfo.route) {
                MedicationInfoScreen(vm = vm)
            }

            composable(MediraRoute.MedicalRecords.route) {
                MedicalRecordsScreen(vm = vm)
            }

            composable(MediraRoute.FamilyProfiles.route) {
                FamilyProfilesScreen(vm = vm)
            }

            composable(MediraRoute.FacilityLocator.route) {
                FacilityLocatorScreen(vm = vm, isProfessionalDirectory = false)
            }

            composable(MediraRoute.ProfessionalDirectory.route) {
                FacilityLocatorScreen(vm = vm, isProfessionalDirectory = true)
            }

            composable(MediraRoute.Notifications.route) {
                NotificationsScreen(vm = vm)
            }

            composable(MediraRoute.Premium.route) {
                PremiumScreen(language = language)
            }

            composable(MediraRoute.SettingsPrivacy.route) {
                SettingsPrivacyScreen(
                    vm = vm,
                    onOpenRoute = { route -> navController.navigate(route) },
                    onSignedOut = {
                        navController.navigate(MediraRoute.Onboarding.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }
        }
    }
}

private fun routeTitle(route: String?, language: String): String {
    val fr = language == "fr"
    return when (route) {
        MediraRoute.Dashboard.route -> "MEDIRA"
        MediraRoute.Consultation.route -> if (fr) "Consultation IA" else "AI Consultation"
        MediraRoute.SymptomAssessment.route -> if (fr) "Symptômes" else "Symptom Assessment"
        MediraRoute.ConsultationResults.route -> if (fr) "Résultats" else "Consultation Results"
        MediraRoute.ConsultationHistory.route -> if (fr) "Historique" else "History"
        MediraRoute.DocumentAnalysis.route -> if (fr) "Documents Médicaux" else "Document Analysis"
        MediraRoute.SkinAnalysis.route -> if (fr) "Analyse Cutanée" else "Skin Analysis"
        MediraRoute.VoiceAssistant.route -> if (fr) "Assistant Vocal" else "Voice Assistant"
        MediraRoute.Nutrition.route -> "Nutrition"
        MediraRoute.DailyCoach.route -> if (fr) "Coach Bien-être" else "Daily Coach"
        MediraRoute.MedicationInfo.route -> if (fr) "Médicaments" else "Medications"
        MediraRoute.MedicalRecords.route -> if (fr) "Dossier Médical" else "Medical Records"
        MediraRoute.FamilyProfiles.route -> if (fr) "Famille" else "Family Profiles"
        MediraRoute.FacilityLocator.route -> if (fr) "Centres de Santé" else "Facilities"
        MediraRoute.ProfessionalDirectory.route -> if (fr) "Professionnels" else "Professionals"
        MediraRoute.Notifications.route -> "Notifications"
        MediraRoute.Premium.route -> "MEDIRA Premium"
        MediraRoute.SettingsPrivacy.route -> if (fr) "Profil & Sécurité" else "Profile & Privacy"
        MediraRoute.HealthProfile.route -> if (fr) "Profil Santé" else "Health Profile"
        else -> "MEDIRA"
    }
}
