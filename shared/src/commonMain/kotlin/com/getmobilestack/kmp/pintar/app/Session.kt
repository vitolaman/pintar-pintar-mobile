package com.getmobilestack.kmp.pintar.app

import com.getmobilestack.kmp.pintar.account.AccountApiException
import com.getmobilestack.kmp.pintar.account.AccountProfile
import com.getmobilestack.kmp.pintar.account.AccountRepository
import com.getmobilestack.kmp.pintar.account.AccountSession
import com.getmobilestack.kmp.pintar.account.AccountUser
import com.getmobilestack.kmp.pintar.account.SavedAccount
import com.getmobilestack.kmp.pintar.account.SavedAccountStore
import com.getmobilestack.kmp.pintar.account.SessionStore
import com.getmobilestack.kmp.pintar.account.rememberAccount
import com.getmobilestack.kmp.pintar.designsystem.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

/** Small key-value store for non-secret preferences (theme, chosen workspace). Platform-backed. */
interface PreferenceStore {
    fun get(key: String): String?
    fun set(key: String, value: String?)
}

/** Which bottom-bar set is shown. Merchant and mentor workspaces need the matching profile flag. */
enum class Workspace { Learner, Merchant, Mentor }

/** Outcome of [SessionController.switchTo]. */
sealed interface AccountSwitch {
    data class Switched(val name: String) : AccountSwitch

    /** The saved session was rejected (or is gone); the account was removed from this device. */
    data object Expired : AccountSwitch

    /** The session could not be checked or stored; the current account stays. */
    data object Failed : AccountSwitch

    /** The person signed out, signed in or was signed out while the check ran, so the switch no longer applies. */
    data object Superseded : AccountSwitch
}

/**
 * Signed-in state for the whole app: token, profile, workspace and theme, and the accounts saved for "Ganti akun".
 * Tokens live only in the secure [SessionStore] and [SavedAccountStore]; nothing here is logged.
 */
class SessionController(
    private val store: SessionStore,
    private val savedAccounts: SavedAccountStore,
    val preferences: PreferenceStore,
    private val account: AccountRepository,
    private val scope: CoroutineScope,
) {
    private val _session = MutableStateFlow(store.load())
    val session: StateFlow<AccountSession?> = _session.asStateFlow()

    private val _accounts = MutableStateFlow(savedAccounts.load())

    /** Accounts signed in on this device, the current one included, like the web's saved sessions. */
    val accounts: StateFlow<List<SavedAccount>> = _accounts.asStateFlow()

    private val _profile = MutableStateFlow<AccountProfile?>(null)
    val profile: StateFlow<AccountProfile?> = _profile.asStateFlow()

    private val _workspace = MutableStateFlow(Workspace.Learner)
    val workspace: StateFlow<Workspace> = _workspace.asStateFlow()

    private val _theme = MutableStateFlow(preferences.get(KEY_THEME)?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.Light)
    val theme: StateFlow<ThemeMode> = _theme.asStateFlow()

    private val _expired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Emits once each time the backend rejects the saved token; the UI then opens sign-in. */
    val expired: SharedFlow<Unit> = _expired.asSharedFlow()

    val token: String? get() = _session.value?.token
    val isSignedIn: Boolean get() = _session.value != null

    init {
        if (_session.value != null) refreshProfile()
    }

    fun refreshProfile(): Job? {
        val current = token ?: return null
        return scope.launch {
            runCatching { account.getProfile(current) }
                .onSuccess { profile ->
                    if (token != current) return@onSuccess
                    _profile.value = profile
                    repairStoredUser(current, profile)
                    rememberCurrentAccount(profile)
                    val saved = preferences.get(KEY_WORKSPACE)?.let { runCatching { Workspace.valueOf(it) }.getOrNull() }
                    _workspace.value = saved?.takeIf { allowed(it, profile) } ?: Workspace.Learner
                }
                // A 401 is handled by onUnauthorized through the HTTP client; other failures keep the session.
        }
    }

    suspend fun signIn(email: String, password: String) {
        start(account.signIn(email.trim(), password))
    }

    suspend fun signUp(name: String, email: String, password: String) {
        start(account.signUp(name.trim(), email.trim(), password))
    }

    /** Signs in with Google; returns true when the account still has to go through onboarding. */
    suspend fun signInWithGoogle(idToken: String): Boolean = startAndCheckOnboarding(account.signInWithGoogle(idToken))

    /** Links Google to the password account and signs in; returns like [signInWithGoogle]. */
    suspend fun linkGoogle(idToken: String, password: String): Boolean =
        startAndCheckOnboarding(account.linkGoogle(idToken, password))

    private fun start(session: AccountSession): Job? {
        val previous = _session.value
        if (previous != null && previous.user.id != session.user.id) {
            // "Tambah akun": another person signed in over the current one, which stays saved. They start in the
            // learner area, as after a switch.
            _profile.value = null
            _workspace.value = Workspace.Learner
            preferences.set(KEY_WORKSPACE, null)
        }
        replaceSession(session)
        return refreshProfile()
    }

    /**
     * Switches to the saved account [id] after checking its session with its own token, as the web's `switchAccount`
     * does. A rejected token removes the account from this device; the current account is never signed out here,
     * because the HTTP client reports a 401 for that token only.
     */
    suspend fun switchTo(id: String): AccountSwitch {
        val saved = _accounts.value.firstOrNull { it.id == id } ?: return AccountSwitch.Expired
        val startedFrom = token
        val profile = try {
            account.getProfile(saved.session.token)
        } catch (e: CancellationException) {
            throw e
        } catch (e: AccountApiException) {
            if (token != startedFrom) return AccountSwitch.Superseded
            if (e.statusCode != 401 && e.statusCode != 403) return AccountSwitch.Failed
            saveAccounts(_accounts.value.filterNot { it.id == id })
            return AccountSwitch.Expired
        } catch (_: Exception) {
            return AccountSwitch.Failed
        }
        // A slow check must not sign someone back in after Keluar or an expired session.
        if (token != startedFrom || _accounts.value.none { it.id == id }) return AccountSwitch.Superseded
        try {
            replaceSession(saved.session.copy(user = AccountUser(profile.id, profile.name, profile.email)))
        } catch (_: IllegalStateException) {
            return AccountSwitch.Failed
        }
        _profile.value = profile
        rememberCurrentAccount(profile)
        _workspace.value = Workspace.Learner
        preferences.set(KEY_WORKSPACE, null)
        return AccountSwitch.Switched(profile.name)
    }

    private fun rememberCurrentAccount(profile: AccountProfile) {
        val current = _session.value ?: return
        saveAccounts(rememberAccount(_accounts.value, SavedAccount(current, profile.avatarUrl)))
    }

    /**
     * The list only makes switching quicker, so a phone that cannot write it keeps the accounts for this run instead of
     * failing the sign-in or profile load around it. The next profile load writes the list again.
     */
    private fun saveAccounts(accounts: List<SavedAccount>) {
        _accounts.value = accounts
        try {
            savedAccounts.save(accounts)
        } catch (_: IllegalStateException) {
            println("Pintar: saved accounts could not be stored on this device")
        }
    }

    /** Keluar and expiry forget every saved account, as the web does, so nobody else can switch into one. */
    private fun forgetAccounts() {
        _accounts.value = emptyList()
        savedAccounts.clear()
    }

    // A profile that could not be loaded does not hold up the sign-in, so it counts as onboarded.
    private suspend fun startAndCheckOnboarding(session: AccountSession): Boolean {
        start(session)?.join()
        return _profile.value?.let { it.onboarding.completedAt == null } ?: false
    }

    fun replaceSession(session: AccountSession) {
        store.save(session)
        _session.value = session
        // Keep a saved entry's token and name in step with the session it belongs to.
        val saved = _accounts.value.firstOrNull { it.id == session.user.id }
        if (saved != null && saved.session != session) saveAccounts(rememberAccount(_accounts.value, saved.copy(session = session)))
    }

    fun updateProfile(profile: AccountProfile) { _profile.value = profile }

    /** Signs out on request: forgets the session, every saved account and the chosen workspace. */
    fun signOut() {
        preferences.set(KEY_WORKSPACE, null)
        // Both are attempted, so one failed delete never leaves the other's tokens behind.
        try { clearSession() } finally { forgetAccounts() }
    }

    /**
     * The backend answered 401 to a request carrying [token] (null: the current one). Signs out once even when
     * several requests fail together, forgets the saved accounts as the web does, and keeps the chosen workspace so
     * signing in again returns to it.
     */
    fun onUnauthorized(token: String? = null) {
        val current = _session.value ?: return
        if (token != null && token != current.token) return
        if (!_session.compareAndSet(current, null)) return
        try { clearSession() } finally { forgetAccounts() }
        _expired.tryEmit(Unit)
    }

    private fun clearSession() {
        _session.value = null
        _profile.value = null
        _workspace.value = Workspace.Learner
        store.clear()
    }

    /** A stored session whose user part was unreadable keeps only the token; the profile fills it back in. */
    private fun repairStoredUser(token: String, profile: AccountProfile) {
        val current = _session.value?.takeIf { it.token == token } ?: return
        val user = AccountUser(profile.id, profile.name, profile.email)
        if (current.user != user) replaceSession(current.copy(user = user))
    }

    fun switchWorkspace(target: Workspace): Boolean {
        val profile = _profile.value
        if (target != Workspace.Learner && (profile == null || !allowed(target, profile))) return false
        _workspace.value = target
        preferences.set(KEY_WORKSPACE, target.name)
        return true
    }

    fun setTheme(mode: ThemeMode) {
        _theme.value = mode
        preferences.set(KEY_THEME, mode.name)
    }

    private fun allowed(workspace: Workspace, profile: AccountProfile) = when (workspace) {
        Workspace.Learner -> true
        Workspace.Merchant -> profile.isMerchant
        Workspace.Mentor -> profile.isMentor
    }

    private companion object {
        const val KEY_THEME = "theme_mode"
        const val KEY_WORKSPACE = "workspace"
    }
}
