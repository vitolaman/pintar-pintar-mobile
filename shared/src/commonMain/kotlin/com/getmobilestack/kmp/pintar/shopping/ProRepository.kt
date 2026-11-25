package com.getmobilestack.kmp.pintar.shopping

import com.getmobilestack.kmp.pintar.account.AccountApiException
import com.getmobilestack.kmp.pintar.app.PreferenceStore
import com.getmobilestack.kmp.pintar.config.ApiConfig
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.encodeURLPathPart
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable data class ProPlan(
    val id: String,
    val code: String = "",
    val name: String,
    @SerialName("duration_months") val durationMonths: Int,
    val price: Double,
)

@Serializable data class ProPeriod(
    val id: String,
    @SerialName("plan_name") val planName: String? = null,
    @SerialName("starts_at") val startsAt: String,
    @SerialName("ends_at") val endsAt: String,
    val status: String = "",
)

@Serializable data class ProSubscription(
    @SerialName("is_pro") val isPro: Boolean,
    @SerialName("pro_until") val proUntil: String? = null,
    @SerialName("in_grace") val inGrace: Boolean = false,
    @SerialName("grace_until") val graceUntil: String? = null,
    val current: ProPeriod? = null,
    val upcoming: List<ProPeriod> = emptyList(),
    val history: List<ProPeriod> = emptyList(),
)

@Serializable data class ProPreview(
    @SerialName("plan_id") val planId: String,
    @SerialName("plan_name") val planName: String,
    @SerialName("duration_months") val durationMonths: Int,
    @SerialName("base_price") val basePrice: Double,
    @SerialName("discount_amount") val discountAmount: Double = 0.0,
    @SerialName("total_amount") val totalAmount: Double,
)

@Serializable data class ProCheckout(
    @SerialName("transaction_id") val transactionId: String,
    @SerialName("transaction_number") val transactionNumber: String,
    val amount: Double,
    @SerialName("discount_amount") val discountAmount: Double = 0.0,
    @SerialName("total_amount") val totalAmount: Double,
    val status: String,
    @SerialName("payment_url") val paymentUrl: String? = null,
    @SerialName("created_at") val createdAt: String,
    @SerialName("expires_at") val expiresAt: String? = null,
    @SerialName("paid_at") val paidAt: String? = null,
)

/** Pro request body: only the plan. Pro rejects discount codes with 400, so the app never sends one. */
@Serializable private data class ProSubscribeRequest(@SerialName("plan_id") val planId: String)
@Serializable private data class ProPlansResponse(val data: List<ProPlan>)
@Serializable private data class ProSubscriptionResponse(val data: ProSubscription)
@Serializable private data class ProPreviewResponse(val data: ProPreview)
@Serializable private data class ProCheckoutResponse(val data: ProCheckout)

/** 409 on Pro checkout: an earlier Pro payment is still waiting. */
class ProPaymentWaitingException : AccountApiException(409, PRO_PAYMENT_WAITING_MESSAGE)

const val PRO_PAYMENT_WAITING_MESSAGE =
    "Masih ada pembayaran Pro yang belum selesai. Selesaikan atau batalkan pembayaran itu dulu sebelum membuat checkout baru."

const val PRO_NOT_CANCELLABLE =
    "Pembayaran ini sudah tidak bisa dibatalkan karena sudah dibayar, kedaluwarsa, atau dibatalkan."

/**
 * Merchant Pro subscription. The backend has no route to read one Pro transaction or re-check it with Duitku, so a
 * paid checkout shows up as a changed subscription (`GET merchant/pro-subscription`).
 */
interface ProRepository {
    suspend fun plans(token: String): List<ProPlan>
    suspend fun subscription(token: String): ProSubscription
    suspend fun preview(token: String, planId: String): ProPreview
    suspend fun checkout(token: String, planId: String): ProCheckout
    suspend fun cancel(token: String, transactionId: String)
}

class ApiProRepository(
    private val client: HttpClient,
    private val baseUrl: String = ApiConfig.BASE_URL,
    private val json: Json = Json { ignoreUnknownKeys = true },
) : ProRepository {
    private fun url(path: String) = "${baseUrl.trimEnd('/')}/api/v1/$path"

    override suspend fun plans(token: String): List<ProPlan> =
        json.decodeFromString<ProPlansResponse>(client.get(url("pro-plans")) { header(HttpHeaders.Authorization, "Bearer $token") }.checkedBody()).data

    override suspend fun subscription(token: String): ProSubscription =
        json.decodeFromString<ProSubscriptionResponse>(client.get(url("merchant/pro-subscription")) { header(HttpHeaders.Authorization, "Bearer $token") }.checkedBody()).data

    override suspend fun preview(token: String, planId: String): ProPreview {
        require(planId.isNotBlank())
        return json.decodeFromString<ProPreviewResponse>(post("pro-subscription/preview", token, planId).checkedBody()).data
    }

    override suspend fun checkout(token: String, planId: String): ProCheckout {
        require(planId.isNotBlank())
        val response = post("pro-subscription", token, planId)
        if (response.status.value == 409) throw ProPaymentWaitingException()
        return json.decodeFromString<ProCheckoutResponse>(response.checkedBody()).data
    }

    override suspend fun cancel(token: String, transactionId: String) {
        require(transactionId.isNotBlank())
        val response = client.post(url("pro-subscription/${transactionId.encodeURLPathPart()}/cancel")) { header(HttpHeaders.Authorization, "Bearer $token") }
        if (response.status.value == 400 || response.status.value == 404) throw AccountApiException(response.status.value, PRO_NOT_CANCELLABLE)
        response.checkedBody()
    }

    private suspend fun post(path: String, token: String, planId: String): HttpResponse = client.post(url(path)) {
        header(HttpHeaders.Authorization, "Bearer $token")
        contentType(ContentType.Application.Json)
        setBody(json.encodeToString(ProSubscribeRequest(planId)))
    }

    private suspend fun HttpResponse.checkedBody(): String {
        val body = bodyAsText()
        if (!status.isSuccess()) {
            val message = when (status.value) {
                404 -> "Paket atau toko tidak ditemukan."
                503 -> "Pembayaran sedang tidak tersedia. Coba lagi beberapa saat lagi."
                else -> "Langganan Pro belum bisa diproses. Silakan coba lagi."
            }
            throw AccountApiException(status.value, message)
        }
        return body
    }
}

/** A Pro checkout this device created, kept so a later visit can continue or cancel it (the backend cannot list them). */
@Serializable data class ProReceipt(
    val checkout: ProCheckout,
    @SerialName("plan_name") val planName: String,
    @SerialName("duration_months") val durationMonths: Int,
    /** Subscription end before paying; a different end afterwards means the payment went through. */
    @SerialName("pro_until_before") val proUntilBefore: String? = null,
    @SerialName("was_pro") val wasPro: Boolean = false,
    @SerialName("current_id_before") val currentIdBefore: String? = null,
)

/** Latest Pro checkout per account in the non-secret preference store. */
class ProReceiptStore(private val preferences: PreferenceStore, private val json: Json = Json { ignoreUnknownKeys = true }) {
    private fun key(accountId: String) = "pro_checkout:$accountId"

    fun load(accountId: String): ProReceipt? =
        preferences.get(key(accountId))?.let { raw -> runCatching { json.decodeFromString<ProReceipt>(raw) }.getOrNull() }

    fun save(accountId: String, receipt: ProReceipt) = preferences.set(key(accountId), json.encodeToString(receipt))

    fun updateStatus(accountId: String, status: String) {
        val current = load(accountId) ?: return
        save(accountId, current.copy(checkout = current.checkout.copy(status = status)))
    }
}

/** True when [now] differs from the snapshot taken before checkout, meaning the Pro payment was applied. */
fun proPaymentApplied(receipt: ProReceipt, now: ProSubscription): Boolean =
    now.isPro && (!receipt.wasPro || now.proUntil != receipt.proUntilBefore || now.current?.id != receipt.currentIdBefore)
