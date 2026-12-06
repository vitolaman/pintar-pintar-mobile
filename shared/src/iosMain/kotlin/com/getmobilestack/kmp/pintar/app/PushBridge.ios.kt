package com.getmobilestack.kmp.pintar.app

import com.getmobilestack.kmp.pintar.notifications.PushPlatform
import platform.Foundation.NSBundle
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.registerForRemoteNotifications
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNUserNotificationCenter
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/** Optional Swift-side callback registered when Firebase/APNs SDK is configured. */
object IosPushHooks {
    var tokenRefresher: () -> Unit = {}
}

internal actual fun platformPushPlatform(): PushPlatform = PushPlatform.Ios

internal actual fun platformPushAppId(): String =
    NSBundle.mainBundle.bundleIdentifier ?: "id.pintarpintar.dev"

internal actual fun platformPushRefreshToken() {
    IosPushHooks.tokenRefresher()
}

internal actual fun platformPushRequestPermissionIfNeeded() {
    // Only prompt for OS push permission once Firebase/APNs config is present in the bundle.
    val hasFirebaseConfig = NSBundle.mainBundle.pathForResource("GoogleService-Info", ofType = "plist") != null
    if (!hasFirebaseConfig) return
    val options = UNAuthorizationOptionAlert or UNAuthorizationOptionBadge or UNAuthorizationOptionSound
    UNUserNotificationCenter.currentNotificationCenter().requestAuthorizationWithOptions(options) { granted, _ ->
        if (granted) {
            dispatch_async(dispatch_get_main_queue()) {
                UIApplication.sharedApplication.registerForRemoteNotifications()
            }
        }
    }
}

internal actual fun platformOpenExternalBrowser(url: String): Boolean {
    val nsUrl = NSURL.URLWithString(url) ?: return false
    UIApplication.sharedApplication.openURL(nsUrl, emptyMap<Any?, Any?>(), null)
    return true
}
