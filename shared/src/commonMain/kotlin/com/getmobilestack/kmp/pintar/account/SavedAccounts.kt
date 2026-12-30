package com.getmobilestack.kmp.pintar.account

import com.liftric.kvault.KVault
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * An account signed in on this device, kept so the person can switch back to it like the web's "Ganti akun"
 * (`lib/account-sessions.ts`). The session holds a token, so it lives only in the encrypted store.
 */
@Serializable
data class SavedAccount(val session: AccountSession, val avatarUrl: String? = null) {
    val id: String get() = session.user.id
}

/** The accounts saved on this device, current one included. */
interface SavedAccountStore {
    fun load(): List<SavedAccount>
    fun save(accounts: List<SavedAccount>)
    fun clear()
}

/** Stores the saved accounts as one encrypted entry next to the current session. */
class SecureSavedAccountStore(private val backend: SecureSessionBackend) : SavedAccountStore {
    constructor(vault: KVault) : this(VaultSessionBackend(vault))
    private val key = "pintar.account.saved.v1"
    private val json = Json { ignoreUnknownKeys = true }

    override fun load(): List<SavedAccount> {
        val value = backend.read(key) ?: return emptyList()
        return try {
            json.decodeFromString<List<SavedAccount>>(value).filter { it.id.isNotBlank() && it.session.token.isNotBlank() }
        } catch (_: IllegalArgumentException) {
            // An unreadable list holds tokens nobody can use; drop it like a damaged session.
            clear()
            emptyList()
        }
    }

    override fun save(accounts: List<SavedAccount>) {
        check(backend.write(key, json.encodeToString(accounts))) { "Unable to save accounts securely" }
    }

    override fun clear() {
        if (backend.contains(key)) {
            check(backend.delete(key)) { "Unable to remove saved accounts" }
        }
    }
}

/**
 * The list after [account] signs in or refreshes: the entry with the same user id is replaced in place, a new person is
 * added at the end. An account without a user id (a token whose profile has not loaded) is not saved yet.
 */
fun rememberAccount(accounts: List<SavedAccount>, account: SavedAccount): List<SavedAccount> {
    if (account.id.isBlank()) return accounts
    val index = accounts.indexOfFirst { it.id == account.id }
    return if (index < 0) accounts + account else accounts.toMutableList().also { it[index] = account }
}

/** The saved accounts the person can switch to: everyone but the current user. */
fun otherAccounts(accounts: List<SavedAccount>, currentUserId: String?): List<SavedAccount> =
    accounts.filter { it.id != currentUserId }
