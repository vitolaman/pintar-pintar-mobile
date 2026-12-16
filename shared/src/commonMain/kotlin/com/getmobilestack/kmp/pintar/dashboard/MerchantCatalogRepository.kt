package com.getmobilestack.kmp.pintar.dashboard

import com.getmobilestack.kmp.pintar.catalog.CatalogMeta
import com.getmobilestack.kmp.pintar.config.ApiConfig
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.http.HttpHeaders
import io.ktor.http.encodeURLPathPart
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A merchant's class as returned by `merchant/classes` and `classes/{id}`. */
@Serializable data class MerchantClass(
    val id: String,
    val title: String,
    val description: String? = null,
    val status: String = "draft",
    val type: String = "kelas",
    @SerialName("original_price") val originalPrice: Double? = null,
    @SerialName("discount_price") val discountPrice: Double? = null,
    @SerialName("cover_url") val coverUrl: String? = null,
    @SerialName("skill_category") val skillCategory: String? = null,
    val level: String? = null,
    val duration: String? = null,
) {
    /** Selling price: the discount price when set and above 0, otherwise the original price. */
    val sellingPrice: Double get() = discountPrice?.takeIf { it > 0 } ?: originalPrice ?: 0.0
}
@Serializable data class MerchantClassPage(val data: List<MerchantClass>, val meta: CatalogMeta = CatalogMeta())

@Serializable data class MerchantDigitalProduct(
    val id: String,
    val title: String,
    val status: String = "",
    @SerialName("is_published") val isPublished: Boolean = false,
    val price: Double = 0.0,
    @SerialName("original_price") val originalPrice: Double = 0.0,
    @SerialName("cover_url") val coverUrl: String? = null,
    val downloads: Int = 0,
    val rating: Double = 0.0,
    @SerialName("review_count") val reviewCount: Int = 0,
    val revenue: Double = 0.0,
)
@Serializable data class MerchantDigitalProductPage(val data: List<MerchantDigitalProduct>, val meta: CatalogMeta = CatalogMeta())

@Serializable data class MeetingMentor(val id: String? = null, val name: String = "")
@Serializable data class ClassMeeting(
    val id: String,
    val title: String,
    val date: String? = null,
    val time: String? = null,
    val status: String = "upcoming",
    @SerialName("duration_minutes") val durationMinutes: Int? = null,
    @SerialName("live_url") val liveUrl: String? = null,
    val mentor: MeetingMentor? = null,
)
@Serializable data class ClassMeetingPage(val data: List<ClassMeeting>, val meta: CatalogMeta = CatalogMeta())

/** Only the student's name is decoded; their email stays on the server. */
@Serializable data class StudentUser(val id: String, val name: String)
@Serializable data class ClassStudent(val id: String, @SerialName("join_date") val joinDate: String = "", val progress: Double = 0.0, val user: StudentUser)
@Serializable data class ClassStudentPage(val data: List<ClassStudent>, val meta: CatalogMeta = CatalogMeta())

@Serializable data class ClassAssignment(
    val id: String,
    val title: String,
    val description: String? = null,
    val due: String? = null,
    val type: String = "file_upload",
    @SerialName("submission_count") val submissionCount: Int? = null,
)
@Serializable data class ClassAssignmentPage(val data: List<ClassAssignment>, val meta: CatalogMeta = CatalogMeta())

@Serializable private data class MerchantClassResponse(val data: MerchantClass)

interface MerchantCatalogRepository {
    /** [publishedOnly]: only what visitors can see (`status=published`), as on the merchant profile page. */
    suspend fun classes(token: String, page: Int, publishedOnly: Boolean = false): MerchantClassPage
    suspend fun digitalProducts(token: String, page: Int, publishedOnly: Boolean = false): MerchantDigitalProductPage
    suspend fun classDetail(token: String, id: String): MerchantClass
    suspend fun meetings(token: String, classId: String, page: Int): ClassMeetingPage
    suspend fun students(token: String, classId: String, page: Int): ClassStudentPage
    suspend fun assignments(token: String, classId: String, page: Int): ClassAssignmentPage
}

class ApiMerchantCatalogRepository(private val client: HttpClient, private val baseUrl: String = ApiConfig.BASE_URL) : MerchantCatalogRepository {
    // Both lists take the same value (backend ClassStatus and productStatuses).
    private companion object { const val PUBLISHED = "published" }

    private fun url(path: String) = merchantUrl(baseUrl, path)
    private fun id(value: String): String { require(value.isNotBlank()); return value.encodeURLPathPart() }

    private suspend fun page(token: String, path: String, page: Int, status: String? = null): String {
        require(page > 0)
        return client.get(url(path)) {
            header(HttpHeaders.Authorization, "Bearer $token")
            parameter("page", page)
            parameter("limit", 20)
            status?.let { parameter("status", it) }
        }.merchantBody()
    }

    override suspend fun classes(token: String, page: Int, publishedOnly: Boolean): MerchantClassPage =
        merchantJson.decodeFromString(page(token, "merchant/classes", page, PUBLISHED.takeIf { publishedOnly }))
    override suspend fun digitalProducts(token: String, page: Int, publishedOnly: Boolean): MerchantDigitalProductPage =
        merchantJson.decodeFromString(page(token, "merchant/digital-products", page, PUBLISHED.takeIf { publishedOnly }))
    override suspend fun classDetail(token: String, id: String): MerchantClass = merchantJson.decodeFromString<MerchantClassResponse>(
        client.get(url("classes/${id(id)}")) { header(HttpHeaders.Authorization, "Bearer $token") }.merchantBody(),
    ).data
    override suspend fun meetings(token: String, classId: String, page: Int): ClassMeetingPage = merchantJson.decodeFromString(page(token, "classes/${id(classId)}/meetings", page))
    override suspend fun students(token: String, classId: String, page: Int): ClassStudentPage = merchantJson.decodeFromString(page(token, "classes/${id(classId)}/students", page))
    override suspend fun assignments(token: String, classId: String, page: Int): ClassAssignmentPage = merchantJson.decodeFromString(page(token, "classes/${id(classId)}/assignments", page))
}

/** "Kategori Skill" options of the web create-class form (pintar-pintar-fe manage-class page). */
val SkillCategories = listOf(
    "Bisnis & Entrepreneurship", "Teknologi & Digital", "Teknik Sipil", "Teknik Informatika", "Desain & Kreatif",
    "Marketing & Communication", "Keuangan & Investasi", "Karier & Profesional", "Bahasa & Komunikasi",
    "Pendidikan & Akademik", "Personal Development", "Lifestyle & Hobi", "Sertifikasi & Kompetensi",
    "Kesehatan & Kebugaran", "Agama & Spiritual", "Lainnya",
)
