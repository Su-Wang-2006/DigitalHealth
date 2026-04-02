package cn.andrew.digitalhealth.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.NavType
import android.net.Uri
import androidx.lifecycle.viewmodel.compose.viewModel
import cn.andrew.digitalhealth.ui.screen.common.UploadArchiveScreen
import cn.andrew.digitalhealth.viewmodel.MemberViewModel
import cn.andrew.digitalhealth.viewmodel.OrganViewModel
import cn.andrew.digitalhealth.viewmodel.UploadViewModel
import cn.andrew.digitalhealth.viewmodel.MetricViewModel
import cn.andrew.digitalhealth.ui.screen.auth.LoginPage
import cn.andrew.digitalhealth.ui.screen.auth.RegisterScreen
import cn.andrew.digitalhealth.ui.screen.chat.ChatScreen
import cn.andrew.digitalhealth.ui.screen.common.EditProfileScreen
import cn.andrew.digitalhealth.ui.screen.common.MainPageScreen
import cn.andrew.digitalhealth.ui.screen.common.ProfilePageScreen
import cn.andrew.digitalhealth.ui.screen.metric.EditMetricsScreen
import cn.andrew.digitalhealth.ui.screen.metric.MetricDetailScreen
import cn.andrew.digitalhealth.ui.screen.prof.OrganDetailScreen
import cn.andrew.digitalhealth.ui.screen.rep.AIReportDetailScreen

@Composable
fun AppNavigation() {
    // 创建可在重组时记住的 NavController 实例
    val navController = rememberNavController()

    // 分别创建成员和上传的共享 ViewModel 实例
    val sharedMemberViewModel: MemberViewModel = viewModel()
    val sharedOrganViewModel: OrganViewModel = viewModel()
    val sharedUploadViewModel: UploadViewModel = viewModel()
    val sharedMetricViewModel: MetricViewModel = viewModel()

    NavHost(
        navController = navController,
        startDestination = "auth/login" // 指定起始页面
    ) {
        // 登录页面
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

        // 注册页面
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

        // 填写信息页面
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

        // 功能主页面
        composable("page/main") {
            MainPageScreen(
                navController = navController,
                memberViewModel = sharedMemberViewModel,
                organViewModel = sharedOrganViewModel,
                uploadViewModel = sharedUploadViewModel,
                metricViewModel = sharedMetricViewModel
            )
        }

        // 资料页面
        composable("page/profile") {
            ProfilePageScreen(navController = navController)
        }

        // 6. 上传页面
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

        // 7. AI 解读详情页
        composable("explain") {
            val item = sharedUploadViewModel.selectedArchiveItem

            if (item != null) {
                AIReportDetailScreen(
                    item = item,
                    uploadViewModel = sharedUploadViewModel, // 同样使用共享的
                    onBack = { navController.popBackStack() }
                )
            } else {
                LaunchedEffect(Unit) { navController.popBackStack() }
            }
        }

        // 9. 器官详情报告页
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
                viewModel = sharedMetricViewModel // 传入同一个 ViewModel 实例
            )
        }

        composable(
            route = "metric_detail/{metricName}",
            arguments = listOf(navArgument("metricName") { type = NavType.StringType })
        ) { backStackEntry ->
            // 提取参数并传给详情页
            val metricName = backStackEntry.arguments?.getString("metricName") ?: "指标详情"

            MetricDetailScreen(
                navController = navController,
                viewModel = sharedMetricViewModel, // 你的 ViewModel
                metricTitle = metricName
            )
        }
    }
}