package com.getmobilestack.kmp.pintar.dashboard

import com.getmobilestack.kmp.pintar.account.AccountApiException
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject

/** Shared JSON settings and error mapping for the merchant workspace repositories. */
internal val merchantJson = Json { ignoreUnknownKeys = true; coerceInputValues = true }

internal fun merchantUrl(baseUrl: String, path: String) = "${baseUrl.trimEnd('/')}/api/v1/$path"

/** Returns the body, or throws [AccountApiException] with the backend's `responseMessage`. */
internal suspend fun HttpResponse.merchantBody(fallback: String = "Data merchant belum dapat dimuat."): String {
    val body = bodyAsText()
    if (!status.isSuccess()) throw AccountApiException(status.value, responseMessage(body) ?: fallback)
    return body
}

/**
 * Like [merchantBody] for the withdrawal-code calls: a refused code (`details.reason`, with `remaining_attempts` for a
 * wrong code) becomes a [WithdrawalCodeException] worded in Indonesian, as the web does; other errors stay as before.
 */
internal suspend fun HttpResponse.withdrawalBody(fallback: String): String {
    val body = bodyAsText()
    if (status.isSuccess()) return body
    val details = runCatching { merchantJson.parseToJsonElement(body).jsonObject["details"]?.jsonObject }.getOrNull()
    val reason = (details?.get("reason") as? JsonPrimitive)?.contentOrNull
    val remaining = (details?.get("remaining_attempts") as? JsonPrimitive)?.intOrNull
    val message = reason?.let { withdrawalCodeMessage(it, remaining) }
    if (reason != null && message != null) throw WithdrawalCodeException(status.value, reason, remaining, message)
    throw AccountApiException(status.value, responseMessage(body) ?: fallback)
}

private fun responseMessage(body: String): String? =
    runCatching { (merchantJson.parseToJsonElement(body).jsonObject["responseMessage"] as? JsonPrimitive)?.contentOrNull }.getOrNull()
