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
        installSplashScreen() // 启动界面

        super.onCreate(savedInstanceState)
        enableEdgeToEdge() // 沉浸式状态栏

        setContent {
            AppNavigation()
        }
    }
}

