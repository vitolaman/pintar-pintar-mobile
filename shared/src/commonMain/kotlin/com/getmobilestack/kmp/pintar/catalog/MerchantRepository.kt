package com.getmobilestack.kmp.pintar.catalog

import com.getmobilestack.kmp.pintar.account.AccountApiException
import com.getmobilestack.kmp.pintar.config.ApiConfig
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.encodeURLPathPart
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable data class MerchantStorefront(
    val id: String,
    @SerialName("store_name") val name: String,
    @SerialName("store_description") val description: String? = null,
    val tagline: String? = null,
    val city: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("average_rating") val rating: Double = 0.0,
    @SerialName("total_students") val students: Int = 0,
    val skills: List<String> = emptyList(),
    @SerialName("cover_url") val coverUrl: String? = null,
    @SerialName("category_label") val categoryLabel: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("published_class_count") val classCount: Int = 0,
    @SerialName("published_digital_product_count") val productCount: Int = 0,
    @SerialName("review_count") val reviewCount: Int = 0,
    val expertise: String? = null,
)
@Serializable private data class MerchantResponse(val data: MerchantStorefront)
interface MerchantRepository { suspend fun storefront(id: String): MerchantStorefront }
class ApiMerchantRepository(private val client: HttpClient, private val baseUrl: String = ApiConfig.BASE_URL, private val json: Json = Json { ignoreUnknownKeys = true }) : MerchantRepository {
    override suspend fun storefront(id: String): MerchantStorefront {
        require(id.isNotBlank())
        val response = client.get("${baseUrl.trimEnd('/')}/api/v1/merchants/${id.encodeURLPathPart()}")
        if (!response.status.isSuccess()) throw AccountApiException(response.status.value, "Merchant request failed")
        return json.decodeFromString<MerchantResponse>(response.bodyAsText()).data
    }
}
