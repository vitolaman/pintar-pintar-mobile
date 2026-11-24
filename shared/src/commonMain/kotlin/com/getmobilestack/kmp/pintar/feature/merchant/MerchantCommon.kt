package com.getmobilestack.kmp.pintar.feature.merchant

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Award
import com.composables.icons.lucide.ExternalLink
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.TrendingDown
import com.composables.icons.lucide.TrendingUp
import com.getmobilestack.kmp.pintar.account.AccountApiException
import com.getmobilestack.kmp.pintar.app.AppScope
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.WebConfig
import com.getmobilestack.kmp.pintar.app.userMessage
import com.getmobilestack.kmp.pintar.dashboard.ApiMerchantCatalogRepository
import com.getmobilestack.kmp.pintar.dashboard.ApiMerchantInsightsRepository
import com.getmobilestack.kmp.pintar.dashboard.ApiMerchantWalletRepository
import com.getmobilestack.kmp.pintar.dashboard.MerchantLevel
import com.getmobilestack.kmp.pintar.dashboard.PeriodMetric
import com.getmobilestack.kmp.pintar.designsystem.BadgeTone
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpBadge
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.designsystem.PpButtonVariant
import com.getmobilestack.kmp.pintar.designsystem.PpListRow
import com.getmobilestack.kmp.pintar.designsystem.PpSkeleton
import com.getmobilestack.kmp.pintar.designsystem.formatDecimal
import com.getmobilestack.kmp.pintar.designsystem.formatRupiah
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.composables.icons.lucide.LogIn
import com.getmobilestack.kmp.pintar.app.LoginRoute
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState

/** Merchant repositories built on the shared HTTP client (not part of AppGraph yet). */
class MerchantRepos(app: AppScope) {
    val wallet = ApiMerchantWalletRepository(app.graph.client)
    val insights = ApiMerchantInsightsRepository(app.graph.client)
    val catalog = ApiMerchantCatalogRepository(app.graph.client)
}

@Composable
fun rememberMerchantRepos(): MerchantRepos {
    val app = LocalApp.current
    return remember(app) { MerchantRepos(app) }
}

/** Shown when a merchant screen opens without a session (the workspace normally requires sign-in). */
@Composable
fun SignInRequired() {
    val app = LocalApp.current
    PpEmptyState(Lucide.LogIn, "Masuk untuk mengelola toko", subtitle = "Dashboard merchant hanya tersedia setelah Anda masuk.", actionLabel = "Masuk", onAction = { app.nav.open(LoginRoute) })
}

/* ---------------- Paging ---------------- */

/** Paginated list state: first page on open, more pages on demand, retry on failure. */
class Paged<T>(
    val items: List<T>,
    val loading: Boolean,
    val error: String?,
    val hasMore: Boolean,
    val loadMore: () -> Unit,
    val refresh: () -> Unit,
) {
    val initialLoading get() = loading && items.isEmpty()
}

@Composable
fun <T> rememberPaged(vararg keys: Any?, fetch: suspend (page: Int) -> Pair<List<T>, Int>): Paged<T> {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    var items by remember(*keys) { mutableStateOf<List<T>>(emptyList()) }
    var page by remember(*keys) { mutableIntStateOf(0) }
    var total by remember(*keys) { mutableIntStateOf(1) }
    var loading by remember(*keys) { mutableStateOf(false) }
    var error by remember(*keys) { mutableStateOf<String?>(null) }
    var generation by remember { mutableIntStateOf(0) }

    fun load(next: Int, replace: Boolean) {
        if (loading) return
        loading = true
        error = null
        scope.launch {
            try {
                val (data, pages) = fetch(next)
                items = if (replace) data else items + data
                page = next
                total = pages
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (failure: Throwable) {
                if (failure is AccountApiException && failure.statusCode == 401) app.session.onUnauthorized()
                error = userMessage(failure)
            } finally {
                loading = false
            }
        }
    }
    LaunchedEffect(*keys, generation) { load(1, replace = true) }
    return Paged(
        items = items,
        loading = loading,
        error = error,
        hasMore = page in 1 until total,
        loadMore = { load(page + 1, replace = false) },
        refresh = { generation++ },
    )
}

/** Footer for a paged list: load more, retry, or nothing. */
@Composable
fun PagedFooter(paged: Paged<*>, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
        when {
            paged.error != null && paged.items.isNotEmpty() -> PpButton("Coba Lagi", paged.loadMore, variant = PpButtonVariant.Soft, small = true)
            paged.loading && paged.items.isNotEmpty() -> PpSkeleton(Modifier.fillMaxWidth().height(56.dp))
            paged.hasMore -> PpButton("Muat Lebih Banyak", paged.loadMore, variant = PpButtonVariant.Soft, small = true)
        }
    }
}

/* ---------------- Labels ---------------- */

fun levelLabel(level: String) = when (level.lowercase()) {
    "silver" -> "Silver"
    "gold" -> "Gold"
    else -> "Basic"
}

/** Next level and its monthly revenue threshold, or null at Gold. */
fun nextLevel(level: MerchantLevel): Pair<String, Double>? = when (level.current.lowercase()) {
    "basic" -> "Silver" to level.silverThreshold
    "silver" -> "Gold" to level.goldThreshold
    else -> null
}

fun saleStatus(status: String): Pair<String, BadgeTone> = when (status) {
    "paid" -> "Lunas" to BadgeTone.Green
    "pending" -> "Menunggu" to BadgeTone.Amber
    "expired" -> "Kedaluwarsa" to BadgeTone.Neutral
    "failed" -> "Gagal" to BadgeTone.Red
    "cancelled" -> "Dibatalkan" to BadgeTone.Neutral
    else -> status to BadgeTone.Neutral
}

fun classStatus(status: String): Pair<String, BadgeTone> = when (status) {
    "published" -> "Dipublikasikan" to BadgeTone.Green
    "archived" -> "Diarsipkan" to BadgeTone.Amber
    "draft" -> "Draft" to BadgeTone.Neutral
    else -> status to BadgeTone.Neutral
}

fun itemTypeLabel(type: String) = when (type) {
    "bootcamp" -> "Live Bootcamp"
    "kelas", "class" -> "Kelas Video"
    "digital" -> "Produk Digital"
    "bundle" -> "Bundling"
    else -> type
}

fun bytesLabel(bytes: Long): String = when {
    bytes >= 1_073_741_824L -> formatDecimal(bytes / 1_073_741_824.0) + " GB"
    bytes >= 1_048_576L -> formatDecimal(bytes / 1_048_576.0) + " MB"
    else -> formatDecimal(bytes / 1024.0) + " KB"
}

/** "+25% vs periode lalu" note for a period metric; null when the backend has no comparison. */
@Composable
fun ChangeNote(metric: PeriodMetric, onHero: Boolean = false) {
    val change = metric.changePercent ?: return
    val up = change >= 0
    val color = when {
        onHero -> Color.White.copy(alpha = 0.9f)
        up -> Pp.colors.success
        else -> Pp.colors.danger
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(if (up) Lucide.TrendingUp else Lucide.TrendingDown, null, tint = color, modifier = Modifier.size(14.dp))
        Text("${if (up) "+" else ""}${formatDecimal(change)}% vs periode lalu", style = Pp.type.xs, color = color)
    }
}

/** Amount hidden as dots until revealed (prototype "eye" toggle), animated as it changes. */
@Composable
fun MaskedAmount(amount: Double, visible: Boolean, style: TextStyle, color: Color) {
    AnimatedContent(visible, transitionSpec = { (fadeIn(tween(220)) + slideInVertically { it / 4 }) togetherWith fadeOut(tween(120)) }, label = "masked") { show ->
        Text(
            if (show) formatRupiah(amount) else "Rp •••••••",
            style = style,
            color = color,
            maxLines = 1,
            modifier = Modifier.semantics { contentDescription = if (show) formatRupiah(amount) else "Nominal disembunyikan" },
        )
    }
}

/** Website-only feature row: opens the matching merchant page on the web. */
@Composable
fun WebsiteRow(title: String, subtitle: String, path: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tone: BadgeTone = BadgeTone.Neutral) {
    val uri = LocalUriHandler.current
    PpListRow(
        title,
        subtitle = subtitle,
        icon = icon,
        tone = tone,
        onClick = { uri.openUri(WebConfig.url(path)) },
        trailing = { Icon(Lucide.ExternalLink, "Buka di website", tint = Pp.colors.text3, modifier = Modifier.size(18.dp)) },
    )
}

/* ---------------- Bar chart ---------------- */

/** Bars that grow in sequence (design B chart); the last bar is highlighted. Drawn on Canvas. */
@Composable
fun BarChart(values: List<Double>, description: String, modifier: Modifier = Modifier, height: androidx.compose.ui.unit.Dp = 120.dp) {
    val c = Pp.colors
    val max = values.maxOrNull()?.takeIf { it > 0 } ?: 1.0
    val progress = remember(values) { Animatable(0f) }
    LaunchedEffect(values) {
        delay(120)
        progress.animateTo(1f, tween(700))
    }
    Canvas(modifier.fillMaxWidth().height(height).semantics { contentDescription = description }) {
        if (values.isEmpty()) return@Canvas
        val gap = 4.dp.toPx()
        val barWidth = ((size.width - gap * (values.size - 1)) / values.size).coerceAtLeast(2f)
        values.forEachIndexed { i, v ->
            val start = i.toFloat() / values.size * 0.6f
            val local = ((progress.value - start) / 0.4f).coerceIn(0f, 1f)
            val h = (v / max).toFloat().coerceAtLeast(0.03f) * size.height * local
            val x = i * (barWidth + gap)
            drawRoundRect(
                color = if (i == values.lastIndex) c.primary else c.primary.copy(alpha = if (c.isDark) 0.35f else 0.25f),
                topLeft = Offset(x, size.height - h),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2.5f),
            )
        }
    }
}

/** Badge for a merchant level. */
@Composable
fun LevelBadge(level: String, onHero: Boolean = false) {
    PpBadge(levelLabel(level), if (onHero) BadgeTone.OnImage else when (level.lowercase()) {
        "gold" -> BadgeTone.Amber
        "silver" -> BadgeTone.Neutral
        else -> BadgeTone.Blue
    }, icon = Lucide.Award)
}
