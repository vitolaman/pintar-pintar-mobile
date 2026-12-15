package com.getmobilestack.kmp.pintar.certificate

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class QrCodeTest {
    private fun rows(code: QrCode) = (0 until code.size).map { y -> (0 until code.size).joinToString("") { x -> if (code.isDark(x, y)) "1" else "0" } }

    // Decoded back to "hi" by OpenCV's QR detector (2026-11-25).
    @Test fun `encodes a short text exactly`() {
        val expected = listOf(
            "111111100100101111111",
            "100000101001001000001",
            "101110100100001011101",
            "101110101001001011101",
            "101110100011101011101",
            "100000101110101000001",
            "111111101010101111111",
            "000000000011100000000",
            "111110111100110101010",
            "101001000010100100001",
            "010001110011010011110",
            "111101010000000110100",
            "101011100101010010101",
            "000000001011111001001",
            "111111101000101100010",
            "100000100111111001001",
            "101110101010100100100",
            "101110101100100100100",
            "101110101001010011100",
            "100000101100000110100",
            "111111101111010011110",
        )
        assertEquals(expected, rows(QrCode.encode("hi")))
    }

    @Test fun `profile links fit small versions`() {
        assertEquals(33, QrCode.encode("https://dev.pintarpintar.id/profile/37591700-f464-4434-8479-c1f9d084815c").size)
        assertEquals(57, QrCode.encode("a".repeat(271)).size)
        assertFailsWith<IllegalArgumentException> { QrCode.encode("a".repeat(272)) }
    }

    @Test fun `draws the three finder patterns`() {
        val code = QrCode.encode("https://pintarpintar.id/profile/x")
        for ((cx, cy) in listOf(3 to 3, code.size - 4 to 3, 3 to code.size - 4)) {
            assertTrue(code.isDark(cx, cy) && code.isDark(cx - 3, cy - 3) && !code.isDark(cx - 2, cy - 2))
        }
    }
}
