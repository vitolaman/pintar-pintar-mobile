package com.getmobilestack.kmp.android

import android.app.Application
import io.github.aakira.napier.DebugAntilog
import io.github.aakira.napier.Napier

class MobileStackApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Release builds log nothing until a crash-reporting service is chosen.
        if (BuildConfig.DEBUG) Napier.base(DebugAntilog())
    }
}
