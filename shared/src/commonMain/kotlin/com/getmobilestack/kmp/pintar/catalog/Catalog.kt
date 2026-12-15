package com.getmobilestack.kmp.pintar.catalog

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Minimal merchant summary embedded across learning, career and community responses. */
@Serializable
data class Merchant(val name: String = "Merchant", val id: String? = null, val slug: String? = null)

/** Standard pagination envelope shared by backend list endpoints. */
@Serializable
data class CatalogMeta(
    val page: Int = 1,
    @SerialName("total_page") val totalPages: Int = 1,
)
