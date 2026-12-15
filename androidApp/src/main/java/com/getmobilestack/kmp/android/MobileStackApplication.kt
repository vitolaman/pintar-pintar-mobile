package com.getmobilestack.kmp.android

import android.app.Application
import com.getmobilestack.kmp.pintar.app.AndroidPushHooks
import io.github.aakira.napier.DebugAntilog
import io.github.aakira.napier.Napier

class MobileStackApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Release builds log nothing until a crash-reporting service is chosen.
        if (BuildConfig.DEBUG) Napier.base(DebugAntilog())
        PushRuntime.ensureNotificationChannel(this)
        AndroidPushHooks.appIdProvider = { packageName }
        AndroidPushHooks.tokenRefresher = { PushRuntime.refreshToken(this) }
        AndroidPushHooks.browserOpener = { url -> PushRuntime.openExternalBrowser(this, url) }
    }
}
