package com.getmobilestack.kmp.pintar.notifications

import com.getmobilestack.kmp.pintar.app.PreferenceStore
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PushTokenControllerTest {
    private class MemoryPreferences : PreferenceStore {
        val values = mutableMapOf<String, String>()
        override fun get(key: String) = values[key]
        override fun set(key: String, value: String?) {
            if (value == null) values.remove(key) else values[key] = value
        }
    }

    private class FakeNotificationRepository(
        var failUnregister: Boolean = false,
        var failRegister: Boolean = false,
    ) : NotificationRepository {
        val registered = mutableListOf<Pair<String, PushTokenRegistration>>()
        val unregistered = mutableListOf<Pair<String, String>>()

        override suspend fun list(token: String, page: Int, limit: Int, unreadOnly: Boolean) = error("unused")
        override suspend fun unreadCount(token: String) = 0
        override suspend fun markRead(token: String, notificationId: String) = true
        override suspend fun markAllRead(token: String) = 0
        override suspend fun registerPushToken(token: String, request: PushTokenRegistration): RegisteredPushToken {
            if (failRegister) error("offline")
            registered += token to request
            return RegisteredPushToken("id-1", request.platform.wireValue, "2026-12-06T07:00:00.000Z")
        }

        override suspend fun unregisterPushToken(token: String, pushToken: String) {
            if (failUnregister) error("offline")
            unregistered += token to pushToken
        }
    }

    @Test
    fun `deduplicates unchanged syncs and re-registers on account switch or token rotation`() = runBlocking {
        val prefs = MemoryPreferences()
        val repo = FakeNotificationRepository()
        val controller = PushTokenController(
            repository = repo,
            preferences = prefs,
            platform = PushPlatform.Android,
            appId = "id.pintarpintar.companion.dev",
            idGenerator = { "stable-device-1" },
        )

        assertTrue(controller.sync("jwt-user-a", "fcm:token-1"))
        assertFalse(controller.sync("jwt-user-a", "fcm:token-1"))
        assertTrue(controller.sync("jwt-user-b", "fcm:token-1"))
        assertTrue(controller.sync("jwt-user-b", "fcm:token-2"))

        assertEquals(3, repo.registered.size)
        assertEquals("stable-device-1", repo.registered[0].second.deviceId)
        assertEquals("id.pintarpintar.companion.dev", repo.registered[0].second.appId)
        assertEquals("jwt-user-b", repo.registered[1].first)
        assertEquals("fcm:token-2", repo.registered[2].second.token)
        assertEquals("fcm:token-2", prefs.values[PushTokenController.KEY_LAST_REGISTERED_TOKEN])
    }

    @Test
    fun `registers the same token again after a failed attempt`() = runBlocking {
        val repo = FakeNotificationRepository(failRegister = true)
        val controller = PushTokenController(
            repository = repo,
            preferences = MemoryPreferences(),
            platform = PushPlatform.Android,
            appId = "id.pintarpintar.app",
        )

        assertTrue(runCatching { controller.sync("jwt-user-a", "fcm:token-1") }.isFailure)
        repo.failRegister = false

        assertTrue(controller.sync("jwt-user-a", "fcm:token-1"))
        assertEquals(1, repo.registered.size)
    }

    @Test
    fun `unregisters using active jwt before clearing local state and tolerates offline errors`() = runBlocking {
        val prefs = MemoryPreferences()
        val repo = FakeNotificationRepository()
        val controller = PushTokenController(
            repository = repo,
            preferences = prefs,
            platform = PushPlatform.Ios,
            appId = "id.pintarpintar.dev",
            idGenerator = { "ios-device-1" },
        )

        controller.sync("jwt-user-a", "fcm:ios-token-1")
        // Even if runtime pushToken is null at sign-out, stored last token is unregistered.
        controller.unregisterBeforeSignOut("jwt-user-a", activePushToken = null)

        assertEquals(listOf("jwt-user-a" to "fcm:ios-token-1"), repo.unregistered)
        assertNull(prefs.values[PushTokenController.KEY_LAST_REGISTERED_TOKEN])

        // Offline failure during sign-out is swallowed cleanly.
        repo.failUnregister = true
        controller.sync("jwt-user-a", "fcm:ios-token-2")
        controller.unregisterBeforeSignOut("jwt-user-a", "fcm:ios-token-2")
        assertNull(prefs.values[PushTokenController.KEY_LAST_REGISTERED_TOKEN])
    }
}
