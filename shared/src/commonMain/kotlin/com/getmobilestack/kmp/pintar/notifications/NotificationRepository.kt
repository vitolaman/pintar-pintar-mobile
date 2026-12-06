package com.getmobilestack.kmp.pintar.notifications

import com.getmobilestack.kmp.pintar.account.AccountApiException
import com.getmobilestack.kmp.pintar.config.ApiConfig
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.encodeURLPathPart
import io.ktor.http.isSuccess
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject

enum class PushPlatform(val wireValue: String) {
    Android("android"),
    Ios("ios"),
}

data class PushTokenRegistration(
    val token: String,
    val platform: PushPlatform,
    val deviceId: String? = null,
    val appId: String? = null,
)

data class RegisteredPushToken(
    val id: String,
    val platform: String,
    val updatedAt: String,
)

data class AppNotification(
    val id: String,
    val type: String,
    val title: String,
    val body: String,
    val deepLinkPath: String?,
    val refType: String?,
    val refId: String?,
    val isRead: Boolean,
    val createdAt: String,
)

data class NotificationMeta(
    val page: Int,
    val limit: Int,
    val total: Int,
    val totalPage: Int,
    val unreadCount: Int,
)

data class NotificationPage(
    val items: List<AppNotification>,
    val meta: NotificationMeta,
)

@Serializable
private data class RegisterPushTokenPayload(
    val token: String,
    val platform: String,
    @SerialName("device_id") val deviceId: String? = null,
    @SerialName("app_id") val appId: String? = null,
)

@Serializable
private data class UnregisterPushTokenPayload(
    val token: String,
)

@Serializable
private data class PushTokenDataDto(
    val id: String,
    val platform: String,
    @SerialName("updated_at") val updatedAt: String,
)

@Serializable
private data class PushTokenEnvelope(
    val data: PushTokenDataDto,
)

@Serializable
private data class NotificationItemDto(
    val id: String,
    val type: String,
    val title: String,
    val body: String,
    @SerialName("deep_link_path") val deepLinkPath: String? = null,
    @SerialName("ref_type") val refType: String? = null,
    @SerialName("ref_id") val refId: String? = null,
    @SerialName("is_read") val isRead: Boolean = false,
    @SerialName("created_at") val createdAt: String,
)

@Serializable
private data class NotificationMetaDto(
    val page: Int = 1,
    val limit: Int = 20,
    val total: Int = 0,
    @SerialName("total_page") val totalPage: Int = 1,
    @SerialName("unread_count") val unreadCount: Int = 0,
)

@Serializable
private data class NotificationListEnvelope(
    val data: List<NotificationItemDto> = emptyList(),
    val meta: NotificationMetaDto = NotificationMetaDto(),
)

@Serializable
private data class UnreadCountDto(
    @SerialName("unread_count") val unreadCount: Int = 0,
)

@Serializable
private data class UnreadCountEnvelope(
    val data: UnreadCountDto,
)

@Serializable
private data class MarkReadDto(
    val id: String,
    @SerialName("is_read") val isRead: Boolean = true,
    @SerialName("read_at") val readAt: String = "",
)

@Serializable
private data class MarkReadEnvelope(
    val data: MarkReadDto,
)

@Serializable
private data class MarkAllReadDto(
    val updated: Int = 0,
)

@Serializable
private data class MarkAllReadEnvelope(
    val data: MarkAllReadDto,
)

interface NotificationRepository {
    suspend fun list(token: String, page: Int = 1, limit: Int = 20, unreadOnly: Boolean = false): NotificationPage
    suspend fun unreadCount(token: String): Int
    suspend fun markRead(token: String, notificationId: String): Boolean
    suspend fun markAllRead(token: String): Int
    suspend fun registerPushToken(token: String, request: PushTokenRegistration): RegisteredPushToken
    suspend fun unregisterPushToken(token: String, pushToken: String)
}

@OptIn(ExperimentalSerializationApi::class)
class ApiNotificationRepository(
    private val client: HttpClient,
    private val baseUrl: String = ApiConfig.BASE_URL,
    private val json: Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    },
) : NotificationRepository {
    private fun url(path: String) = "${baseUrl.trimEnd('/')}/api/v1/$path"

    override suspend fun list(
        token: String,
        page: Int,
        limit: Int,
        unreadOnly: Boolean,
    ): NotificationPage {
        val safePage = page.coerceAtLeast(1)
        val safeLimit = limit.coerceIn(1, 50)
        val body = client.get(url("notifications")) {
            header(HttpHeaders.Authorization, "Bearer $token")
            parameter("page", safePage)
            parameter("limit", safeLimit)
            parameter("unread_only", unreadOnly)
        }.checked()
        val parsed = json.decodeFromString<NotificationListEnvelope>(body)
        return NotificationPage(
            items = parsed.data.map { dto ->
                AppNotification(
                    id = dto.id,
                    type = dto.type,
                    title = dto.title,
                    body = dto.body,
                    deepLinkPath = dto.deepLinkPath,
                    refType = dto.refType,
                    refId = dto.refId,
                    isRead = dto.isRead,
                    createdAt = dto.createdAt,
                )
            },
            meta = NotificationMeta(
                page = parsed.meta.page,
                limit = parsed.meta.limit,
                total = parsed.meta.total,
                totalPage = parsed.meta.totalPage,
                unreadCount = parsed.meta.unreadCount,
            ),
        )
    }

    override suspend fun unreadCount(token: String): Int {
        val body = client.get(url("notifications/unread-count")) {
            header(HttpHeaders.Authorization, "Bearer $token")
        }.checked()
        return json.decodeFromString<UnreadCountEnvelope>(body).data.unreadCount
    }

    override suspend fun markRead(token: String, notificationId: String): Boolean {
        val safeId = notificationId.trim()
        require(safeId.isNotEmpty())
        val body = client.patch(url("notifications/${safeId.encodeURLPathPart()}/read")) {
            header(HttpHeaders.Authorization, "Bearer $token")
        }.checked()
        return json.decodeFromString<MarkReadEnvelope>(body).data.isRead
    }

    override suspend fun markAllRead(token: String): Int {
        val body = client.post(url("notifications/read-all")) {
            header(HttpHeaders.Authorization, "Bearer $token")
        }.checked()
        return json.decodeFromString<MarkAllReadEnvelope>(body).data.updated
    }

    override suspend fun registerPushToken(
        token: String,
        request: PushTokenRegistration,
    ): RegisteredPushToken {
        val cleanToken = request.token.trim()
        require(cleanToken.isNotEmpty() && cleanToken.length <= 4096)
        val payload = RegisterPushTokenPayload(
            token = cleanToken,
            platform = request.platform.wireValue,
            deviceId = request.deviceId?.trim()?.takeIf(String::isNotEmpty)?.take(128),
            appId = request.appId?.trim()?.takeIf(String::isNotEmpty)?.take(128),
        )
        val body = client.post(url("profile/push-tokens")) {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(payload))
        }.checked()
        val data = json.decodeFromString<PushTokenEnvelope>(body).data
        return RegisteredPushToken(
            id = data.id,
            platform = data.platform,
            updatedAt = data.updatedAt,
        )
    }

    override suspend fun unregisterPushToken(token: String, pushToken: String) {
        val cleanToken = pushToken.trim()
        if (cleanToken.isEmpty()) return
        client.post(url("profile/push-tokens/unregister")) {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(UnregisterPushTokenPayload(cleanToken)))
        }.checked()
    }

    private suspend fun HttpResponse.checked(): String {
        val body = bodyAsText()
        if (!status.isSuccess()) {
            val message = runCatching {
                (json.parseToJsonElement(body).jsonObject["responseMessage"] as? JsonPrimitive)?.contentOrNull
            }.getOrNull()
            throw AccountApiException(status.value, message ?: "Notifikasi belum dapat dimuat.")
        }
        return body
    }
}
