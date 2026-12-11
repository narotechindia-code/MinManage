package com.narotech.minmanage

import android.app.Application
import com.narotech.minmanage.updater.UpdateCheckWorker

class MinManageApp : Application() {
    override fun onCreate() {
        super.onCreate()
        UpdateCheckWorker.createChannels(this)
        UpdateCheckWorker.schedulePeriodicCheck(this)
    }
}
