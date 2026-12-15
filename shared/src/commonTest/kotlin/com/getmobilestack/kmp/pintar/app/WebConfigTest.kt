package com.getmobilestack.kmp.pintar.app

import kotlin.test.Test
import kotlin.test.assertTrue

class WebConfigTest {
    @Test
    fun `builds public legal and account deletion URLs without double slashes`() {
        val privasi = WebConfig.url("privasi")
        val syarat = WebConfig.url("/syarat")
        val hapusAkun = WebConfig.url("hapus-akun")

        assertTrue(privasi.startsWith("https://") && privasi.endsWith("/privasi") && !privasi.removePrefix("https://").contains("//"))
        assertTrue(syarat.startsWith("https://") && syarat.endsWith("/syarat") && !syarat.removePrefix("https://").contains("//"))
        assertTrue(hapusAkun.startsWith("https://") && hapusAkun.endsWith("/hapus-akun") && !hapusAkun.removePrefix("https://").contains("//"))
    }
}
