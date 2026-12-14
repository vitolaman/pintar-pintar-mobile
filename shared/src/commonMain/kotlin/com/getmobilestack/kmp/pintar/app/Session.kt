package com.getmobilestack.kmp.pintar.app

import com.getmobilestack.kmp.pintar.account.AccountProfile
import com.getmobilestack.kmp.pintar.account.AccountRepository
import com.getmobilestack.kmp.pintar.account.AccountSession
import com.getmobilestack.kmp.pintar.account.AccountUser
import com.getmobilestack.kmp.pintar.account.SessionStore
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

/** Small key-value store for non-secret preferences (theme, chosen workspace). Platform-backed. */
interface PreferenceStore {
    fun get(key: String): String?
    fun set(key: String, value: String?)
}

/** Which bottom-bar set is shown. Merchant and mentor workspaces need the matching profile flag. */
enum class Workspace { Learner, Merchant, Mentor }

/**
 * Signed-in state for the whole app: token, profile, workspace and theme.
 * The token lives only in the secure [SessionStore]; nothing here is logged.
 */
class SessionController(
    private val store: SessionStore,
    val preferences: PreferenceStore,
    private val account: AccountRepository,
    private val scope: CoroutineScope,
) {
    private val _session = MutableStateFlow(store.load())
    val session: StateFlow<AccountSession?> = _session.asStateFlow()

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
                    _profile.value = profile
                    repairStoredUser(current, profile)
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
        replaceSession(session)
        return refreshProfile()
    }

    // A profile that could not be loaded does not hold up the sign-in, so it counts as onboarded.
    private suspend fun startAndCheckOnboarding(session: AccountSession): Boolean {
        start(session)?.join()
        return _profile.value?.let { it.onboarding.completedAt == null } ?: false
    }

    fun replaceSession(session: AccountSession) {
        store.save(session)
        _session.value = session
    }

    fun updateProfile(profile: AccountProfile) { _profile.value = profile }

    /** Signs out on request: forgets the session and the chosen workspace. */
    fun signOut() {
        clearSession()
        preferences.set(KEY_WORKSPACE, null)
    }

    /**
     * The backend answered 401 to a request carrying [token] (null: the current one). Signs out once even when
     * several requests fail together, and keeps the chosen workspace so signing in again returns to it.
     */
    fun onUnauthorized(token: String? = null) {
        val current = _session.value ?: return
        if (token != null && token != current.token) return
        if (!_session.compareAndSet(current, null)) return
        clearSession()
        _expired.tryEmit(Unit)
    }

    private fun clearSession() {
        store.clear()
        _session.value = null
        _profile.value = null
        _workspace.value = Workspace.Learner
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
