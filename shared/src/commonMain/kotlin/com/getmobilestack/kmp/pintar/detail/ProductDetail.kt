package com.getmobilestack.kmp.pintar.detail

import io.ktor.http.encodeURLPathPart

enum class ProductKind(val apiPath: String, val sitePath: String) {
    CLASS("classes", "kelas"), BOOTCAMP("classes", "bootcamp"), DIGITAL("digital-products", "produk-digital");

    companion object {
        fun fromApiType(type: String): ProductKind? = when (type) {
            "kelas", "class" -> CLASS
            "bootcamp" -> BOOTCAMP
            "digital" -> DIGITAL
            else -> null
        }
    }
}

data class ProductReference(val id: String, val kind: ProductKind) {
    fun websiteUrl(): String = com.getmobilestack.kmp.pintar.app.WebConfig.url("${kind.sitePath}/${id.encodeURLPathPart()}")
}
