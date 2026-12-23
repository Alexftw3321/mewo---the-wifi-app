package com.example

import android.app.Application
import com.example.crash.CrashReporter
import com.example.settings.AppSettingsStore

class MewoApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashReporter.installGlobalHandler(this) {
            AppSettingsStore.getInstance(this).settings.value
        }
    }
}
