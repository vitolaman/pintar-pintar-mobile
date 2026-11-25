package com.getmobilestack.kmp.pintar.shopping

import com.getmobilestack.kmp.pintar.account.AccountApiException
import com.getmobilestack.kmp.pintar.catalog.CatalogMeta
import com.getmobilestack.kmp.pintar.config.ApiConfig
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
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
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject

/** Order statuses of the backend (`OrderStatus`). */
enum class OrderStatus(val apiValue: String, val label: String) {
    PENDING("pending", "Menunggu"),
    PAID("paid", "Lunas"),
    EXPIRED("expired", "Kedaluwarsa"),
    FAILED("failed", "Gagal"),
    CANCELLED("cancelled", "Dibatalkan");

    companion object {
        fun of(value: String): OrderStatus? = entries.firstOrNull { it.apiValue == value }
    }
}

@Serializable data class OrderLine(
    val type: String,
    @SerialName("item_id") val itemId: String,
    val title: String,
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("merchant_name") val merchantName: String? = null,
    val price: Double,
    @SerialName("discount_amount") val discountAmount: Double = 0.0,
)

@Serializable data class OrderSummary(
    val id: String,
    @SerialName("order_number") val orderNumber: String,
    @SerialName("created_at") val createdAt: String,
    val status: String,
    @SerialName("total_amount") val totalAmount: Double,
    @SerialName("discount_amount") val discountAmount: Double = 0.0,
    val items: List<OrderLine> = emptyList(),
)

@Serializable data class OrderCode(val kind: String, val code: String)

@Serializable data class OrderDetail(
    val id: String,
    @SerialName("order_number") val orderNumber: String,
    val status: String,
    @SerialName("created_at") val createdAt: String,
    @SerialName("expires_at") val expiresAt: String? = null,
    @SerialName("paid_at") val paidAt: String? = null,
    @SerialName("payment_method_label") val paymentMethodLabel: String? = null,
    val items: List<OrderLine> = emptyList(),
    val codes: List<OrderCode> = emptyList(),
    val subtotal: Double,
    @SerialName("discount_amount") val discountAmount: Double = 0.0,
    @SerialName("platform_fee_amount") val platformFeeAmount: Double = 0.0,
    @SerialName("total_amount") val totalAmount: Double,
    /** Duitku payment page; only while the order can still be paid. */
    @SerialName("payment_url") val paymentUrl: String? = null,
)

@Serializable data class OrderPage(val data: List<OrderSummary>, val meta: CatalogMeta = CatalogMeta())
@Serializable private data class OrderDetailResponse(val data: OrderDetail)
@Serializable private data class OrderItemRef(val id: String)
@Serializable private data class CreateOrderRequest(val items: List<OrderItemRef>, val codes: List<String>)

/** 409 on checkout: an item is already in an unpaid order, which the buyer should finish or cancel first. */
class OrderAwaitingPaymentException(val orderId: String?, message: String) : AccountApiException(409, message)

/**
 * The signed-in user's orders: list, detail, checkout (`POST orders`, same body as the preview), Duitku re-check
 * (`POST orders/{id}/check-payment`, about 10 calls a minute) and cancelling an unpaid order.
 */
interface OrderRepository {
    suspend fun list(token: String, page: Int, status: OrderStatus? = null): OrderPage
    suspend fun detail(token: String, id: String): OrderDetail
    suspend fun create(token: String, itemIds: List<String>, codes: List<String>): OrderDetail
    suspend fun checkPayment(token: String, id: String): OrderDetail
    suspend fun cancel(token: String, id: String)
}

class ApiOrderRepository(
    private val client: HttpClient,
    private val baseUrl: String = ApiConfig.BASE_URL,
    private val json: Json = Json { ignoreUnknownKeys = true },
) : OrderRepository {
    override suspend fun list(token: String, page: Int, status: OrderStatus?): OrderPage {
        require(page > 0)
        val response = client.get(url("orders")) {
            header(HttpHeaders.Authorization, "Bearer $token")
            parameter("page", page)
            parameter("limit", 20)
            status?.let { parameter("status", it.apiValue) }
        }
        return json.decodeFromString(checked(response.status.value, response.status.isSuccess(), response.bodyAsText()))
    }

    override suspend fun detail(token: String, id: String): OrderDetail {
        require(id.isNotBlank())
        val response = client.get(url("orders/${id.encodeURLPathPart()}")) { header(HttpHeaders.Authorization, "Bearer $token") }
        return json.decodeFromString<OrderDetailResponse>(checked(response.status.value, response.status.isSuccess(), response.bodyAsText())).data
    }

    override suspend fun create(token: String, itemIds: List<String>, codes: List<String>): OrderDetail {
        require(itemIds.isNotEmpty() && itemIds.none { it.isBlank() })
        require(codes.size <= 2 && codes.all { it.length <= 32 })
        val response = client.post(url("orders")) {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(CreateOrderRequest(itemIds.map(::OrderItemRef), codes)))
        }
        val body = response.bodyAsText()
        if (response.status.value == 409) {
            val details = runCatching { json.parseToJsonElement(body).jsonObject["details"] as? JsonObject }.getOrNull()
            val pendingId = (details?.get("order_id") as? JsonPrimitive)?.contentOrNull
            throw OrderAwaitingPaymentException(pendingId, "Produk ini masih menunggu pembayaran di pesanan lain. Selesaikan atau batalkan pesanan itu dulu.")
        }
        return json.decodeFromString<OrderDetailResponse>(checked(response.status.value, response.status.isSuccess(), body)).data
    }

    override suspend fun checkPayment(token: String, id: String): OrderDetail {
        require(id.isNotBlank())
        val response = client.post(url("orders/${id.encodeURLPathPart()}/check-payment")) { header(HttpHeaders.Authorization, "Bearer $token") }
        return json.decodeFromString<OrderDetailResponse>(checked(response.status.value, response.status.isSuccess(), response.bodyAsText())).data
    }

    override suspend fun cancel(token: String, id: String) {
        require(id.isNotBlank())
        val response: HttpResponse = client.post(url("orders/${id.encodeURLPathPart()}/cancel")) { header(HttpHeaders.Authorization, "Bearer $token") }
        if (response.status.value == 400) throw AccountApiException(400, ORDER_NOT_CANCELLABLE)
        checked(response.status.value, response.status.isSuccess(), response.bodyAsText())
    }

    private fun url(path: String) = "${baseUrl.trimEnd('/')}/api/v1/$path"

    private fun checked(status: Int, success: Boolean, body: String): String {
        if (!success) {
            val message = runCatching {
                when (val value = json.parseToJsonElement(body).jsonObject["responseMessage"]) {
                    is JsonPrimitive -> value.contentOrNull
                    is JsonArray -> (value.firstOrNull() as? JsonPrimitive)?.contentOrNull
                    else -> null
                }
            }.getOrNull()
            throw AccountApiException(status, message ?: "Pesanan belum dapat dimuat.")
        }
        return body
    }
}

/** The backend cancels only an unpaid order that has not expired (web `orderCancelErrorMessage`). */
const val ORDER_NOT_CANCELLABLE = "Pesanan ini sudah tidak bisa dibatalkan karena sudah dibayar, dibatalkan, atau kedaluwarsa."

/**
 * Indonesian text for a failed checkout. The backend's English reasons are mapped where the buyer can act on them;
 * anything else gets a calm fallback instead of raw server text.
 */
fun checkoutErrorMessage(error: Throwable): String {
    if (error is OrderAwaitingPaymentException) return error.message.orEmpty()
    val api = error as? AccountApiException ?: return "Tidak dapat terhubung. Periksa koneksi internet kamu."
    val raw = api.message.orEmpty()
    return when {
        api.statusCode == 401 -> "Sesi kamu berakhir. Silakan masuk lagi."
        api.statusCode == 429 -> "Terlalu banyak percobaan. Tunggu sebentar lalu coba lagi."
        api.statusCode >= 500 -> "Pembayaran sedang tidak tersedia. Coba lagi beberapa saat lagi."
        raw.startsWith("The minimum payment is") -> "Total pembayaran minimal " + formatMinimum(raw) + ". Tambah produk atau ubah kode diskon."
        raw.contains("already own", ignoreCase = true) -> "Kamu sudah memiliki salah satu produk ini. Hapus dari pesanan lalu coba lagi."
        raw.contains("not available", ignoreCase = true) -> "Salah satu produk sudah tidak tersedia. Hapus dari pesanan lalu coba lagi."
        raw.contains("one voucher and one discount", ignoreCase = true) -> "Maksimal 2 kode: satu kode diskon dan satu voucher."
        raw.startsWith("Code ") -> "Kode yang kamu pakai tidak berlaku. Hapus kode itu lalu coba lagi."
        else -> "Pesanan belum bisa dibuat. Periksa pesananmu lalu coba lagi."
    }
}

private fun formatMinimum(raw: String): String {
    val digits = raw.filter { it.isDigit() }
    val grouped = digits.reversed().chunked(3).joinToString(".").reversed()
    return if (digits.isEmpty()) "belum terpenuhi" else "Rp $grouped"
}
