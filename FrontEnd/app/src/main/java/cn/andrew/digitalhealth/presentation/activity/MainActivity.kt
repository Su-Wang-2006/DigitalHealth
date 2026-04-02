package cn.andrew.digitalhealth.presentation.activity

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import cn.andrew.digitalhealth.presentation.navigation.AppNavigation
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen() // 鍚姩鐣岄潰

        super.onCreate(savedInstanceState)
        enableEdgeToEdge() // 娌夋蹈寮忕郴缁熸爮

        setContent {
            AppNavigation()
        }
    }
}

