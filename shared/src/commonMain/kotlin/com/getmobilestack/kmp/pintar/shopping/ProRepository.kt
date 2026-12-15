package com.getmobilestack.kmp.pintar.shopping

import com.getmobilestack.kmp.pintar.account.AccountApiException
import com.getmobilestack.kmp.pintar.config.ApiConfig
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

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

@Serializable private data class ProSubscriptionResponse(val data: ProSubscription)

/** Read-only merchant Pro subscription status (`GET merchant/pro-subscription`). */
interface ProRepository {
    suspend fun subscription(token: String): ProSubscription
}

class ApiProRepository(
    private val client: HttpClient,
    private val baseUrl: String = ApiConfig.BASE_URL,
    private val json: Json = Json { ignoreUnknownKeys = true },
) : ProRepository {
    private fun url(path: String) = "${baseUrl.trimEnd('/')}/api/v1/$path"

    override suspend fun subscription(token: String): ProSubscription =
        json.decodeFromString<ProSubscriptionResponse>(
            client.get(url("merchant/pro-subscription")) {
                header(HttpHeaders.Authorization, "Bearer $token")
            }.checkedBody(),
        ).data

    private suspend fun HttpResponse.checkedBody(): String {
        val body = bodyAsText()
        if (!status.isSuccess()) {
            val message = when (status.value) {
                404 -> "Toko tidak ditemukan."
                else -> "Status langganan Pro belum bisa dimuat. Silakan coba lagi."
            }
            throw AccountApiException(status.value, message)
        }
        return body
    }
}
