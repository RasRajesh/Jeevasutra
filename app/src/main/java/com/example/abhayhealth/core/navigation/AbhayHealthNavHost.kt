package com.example.abhayhealth.core.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.abhayhealth.data.sync.CloudSyncStatus
import com.example.abhayhealth.domain.model.AuthState
import com.example.abhayhealth.feature.assistant.AiAssistantViewModel
import com.example.abhayhealth.feature.auth.AuthViewModel
import com.example.abhayhealth.feature.auth.EnterPhoneScreen
import com.example.abhayhealth.feature.doctorpack.DoctorVisitPackScreen
import com.example.abhayhealth.feature.doctorpack.DoctorVisitPackViewModel
import com.example.abhayhealth.feature.healthconnect.HealthConnectManager
import com.example.abhayhealth.feature.telemetry.presentation.ConnectedHealthScreen
import com.example.abhayhealth.feature.telemetry.presentation.ConnectedHealthViewModel
import com.example.abhayhealth.feature.visualhealth.presentation.VisualHealthScreen
import com.example.abhayhealth.feature.visualhealth.presentation.VisualHealthViewModel
import com.example.abhayhealth.feature.home.HomeViewModel
import com.example.abhayhealth.feature.main.MainScreen
import com.example.abhayhealth.feature.me.MeViewModel
import com.example.abhayhealth.feature.medicines.MedicinesViewModel
import com.example.abhayhealth.feature.onboarding.OnboardingViewModel
import com.example.abhayhealth.feature.pin.PinLoginScreen
import com.example.abhayhealth.feature.pin.PinLoginViewModel
import com.example.abhayhealth.feature.pin.PinSetupScreen
import com.example.abhayhealth.feature.pin.PinSetupViewModel
import com.example.abhayhealth.feature.profile.ProfileEditScreen
import com.example.abhayhealth.feature.profile.ProfileSetupScreen
import com.example.abhayhealth.feature.profile.ProfileViewModel
import com.example.abhayhealth.feature.records.ExtractionReviewScreen
import com.example.abhayhealth.feature.records.ExtractionReviewViewModel
import com.example.abhayhealth.feature.records.RecordsViewModel
import com.example.abhayhealth.feature.splash.SplashScreen
import com.example.abhayhealth.feature.splash.SplashViewModel
import com.example.abhayhealth.feature.trends.TrendsViewModel

@Composable
fun AbhayHealthNavHost(
    splashViewModel: SplashViewModel,
    onboardingViewModel: OnboardingViewModel,
    authViewModel: AuthViewModel,
    profileViewModel: ProfileViewModel,
    extractionReviewViewModel: ExtractionReviewViewModel,
    homeViewModel: HomeViewModel,
    recordsViewModel: RecordsViewModel,
    trendsViewModel: TrendsViewModel,
    medicinesViewModel: MedicinesViewModel,
    meViewModel: MeViewModel,
    pinSetupViewModel: PinSetupViewModel,
    pinLoginViewModel: PinLoginViewModel,
    modifier: Modifier = Modifier,
    aiAssistantViewModel: AiAssistantViewModel? = null,
    doctorVisitPackViewModel: DoctorVisitPackViewModel? = null,
    visualHealthViewModel: VisualHealthViewModel? = null,
    connectedHealthViewModel: ConnectedHealthViewModel? = null,
    healthConnectManager: com.example.abhayhealth.feature.healthconnect.HealthConnectManager? = null,
    syncStatus: CloudSyncStatus = CloudSyncStatus.ONLINE_SYNCED,
    navController: NavHostController = rememberNavController()
) {
    val authState by authViewModel.authState.collectAsState()

    // Observe global authentication state for seamless navigation transitions
    LaunchedEffect(authState) {
        when (authState) {
            is AuthState.Authenticated -> {
                val currentRoute = navController.currentDestination?.route
                if (currentRoute == NavRoutes.WELCOME || currentRoute == NavRoutes.VERIFY_OTP || currentRoute == NavRoutes.ENTER_PHONE || currentRoute == NavRoutes.ONBOARDING) {
                    profileViewModel.loadProfileForCurrentUser()
                    navController.navigate(NavRoutes.PROFILE_SETUP) {
                        popUpTo(NavRoutes.ONBOARDING) { inclusive = true }
                    }
                }
            }
            is AuthState.Unauthenticated -> {
                val currentRoute = navController.currentDestination?.route
                if (currentRoute == NavRoutes.MAIN || currentRoute == NavRoutes.PROFILE_EDIT || currentRoute?.startsWith("extraction_review") == true || currentRoute == NavRoutes.PIN_LOGIN || currentRoute == NavRoutes.PIN_SETUP) {
                    navController.navigate(NavRoutes.ONBOARDING) {
                        popUpTo(NavRoutes.MAIN) { inclusive = true }
                    }
                }
            }
            else -> {}
        }
    }

    NavHost(
        navController = navController,
        startDestination = NavRoutes.SPLASH,
        enterTransition = { fadeIn() + slideInHorizontally { it / 4 } },
        exitTransition = { fadeOut() + slideOutHorizontally { -it / 4 } },
        popEnterTransition = { fadeIn() + slideInHorizontally { -it / 4 } },
        popExitTransition = { fadeOut() + slideOutHorizontally { it / 4 } },
        modifier = modifier
    ) {
        composable(NavRoutes.SPLASH) {
            SplashScreen(
                viewModel = splashViewModel,
                onNavigateNext = { targetRoute ->
                    navController.navigate(targetRoute) {
                        popUpTo(NavRoutes.SPLASH) {
                            inclusive = true
                        }
                    }
                }
            )
        }

        composable(NavRoutes.ONBOARDING) {
            EnterPhoneScreen(
                viewModel = authViewModel,
                onboardingViewModel = onboardingViewModel,
                onBackClick = null
            )
        }

        composable(NavRoutes.WELCOME) {
            EnterPhoneScreen(
                viewModel = authViewModel,
                onboardingViewModel = onboardingViewModel,
                onBackClick = null
            )
        }

        composable(NavRoutes.ENTER_PHONE) {
            EnterPhoneScreen(
                viewModel = authViewModel,
                onboardingViewModel = onboardingViewModel,
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }

        composable(NavRoutes.PROFILE_SETUP) {
            ProfileSetupScreen(
                viewModel = profileViewModel,
                onSetupFinished = {
                    navController.navigate(NavRoutes.PIN_SETUP) {
                        popUpTo(NavRoutes.PROFILE_SETUP) { inclusive = true }
                    }
                }
            )
        }

        composable(NavRoutes.PIN_SETUP) {
            val authUser = (authState as? AuthState.Authenticated)?.user
            val uid = authUser?.uid ?: ""
            PinSetupScreen(
                viewModel = pinSetupViewModel,
                accountUid = uid,
                isResetMode = false,
                canSkip = true,
                onSuccess = {
                    navController.navigate(NavRoutes.MAIN) {
                        popUpTo(NavRoutes.PIN_SETUP) { inclusive = true }
                    }
                },
                onSkip = {
                    navController.navigate(NavRoutes.MAIN) {
                        popUpTo(NavRoutes.PIN_SETUP) { inclusive = true }
                    }
                }
            )
        }

        composable(NavRoutes.PIN_LOGIN) {
            val authUser = (authState as? AuthState.Authenticated)?.user
            val uid = authUser?.uid ?: ""
            val phone = authUser?.phoneNumber
            PinLoginScreen(
                viewModel = pinLoginViewModel,
                accountUid = uid,
                accountPhoneNumber = phone,
                onSuccess = {
                    navController.navigate(NavRoutes.MAIN) {
                        popUpTo(NavRoutes.PIN_LOGIN) { inclusive = true }
                    }
                },
                onForgotPinClick = {
                    authViewModel.signOut()
                    navController.navigate(NavRoutes.ENTER_PHONE) {
                        popUpTo(NavRoutes.PIN_LOGIN) { inclusive = true }
                    }
                },
                onUseOtpClick = {
                    authViewModel.signOut()
                    navController.navigate(NavRoutes.ENTER_PHONE) {
                        popUpTo(NavRoutes.PIN_LOGIN) { inclusive = true }
                    }
                }
            )
        }

        composable(NavRoutes.PROFILE_EDIT) {
            val authUser = (authState as? AuthState.Authenticated)?.user
            val accountContact = authUser?.phoneNumber?.takeIf { it.isNotBlank() } ?: authUser?.email
            ProfileEditScreen(
                viewModel = profileViewModel,
                userPhone = accountContact,
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = NavRoutes.EXTRACTION_REVIEW,
            arguments = listOf(navArgument("recordId") { type = NavType.LongType })
        ) { backStackEntry ->
            val recordId = backStackEntry.arguments?.getLong("recordId") ?: -1L
            LaunchedEffect(recordId) {
                if (recordId != -1L) {
                    extractionReviewViewModel.loadRecordAndInfo(recordId)
                }
            }
            ExtractionReviewScreen(
                viewModel = extractionReviewViewModel,
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }

        composable(NavRoutes.DOCTOR_VISIT_PACK) {
            if (doctorVisitPackViewModel != null) {
                DoctorVisitPackScreen(
                    viewModel = doctorVisitPackViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }

        composable(NavRoutes.VISUAL_HEALTH) {
            if (visualHealthViewModel != null) {
                VisualHealthScreen(
                    viewModel = visualHealthViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }

        composable(NavRoutes.CONNECTED_HEALTH) {
            if (connectedHealthViewModel != null) {
                ConnectedHealthScreen(
                    viewModel = connectedHealthViewModel,
                    healthConnectManager = healthConnectManager,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }

        composable(NavRoutes.MAIN) {
            MainScreen(
                homeViewModel = homeViewModel,
                recordsViewModel = recordsViewModel,
                trendsViewModel = trendsViewModel,
                medicinesViewModel = medicinesViewModel,
                meViewModel = meViewModel,
                aiAssistantViewModel = aiAssistantViewModel,
                syncStatus = syncStatus,
                onEditProfileClick = {
                    profileViewModel.loadProfileForCurrentUser()
                    navController.navigate(NavRoutes.PROFILE_EDIT)
                },
                onRecordReviewClick = { recordId ->
                    navController.navigate(NavRoutes.extractionReview(recordId))
                },
                onOpenDoctorVisitPack = {
                    navController.navigate(NavRoutes.DOCTOR_VISIT_PACK)
                },
                onOpenVisualHealth = {
                    navController.navigate(NavRoutes.VISUAL_HEALTH)
                },
                onSignOutClick = {
                    authViewModel.signOut()
                }
            )
        }
    }
}
