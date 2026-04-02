package cn.andrew.digitalhealth.main

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import cn.andrew.digitalhealth.ui.navigation.AppNavigation

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen() // 启动界面

        super.onCreate(savedInstanceState)
        enableEdgeToEdge() // 沉浸式系统栏

        setContent {
            AppNavigation()
        }
    }
}