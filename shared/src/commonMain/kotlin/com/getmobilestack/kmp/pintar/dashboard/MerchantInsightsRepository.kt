package com.getmobilestack.kmp.pintar.dashboard

import com.getmobilestack.kmp.pintar.catalog.CatalogMeta
import com.getmobilestack.kmp.pintar.config.ApiConfig
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.http.HttpHeaders
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Current vs previous period; `change_percent` is null when the previous value is 0. */
@Serializable data class PeriodMetric(val current: Double = 0.0, val previous: Double = 0.0, @SerialName("change_percent") val changePercent: Double? = null)

@Serializable data class MerchantLevel(
    val current: String = "basic",
    @SerialName("current_month_revenue") val currentMonthRevenue: Double = 0.0,
    @SerialName("silver_threshold") val silverThreshold: Double = 0.0,
    @SerialName("gold_threshold") val goldThreshold: Double = 0.0,
    @SerialName("max_upload_bytes") val maxUploadBytes: Long = 0,
    @SerialName("storage_quota_bytes") val storageQuotaBytes: Long = 0,
    @SerialName("storage_used_bytes") val storageUsedBytes: Long = 0,
)

@Serializable data class LatestReview(
    @SerialName("reviewer_name") val reviewerName: String,
    val rating: Int,
    val comment: String? = null,
    @SerialName("item_title") val itemTitle: String,
    @SerialName("created_at") val createdAt: String = "",
)

@Serializable data class ChartPoint(val date: String, val transactions: Int = 0, val revenue: Double = 0.0)

@Serializable data class MerchantActivity(
    val type: String,
    @SerialName("actor_name") val actorName: String,
    @SerialName("item_title") val itemTitle: String,
    val rating: Int? = null,
    @SerialName("occurred_at") val occurredAt: String = "",
)

/** `GET merchant/dashboard`. Unpaid transactions (buyer contact data) are deliberately not decoded. */
@Serializable data class MerchantOverview(
    @SerialName("period_days") val periodDays: Int = 30,
    val balance: Double = 0.0,
    val level: MerchantLevel = MerchantLevel(),
    @SerialName("lifetime_earnings") val lifetimeEarnings: Double = 0.0,
    val revenue: PeriodMetric = PeriodMetric(),
    val transactions: PeriodMetric = PeriodMetric(),
    val students: PeriodMetric = PeriodMetric(),
    @SerialName("catalog_total") val catalogTotal: Int = 0,
    @SerialName("catalog_new_in_period") val catalogNewInPeriod: Int = 0,
    @SerialName("rating_average") val ratingAverage: Double? = null,
    @SerialName("review_count") val reviewCount: Int = 0,
    @SerialName("latest_review") val latestReview: LatestReview? = null,
    val chart: List<ChartPoint> = emptyList(),
    val activities: List<MerchantActivity> = emptyList(),
)

/** One sold item (`GET merchant/sales`). The buyer's phone is not decoded. */
@Serializable data class SaleRecord(
    val id: String,
    @SerialName("order_id") val orderId: String = "",
    @SerialName("ordered_at") val orderedAt: String = "",
    @SerialName("buyer_name") val buyerName: String = "",
    val type: String = "",
    @SerialName("item_title") val itemTitle: String = "",
    val amount: Double = 0.0,
    @SerialName("payment_method_label") val paymentMethodLabel: String? = null,
    @SerialName("coupon_code") val couponCode: String? = null,
    @SerialName("platform_fee") val platformFee: Double = 0.0,
    @SerialName("platform_fee_paid_by") val platformFeePaidBy: String? = null,
    @SerialName("net_amount") val netAmount: Double = 0.0,
    val status: String = "",
)
@Serializable data class SaleRecordPage(val data: List<SaleRecord>, val meta: CatalogMeta = CatalogMeta())

/** A customer of the merchant (`GET merchant/customers`); email and phone are not decoded. */
@Serializable data class CustomerRecord(
    val id: String,
    val name: String,
    @SerialName("joined_at") val joinedAt: String = "",
    @SerialName("total_spent") val totalSpent: Double = 0.0,
    @SerialName("classes_enrolled") val classesEnrolled: Int = 0,
    @SerialName("completion_rate") val completionRate: Double = 0.0,
)
@Serializable data class CustomerRecordPage(val data: List<CustomerRecord>, val meta: CatalogMeta = CatalogMeta())

@Serializable data class DailySales(val month: String = "", val days: List<ChartPoint> = emptyList())
@Serializable data class MonthlyRevenuePoint(val month: Int, val total: Double = 0.0)
@Serializable data class MonthlyRevenue(val year: Int = 0, val months: List<MonthlyRevenuePoint> = emptyList())

@Serializable private data class OverviewResponse(val data: MerchantOverview)
@Serializable private data class DailySalesResponse(val data: DailySales)
@Serializable private data class MonthlyRevenueResponse(val data: MonthlyRevenue)

/** Sale statuses the backend filters by. */
val SaleStatuses = listOf("paid", "pending", "expired", "failed", "cancelled")

/** Dashboard periods the backend accepts (`period_days`). */
val DashboardPeriods = listOf(7, 30, 90, 365)

interface MerchantInsightsRepository {
    suspend fun overview(token: String, periodDays: Int): MerchantOverview
    suspend fun sales(token: String, page: Int, search: String, status: String?): SaleRecordPage
    suspend fun customers(token: String, page: Int): CustomerRecordPage
    suspend fun dailySales(token: String): DailySales
    suspend fun monthlyRevenue(token: String): MonthlyRevenue
}

class ApiMerchantInsightsRepository(private val client: HttpClient, private val baseUrl: String = ApiConfig.BASE_URL) : MerchantInsightsRepository {
    private fun url(path: String) = merchantUrl(baseUrl, path)

    override suspend fun overview(token: String, periodDays: Int): MerchantOverview {
        require(periodDays in DashboardPeriods)
        return merchantJson.decodeFromString<OverviewResponse>(
            client.get(url("merchant/dashboard")) { header(HttpHeaders.Authorization, "Bearer $token"); parameter("period_days", periodDays) }.merchantBody(),
        ).data
    }

    override suspend fun sales(token: String, page: Int, search: String, status: String?): SaleRecordPage {
        require(page > 0 && search.length <= 100 && (status == null || status in SaleStatuses))
        return merchantJson.decodeFromString(
            client.get(url("merchant/sales")) {
                header(HttpHeaders.Authorization, "Bearer $token")
                parameter("page", page)
                parameter("limit", 20)
                search.trim().takeIf(String::isNotEmpty)?.let { parameter("search", it) }
                status?.let { parameter("status", it) }
            }.merchantBody(),
        )
    }

    override suspend fun customers(token: String, page: Int): CustomerRecordPage {
        require(page > 0)
        return merchantJson.decodeFromString(
            client.get(url("merchant/customers")) { header(HttpHeaders.Authorization, "Bearer $token"); parameter("page", page); parameter("limit", 20) }.merchantBody(),
        )
    }

    override suspend fun dailySales(token: String): DailySales = merchantJson.decodeFromString<DailySalesResponse>(
        client.get(url("merchant/analytics/daily-sales")) { header(HttpHeaders.Authorization, "Bearer $token") }.merchantBody(),
    ).data

    override suspend fun monthlyRevenue(token: String): MonthlyRevenue = merchantJson.decodeFromString<MonthlyRevenueResponse>(
        client.get(url("merchant/analytics/monthly-revenue")) { header(HttpHeaders.Authorization, "Bearer $token") }.merchantBody(),
    ).data
}
