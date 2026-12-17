package com.getmobilestack.kmp.pintar.app

import com.getmobilestack.kmp.pintar.account.AccountApiException
import com.getmobilestack.kmp.pintar.account.AccountProfile
import com.getmobilestack.kmp.pintar.account.AccountRepository
import com.getmobilestack.kmp.pintar.account.AccountSession
import com.getmobilestack.kmp.pintar.account.AccountUser
import com.getmobilestack.kmp.pintar.account.LearningItem
import com.getmobilestack.kmp.pintar.account.Onboarding
import com.getmobilestack.kmp.pintar.account.OnboardingUpdate
import com.getmobilestack.kmp.pintar.account.PASSWORD_ACCOUNT_EXISTS
import com.getmobilestack.kmp.pintar.account.ProfileUpdate
import com.getmobilestack.kmp.pintar.account.SessionStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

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

    private class FakeAccount(val profile: AccountProfile, val googleError: Exception? = null) : AccountRepository {
        override suspend fun signIn(email: String, password: String) = AccountSession("new", AccountUser(profile.id, profile.name, profile.email))
        override suspend fun signUp(name: String, email: String, password: String) = error("unused")
        override suspend fun signInWithGoogle(idToken: String) = googleError?.let { throw it } ?: signIn(profile.email, "")
        override suspend fun linkGoogle(idToken: String, password: String) = signInWithGoogle(idToken)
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

    @Test fun `a mode the profile has no role for is refused and the learner mode stays`() {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val stored = AccountSession("t", AccountUser("u1", "Rina", "rina@example.com"))
        val learnerOnly = SessionController(MemoryStore(stored), MemoryPreferences(), FakeAccount(merchant.copy(isMerchant = false, merchantId = null)), scope)
        assertFalse(learnerOnly.switchWorkspace(Workspace.Merchant))
        assertEquals(Workspace.Learner, learnerOnly.workspace.value)

        val merchantOnly = SessionController(MemoryStore(stored), MemoryPreferences(), FakeAccount(merchant), scope)
        assertFalse(merchantOnly.switchWorkspace(Workspace.Mentor))
        assertEquals(Workspace.Learner, merchantOnly.workspace.value)
        assertTrue(merchantOnly.switchWorkspace(Workspace.Merchant))
        assertEquals(Workspace.Merchant, merchantOnly.workspace.value)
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

    @Test fun `google sign-in stores the session and asks only new accounts for onboarding`() = runBlocking {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val store = MemoryStore(null)
        val onboarded = merchant.copy(onboarding = Onboarding(completedAt = "2026-12-01T00:00:00.000Z"))

        assertTrue(SessionController(store, MemoryPreferences(), FakeAccount(merchant), scope).signInWithGoogle("id-token"))
        assertEquals("new", store.saved?.token)
        assertFalse(SessionController(MemoryStore(null), MemoryPreferences(), FakeAccount(onboarded), scope).linkGoogle("id-token", "pw"))
        scope.cancel()
    }

    @Test fun `a failed google sign-in or link stores nothing`() = runBlocking {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val store = MemoryStore(null)
        val error = AccountApiException(409, "exists", PASSWORD_ACCOUNT_EXISTS)
        val session = SessionController(store, MemoryPreferences(), FakeAccount(merchant, error), scope)

        assertFailsWith<AccountApiException> { session.signInWithGoogle("id-token") }
        assertFailsWith<AccountApiException> { session.linkGoogle("id-token", "pw") }
        assertNull(store.saved)
        assertNull(session.token)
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
