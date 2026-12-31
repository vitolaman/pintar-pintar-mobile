package com.getmobilestack.kmp.pintar.dashboard

import com.getmobilestack.kmp.pintar.app.PreferenceStore
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString

/** A withdrawal waiting for its emailed code: what was asked, the code that was sent, and when this phone got it. */
@Serializable data class PendingWithdrawal(
    val userId: String,
    val code: WithdrawalCode,
    val amount: Long,
    val accountLabel: String,
    val sentAtMillis: Long,
) {
    /**
     * Seconds until a new code can be asked. Counted from when this phone received the answer, because the phone's
     * clock can be minutes away from the server's.
     */
    fun resendWaitSeconds(now: Long): Long {
        val elapsed = now - sentAtMillis
        return if (elapsed < 0) RESEND_WAIT_MILLIS / 1000 else ((RESEND_WAIT_MILLIS - elapsed + 999) / 1000).coerceAtLeast(0)
    }

    companion object {
        /** The backend allows a new code 60 seconds after the last one. */
        const val RESEND_WAIT_MILLIS = 60_000L

        /** A code lives 10 minutes and an expired one can be sent again; after this the merchant starts over. */
        const val KEEP_MILLIS = 30 * 60_000L
    }
}

/**
 * Keeps the pending withdrawal while the merchant leaves the app to read the email, even when Android closes the app
 * meanwhile. It holds no secret: the code itself is never stored, and the id is useless without it and a session.
 */
class PendingWithdrawalStore(private val preferences: PreferenceStore) {
    fun save(pending: PendingWithdrawal) = preferences.set(KEY, merchantJson.encodeToString(pending))

    /** The pending withdrawal of [userId], or null when there is none, it is too old, or it belongs to someone else. */
    fun load(userId: String?, now: Long): PendingWithdrawal? {
        val pending = preferences.get(KEY)?.let {
            try {
                merchantJson.decodeFromString<PendingWithdrawal>(it)
            } catch (_: SerializationException) {
                clear()
                null
            }
        }
        return pending?.takeIf { it.userId == userId && now - it.sentAtMillis in 0..PendingWithdrawal.KEEP_MILLIS }
    }

    fun clear() = preferences.set(KEY, null)

    private companion object { const val KEY = "pending_withdrawal" }
}
