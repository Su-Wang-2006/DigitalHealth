package cn.andrew.digitalhealth.app

import android.app.Application
import cn.andrew.digitalhealth.core.session.UserSession
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class DigitalHealthApp : Application() {
    override fun onCreate() {
        super.onCreate()
        UserSession.initialize(this)
    }
}
