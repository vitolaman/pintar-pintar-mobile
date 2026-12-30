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
import com.getmobilestack.kmp.pintar.account.SavedAccount
import com.getmobilestack.kmp.pintar.account.SavedAccountStore
import com.getmobilestack.kmp.pintar.account.SessionStore
import kotlinx.coroutines.CompletableDeferred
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
        val session = SessionController(store, MemoryAccounts(), preferences, FakeAccount(merchant), scope)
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
        val learnerOnly = SessionController(MemoryStore(stored), MemoryAccounts(), MemoryPreferences(), FakeAccount(merchant.copy(isMerchant = false, merchantId = null)), scope)
        assertFalse(learnerOnly.switchWorkspace(Workspace.Merchant))
        assertEquals(Workspace.Learner, learnerOnly.workspace.value)

        val merchantOnly = SessionController(MemoryStore(stored), MemoryAccounts(), MemoryPreferences(), FakeAccount(merchant), scope)
        assertFalse(merchantOnly.switchWorkspace(Workspace.Mentor))
        assertEquals(Workspace.Learner, merchantOnly.workspace.value)
        assertTrue(merchantOnly.switchWorkspace(Workspace.Merchant))
        assertEquals(Workspace.Merchant, merchantOnly.workspace.value)
        scope.cancel()
    }

    @Test fun `explicit sign-out forgets the workspace`() {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val preferences = MemoryPreferences()
        val session = SessionController(MemoryStore(AccountSession("t", AccountUser("u1", "Rina", "rina@example.com"))), MemoryAccounts(), preferences, FakeAccount(merchant), scope)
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

        assertTrue(SessionController(store, MemoryAccounts(), MemoryPreferences(), FakeAccount(merchant), scope).signInWithGoogle("id-token"))
        assertEquals("new", store.saved?.token)
        assertFalse(SessionController(MemoryStore(null), MemoryAccounts(), MemoryPreferences(), FakeAccount(onboarded), scope).linkGoogle("id-token", "pw"))
        scope.cancel()
    }

    @Test fun `a failed google sign-in or link stores nothing`() = runBlocking {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val store = MemoryStore(null)
        val error = AccountApiException(409, "exists", PASSWORD_ACCOUNT_EXISTS)
        val session = SessionController(store, MemoryAccounts(), MemoryPreferences(), FakeAccount(merchant, error), scope)

        assertFailsWith<AccountApiException> { session.signInWithGoogle("id-token") }
        assertFailsWith<AccountApiException> { session.linkGoogle("id-token", "pw") }
        assertNull(store.saved)
        assertNull(session.token)
        scope.cancel()
    }

    @Test fun `a session restored without its user is repaired from the profile`() {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val store = MemoryStore(AccountSession("t", AccountUser("", "", "")))
        val session = SessionController(store, MemoryAccounts(), MemoryPreferences(), FakeAccount(merchant), scope)
        assertEquals(AccountUser("u1", "Rina", "rina@example.com"), store.saved?.user)
        assertEquals(merchant, session.profile.value)
        scope.cancel()
    }

    /* ---------------- Saved accounts ("Ganti akun") ---------------- */

    private class MemoryAccounts(var saved: List<SavedAccount> = emptyList()) : SavedAccountStore {
        override fun load() = saved
        override fun save(accounts: List<SavedAccount>) { saved = accounts }
        override fun clear() { saved = emptyList() }
    }

    /** Answers the profile per token, as the backend does; [rejected] tokens get 401, [unreachable] ones fail. */
    private class TokenProfiles(
        val profiles: Map<String, AccountProfile>,
        val rejected: Set<String> = emptySet(),
        val unreachable: Set<String> = emptySet(),
    ) : AccountRepository {
        override suspend fun signIn(email: String, password: String) =
            profiles.getValue("t-ani").let { AccountSession("t-ani", AccountUser(it.id, it.name, it.email)) }
        override suspend fun signUp(name: String, email: String, password: String) = error("unused")
        override suspend fun signInWithGoogle(idToken: String) = error("unused")
        override suspend fun linkGoogle(idToken: String, password: String) = error("unused")
        override suspend fun requestPasswordReset(email: String) = Unit
        override suspend fun getProfile(token: String): AccountProfile {
            if (token in rejected) throw AccountApiException(401, "Unauthorized")
            if (token in unreachable) throw IllegalStateException("offline")
            return profiles.getValue(token)
        }
        override suspend fun updateProfile(token: String, update: ProfileUpdate) = error("unused")
        override suspend fun getLearning(token: String) = emptyList<LearningItem>()
        override suspend fun updateOnboarding(token: String, update: OnboardingUpdate) = Unit
    }

    private val rina = AccountSession("t-rina", AccountUser("u1", "Rina", "rina@example.com"))
    private val budi = AccountSession("t-budi", AccountUser("u2", "Budi", "budi@example.com"))
    private val budiProfile = AccountProfile("u2", "Budi", "budi@example.com", isMentor = true, avatarUrl = "https://cdn.example.com/budi.png")
    private val aniProfile = AccountProfile("u3", "Ani", "ani@example.com")

    @Test fun `the signed-in account is saved once its profile loads`() {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val accounts = MemoryAccounts()
        val session = SessionController(MemoryStore(rina), accounts, MemoryPreferences(), TokenProfiles(mapOf("t-rina" to merchant)), scope)
        assertEquals(listOf(SavedAccount(rina, null)), accounts.saved)
        assertEquals(accounts.saved, session.accounts.value)
        scope.cancel()
    }

    @Test fun `switching checks the saved session and starts the account in learner mode`() = runBlocking {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val store = MemoryStore(rina)
        val accounts = MemoryAccounts(listOf(SavedAccount(rina), SavedAccount(budi)))
        val preferences = MemoryPreferences()
        val session = SessionController(store, accounts, preferences, TokenProfiles(mapOf("t-rina" to merchant, "t-budi" to budiProfile)), scope)
        session.switchWorkspace(Workspace.Merchant)

        assertEquals(AccountSwitch.Switched("Budi"), session.switchTo("u2"))
        assertEquals("t-budi", store.saved?.token)
        assertEquals(budiProfile, session.profile.value)
        assertEquals(Workspace.Learner, session.workspace.value)
        assertNull(preferences.values["workspace"])
        assertEquals(listOf("u1", "u2"), accounts.saved.map { it.id })
        assertEquals("https://cdn.example.com/budi.png", accounts.saved.last().avatarUrl)
        scope.cancel()
    }

    @Test fun `a rejected saved session is removed and the current account stays`() = runBlocking {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val store = MemoryStore(rina)
        val accounts = MemoryAccounts(listOf(SavedAccount(rina), SavedAccount(budi)))
        val session = SessionController(store, accounts, MemoryPreferences(), TokenProfiles(mapOf("t-rina" to merchant), rejected = setOf("t-budi")), scope)

        assertEquals(AccountSwitch.Expired, session.switchTo("u2"))
        assertEquals("t-rina", store.saved?.token)
        assertEquals(merchant, session.profile.value)
        assertEquals(listOf("u1"), accounts.saved.map { it.id })
        scope.cancel()
    }

    @Test fun `a switch that cannot reach the server keeps everything`() = runBlocking {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val store = MemoryStore(rina)
        val accounts = MemoryAccounts(listOf(SavedAccount(rina), SavedAccount(budi)))
        val session = SessionController(store, accounts, MemoryPreferences(), TokenProfiles(mapOf("t-rina" to merchant), unreachable = setOf("t-budi")), scope)

        assertEquals(AccountSwitch.Failed, session.switchTo("u2"))
        assertEquals("t-rina", store.saved?.token)
        assertEquals(listOf("u1", "u2"), accounts.saved.map { it.id })
        scope.cancel()
    }

    @Test fun `adding an account keeps the previous one and starts in learner mode`() = runBlocking {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val accounts = MemoryAccounts()
        val preferences = MemoryPreferences()
        val session = SessionController(MemoryStore(rina), accounts, preferences, TokenProfiles(mapOf("t-rina" to merchant, "t-ani" to aniProfile)), scope)
        session.switchWorkspace(Workspace.Merchant)

        session.signIn("ani@example.com", "pw")
        assertEquals("t-ani", session.token)
        assertEquals(Workspace.Learner, session.workspace.value)
        assertEquals(listOf("u1", "u3"), accounts.saved.map { it.id })
        scope.cancel()
    }

    @Test fun `keluar and an expired session forget every saved account`() {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val profiles = TokenProfiles(mapOf("t-rina" to merchant, "t-budi" to budiProfile))
        val signedOut = MemoryAccounts(listOf(SavedAccount(rina), SavedAccount(budi)))
        SessionController(MemoryStore(rina), signedOut, MemoryPreferences(), profiles, scope).signOut()
        assertTrue(signedOut.saved.isEmpty())

        val expired = MemoryAccounts(listOf(SavedAccount(rina), SavedAccount(budi)))
        val session = SessionController(MemoryStore(rina), expired, MemoryPreferences(), profiles, scope)
        session.onUnauthorized("t-budi")
        assertEquals(2, expired.saved.size, "a 401 for a saved, not current, token changes nothing")
        session.onUnauthorized("t-rina")
        assertTrue(expired.saved.isEmpty())
        assertTrue(session.accounts.value.isEmpty())
        scope.cancel()
    }

    @Test fun `a switch that finishes after keluar or expiry signs nobody in`() = runBlocking {
        for (leave in listOf<(SessionController) -> Unit>({ it.signOut() }, { it.onUnauthorized("t-rina") })) {
            val scope = CoroutineScope(Dispatchers.Unconfined)
            val answer = CompletableDeferred<Unit>()
            val profiles = TokenProfiles(mapOf("t-rina" to merchant, "t-budi" to budiProfile))
            val slow = object : AccountRepository by profiles {
                override suspend fun getProfile(token: String): AccountProfile {
                    if (token == "t-budi") answer.await()
                    return profiles.getProfile(token)
                }
            }
            val store = MemoryStore(rina)
            val accounts = MemoryAccounts(listOf(SavedAccount(rina), SavedAccount(budi)))
            val session = SessionController(store, accounts, MemoryPreferences(), slow, scope)
            var result: AccountSwitch? = null
            scope.launch { result = session.switchTo("u2") }
            leave(session)
            answer.complete(Unit)
            assertEquals(AccountSwitch.Superseded, result)
            assertNull(session.token)
            assertNull(store.saved)
            assertTrue(accounts.saved.isEmpty())
            scope.cancel()
        }
    }

    @Test fun `a phone that cannot store the account list still signs in`() {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val broken = object : SavedAccountStore {
            override fun load() = emptyList<SavedAccount>()
            override fun save(accounts: List<SavedAccount>) = error("keystore unavailable")
            override fun clear() = Unit
        }
        val session = SessionController(MemoryStore(rina), broken, MemoryPreferences(), TokenProfiles(mapOf("t-rina" to merchant)), scope)
        assertEquals(merchant, session.profile.value)
        assertEquals(listOf("u1"), session.accounts.value.map { it.id })
        scope.cancel()
    }

    @Test fun `keluar forgets the saved accounts even when the session cannot be deleted`() {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val stuck = object : SessionStore {
            override fun load() = rina
            override fun save(session: AccountSession) = Unit
            override fun clear() = error("keystore unavailable")
        }
        val accounts = MemoryAccounts(listOf(SavedAccount(rina), SavedAccount(budi)))
        val session = SessionController(stuck, accounts, MemoryPreferences(), TokenProfiles(mapOf("t-rina" to merchant)), scope)
        assertFailsWith<IllegalStateException> { session.signOut() }
        assertTrue(accounts.saved.isEmpty())
        assertNull(session.token)
        scope.cancel()
    }
}
