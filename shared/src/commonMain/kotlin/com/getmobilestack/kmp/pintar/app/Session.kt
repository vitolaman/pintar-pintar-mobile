package com.getmobilestack.kmp.pintar.app

import com.getmobilestack.kmp.pintar.account.AccountApiException
import com.getmobilestack.kmp.pintar.account.AccountProfile
import com.getmobilestack.kmp.pintar.account.AccountRepository
import com.getmobilestack.kmp.pintar.account.AccountSession
import com.getmobilestack.kmp.pintar.account.SessionStore
import com.getmobilestack.kmp.pintar.designsystem.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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
    private val preferences: PreferenceStore,
    private val account: AccountRepository,
    private val scope: CoroutineScope,
) {
    private val _session = MutableStateFlow(store.load())
    val session: StateFlow<AccountSession?> = _session.asStateFlow()

    private val _profile = MutableStateFlow<AccountProfile?>(null)
    val profile: StateFlow<AccountProfile?> = _profile.asStateFlow()

    private val _workspace = MutableStateFlow(Workspace.Learner)
    val workspace: StateFlow<Workspace> = _workspace.asStateFlow()

    private val _theme = MutableStateFlow(preferences.get(KEY_THEME)?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.System)
    val theme: StateFlow<ThemeMode> = _theme.asStateFlow()

    val token: String? get() = _session.value?.token
    val isSignedIn: Boolean get() = _session.value != null

    init {
        if (_session.value != null) refreshProfile()
    }

    fun refreshProfile() {
        val current = token ?: return
        scope.launch {
            runCatching { account.getProfile(current) }
                .onSuccess { profile ->
                    _profile.value = profile
                    val saved = preferences.get(KEY_WORKSPACE)?.let { runCatching { Workspace.valueOf(it) }.getOrNull() }
                    _workspace.value = saved?.takeIf { allowed(it, profile) } ?: Workspace.Learner
                }
                .onFailure { error -> if (error is AccountApiException && error.statusCode == 401) signOut() }
        }
    }

    suspend fun signIn(email: String, password: String) {
        val session = account.signIn(email.trim(), password)
        store.save(session)
        _session.value = session
        refreshProfile()
    }

    suspend fun signUp(name: String, email: String, password: String) {
        val session = account.signUp(name.trim(), email.trim(), password)
        store.save(session)
        _session.value = session
        refreshProfile()
    }

    fun replaceSession(session: AccountSession) {
        store.save(session)
        _session.value = session
    }

    fun updateProfile(profile: AccountProfile) { _profile.value = profile }

    fun signOut() {
        store.clear()
        _session.value = null
        _profile.value = null
        _workspace.value = Workspace.Learner
        preferences.set(KEY_WORKSPACE, null)
    }

    /** Called by screens when the backend answers 401 for the current token. */
    fun onUnauthorized() = signOut()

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
