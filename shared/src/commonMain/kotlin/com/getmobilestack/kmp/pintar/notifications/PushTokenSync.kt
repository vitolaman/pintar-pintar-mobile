package com.getmobilestack.kmp.pintar.notifications

import com.getmobilestack.kmp.pintar.app.PreferenceStore
import kotlin.random.Random
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Coordinates registering the device push token after sign-in / token refresh and
 * unregistering it on explicit sign-out before the local JWT is cleared.
 */
class PushTokenController(
    private val repository: NotificationRepository,
    private val preferences: PreferenceStore,
    private val platform: PushPlatform,
    private val appId: String,
    private val idGenerator: () -> String = ::generateOpaqueDeviceId,
) {
    private var lastAuthToken: String? = null
    private var lastSyncedPushToken: String? = null

    // One request at a time, in order: a slow sync for the previous account must not land after the current one's and
    // hand the device back to it.
    private val order = Mutex()

    /** Stable, non-PII installation identifier stored in non-secret app preferences. */
    fun deviceId(): String {
        val existing = preferences.get(KEY_DEVICE_ID)?.trim()?.takeIf(String::isNotEmpty)
        if (existing != null) return existing
        val created = idGenerator().take(128)
        preferences.set(KEY_DEVICE_ID, created)
        return created
    }

    /**
     * Upserts the push token for [authToken]. Re-registers whenever the signed-in JWT or
     * the push token changes so switching accounts on a shared device transfers ownership.
     */
    suspend fun sync(authToken: String, pushToken: String): Boolean = order.withLock { register(authToken, pushToken) }

    private suspend fun register(authToken: String, pushToken: String): Boolean {
        val cleanAuth = authToken.trim()
        val cleanPush = pushToken.trim()
        if (cleanAuth.isEmpty() || cleanPush.isEmpty()) return false
        if (cleanAuth == lastAuthToken && cleanPush == lastSyncedPushToken) return false

        repository.registerPushToken(
            token = cleanAuth,
            request = PushTokenRegistration(
                token = cleanPush,
                platform = platform,
                deviceId = deviceId(),
                appId = appId,
            ),
        )
        lastAuthToken = cleanAuth
        lastSyncedPushToken = cleanPush
        preferences.set(KEY_LAST_REGISTERED_TOKEN, cleanPush)
        return true
    }

    /**
     * Unregisters the active push token using [authToken] BEFORE the JWT is cleared locally.
     * Network/API failures are swallowed so sign-out never blocks.
     */
    suspend fun unregisterBeforeSignOut(authToken: String?, activePushToken: String?) =
        order.withLock { unregister(authToken, activePushToken) }

    private suspend fun unregister(authToken: String?, activePushToken: String?) {
        val cleanAuth = authToken?.trim()?.takeIf(String::isNotEmpty)
        val tokenToRemove = activePushToken?.trim()?.takeIf(String::isNotEmpty)
            ?: lastSyncedPushToken
            ?: preferences.get(KEY_LAST_REGISTERED_TOKEN)?.trim()?.takeIf(String::isNotEmpty)

        lastAuthToken = null
        lastSyncedPushToken = null
        preferences.set(KEY_LAST_REGISTERED_TOKEN, null)

        if (cleanAuth == null || tokenToRemove == null) return
        runCatching { repository.unregisterPushToken(cleanAuth, tokenToRemove) }
    }

    fun clearLocalSyncState() {
        lastAuthToken = null
        lastSyncedPushToken = null
    }

    companion object {
        const val KEY_DEVICE_ID = "push_device_id"
        const val KEY_LAST_REGISTERED_TOKEN = "push_last_token"
    }
}

private fun generateOpaqueDeviceId(): String {
    val hex = "0123456789abcdef"
    val bytes = Random.nextBytes(16)
    return buildString(32) {
        for (b in bytes) {
            val v = b.toInt() and 0xFF
            append(hex[v ushr 4])
            append(hex[v and 0x0F])
        }
    }
}
