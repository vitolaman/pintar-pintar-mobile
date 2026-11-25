package com.getmobilestack.kmp.pintar.app

import com.getmobilestack.kmp.pintar.account.AccountProfile
import com.getmobilestack.kmp.pintar.account.AccountRepository
import com.getmobilestack.kmp.pintar.account.AccountSession
import com.getmobilestack.kmp.pintar.account.AccountUser
import com.getmobilestack.kmp.pintar.account.LearningItem
import com.getmobilestack.kmp.pintar.account.OnboardingUpdate
import com.getmobilestack.kmp.pintar.account.ProfileUpdate
import com.getmobilestack.kmp.pintar.account.SessionStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SessionControllerTest {
    private class MemoryStore(var saved: AccountSession?) : SessionStore {
        override fun load() = saved
        override fun save(session: AccountSession) { saved = session }
        override fun clear() { saved = null }
    }

    private class MemoryPreferences : PreferenceStore {
        val values = mutableMapOf<String, String>()
        override fun get(key: String) = values[key]
        override fun set(key: String, value: String?) { if (value == null) values.remove(key) else values[key] = value }
    }

    private class FakeAccount(val profile: AccountProfile) : AccountRepository {
        override suspend fun signIn(email: String, password: String) = AccountSession("new", AccountUser(profile.id, profile.name, profile.email))
        override suspend fun signUp(name: String, email: String, password: String) = error("unused")
        override suspend fun requestPasswordReset(email: String) = Unit
        override suspend fun getProfile(token: String) = profile
        override suspend fun updateProfile(token: String, update: ProfileUpdate) = profile
        override suspend fun getLearning(token: String) = emptyList<LearningItem>()
        override suspend fun updateOnboarding(token: String, update: OnboardingUpdate) = Unit
    }

    private val merchant = AccountProfile("u1", "Rina", "rina@example.com", isMerchant = true, merchantId = "m1")

    @Test fun `expired token signs out once and keeps the workspace for the next sign-in`() {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val store = MemoryStore(AccountSession("old", AccountUser("u1", "Rina", "rina@example.com")))
        val preferences = MemoryPreferences()
        val session = SessionController(store, preferences, FakeAccount(merchant), scope)
        val expirations = mutableListOf<Unit>()
        scope.launch { session.expired.collect { expirations += it } }
        session.switchWorkspace(Workspace.Merchant)

        session.onUnauthorized("other-token")
        assertEquals("old", session.token)
        session.onUnauthorized("old")
        session.onUnauthorized("old")
        session.onUnauthorized()

        assertNull(session.token)
        assertNull(store.saved)
        assertEquals(1, expirations.size)
        assertEquals(Workspace.Learner, session.workspace.value)
        assertEquals("Merchant", preferences.values["workspace"])
        scope.cancel()
    }

    @Test fun `explicit sign-out forgets the workspace`() {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val preferences = MemoryPreferences()
        val session = SessionController(MemoryStore(AccountSession("t", AccountUser("u1", "Rina", "rina@example.com"))), preferences, FakeAccount(merchant), scope)
        session.switchWorkspace(Workspace.Merchant)
        session.signOut()
        assertNull(session.token)
        assertNull(preferences.values["workspace"])
        scope.cancel()
    }

    @Test fun `a session restored without its user is repaired from the profile`() {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val store = MemoryStore(AccountSession("t", AccountUser("", "", "")))
        val session = SessionController(store, MemoryPreferences(), FakeAccount(merchant), scope)
        assertEquals(AccountUser("u1", "Rina", "rina@example.com"), store.saved?.user)
        assertEquals(merchant, session.profile.value)
        scope.cancel()
    }
}
