package com.getmobilestack.kmp.pintar.dashboard

import com.getmobilestack.kmp.pintar.catalog.CatalogMeta
import com.getmobilestack.kmp.pintar.config.ApiConfig
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.encodeURLPathPart
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Backend rule for "Tarik Saldo": minimum Rp 100.000, Rp 5.000 fee per withdrawal (merchant.controller.ts). */
const val MinimumWithdrawal = 100_000L
const val WithdrawalFee = 5_000L

/** `GET merchant/wallet`. */
@Serializable data class MerchantWallet(
    @SerialName("merchant_id") val merchantId: String = "",
    @SerialName("storage_level") val storageLevel: String = "basic",
    /** Sisa Saldo, including income still clearing. */
    @SerialName("earning_balance") val earningBalance: Double = 0.0,
    /** Saldo Tersedia: what can be withdrawn. */
    @SerialName("settled_balance") val settledBalance: Double = 0.0,
    /** Saldo dalam Kliring. */
    @SerialName("clearing_balance") val clearingBalance: Double = 0.0,
    @SerialName("lifetime_earnings") val lifetimeEarnings: Double = 0.0,
    @SerialName("total_withdrawn") val totalWithdrawn: Double = 0.0,
)

/** Income (`income`) or withdrawal (`withdraw`) entry of `GET merchant/balance-history`. */
@Serializable data class BalanceEntry(
    val id: String,
    val type: String,
    val amount: Double = 0.0,
    val description: String = "",
    @SerialName("occurred_at") val occurredAt: String = "",
    val status: String = "",
)
@Serializable data class BalanceEntryPage(val data: List<BalanceEntry>, val meta: CatalogMeta = CatalogMeta())

@Serializable data class PayoutAccount(
    val id: String,
    @SerialName("bank_name") val bankName: String,
    @SerialName("account_holder_name") val holderName: String,
    @SerialName("masked_account_number") val maskedNumber: String,
    @SerialName("is_primary") val isPrimary: Boolean = false,
    @SerialName("verification_status") val verificationStatus: String = "",
)

@Serializable data class WithdrawalResult(
    val id: String,
    val status: String,
    val amount: Double,
    @SerialName("fee_amount") val feeAmount: Double = 0.0,
    @SerialName("transfer_amount") val transferAmount: Double = 0.0,
    val destination: String = "",
    @SerialName("requested_at") val requestedAt: String = "",
    val wallet: MerchantWallet? = null,
)

/**
 * A sent withdrawal code (`POST merchant/withdrawals/verification` and `.../resend`). [email] is masked by the backend;
 * a code is valid for 10 minutes, a new one can be asked from [resendAvailableAt], at most 5 codes in all.
 */
@Serializable data class WithdrawalCode(
    @SerialName("verification_id") val verificationId: String,
    val email: String = "",
    @SerialName("expires_at") val expiresAt: String = "",
    @SerialName("resend_available_at") val resendAvailableAt: String = "",
    @SerialName("resends_left") val resendsLeft: Int = 0,
)

/** A withdrawal code the backend refused, with `details.reason` and an Indonesian [message] for the merchant. */
class WithdrawalCodeException(
    val statusCode: Int,
    val reason: String,
    val remainingAttempts: Int? = null,
    message: String,
) : Exception(message) {
    /** The code can no longer be used: the merchant starts again from the amount (the web does the same). */
    val needsNewRequest: Boolean get() = reason in setOf("code_locked", "code_used", "code_replaced", "code_resend_limit")
}

/** The withdrawal code is six digits, sent as a string. */
fun isWithdrawalCode(code: String): Boolean = code.length == 6 && code.all { it in '0'..'9' }

/** The web's wording for each `details.reason` of a refused withdrawal code; null for any other reason. */
fun withdrawalCodeMessage(reason: String, remainingAttempts: Int?): String? = when (reason) {
    "code_wrong" -> if (remainingAttempts != null) "Kode verifikasi salah. Sisa $remainingAttempts kali percobaan." else "Kode verifikasi salah."
    "code_locked" -> "Terlalu banyak kode yang salah. Ajukan penarikan lagi untuk mendapat kode baru."
    "code_expired" -> "Kode verifikasi sudah kedaluwarsa. Kirim ulang kode lalu coba lagi."
    "code_used" -> "Kode ini sudah dipakai. Periksa riwayat saldo kamu."
    "code_replaced" -> "Ada kode yang lebih baru. Pakai kode dari email terakhir."
    "code_resend_limit" -> "Batas kirim ulang kode tercapai. Ajukan penarikan lagi."
    "code_resend_too_soon" -> "Tunggu sebentar sebelum meminta kode baru."
    else -> null
}

/** `GET merchant/profile`: the store as its owner sees it. */
@Serializable data class MerchantStore(
    val id: String,
    @SerialName("store_name") val storeName: String,
    @SerialName("store_description") val storeDescription: String? = null,
    val status: String = "",
    @SerialName("storage_level") val storageLevel: String = "basic",
    val level: MerchantLevel = MerchantLevel(),
    @SerialName("is_pro") val isPro: Boolean = false,
)

@Serializable private data class WalletResponse(val data: MerchantWallet)
@Serializable private data class PayoutAccountsResponse(val data: List<PayoutAccount>)
@Serializable private data class WithdrawalResponse(val data: WithdrawalResult)
@Serializable private data class StoreResponse(val data: MerchantStore)
@Serializable private data class WithdrawalCodeResponse(val data: WithdrawalCode)
@Serializable private data class WithdrawalCodeRequest(val amount: Long, @SerialName("payout_account_id") val payoutAccountId: String? = null)
@Serializable private data class WithdrawalConfirmation(@SerialName("verification_id") val verificationId: String, val code: String)

interface MerchantWalletRepository {
    suspend fun store(token: String): MerchantStore
    suspend fun wallet(token: String): MerchantWallet
    suspend fun history(token: String, page: Int, type: String = "all"): BalanceEntryPage
    suspend fun payoutAccounts(token: String): List<PayoutAccount>
    /** "Tarik Saldo" step 1: checks the amount and account and emails a 6-digit code; nothing is reserved yet. */
    suspend fun requestWithdrawalCode(token: String, amount: Long, payoutAccountId: String?): WithdrawalCode
    /** A new code for the same withdrawal; the previous code stops working. */
    suspend fun resendWithdrawalCode(token: String, verificationId: String): WithdrawalCode
    /** "Tarik Saldo" step 2: the emailed code creates the withdrawal. */
    suspend fun confirmWithdrawal(token: String, verificationId: String, code: String): WithdrawalResult
}

class ApiMerchantWalletRepository(private val client: HttpClient, private val baseUrl: String = ApiConfig.BASE_URL) : MerchantWalletRepository {
    private fun url(path: String) = merchantUrl(baseUrl, path)

    override suspend fun store(token: String): MerchantStore = merchantJson.decodeFromString<StoreResponse>(
        client.get(url("merchant/profile")) { header(HttpHeaders.Authorization, "Bearer $token") }.merchantBody(),
    ).data

    override suspend fun wallet(token: String): MerchantWallet = merchantJson.decodeFromString<WalletResponse>(
        client.get(url("merchant/wallet")) { header(HttpHeaders.Authorization, "Bearer $token") }.merchantBody("Saldo belum dapat dimuat."),
    ).data

    override suspend fun history(token: String, page: Int, type: String): BalanceEntryPage {
        require(page > 0 && type in setOf("all", "income", "withdraw"))
        return merchantJson.decodeFromString(
            client.get(url("merchant/balance-history")) {
                header(HttpHeaders.Authorization, "Bearer $token")
                parameter("type", type)
                parameter("page", page)
                parameter("limit", 20)
            }.merchantBody(),
        )
    }

    override suspend fun payoutAccounts(token: String): List<PayoutAccount> = merchantJson.decodeFromString<PayoutAccountsResponse>(
        client.get(url("merchant/payout-accounts")) { header(HttpHeaders.Authorization, "Bearer $token") }.merchantBody(),
    ).data

    override suspend fun requestWithdrawalCode(token: String, amount: Long, payoutAccountId: String?): WithdrawalCode {
        require(amount >= MinimumWithdrawal) { "Penarikan minimal Rp 100.000." }
        require(payoutAccountId == null || payoutAccountId.isNotBlank())
        return merchantJson.decodeFromString<WithdrawalCodeResponse>(
            client.post(url("merchant/withdrawals/verification")) {
                header(HttpHeaders.Authorization, "Bearer $token")
                contentType(ContentType.Application.Json)
                setBody(merchantJson.encodeToString(WithdrawalCodeRequest.serializer(), WithdrawalCodeRequest(amount, payoutAccountId)))
            }.withdrawalBody("Kode verifikasi belum dapat dikirim."),
        ).data
    }

    override suspend fun resendWithdrawalCode(token: String, verificationId: String): WithdrawalCode {
        require(verificationId.isNotBlank())
        return merchantJson.decodeFromString<WithdrawalCodeResponse>(
            client.post(url("merchant/withdrawals/verification/${verificationId.encodeURLPathPart()}/resend")) {
                header(HttpHeaders.Authorization, "Bearer $token")
            }.withdrawalBody("Kode verifikasi belum dapat dikirim ulang."),
        ).data
    }

    override suspend fun confirmWithdrawal(token: String, verificationId: String, code: String): WithdrawalResult {
        require(verificationId.isNotBlank())
        require(isWithdrawalCode(code)) { "Masukkan 6 angka kode verifikasi." }
        return merchantJson.decodeFromString<WithdrawalResponse>(
            client.post(url("merchant/withdrawals")) {
                header(HttpHeaders.Authorization, "Bearer $token")
                contentType(ContentType.Application.Json)
                setBody(merchantJson.encodeToString(WithdrawalConfirmation.serializer(), WithdrawalConfirmation(verificationId, code)))
            }.withdrawalBody("Penarikan belum dapat diproses."),
        ).data
    }
}
