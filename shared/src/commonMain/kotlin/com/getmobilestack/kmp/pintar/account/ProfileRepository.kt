package com.getmobilestack.kmp.pintar.account

import com.getmobilestack.kmp.pintar.config.ApiConfig
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.encodeURLPathPart
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

@Serializable data class PublicMerchant(val id: String, val slug: String? = null, @SerialName("store_name") val storeName: String)
@Serializable data class PublicMentor(val id: String, @SerialName("expertise_list") val expertise: List<String> = emptyList())
@Serializable data class LearningStatistics(
    @SerialName("bootcamp_count") val bootcamps: Int = 0,
    @SerialName("video_class_count") val videoClasses: Int = 0,
    @SerialName("digital_product_count") val digitalProducts: Int = 0,
    @SerialName("certificate_count") val certificates: Int = 0,
)
@Serializable data class TeachingClassMerchant(val id: String, val name: String, @SerialName("avatar_url") val avatarUrl: String? = null, val city: String? = null)
@Serializable data class TeachingClass(
    val id: String,
    val title: String,
    @SerialName("cover_url") val coverUrl: String? = null,
    val merchant: TeachingClassMerchant? = null,
    @SerialName("start_year") val startYear: Int? = null,
    @SerialName("end_year") val endYear: Int? = null,
    val status: String? = null,
)
@Serializable data class PublicCertificate(
    val id: String,
    @SerialName("class_id") val classId: String,
    @SerialName("class_title") val classTitle: String,
    @SerialName("certificate_number") val number: String? = null,
    @SerialName("issued_on") val issuedOn: String? = null,
    @SerialName("issuer_name") val issuer: String? = null,
)
@Serializable data class PublicProfile(
    val id: String,
    val name: String,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    val headline: String? = null,
    val bio: String? = null,
    @SerialName("member_since") val memberSince: String? = null,
    @SerialName("is_mentor") val isMentor: Boolean = false,
    @SerialName("is_merchant") val isMerchant: Boolean = false,
    val merchant: PublicMerchant? = null,
    val mentor: PublicMentor? = null,
    @SerialName("learning_statistics") val learning: LearningStatistics = LearningStatistics(),
    @SerialName("teaching_classes") val teachingClasses: List<TeachingClass> = emptyList(),
    val certificates: List<PublicCertificate> = emptyList(),
)

/** An issued certificate of the signed-in learner (`GET /api/v1/profile/certificates`). */
@Serializable data class OwnCertificate(
    val id: String,
    @SerialName("class_id") val classId: String,
    @SerialName("class_title") val classTitle: String,
    @SerialName("certificate_number") val number: String? = null,
    @SerialName("issued_on") val issuedOn: String? = null,
    @SerialName("issuer_name") val issuer: String? = null,
    /** template, link or file; older certificates may have none and open as a file. */
    val delivery: String? = null,
    @SerialName("file_url") val fileUrl: String? = null,
    @SerialName("certificate_url") val certificateUrl: String? = null,
)

@Serializable private data class PublicProfileResponse(val data: PublicProfile)
@Serializable private data class CertificatesResponse(val data: List<OwnCertificate>)

interface ProfileRepository {
    /** Public profile by user id; null when the link is wrong or the account is no longer active. */
    suspend fun publicProfile(userId: String): PublicProfile?
    suspend fun certificates(token: String): List<OwnCertificate>
}

class ApiProfileRepository(private val client: HttpClient, private val baseUrl: String = ApiConfig.BASE_URL, private val json: Json = Json { ignoreUnknownKeys = true }) : ProfileRepository {
    private fun api(path: String) = "${baseUrl.trimEnd('/')}/api/v1/$path"

    override suspend fun publicProfile(userId: String): PublicProfile? {
        require(userId.isNotBlank())
        val response = client.get(api("users/${userId.encodeURLPathPart()}/profile"))
        // The backend answers 400 for an id that is not a UUID and 404 for an unknown or inactive account.
        if (response.status.value == 404 || response.status.value == 400) return null
        return json.decodeFromString<PublicProfileResponse>(response.checked()).data
    }

    override suspend fun certificates(token: String): List<OwnCertificate> =
        json.decodeFromString<CertificatesResponse>(client.get(api("profile/certificates")) { header(HttpHeaders.Authorization, "Bearer $token") }.checked()).data

    private suspend fun HttpResponse.checked(): String {
        val body = bodyAsText()
        if (!status.isSuccess()) {
            val message = runCatching { ((json.parseToJsonElement(body) as JsonObject)["responseMessage"] as? JsonPrimitive)?.contentOrNull }.getOrNull()
            throw AccountApiException(status.value, message ?: "Profil belum dapat dimuat.")
        }
        return body
    }
}
