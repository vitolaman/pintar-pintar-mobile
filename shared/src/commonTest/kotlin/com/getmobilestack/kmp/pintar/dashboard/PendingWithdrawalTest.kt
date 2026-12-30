package com.getmobilestack.kmp.pintar.dashboard

import com.getmobilestack.kmp.pintar.app.PreferenceStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PendingWithdrawalTest {
    private class MemoryPreferences : PreferenceStore {
        val values = mutableMapOf<String, String>()
        override fun get(key: String) = values[key]
        override fun set(key: String, value: String?) { if (value == null) values.remove(key) else values[key] = value }
    }

    private val pending = PendingWithdrawal("u1", WithdrawalCode("v-1", "bu•••@gmail.com", resendsLeft = 4), 200_000, "BCA ****1234", 1_000_000)

    @Test fun `a sent code survives the app being closed`() {
        val preferences = MemoryPreferences()
        PendingWithdrawalStore(preferences).save(pending)
        assertEquals(pending, PendingWithdrawalStore(preferences).load("u1", 1_000_000 + 5 * 60_000))
    }

    @Test fun `another account, an old code and an unreadable entry are not offered`() {
        val preferences = MemoryPreferences()
        val store = PendingWithdrawalStore(preferences)
        store.save(pending)
        assertNull(store.load("u2", 1_000_000))
        assertNull(store.load(null, 1_000_000))
        assertNull(store.load("u1", 1_000_000 + PendingWithdrawal.KEEP_MILLIS + 1))
        preferences.values["pending_withdrawal"] = "{broken"
        assertNull(store.load("u1", 1_000_000))
        assertTrue(preferences.values.isEmpty())
    }

    @Test fun `the resend wait counts from this phone's own clock`() {
        assertEquals(60, pending.resendWaitSeconds(1_000_000))
        assertEquals(1, pending.resendWaitSeconds(1_059_500))
        assertEquals(0, pending.resendWaitSeconds(1_060_000))
        assertEquals(60, pending.resendWaitSeconds(900_000))
    }
}
