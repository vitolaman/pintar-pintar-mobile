package com.getmobilestack.kmp.pintar.shopping

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CodeRejectionTest {
    @Test fun `every backend reason has its own message and unknown reasons fall back`() {
        val reasons = listOf("not_found", "expired", "not_started", "used_up", "already_used", "minimum_not_met", "not_applicable")
        val messages = reasons.map(::codeRejectionMessage)
        assertEquals(reasons.size, messages.toSet().size)
        assertTrue(messages.none { "_" in it })
        assertEquals("Voucher tidak dapat digunakan.", codeRejectionMessage("something_new"))
    }
}
