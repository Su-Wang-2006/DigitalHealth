package cn.andrew.digitalhealth.app

import android.app.Application
import cn.andrew.digitalhealth.di.AppGraph

class DigitalHealthApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppGraph.initialize(this)
    }
}


