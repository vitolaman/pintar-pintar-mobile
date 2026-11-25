package com.getmobilestack.kmp.pintar.account

import com.getmobilestack.kmp.pintar.config.ApiConfig
import com.getmobilestack.kmp.pintar.upload.MultipartUploader
import io.ktor.client.HttpClient
import kotlinx.serialization.json.Json

const val MAX_AVATAR_BYTES = 2 * 1024 * 1024

fun avatarFileError(name: String, size: Long): String? = when {
    name.substringAfterLast('.', "").lowercase() !in setOf("png", "jpg", "jpeg", "webp") -> "Gunakan gambar PNG, JPG, JPEG, atau WEBP."
    size <= 0 -> "File kosong tidak dapat diunggah."
    size > MAX_AVATAR_BYTES -> "Ukuran gambar maksimal 2 MB."
    else -> null
}

interface AvatarUploader { suspend fun upload(token: String, name: String, bytes: ByteArray): String }

class ApiAvatarUploader(client: HttpClient, baseUrl: String = ApiConfig.BASE_URL, json: Json = Json { ignoreUnknownKeys = true }) : AvatarUploader {
    private val uploader = MultipartUploader(client, baseUrl, json)

    override suspend fun upload(token: String, name: String, bytes: ByteArray): String {
        require(avatarFileError(name, bytes.size.toLong()) == null)
        return uploader.upload(token, name, bytes, failureMessage = "Foto belum dapat diunggah.")
    }
}
