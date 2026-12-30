package com.getmobilestack.kmp.pintar.app

import com.getmobilestack.kmp.pintar.account.AccountApiException
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ErrorMessagesTest {
    private fun api(status: Int, message: String = "") = AccountApiException(status, message)

    @Test fun `maps statuses to the web's Indonesian sentences`() {
        assertEquals(SESSION_EXPIRED_MESSAGE, userMessage(api(401, "Unauthorized")))
        assertEquals("Kamu tidak punya akses ke halaman ini.", userMessage(api(403, "Forbidden resource")))
        assertEquals("Data tidak ditemukan atau sudah tidak tersedia.", userMessage(api(404, "Class not found")))
        assertEquals("Terlalu banyak percobaan. Coba lagi beberapa saat lagi.", userMessage(api(429, "Too many requests, please try again later")))
        assertEquals(SERVER_MESSAGE, userMessage(api(502, "Bad Gateway")))
        assertEquals(GENERIC_MESSAGE, userMessage(api(418, "I'm a teapot")))
    }

    @Test fun `network and decoding failures never show technical text`() {
        assertEquals(NETWORK_MESSAGE, userMessage(IOException("Unable to resolve host api-dev.pintarpintar.id")))
        assertEquals(GENERIC_MESSAGE, userMessage(SerializationException("Expected JsonObject but found JsonArray")))
        assertEquals(GENERIC_MESSAGE, userMessage(IllegalStateException("Unable to save session securely")))
        assertEquals(GENERIC_MESSAGE, userMessage(RuntimeException("boom")))
        assertEquals("Belum masuk", userMessage(IllegalStateException("Belum masuk")))
        assertEquals("Pilih peranmu.", userMessage(IllegalArgumentException("Pilih peranmu.")))
    }

    @Test fun `business reasons are translated, validation output falls back`() {
        assertEquals("Ukuran file maksimal 500 MB. Pilih file yang lebih kecil.", userMessage(api(400, "The file must be 500 MB or smaller")))
        assertEquals("Ukuran file maksimal 1 GB. Pilih file yang lebih kecil.", userMessage(api(400, "The file must be 1 GB or smaller on the Starter merchant level")))
        assertEquals("Kamu sudah memiliki item ini.", userMessage(api(409, "You already own item 6f1c")))
        assertEquals("Masih ada pembayaran Pro yang menunggu. Selesaikan atau batalkan dulu.", userMessage(api(409, "A Pro payment is still waiting. Finish or cancel it first.")))
        assertEquals(GENERIC_MESSAGE, userMessage(api(400, "title must be a string, price should not be empty")))
        assertEquals(GENERIC_MESSAGE, userMessage(api(400, "Validation failed (uuid is expected)")))
        assertEquals(GENERIC_MESSAGE, userMessage(api(400, "landing_layout must be an object")))
        assertEquals("Pesanan belum dapat dimuat.", userMessage(api(400, "Pesanan belum dapat dimuat.")))
        assertEquals("Pilih kelas lain", userMessage(api(400, ""), fallback = "Pilih kelas lain"))
        assertNull(businessReason("  "))
    }

    @Test fun `business reasons found on device are translated`() {
        assertEquals("Kamu tidak bisa melamar lowongan dari tokomu sendiri.", userMessage(api(400, "You cannot apply to your own job posting")))
        assertEquals(
            "Penyimpanan penuh: level Basic memberi 30 GB dan 29.5 GB sudah terpakai.",
            userMessage(api(400, "Storage is full: the Basic level allows 30 GB and 29.5 GB is in use")),
        )
        assertEquals("Item ini masih menunggu pembayaran di pesananmu yang lain.", userMessage(api(409, "Item 6f1c is awaiting payment in order 9a2b")))
    }

    @Test fun `upload errors keep their Indonesian sentence`() {
        val size = "Ukuran file maksimal 500 MB. Pilih file yang lebih kecil."
        assertEquals(size, userMessage(com.getmobilestack.kmp.pintar.upload.UploadException(size)))
    }

    @Test fun `flow messages for sign-in, sign-up and reset`() {
        assertEquals("Email atau kata sandi salah. Periksa lagi lalu coba masuk.", signInErrorMessage(api(401, "invalid username or password")))
        assertEquals("Terlalu banyak percobaan masuk. Tunggu beberapa menit lalu coba lagi.", signInErrorMessage(api(429)))
        assertEquals(NETWORK_MESSAGE, signInErrorMessage(IOException("timeout")))
        assertEquals("Email ini sudah terdaftar. Silakan masuk atau gunakan email lain.", signUpErrorMessage(api(409, "Email already registered")))
        assertEquals(SIGN_UP_PASSWORD_MESSAGE, signUpErrorMessage(api(400, "password must contain a number")))
        assertEquals("Masukkan alamat email yang valid.", passwordResetRequestErrorMessage(api(400, "email must be an email")))
        assertEquals(ORDER_CANCEL_MESSAGE, orderCancelErrorMessage(api(400, "Only an unpaid order can be cancelled")))
    }

    @Test fun `google sign-in failures use the web's sentences`() {
        val unavailable = "Masuk dengan Google sedang tidak tersedia. Gunakan email dan kata sandi."
        val linkedElsewhere = "Email ini sudah terhubung dengan akun Google lain. Masuk dengan akun Google tersebut, atau dengan email dan kata sandi."
        assertEquals("Akun Google kamu tidak dapat diverifikasi. Coba lagi, atau masuk dengan email dan kata sandi.", googleSignInErrorMessage(AccountApiException(403, "Google sign-in failed", "GOOGLE_TOKEN_REJECTED")))
        assertEquals(linkedElsewhere, googleSignInErrorMessage(api(409, "conflict")))
        assertEquals("Terlalu banyak percobaan masuk. Tunggu beberapa menit lalu coba lagi.", googleSignInErrorMessage(api(429)))
        assertEquals(unavailable, googleSignInErrorMessage(api(503, "Google sign-in is not available")))
        assertEquals(unavailable, googleSignInErrorMessage(GoogleSignInUnavailableException()))
        assertEquals(NETWORK_MESSAGE, googleSignInErrorMessage(IOException("timeout")))
        assertEquals("Masuk dengan Google gagal. Coba lagi.", googleSignInErrorMessage(RuntimeException("[28444] Developer console is not set up correctly")))
    }

    @Test fun `google link failures tell a wrong password from a rejected token`() {
        assertEquals("Kata sandi salah. Periksa lagi lalu coba lagi.", googleLinkErrorMessage(api(403, "Invalid email or password")))
        assertEquals(GOOGLE_SESSION_ENDED_MESSAGE, googleLinkErrorMessage(AccountApiException(403, "Google sign-in failed", "GOOGLE_TOKEN_REJECTED")))
        assertEquals("Akun Google ini sudah terhubung dengan akun lain. Batalkan, lalu masuk dengan Google.", googleLinkErrorMessage(AccountApiException(409, "linked", "GOOGLE_ACCOUNT_LINKED_ELSEWHERE")))
        assertEquals("Akun dengan email ini tidak ditemukan. Batalkan, lalu masuk dengan Google lagi.", googleLinkErrorMessage(api(404)))
        assertEquals("Terlalu banyak percobaan masuk. Tunggu beberapa menit lalu coba lagi.", googleLinkErrorMessage(api(429)))
        assertEquals(NETWORK_MESSAGE, googleLinkErrorMessage(IOException("timeout")))
    }

    @Test fun `role-missing 404 only inside the matching workspace`() {
        assertEquals(Workspace.Merchant, missingRole(api(404, "Merchant not found"), Workspace.Merchant))
        assertEquals(Workspace.Mentor, missingRole(api(404, "Mentor profile not found"), Workspace.Mentor))
        assertNull(missingRole(api(404, "Mentor not found"), Workspace.Learner))
        assertNull(missingRole(api(404, "Class not found"), Workspace.Merchant))
    }

    @Test fun `kotlin's own check texts and cancellations are never shown`() {
        assertEquals(GENERIC_MESSAGE, userMessage(IllegalArgumentException("Failed requirement.")))
        assertEquals(GENERIC_MESSAGE, userMessage(IllegalStateException("Check failed.")))
        assertEquals(GENERIC_MESSAGE, userMessage(kotlin.coroutines.cancellation.CancellationException("The coroutine scope left the composition")))
        assertEquals("Belum masuk", userMessage(IllegalStateException("Belum masuk")))
    }
}
