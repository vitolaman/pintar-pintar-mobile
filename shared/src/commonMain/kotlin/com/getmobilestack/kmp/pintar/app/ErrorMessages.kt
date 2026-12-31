package com.getmobilestack.kmp.pintar.app

import com.getmobilestack.kmp.pintar.account.AccountApiException
import com.getmobilestack.kmp.pintar.account.GOOGLE_ACCOUNT_LINKED_ELSEWHERE
import com.getmobilestack.kmp.pintar.account.GOOGLE_TOKEN_REJECTED
import com.getmobilestack.kmp.pintar.account.ReplacementSessionException
import com.getmobilestack.kmp.pintar.dashboard.WithdrawalCodeException
import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException
import kotlin.coroutines.cancellation.CancellationException

/*
 * Failures shown to people, matching the web's `lib/api/errors.ts`: one short Indonesian sentence per failure,
 * never a status number, backend code or English validation text.
 */

const val NETWORK_MESSAGE = "Koneksi bermasalah. Periksa internet kamu lalu coba lagi."
const val SESSION_EXPIRED_MESSAGE = "Sesi kamu berakhir. Silakan masuk lagi."
const val SERVER_MESSAGE = "Server sedang bermasalah. Coba lagi nanti."
const val GENERIC_MESSAGE = "Terjadi kesalahan. Silakan coba lagi."
private const val TOO_MANY_ATTEMPTS = "Terlalu banyak percobaan. Tunggu beberapa menit lalu coba lagi."

private val statusMessages = mapOf(
    401 to SESSION_EXPIRED_MESSAGE,
    403 to "Kamu tidak punya akses ke halaman ini.",
    404 to "Data tidak ditemukan atau sudah tidak tersedia.",
    429 to "Terlalu banyak percobaan. Coba lagi beberapa saat lagi.",
)

// These statuses carry a reason the user can act on (stock, limits, input), when the backend states one.
private val businessStatuses = setOf(400, 409, 422)

/** Backend business reasons (English) in the web's Indonesian wording. Matched on the whole message. */
private val translations: List<Pair<Regex, (MatchResult) -> String>> = listOf(
    Regex("The file must be (\\S+ \\S+) or smaller.*") to { m -> "Ukuran file maksimal ${m.groupValues[1]}. Pilih file yang lebih kecil." },
    Regex("Email already registered") to { _ -> "Email ini sudah terdaftar. Silakan masuk atau gunakan email lain." },
    Regex("Current password is incorrect") to { _ -> "Kata sandi saat ini salah." },
    Regex("Only an unpaid order can be cancelled") to { _ -> ORDER_CANCEL_MESSAGE },
    Regex("Item( \\S+)? is not available") to { _ -> "Item ini sedang tidak tersedia." },
    Regex("You already own (item \\S+|this item)") to { _ -> "Kamu sudah memiliki item ini." },
    Regex("A code is entered more than once") to { _ -> "Kode yang sama dimasukkan lebih dari sekali." },
    Regex("Discount codes do not apply to Pro subscriptions") to { _ -> "Kode diskon tidak berlaku untuk langganan Pro." },
    Regex("A Pro payment is still waiting.*") to { _ -> "Masih ada pembayaran Pro yang menunggu. Selesaikan atau batalkan dulu." },
    Regex("You have already applied to this job") to { _ -> "Kamu sudah melamar lowongan ini." },
    Regex("You have already reviewed this class") to { _ -> "Kamu sudah memberi ulasan untuk kelas ini." },
    Regex("You have already reviewed this product") to { _ -> "Kamu sudah memberi ulasan untuk produk ini." },
    Regex("Every question must be answered") to { _ -> "Jawab semua pertanyaan dulu." },
    Regex("Each question can be answered only once") to { _ -> "Setiap pertanyaan hanya bisa dijawab sekali." },
    Regex("This assignment takes a file") to { _ -> "Tugas ini dikumpulkan dalam bentuk file." },
    Regex("This assignment takes quiz answers") to { _ -> "Tugas ini dikerjakan sebagai kuis." },
    Regex("(No meeting of this class has started yet|The meeting has not started yet)") to { _ -> "Sesi belum dimulai." },
    Regex("Allowed file types: PDF, DOC or DOCX") to { _ -> "Format file yang diizinkan: PDF, DOC, atau DOCX." },
    Regex("Only image files are allowed!?") to { _ -> "Hanya file gambar yang diizinkan." },
    Regex("User already owns a merchant") to { _ -> "Akun kamu sudah terdaftar sebagai merchant." },
    Regex("User is already a mentor") to { _ -> "Akun kamu sudah terdaftar sebagai mentor." },
    Regex("Add a primary payout account first") to { _ -> "Tambahkan rekening utama untuk pencairan dulu." },
    Regex("A bundle needs at least two items") to { _ -> "Paket harus berisi minimal dua item." },
    Regex("Bundle items must be distinct") to { _ -> "Item dalam paket tidak boleh sama." },
    Regex("Discount targets must be distinct") to { _ -> "Target diskon tidak boleh sama." },
    Regex("A? ?[Pp]ercentage discount cannot exceed 100") to { _ -> "Diskon persen tidak boleh lebih dari 100." },
    Regex("Voucher code already exists") to { _ -> "Kode voucher sudah dipakai. Pilih kode lain." },
    Regex("Voucher start must be before expiry") to { _ -> "Tanggal mulai voucher harus sebelum tanggal berakhir." },
    Regex("A product file is required to publish") to { _ -> "Unggah file produk dulu sebelum menerbitkan." },
    Regex("A quiz needs at least one question") to { _ -> "Kuis harus punya minimal satu pertanyaan." },
    Regex("A link video needs youtube_url") to { _ -> "Masukkan tautan YouTube untuk video ini." },
    Regex("A file video needs asset_id") to { _ -> "Unggah file video dulu." },
    Regex("A closed job posting cannot be edited") to { _ -> "Lowongan yang sudah ditutup tidak bisa diubah." },
    Regex("Mentor is already assigned to this class") to { _ -> "Mentor ini sudah ada di kelas ini." },
    Regex("The certificate is already issued") to { _ -> "Sertifikat sudah diterbitkan." },
    Regex("The applicant account no longer exists") to { _ -> "Akun pelamar sudah tidak ada." },
    Regex("The applicant mentor account is not active") to { _ -> "Akun mentor pelamar tidak aktif." },
    Regex("due must be in the future") to { _ -> "Tenggat harus di masa mendatang." },
    Regex("starts_at must be before ends_at") to { _ -> "Waktu mulai harus sebelum waktu selesai." },
    Regex("from must not be after to") to { _ -> "Tanggal awal tidak boleh setelah tanggal akhir." },
    Regex("expertise_list must contain a skill") to { _ -> "Pilih minimal satu keahlian." },
    Regex("store_description must contain text") to { _ -> "Isi deskripsi toko." },
    Regex("Name must not be empty") to { _ -> "Nama tidak boleh kosong." },
    Regex("class_id must be one of your classes") to { _ -> "Pilih salah satu kelasmu." },
    Regex("search must be shorter.*") to { _ -> "Kata kunci pencarian terlalu panjang." },
    Regex("You cannot apply to your own job posting") to { _ -> "Kamu tidak bisa melamar lowongan dari tokomu sendiri." },
    Regex("The due time has passed; the submission can no longer be changed") to { _ -> "Tenggat sudah lewat, jawaban tidak bisa diubah lagi." },
    Regex("The amount exceeds the withdrawable balance") to { _ -> "Jumlah melebihi saldo yang bisa ditarik." },
    Regex("Storage is full: the (\\S+) level allows (.+) and (.+) is in use") to { m ->
        "Penyimpanan penuh: level ${m.groupValues[1]} memberi ${m.groupValues[2]} dan ${m.groupValues[3]} sudah terpakai."
    },
    Regex("Only one voucher and one discount code can be used") to { _ -> "Hanya satu voucher dan satu kode diskon yang bisa dipakai." },
    Regex("Only pending unpaid subscriptions can be cancelled") to { _ -> "Hanya pembayaran Pro yang masih menunggu yang bisa dibatalkan." },
    Regex("Remove this product from its active bundles before deleting it") to { _ -> "Keluarkan produk ini dari paket aktif sebelum menghapusnya." },
    Regex("Make another payout account primary instead") to { _ -> "Jadikan rekening lain sebagai rekening utama dulu." },
    Regex("The first payout account is always primary") to { _ -> "Rekening pertama selalu menjadi rekening utama." },
    Regex("This upload is already registered") to { _ -> "File ini sudah terdaftar. Coba unggah ulang." },
    Regex("Item \\S+ is awaiting payment in order \\S+") to { _ -> "Item ini masih menunggu pembayaran di pesananmu yang lain." },
    Regex("A live bootcamp that has meetings cannot become a video class") to { _ -> "Bootcamp yang sudah punya sesi live tidak bisa diubah menjadi kelas video." },
    Regex("You cannot report your own content") to { _ -> "Kamu tidak bisa melaporkan konten milikmu sendiri." },
    Regex("You have already reported this content") to { _ -> "Kamu sudah melaporkan konten ini sebelumnya." },
    Regex("Target content not found") to { _ -> "Konten tidak ditemukan atau sudah dihapus." },
    Regex("You cannot block yourself") to { _ -> "Kamu tidak bisa memblokir akunmu sendiri." },
    Regex("Only the merchant or class mentors can start a thread") to { _ -> "Hanya merchant atau mentor kelas yang dapat membuat topik diskusi baru." },
    Regex("Join this group to post or reply") to { _ -> "Gabung ke grup ini dulu untuk mengirim diskusi atau balasan." },
    Regex("Join this group to read its threads") to { _ -> "Gabung ke grup ini dulu untuk membaca diskusinya." },
    Regex("Only the author or the group owner can delete this") to { _ -> "Hanya penulis atau pemilik grup yang bisa menghapus ini." },
    Regex("Merchant is not active") to { _ -> "Akun merchant belum aktif." },
    Regex("Only the class owner can do this") to { _ -> "Hanya pemilik kelas yang dapat melakukan tindakan ini." },
)

// Validation output (class-validator, field names, ids) is never shown; a friendly fallback replaces it.
private val technical = Regex(
    "\\b(must|should|uuid|Validation failed|Unknown|Invalid|Expected|Exception|null|undefined|object|property|signature|Cannot|Unable|Illegal|Failed requirement|Check failed)\\b|[a-z]+_[a-z]+|\\$\\{",
)

private fun translatedReason(message: String?): String? {
    val text = message?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return translations.firstNotNullOfOrNull { (pattern, render) -> pattern.matchEntire(text)?.let(render) }
}

/** The Indonesian sentence for a backend business message, or null when it is technical or unknown English. */
fun businessReason(message: String?): String? {
    val text = message?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    translatedReason(text)?.let { return it }
    return text.takeUnless { technical.containsMatchIn(it) }
}

/** One short Indonesian sentence for a failure, as the web's `apiErrorMessage`. */
fun userMessage(error: Throwable, fallback: String = GENERIC_MESSAGE): String = when (error) {
    is AccountApiException -> when (val status = error.statusCode) {
        in businessStatuses -> businessReason(error.message) ?: fallback
        403 -> translatedReason(error.message) ?: statusMessages[403] ?: fallback
        in 500..599 -> SERVER_MESSAGE
        else -> statusMessages[status] ?: fallback
    }
    is HttpRequestTimeoutException, is IOException -> NETWORK_MESSAGE
    is CancellationException -> fallback
    is SerializationException -> fallback
    // App code throws these with Indonesian copy (form checks, "Belum masuk"); library ones fall back.
    is IllegalArgumentException, is IllegalStateException -> error.message?.let(::businessReason) ?: fallback
    is ReplacementSessionException -> error.message ?: fallback
    is WithdrawalCodeException -> error.message ?: fallback
    else -> fallback
}

/** [userMessage] with flow-specific sentences for some statuses (sign-in, sign-up, reset, order cancel). */
fun userMessageFor(error: Throwable, messages: Map<Int, String>, fallback: String = GENERIC_MESSAGE): String =
    (error as? AccountApiException)?.let { messages[it.statusCode] } ?: userMessage(error, fallback)

fun signInErrorMessage(error: Throwable): String = userMessageFor(
    error,
    mapOf(
        400 to "Masukkan email yang valid dan kata sandi kamu.",
        401 to "Email atau kata sandi salah. Periksa lagi lalu coba masuk.",
        403 to "Email atau kata sandi salah. Periksa lagi lalu coba masuk.",
        // The backend limits sign-in per address and per account (10 failures for one email within 15 minutes).
        429 to TOO_MANY_SIGN_INS,
    ),
    "Gagal masuk. Coba lagi.",
)

private const val TOO_MANY_SIGN_INS = "Terlalu banyak percobaan masuk. Tunggu beberapa menit lalu coba lagi."
private const val GOOGLE_UNAVAILABLE_MESSAGE = "Masuk dengan Google sedang tidak tersedia. Gunakan email dan kata sandi."
private const val GOOGLE_FAILED_MESSAGE = "Masuk dengan Google gagal. Coba lagi."
private const val GOOGLE_EMAIL_LINKED_ELSEWHERE_MESSAGE =
    "Email ini sudah terhubung dengan akun Google lain. Masuk dengan akun Google tersebut, atau dengan email dan kata sandi."
const val GOOGLE_SESSION_ENDED_MESSAGE = "Sesi Google kamu sudah berakhir. Masuk dengan Google lagi."

fun googleSignInErrorMessage(error: Throwable): String = when (error) {
    is GoogleSignInUnavailableException -> GOOGLE_UNAVAILABLE_MESSAGE
    else -> userMessageFor(
        error,
        mapOf(
            400 to GOOGLE_FAILED_MESSAGE,
            403 to "Akun Google kamu tidak dapat diverifikasi. Coba lagi, atau masuk dengan email dan kata sandi.",
            409 to GOOGLE_EMAIL_LINKED_ELSEWHERE_MESSAGE,
            429 to TOO_MANY_SIGN_INS,
            503 to GOOGLE_UNAVAILABLE_MESSAGE,
        ),
        GOOGLE_FAILED_MESSAGE,
    )
}

/** Failures of linking Google to a password account. A 403 is a wrong password unless the token was rejected. */
fun googleLinkErrorMessage(error: Throwable): String = when ((error as? AccountApiException)?.code) {
    GOOGLE_TOKEN_REJECTED -> GOOGLE_SESSION_ENDED_MESSAGE
    GOOGLE_ACCOUNT_LINKED_ELSEWHERE -> "Akun Google ini sudah terhubung dengan akun lain. Batalkan, lalu masuk dengan Google."
    else -> userMessageFor(
        error,
        mapOf(
            400 to "Masukkan kata sandi kamu.",
            403 to "Kata sandi salah. Periksa lagi lalu coba lagi.",
            404 to "Akun dengan email ini tidak ditemukan. Batalkan, lalu masuk dengan Google lagi.",
            409 to GOOGLE_EMAIL_LINKED_ELSEWHERE_MESSAGE,
            429 to TOO_MANY_SIGN_INS,
            503 to GOOGLE_UNAVAILABLE_MESSAGE,
        ),
        "Google gagal dihubungkan. Coba lagi.",
    )
}

const val SIGN_UP_PASSWORD_MESSAGE = "Kata sandi minimal 8 karakter dan berisi minimal satu angka."

fun signUpErrorMessage(error: Throwable): String {
    if (error is AccountApiException && error.statusCode == 400) {
        val detail = error.message.orEmpty().lowercase()
        return when {
            "password" in detail -> SIGN_UP_PASSWORD_MESSAGE
            "email" in detail -> "Masukkan alamat email yang valid."
            else -> "Periksa kembali nama, email, dan kata sandi kamu."
        }
    }
    return userMessageFor(
        error,
        mapOf(409 to "Email ini sudah terdaftar. Silakan masuk atau gunakan email lain.", 429 to TOO_MANY_ATTEMPTS),
        "Pendaftaran gagal. Coba lagi.",
    )
}

fun passwordResetRequestErrorMessage(error: Throwable): String =
    userMessageFor(error, mapOf(400 to "Masukkan alamat email yang valid.", 429 to TOO_MANY_ATTEMPTS))

fun reportErrorMessage(error: Throwable): String = userMessageFor(
    error,
    mapOf(
        404 to "Konten tidak ditemukan atau sudah dihapus.",
        409 to "Kamu sudah melaporkan konten ini sebelumnya.",
    ),
    "Laporan belum dapat dikirim. Coba lagi.",
)

fun blockErrorMessage(error: Throwable): String = userMessageFor(
    error,
    mapOf(404 to "Pengguna tidak ditemukan."),
    "Pengguna belum dapat diblokir. Coba lagi.",
)

const val ORDER_CANCEL_MESSAGE = "Pesanan ini sudah tidak bisa dibatalkan karena sudah dibayar, dibatalkan, atau kedaluwarsa."

// The backend cancels only an unpaid order that has not expired.
fun orderCancelErrorMessage(error: Throwable): String = userMessageFor(error, mapOf(400 to ORDER_CANCEL_MESSAGE))
