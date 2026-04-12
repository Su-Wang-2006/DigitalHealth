package cn.andrew.digitalhealth.presentation.activity

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import cn.andrew.digitalhealth.core.session.UserSession
import cn.andrew.digitalhealth.presentation.navigation.AppNavigation
import cn.andrew.digitalhealth.presentation.viewmodel.MemberViewModel
import cn.andrew.digitalhealth.presentation.viewmodel.MetricViewModel
import cn.andrew.digitalhealth.presentation.viewmodel.OrganViewModel
import cn.andrew.digitalhealth.presentation.viewmodel.UploadViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val memberViewModel: MemberViewModel by viewModels()
    private val organViewModel: OrganViewModel by viewModels()
    private val uploadViewModel: UploadViewModel by viewModels()
    private val metricViewModel: MetricViewModel by viewModels()

    @Volatile
    private var keepSplashVisible = UserSession.isLoggedIn()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        splashScreen.setKeepOnScreenCondition { keepSplashVisible }

        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (UserSession.isLoggedIn()) {
            lifecycleScope.launch {
                preloadHomeDataForSplash()
            }
        } else {
            keepSplashVisible = false
        }

        setContent {
            AppNavigation(
                sharedMemberViewModel = memberViewModel,
                sharedOrganViewModel = organViewModel,
                sharedUploadViewModel = uploadViewModel,
                sharedMetricViewModel = metricViewModel
            )
        }
    }

    private suspend fun preloadHomeDataForSplash() {
        try {
            memberViewModel.refreshAll()

            val firstMember = withTimeoutOrNull(2500) {
                memberViewModel.uiState
                    .map { it.primaryMember ?: it.memberList.firstOrNull() }
                    .filterNotNull()
                    .first()
            }

            if (firstMember != null) {
                memberViewModel.selectMember(firstMember)
                metricViewModel.loadMemberMetrics(firstMember.id)
                uploadViewModel.fetchArchives(firstMember.id)
                organViewModel.fetchHealthPortrait(firstMember.id)

                withTimeoutOrNull(1200) {
                    organViewModel.uiState
                        .map { state ->
                            val readyForMember = state.currentMemberId == firstMember.id &&
                                (state.portraitData != null || state.errorMessage != null)
                            if (readyForMember) state else null
                        }
                        .filterNotNull()
                        .first()
                }
            }
        } finally {
            keepSplashVisible = false
        }
    }
}
