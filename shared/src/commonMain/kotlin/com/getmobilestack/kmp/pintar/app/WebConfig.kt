package com.getmobilestack.kmp.pintar.app

import com.getmobilestack.kmp.pintar.config.ApiConfig

/**
 * Website that matches the configured API: builds against api-dev link to dev.pintarpintar.id, so testers never
 * land on production with development data.
 */
object WebConfig {
    val BASE_URL: String = if (ApiConfig.BASE_URL.contains("api-dev.")) "https://dev.pintarpintar.id" else "https://pintarpintar.id"

    fun url(path: String): String = BASE_URL + "/" + path.trimStart('/')
}
