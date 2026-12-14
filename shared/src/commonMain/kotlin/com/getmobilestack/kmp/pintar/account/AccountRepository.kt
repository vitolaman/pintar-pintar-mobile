package com.getmobilestack.kmp.pintar.account

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import com.getmobilestack.kmp.pintar.config.ApiConfig

@Serializable
data class AccountUser(val id: String, val name: String, val email: String)

@Serializable
data class AccountSession(val token: String, val user: AccountUser)

@Serializable
data class AccountProfile(
    val id: String,
    val name: String,
    val email: String,
    @SerialName("is_mentor") val isMentor: Boolean = false,
    @SerialName("is_merchant") val isMerchant: Boolean = false,
    // Roles come only from this profile: a merchant is not a mentor unless is_mentor is true.
    @SerialName("merchant_id") val merchantId: String? = null,
    @SerialName("mentor_id") val mentorId: String? = null,
    val phone: String? = null,
    val headline: String? = null,
    val bio: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("avatar_asset_id") val avatarAssetId: String? = null,
    @SerialName("member_since") val memberSince: String? = null,
    @SerialName("expertise_list") val expertise: List<String> = emptyList(),
    val onboarding: Onboarding = Onboarding(),
)

@Serializable data class Onboarding(val role: String? = null, @SerialName("custom_role") val customRole: String? = null, val skills: List<String> = emptyList(), @SerialName("completed_at") val completedAt: String? = null)
@Serializable data class OnboardingUpdate(val role: String, @SerialName("custom_role") val customRole: String? = null, val skills: List<String>)

@Serializable
data class LearningItem(
    @SerialName("access_id") val accessId: String,
    @SerialName("item_id") val itemId: String,
    val title: String,
    @SerialName("item_type") val itemType: String,
    val level: String? = null,
    @SerialName("cover_url") val coverUrl: String? = null,
    @SerialName("completion_percentage") val progress: Int = 0,
    @SerialName("progress_status") val status: String = "",
    @SerialName("last_accessed_at") val lastAccessedAt: String? = null,
    @SerialName("expires_at") val expiresAt: String? = null,
)

@Serializable data class ProfileUpdate(val name: String, val phone: String?, val headline: String?, val bio: String?, @SerialName("avatar_asset_id") val avatarAssetId: String?)
@Serializable private data class SignInRequest(val email: String, val password: String)
@Serializable private data class SignUpRequest(val name: String, val email: String, val password: String)
@Serializable private data class GoogleSignInRequest(@SerialName("id_token") val idToken: String)
@Serializable private data class GoogleLinkRequest(@SerialName("id_token") val idToken: String, val password: String)
@Serializable private data class ResetRequest(val email: String)
@Serializable private data class AuthResponse(val data: AccountSession)
@Serializable private data class ProfileResponse(val data: AccountProfile)
@Serializable private data class LearningResponse(val data: List<LearningItem>)

/** [code] is the backend's `details.code`, when an endpoint uses one to tell equal statuses apart. */
open class AccountApiException(val statusCode: Int, message: String, val code: String? = null) : Exception(message)

/** The Google email belongs to a password account that is not linked to Google yet. */
const val PASSWORD_ACCOUNT_EXISTS = "PASSWORD_ACCOUNT_EXISTS"
const val GOOGLE_TOKEN_REJECTED = "GOOGLE_TOKEN_REJECTED"
const val GOOGLE_ACCOUNT_LINKED_ELSEWHERE = "GOOGLE_ACCOUNT_LINKED_ELSEWHERE"
private const val GOOGLE_ALREADY_LINKED = "GOOGLE_ALREADY_LINKED"

interface AccountRepository {
    suspend fun signIn(email: String, password: String): AccountSession
    suspend fun signUp(name: String, email: String, password: String): AccountSession
    /** Signs in, or signs up, with a Firebase ID token from a Google sign-in. */
    suspend fun signInWithGoogle(idToken: String): AccountSession
    /** Links Google to the password account with the same email and signs in. */
    suspend fun linkGoogle(idToken: String, password: String): AccountSession
    suspend fun requestPasswordReset(email: String)
    suspend fun getProfile(token: String): AccountProfile
    suspend fun updateProfile(token: String, update: ProfileUpdate): AccountProfile
    suspend fun getLearning(token: String): List<LearningItem>
    suspend fun updateOnboarding(token: String, update: OnboardingUpdate)
}

class ApiAccountRepository(
    private val client: HttpClient,
    private val baseUrl: String = ApiConfig.BASE_URL,
    private val json: Json = Json { ignoreUnknownKeys = true },
) : AccountRepository {
    private fun url(path: String) = "${baseUrl.trimEnd('/')}/api/v1/$path"

    override suspend fun signIn(email: String, password: String): AccountSession {
        val body = json.encodeToString(SignInRequest(email.trim(), password))
        return json.decodeFromString<AuthResponse>(client.post(url("auth/sign-in")) {
            contentType(ContentType.Application.Json); setBody(body)
        }.checkedBody()).data.requireToken()
    }

    override suspend fun signUp(name: String, email: String, password: String): AccountSession {
        val body = json.encodeToString(SignUpRequest(name.trim(), email.trim(), password))
        return json.decodeFromString<AuthResponse>(client.post(url("auth/sign-up")) {
            contentType(ContentType.Application.Json); setBody(body)
        }.checkedBody()).data.requireToken()
    }

    override suspend fun signInWithGoogle(idToken: String): AccountSession =
        json.decodeFromString<AuthResponse>(client.post(url("auth/google")) {
            contentType(ContentType.Application.Json); setBody(json.encodeToString(GoogleSignInRequest(idToken)))
        }.checkedBody()).data.requireToken()

    override suspend fun linkGoogle(idToken: String, password: String): AccountSession = try {
        json.decodeFromString<AuthResponse>(client.post(url("auth/google/link")) {
            contentType(ContentType.Application.Json); setBody(json.encodeToString(GoogleLinkRequest(idToken, password)))
        }.checkedBody()).data.requireToken()
    } catch (error: AccountApiException) {
        // Linked meanwhile on another device: Google now signs in directly.
        if (error.code != GOOGLE_ALREADY_LINKED) throw error
        signInWithGoogle(idToken)
    }

    override suspend fun requestPasswordReset(email: String) {
        client.post(url("auth/password-reset")) {
            contentType(ContentType.Application.Json); setBody(json.encodeToString(ResetRequest(email.trim())))
        }.checkedBody()
    }

    override suspend fun getProfile(token: String): AccountProfile =
        json.decodeFromString<ProfileResponse>(client.get(url("profile")) {
            header(HttpHeaders.Authorization, "Bearer $token")
        }.checkedBody()).data

    override suspend fun updateProfile(token: String, update: ProfileUpdate): AccountProfile =
        json.decodeFromString<ProfileResponse>(client.patch(url("profile")) {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(update))
        }.checkedBody()).data

    override suspend fun getLearning(token: String): List<LearningItem> =
        json.decodeFromString<LearningResponse>(client.get(url("profile/learning")) {
            header(HttpHeaders.Authorization, "Bearer $token")
        }.checkedBody()).data

    override suspend fun updateOnboarding(token: String, update: OnboardingUpdate) {
        client.put(url("profile/onboarding")) {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(update))
        }.checkedBody()
    }

    private suspend fun HttpResponse.checkedBody(): String {
        val body = bodyAsText()
        if (!status.isSuccess()) {
            // A proxy can answer with HTML instead of the backend's JSON.
            val answer = runCatching { json.parseToJsonElement(body) as? JsonObject }.getOrNull()
            val message = when (val value = answer?.get("responseMessage")) {
                is JsonPrimitive -> value.contentOrNull
                is JsonArray -> value.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.joinToString(", ").ifBlank { null }
                else -> null
            }
            val code = ((answer?.get("details") as? JsonObject)?.get("code") as? JsonPrimitive)?.contentOrNull
            throw AccountApiException(status.value, message ?: "Permintaan gagal. Silakan coba lagi.", code)
        }
        return body
    }

    private fun AccountSession.requireToken(): AccountSession {
        check(token.isNotBlank()) { "Token sesi tidak diterima." }
        return this
    }
}

fun validateSignIn(email: String, password: String): String? = when {
    !isValidEmail(email) -> "Masukkan alamat email yang valid."
    password.isEmpty() -> "Masukkan kata sandi."
    else -> null
}

fun validateSignUp(name: String, email: String, password: String, confirmation: String, agreed: Boolean): String? = when {
    name.isBlank() || name.trim().length > 120 -> "Masukkan nama lengkap (maksimal 120 karakter)."
    !isValidEmail(email) -> "Masukkan alamat email yang valid."
    password.length !in 8..128 || password.none { it.isDigit() } -> "Kata sandi harus 8–128 karakter dan mengandung angka."
    password != confirmation -> "Konfirmasi kata sandi tidak sesuai."
    !agreed -> "Setujui Syarat & Ketentuan serta Kebijakan Privasi untuk mendaftar."
    else -> null
}

fun isValidEmail(email: String): Boolean {
    val trimmed = email.trim()
    return trimmed.length <= 255 && trimmed.matches(Regex("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))
}
