package com.getmobilestack.kmp.pintar.app

import com.getmobilestack.kmp.pintar.notifications.PushPlatform

/**
 * Hooks populated by `androidApp` so `shared` stays independent of Firebase Messaging and Activity APIs.
 */
object AndroidPushHooks {
    var appIdProvider: () -> String = { "id.pintarpintar.companion.dev" }
    var tokenRefresher: () -> Unit = {}
    var permissionRequester: () -> Unit = {}
    var browserOpener: (String) -> Boolean = { false }
}

internal actual fun platformPushPlatform(): PushPlatform = PushPlatform.Android
internal actual fun platformPushAppId(): String = AndroidPushHooks.appIdProvider()
internal actual fun platformPushRefreshToken() = AndroidPushHooks.tokenRefresher()
internal actual fun platformPushRequestPermissionIfNeeded() = AndroidPushHooks.permissionRequester()
internal actual fun platformOpenExternalBrowser(url: String): Boolean = AndroidPushHooks.browserOpener(url)
