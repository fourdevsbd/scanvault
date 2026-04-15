package com.fourdevs.scanvault

import android.app.Application
import com.fourdevs.scanvault.work.SyncWorker
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class ScanVaultApp : Application() {
    override fun onCreate() {
        super.onCreate()
        SyncWorker.enqueuePeriodic(this)
    }
}