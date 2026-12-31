package com.getmobilestack.kmp.pintar.account

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SavedAccountsTest {
    private class FakeBackend : SecureSessionBackend {
        val entries = mutableMapOf<String, String>()
        var failWrite = false
        override fun read(key: String) = entries[key]
        override fun write(key: String, value: String): Boolean {
            if (failWrite) return false
            entries[key] = value
            return true
        }
        override fun contains(key: String) = key in entries
        override fun delete(key: String) = entries.remove(key) != null
    }

    private val rina = SavedAccount(AccountSession("t-rina", AccountUser("u1", "Rina", "rina@example.com")))
    private val budi = SavedAccount(AccountSession("t-budi", AccountUser("u2", "Budi", "budi@example.com")), "https://cdn.example.com/b.png")

    @Test fun `saved accounts round-trip through the encrypted store, apart from the session`() {
        val backend = FakeBackend()
        SecureSavedAccountStore(backend).save(listOf(rina, budi))
        assertEquals(listOf(rina, budi), SecureSavedAccountStore(backend).load())
        assertFalse(backend.entries.keys.any { it == "pintar.account.session.v1" })
    }

    @Test fun `an unreadable list is dropped`() {
        val backend = FakeBackend()
        backend.entries["pintar.account.saved.v1"] = "{not json"
        assertTrue(SecureSavedAccountStore(backend).load().isEmpty())
        assertTrue(backend.entries.isEmpty())
    }

    @Test fun `entries without a user id or token are skipped`() {
        val backend = FakeBackend()
        val blankId = SavedAccount(AccountSession("t", AccountUser("", "", "")))
        val blankToken = SavedAccount(AccountSession(" ", AccountUser("u3", "Ani", "ani@example.com")).copy(token = ""))
        SecureSavedAccountStore(backend).save(listOf(rina, blankId, blankToken))
        assertEquals(listOf(rina), SecureSavedAccountStore(backend).load())
    }

    @Test fun `a failed write is reported`() {
        val backend = FakeBackend().apply { failWrite = true }
        assertFailsWith<IllegalStateException> { SecureSavedAccountStore(backend).save(listOf(rina)) }
    }

    @Test fun `clear removes the list`() {
        val backend = FakeBackend()
        val store = SecureSavedAccountStore(backend)
        store.save(listOf(rina))
        store.clear()
        assertTrue(store.load().isEmpty())
    }

    @Test fun `remembering replaces the same person in place and adds a new one at the end`() {
        val refreshed = rina.copy(avatarUrl = "https://cdn.example.com/r.png")
        assertEquals(listOf(refreshed, budi), rememberAccount(listOf(rina, budi), refreshed))
        val ani = SavedAccount(AccountSession("t-ani", AccountUser("u3", "Ani", "ani@example.com")))
        assertEquals(listOf(rina, budi, ani), rememberAccount(listOf(rina, budi), ani))
    }

    @Test fun `an account without a user id is not remembered`() {
        val tokenOnly = SavedAccount(AccountSession("t", AccountUser("", "", "")))
        assertEquals(listOf(rina), rememberAccount(listOf(rina), tokenOnly))
    }

    @Test fun `other accounts leave out the current one`() {
        assertEquals(listOf(budi), otherAccounts(listOf(rina, budi), "u1"))
        assertEquals(listOf(rina, budi), otherAccounts(listOf(rina, budi), null))
    }
}
