package com.getmobilestack.kmp.pintar.app

import com.getmobilestack.kmp.pintar.notifications.PushPlatform
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow

/** Incoming deep link or push notification tap handed from platform entry points to Compose. */
data class ExternalNavigationEvent(
    val rawTarget: String,
    val notificationId: String? = null,
)

/**
 * Process-wide bridge between platform entry points (Android MainActivity / FCM service,
 * iOS SwiftUI AppDelegate) and [PintarRoot].
 */
object AppExternalBridge {
    private val navigationChannel = Channel<ExternalNavigationEvent>(capacity = Channel.BUFFERED)
    val navigationEvents: Flow<ExternalNavigationEvent> = navigationChannel.receiveAsFlow()

    private val _pushTokens = MutableStateFlow<String?>(null)
    val pushTokens: StateFlow<String?> = _pushTokens.asStateFlow()

    private val _refreshSignals = MutableSharedFlow<Unit>(extraBufferCapacity = 4)

    /** Fires when the app returns to foreground or receives a push while open so badges refresh. */
    val refreshSignals: SharedFlow<Unit> = _refreshSignals.asSharedFlow()

    fun emitNavigation(rawTarget: String, notificationId: String? = null) {
        val trimmed = rawTarget.trim()
        if (trimmed.isEmpty()) return
        val cleanId = notificationId?.trim()?.takeIf(String::isNotEmpty)
        navigationChannel.trySend(ExternalNavigationEvent(trimmed, cleanId))
    }

    /** A tapped push notification; the arguments are the fields of its data payload. */
    fun emitNotification(type: String?, deepLinkPath: String?, refType: String?, refId: String?, notificationId: String?) {
        emitNavigation(DeepLinkMapper.notificationPath(type, deepLinkPath, refType, refId), notificationId)
    }

    fun updatePushToken(token: String?) {
        _pushTokens.value = token?.trim()?.takeIf(String::isNotEmpty)
    }

    fun notifyAppForegrounded() {
        _refreshSignals.tryEmit(Unit)
    }

    fun notifyPushReceived() {
        _refreshSignals.tryEmit(Unit)
    }
}

/** Platform capabilities for push registration, notification permission, and browser handoff. */
object PlatformPush {
    val platform: PushPlatform get() = platformPushPlatform()
    val appId: String get() = platformPushAppId()
    fun refreshToken() = platformPushRefreshToken()
    fun requestNotificationPermissionIfNeeded() = platformPushRequestPermissionIfNeeded()

    /**
     * Opens [url] in an external browser without looping back into our own App Link handler.
     * Returns true when a browser activity or system URL opener handled the request.
     */
    fun openExternalBrowser(url: String): Boolean = platformOpenExternalBrowser(url)
}

internal expect fun platformPushPlatform(): PushPlatform
internal expect fun platformPushAppId(): String
internal expect fun platformPushRefreshToken()
internal expect fun platformPushRequestPermissionIfNeeded()
internal expect fun platformOpenExternalBrowser(url: String): Boolean
