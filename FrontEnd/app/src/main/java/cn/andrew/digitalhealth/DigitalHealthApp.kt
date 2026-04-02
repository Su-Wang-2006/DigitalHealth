package cn.andrew.digitalhealth

import android.app.Application
import cn.andrew.digitalhealth.data.AppGraph

class DigitalHealthApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppGraph.initialize(this)
    }
}
