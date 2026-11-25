package com.getmobilestack.kmp.pintar.dashboard

import com.getmobilestack.kmp.pintar.catalog.CatalogMeta
import com.getmobilestack.kmp.pintar.config.ApiConfig
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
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

/** `GET merchant/profile`: the store as its owner sees it. */
@Serializable data class MerchantStore(
    val id: String,
    @SerialName("store_name") val storeName: String,
    @SerialName("store_description") val storeDescription: String? = null,
    val status: String = "",
    @SerialName("storage_level") val storageLevel: String = "basic",
    val level: MerchantLevel = MerchantLevel(),
    @SerialName("is_pro") val isPro: Boolean = false,
    /** Who pays the platform fee on new checkouts: `merchant` (deducted from income) or `buyer` (added to the total). */
    @SerialName("platform_fee_paid_by") val platformFeePaidBy: String? = null,
)

@Serializable private data class WalletResponse(val data: MerchantWallet)
@Serializable private data class PayoutAccountsResponse(val data: List<PayoutAccount>)
@Serializable private data class WithdrawalResponse(val data: WithdrawalResult)
@Serializable private data class StoreResponse(val data: MerchantStore)
@Serializable private data class FeePayerUpdate(@SerialName("platform_fee_paid_by") val platformFeePaidBy: String)
@Serializable private data class WithdrawalRequest(val amount: Long, @SerialName("payout_account_id") val payoutAccountId: String? = null)

interface MerchantWalletRepository {
    suspend fun store(token: String): MerchantStore
    /** Saves who pays the platform fee and returns the store as saved. */
    suspend fun setPlatformFeePayer(token: String, payer: String): MerchantStore
    suspend fun wallet(token: String): MerchantWallet
    suspend fun history(token: String, page: Int, type: String = "all"): BalanceEntryPage
    suspend fun payoutAccounts(token: String): List<PayoutAccount>
    suspend fun withdraw(token: String, amount: Long, payoutAccountId: String?): WithdrawalResult
}

class ApiMerchantWalletRepository(private val client: HttpClient, private val baseUrl: String = ApiConfig.BASE_URL) : MerchantWalletRepository {
    private fun url(path: String) = merchantUrl(baseUrl, path)

    override suspend fun store(token: String): MerchantStore = merchantJson.decodeFromString<StoreResponse>(
        client.get(url("merchant/profile")) { header(HttpHeaders.Authorization, "Bearer $token") }.merchantBody(),
    ).data

    override suspend fun setPlatformFeePayer(token: String, payer: String): MerchantStore {
        require(payer == "merchant" || payer == "buyer")
        client.patch(url("merchant/profile")) {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(merchantJson.encodeToString(FeePayerUpdate.serializer(), FeePayerUpdate(payer)))
        }.merchantBody("Pengaturan fee platform belum dapat disimpan.")
        return store(token)
    }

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

    override suspend fun withdraw(token: String, amount: Long, payoutAccountId: String?): WithdrawalResult {
        require(amount >= MinimumWithdrawal) { "Penarikan minimal Rp 100.000." }
        require(payoutAccountId == null || payoutAccountId.isNotBlank())
        return merchantJson.decodeFromString<WithdrawalResponse>(
            client.post(url("merchant/withdrawals")) {
                header(HttpHeaders.Authorization, "Bearer $token")
                contentType(ContentType.Application.Json)
                setBody(merchantJson.encodeToString(WithdrawalRequest.serializer(), WithdrawalRequest(amount, payoutAccountId)))
            }.merchantBody("Penarikan belum dapat diproses."),
        ).data
    }
}
