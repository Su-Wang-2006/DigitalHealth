package cn.andrew.digitalhealth.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.NavType
import android.net.Uri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import cn.andrew.digitalhealth.presentation.view.common.UploadArchiveScreen
import cn.andrew.digitalhealth.presentation.viewmodel.MemberViewModel
import cn.andrew.digitalhealth.presentation.viewmodel.OrganViewModel
import cn.andrew.digitalhealth.presentation.viewmodel.UploadViewModel
import cn.andrew.digitalhealth.presentation.viewmodel.MetricViewModel
import cn.andrew.digitalhealth.presentation.view.auth.LoginPage
import cn.andrew.digitalhealth.presentation.view.auth.RegisterScreen
import cn.andrew.digitalhealth.presentation.view.chat.ChatScreen
import cn.andrew.digitalhealth.presentation.view.common.EditProfileScreen
import cn.andrew.digitalhealth.presentation.view.common.MainPageScreen
import cn.andrew.digitalhealth.presentation.view.common.ProfilePageScreen
import cn.andrew.digitalhealth.presentation.view.metric.EditMetricsScreen
import cn.andrew.digitalhealth.presentation.view.metric.MetricDetailScreen
import cn.andrew.digitalhealth.presentation.view.prof.OrganDetailScreen
import cn.andrew.digitalhealth.presentation.view.rep.AIReportDetailScreen

@Composable
fun AppNavigation() {
    // 鍒涘缓鍙湪閲嶇粍鏃惰浣忕殑 NavController 瀹炰緥
    val navController = rememberNavController()

    // 鍒嗗埆鍒涘缓鎴愬憳鍜屼笂浼犵殑鍏变韩 ViewModel 瀹炰緥
    val sharedMemberViewModel: MemberViewModel = hiltViewModel()
    val sharedOrganViewModel: OrganViewModel = hiltViewModel()
    val sharedUploadViewModel: UploadViewModel = hiltViewModel()
    val sharedMetricViewModel: MetricViewModel = hiltViewModel()

    NavHost(
        navController = navController,
        startDestination = "auth/login" // 鎸囧畾璧峰椤甸潰
    ) {
        // 鐧诲綍椤甸潰
        composable("auth/login") {
            LoginPage(
                onLoginSuccess = {
                    navController.navigate("page/main") {
                        popUpTo("auth/login") { inclusive = true }
                    }
                },
                onGoToRegister = { navController.navigate("auth/register") }
            )
        }

        // 娉ㄥ唽椤甸潰
        composable("auth/register") {
            RegisterScreen(
                onRegisterSuccess = {
                    navController.navigate("member/profile") {
                        popUpTo("auth/login") { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        // 濉啓淇℃伅椤甸潰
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

        // 鍔熻兘涓婚〉闈?
        composable("page/main") {
            MainPageScreen(
                navController = navController,
                memberViewModel = sharedMemberViewModel,
                organViewModel = sharedOrganViewModel,
                uploadViewModel = sharedUploadViewModel,
                metricViewModel = sharedMetricViewModel
            )
        }

        // 璧勬枡椤甸潰
        composable("page/profile") {
            ProfilePageScreen(navController = navController)
        }

        // 6. 涓婁紶椤甸潰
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

        // 7. AI 瑙ｈ璇︽儏椤?
        composable("explain") {
            val item = sharedUploadViewModel.selectedArchiveItem

            if (item != null) {
                AIReportDetailScreen(
                    item = item,
                    uploadViewModel = sharedUploadViewModel, // 鍚屾牱浣跨敤鍏变韩鐨?
                    onBack = { navController.popBackStack() }
                )
            } else {
                LaunchedEffect(Unit) { navController.popBackStack() }
            }
        }

        // 9. 鍣ㄥ畼璇︽儏鎶ュ憡椤?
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
                viewModel = sharedMetricViewModel // 浼犲叆鍚屼竴涓?ViewModel 瀹炰緥
            )
        }

        composable(
            route = "metric_detail/{metricName}",
            arguments = listOf(navArgument("metricName") { type = NavType.StringType })
        ) { backStackEntry ->
            // 鎻愬彇鍙傛暟骞朵紶缁欒鎯呴〉
            val metricName = backStackEntry.arguments?.getString("metricName") ?: "鎸囨爣璇︽儏"

            MetricDetailScreen(
                navController = navController,
                viewModel = sharedMetricViewModel, // 浣犵殑 ViewModel
                metricTitle = metricName
            )
        }
    }
}

