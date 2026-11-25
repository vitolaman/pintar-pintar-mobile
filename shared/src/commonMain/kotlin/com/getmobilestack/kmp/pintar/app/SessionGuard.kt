package com.getmobilestack.kmp.pintar.app

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpSend
import io.ktor.client.plugins.plugin
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.encodedPath

/**
 * Reports every 401 answer to a request that carried a bearer token, so an expired or revoked session signs out
 * once wherever it is noticed. Sign-in and sign-up answer 401 for wrong credentials, not for a session, and are
 * excluded.
 */
fun HttpClient.reportRejectedTokens(onUnauthorized: (token: String) -> Unit): HttpClient {
    plugin(HttpSend).intercept { request ->
        val call = execute(request)
        val authorization = request.headers[HttpHeaders.Authorization]
        if (call.response.status == HttpStatusCode.Unauthorized && authorization != null && !isCredentialCall(request.url.encodedPath)) {
            onUnauthorized(authorization.removePrefix("Bearer").trim())
        }
        call
    }
    return this
}

internal fun isCredentialCall(path: String): Boolean {
    val trimmed = path.trimEnd('/')
    return trimmed.endsWith("/auth/sign-in") || trimmed.endsWith("/auth/sign-up")
}
