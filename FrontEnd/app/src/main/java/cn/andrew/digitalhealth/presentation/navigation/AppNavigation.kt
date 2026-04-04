package cn.andrew.digitalhealth.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.NavType
import android.net.Uri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import cn.andrew.digitalhealth.core.session.UserSession
import cn.andrew.digitalhealth.presentation.ui.archive.screen.AIReportDetailScreen
import cn.andrew.digitalhealth.presentation.ui.archive.screen.UploadArchiveScreen
import cn.andrew.digitalhealth.presentation.ui.auth.screen.LoginScreen
import cn.andrew.digitalhealth.presentation.ui.auth.screen.RegisterScreen
import cn.andrew.digitalhealth.presentation.ui.chat.screen.ChatScreen
import cn.andrew.digitalhealth.presentation.ui.home.screen.MainPageScreen
import cn.andrew.digitalhealth.presentation.ui.member.screen.EditProfileScreen
import cn.andrew.digitalhealth.presentation.ui.metric.screen.EditMetricsScreen
import cn.andrew.digitalhealth.presentation.ui.metric.screen.MetricDetailScreen
import cn.andrew.digitalhealth.presentation.ui.organ.screen.OrganDetailScreen
import cn.andrew.digitalhealth.presentation.ui.profile.screen.ProfilePageScreen
import cn.andrew.digitalhealth.presentation.viewmodel.MemberViewModel
import cn.andrew.digitalhealth.presentation.viewmodel.MetricViewModel
import cn.andrew.digitalhealth.presentation.viewmodel.OrganViewModel
import cn.andrew.digitalhealth.presentation.viewmodel.UploadViewModel

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    val sharedMemberViewModel: MemberViewModel = hiltViewModel()
    val sharedOrganViewModel: OrganViewModel = hiltViewModel()
    val sharedUploadViewModel: UploadViewModel = hiltViewModel()
    val sharedMetricViewModel: MetricViewModel = hiltViewModel()
    val uploadUiState = sharedUploadViewModel.uiState.collectAsState().value

    NavHost(
        navController = navController,
        startDestination = if (UserSession.isLoggedIn()) "page/main" else "login"
    ) {
        composable("login") {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate("page/main") {
                        popUpTo("login") { inclusive = true }
                    }
                },
                onGoToRegister = { navController.navigate("register") }
            )
        }

        composable("register") {
            RegisterScreen(
                onRegisterSuccess = {
                    navController.navigate("member/profile") {
                        popUpTo("login") { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable("member/profile") {
            EditProfileScreen(
                onEditDone = {
                    navController.navigate("page/main") {
                        popUpTo("member/profile") { inclusive = true }
                    }
                },
                onBack = {
                    navController.navigate("page/main") {
                        popUpTo("member/profile") { inclusive = true }
                    }
                }
            )
        }

        composable("page/main") {
            MainPageScreen(
                navController = navController,
                memberViewModel = sharedMemberViewModel,
                organViewModel = sharedOrganViewModel,
                uploadViewModel = sharedUploadViewModel,
                metricViewModel = sharedMetricViewModel
            )
        }

        composable("page/profile") {
            ProfilePageScreen(
                navController = navController,
                memberViewModel = sharedMemberViewModel
            )
        }

        composable(
            route = "page/upload?uri={uri}",
            arguments = listOf(navArgument("uri") { nullable = true })
        ) { backStackEntry ->
            val uriString = backStackEntry.arguments?.getString("uri")
            val initialUri = uriString?.let { Uri.parse(it) }

            UploadArchiveScreen(
                initialUri = initialUri,
                onBack = { navController.popBackStack() },
                memberViewModel = sharedMemberViewModel,
                uploadViewModel = sharedUploadViewModel
            )
        }

        composable("explain") {
            val item = uploadUiState.selectedArchiveItem

            if (item != null) {
                AIReportDetailScreen(
                    item = item,
                    uploadViewModel = sharedUploadViewModel,
                    onBack = { navController.popBackStack() }
                )
            } else {
                LaunchedEffect(Unit) { navController.popBackStack() }
            }
        }

        composable(
            route = "organ_report/{organName}",
            arguments = listOf(
                navArgument("organName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val organName = backStackEntry.arguments?.getString("organName") ?: ""
            OrganDetailScreen(
                organName = organName,
                organViewModel = sharedOrganViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable("chat") {
            ChatScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable("edit_metrics") {
            EditMetricsScreen(
                navController = navController,
                viewModel = sharedMetricViewModel
            )
        }

        composable(
            route = "metric_detail/{metricName}",
            arguments = listOf(navArgument("metricName") { type = NavType.StringType })
        ) { backStackEntry ->
            val metricName = backStackEntry.arguments?.getString("metricName") ?: "指标详情"

            MetricDetailScreen(
                navController = navController,
                viewModel = sharedMetricViewModel,
                metricTitle = metricName
            )
        }
    }
}

