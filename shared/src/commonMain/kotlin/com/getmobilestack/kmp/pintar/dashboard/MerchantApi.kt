package com.getmobilestack.kmp.pintar.dashboard

import com.getmobilestack.kmp.pintar.account.AccountApiException
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject

/** Shared JSON settings and error mapping for the merchant workspace repositories. */
internal val merchantJson = Json { ignoreUnknownKeys = true; coerceInputValues = true }

internal fun merchantUrl(baseUrl: String, path: String) = "${baseUrl.trimEnd('/')}/api/v1/$path"

/** Returns the body, or throws [AccountApiException] with the backend's `responseMessage`. */
internal suspend fun HttpResponse.merchantBody(fallback: String = "Data merchant belum dapat dimuat."): String {
    val body = bodyAsText()
    if (!status.isSuccess()) {
        val message = runCatching { (merchantJson.parseToJsonElement(body).jsonObject["responseMessage"] as? JsonPrimitive)?.contentOrNull }.getOrNull()
        throw AccountApiException(status.value, message ?: fallback)
    }
    return body
}
