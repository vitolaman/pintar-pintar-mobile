package com.getmobilestack.kmp.pintar.shopping

import com.getmobilestack.kmp.pintar.account.AccountApiException
import com.getmobilestack.kmp.pintar.catalog.CatalogMeta
import com.getmobilestack.kmp.pintar.config.ApiConfig
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.encodeURLPathPart
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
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
)

@Serializable data class OrderPage(val data: List<OrderSummary>, val meta: CatalogMeta = CatalogMeta())
@Serializable private data class OrderDetailResponse(val data: OrderDetail)

/** The signed-in user's orders (`GET orders`, `GET orders/{id}`); read only, payment stays on the website. */
interface OrderRepository {
    suspend fun list(token: String, page: Int, status: OrderStatus? = null): OrderPage
    suspend fun detail(token: String, id: String): OrderDetail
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

    private fun url(path: String) = "${baseUrl.trimEnd('/')}/api/v1/$path"

    private fun checked(status: Int, success: Boolean, body: String): String {
        if (!success) {
            val message = runCatching { (json.parseToJsonElement(body).jsonObject["responseMessage"] as? JsonPrimitive)?.contentOrNull }.getOrNull()
            throw AccountApiException(status, message ?: "Pesanan belum dapat dimuat.")
        }
        return body
    }
}
