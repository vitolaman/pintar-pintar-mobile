package com.getmobilestack.kmp.pintar.feature.merchant

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ArrowUpRight
import com.composables.icons.lucide.BookOpen
import com.composables.icons.lucide.Eye
import com.composables.icons.lucide.EyeOff
import com.composables.icons.lucide.HardDrive
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Menu
import com.composables.icons.lucide.MessageSquare
import com.composables.icons.lucide.Package
import com.composables.icons.lucide.ReceiptText
import com.composables.icons.lucide.ShoppingBag
import com.composables.icons.lucide.Star
import com.composables.icons.lucide.Store
import com.composables.icons.lucide.TrendingUp
import com.composables.icons.lucide.UserPlus
import com.composables.icons.lucide.Users
import com.composables.icons.lucide.Video
import com.getmobilestack.kmp.pintar.app.Load
import com.getmobilestack.kmp.pintar.app.LoadContent
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.MerchantClassEditRoute
import com.getmobilestack.kmp.pintar.app.MerchantMoreRoute
import com.getmobilestack.kmp.pintar.app.MerchantProductsRoute
import com.getmobilestack.kmp.pintar.app.MerchantSalesRoute
import com.getmobilestack.kmp.pintar.app.MerchantStoreRoute
import com.getmobilestack.kmp.pintar.app.rememberLoad
import com.getmobilestack.kmp.pintar.dashboard.DashboardPeriods
import com.getmobilestack.kmp.pintar.dashboard.MerchantActivity
import com.getmobilestack.kmp.pintar.dashboard.MerchantOverview
import com.getmobilestack.kmp.pintar.dashboard.MerchantWallet
import com.getmobilestack.kmp.pintar.designsystem.BadgeTone
import com.getmobilestack.kmp.pintar.designsystem.FloatingNavSpace
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpAvatar
import com.getmobilestack.kmp.pintar.designsystem.PpBadge
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.designsystem.PpButtonVariant
import com.getmobilestack.kmp.pintar.designsystem.PpCard
import com.getmobilestack.kmp.pintar.designsystem.PpChip
import com.getmobilestack.kmp.pintar.designsystem.PpChipRow
import com.getmobilestack.kmp.pintar.designsystem.PpDivider
import com.getmobilestack.kmp.pintar.designsystem.PpGroup
import com.getmobilestack.kmp.pintar.designsystem.PpHero
import com.getmobilestack.kmp.pintar.designsystem.PpIconButton
import com.getmobilestack.kmp.pintar.designsystem.PpListRow
import com.getmobilestack.kmp.pintar.designsystem.PpProgress
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpSectionHeader
import com.getmobilestack.kmp.pintar.designsystem.PpSkeleton
import com.getmobilestack.kmp.pintar.designsystem.PpText
import com.getmobilestack.kmp.pintar.designsystem.formatDate
import com.getmobilestack.kmp.pintar.designsystem.formatDecimal
import com.getmobilestack.kmp.pintar.designsystem.formatRupiah
import com.getmobilestack.kmp.pintar.designsystem.pressable
import com.getmobilestack.kmp.pintar.designsystem.staggerIn
import com.getmobilestack.kmp.pintar.designsystem.toneColors
import com.getmobilestack.kmp.pintar.feature.account.NotificationBellButton

private val periodLabels = mapOf(7 to "7 Hari", 30 to "30 Hari", 90 to "90 Hari", 365 to "1 Tahun")

@Composable
fun MerchantDashboardScreen() {
    val app = LocalApp.current
    val repos = rememberMerchantRepos()
    val token = app.session.token
    val profile by app.session.profile.collectAsState()
    var period by rememberSaveable { mutableIntStateOf(30) }
    var visible by rememberSaveable { mutableStateOf(false) }
    var withdrawing by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    val store = rememberLoad(token) { repos.wallet.store(token ?: error("signed out")) }
    val overview = rememberLoad(token, period, refresh) { repos.insights.overview(token ?: error("signed out"), period) }
    val wallet = rememberLoad(token, refresh) { repos.wallet.wallet(token ?: error("signed out")) }

    PpScreen(lightStatusIcons = true) {
        if (token == null) { SignInRequired(); return@PpScreen }
        val storeName = (store.state as? Load.Ready)?.value?.storeName ?: profile?.name.orEmpty()
        val storeId = (store.state as? Load.Ready)?.value?.id
        val ready = (overview.state as? Load.Ready)?.value
        LazyColumn(contentPadding = PaddingValues(bottom = FloatingNavSpace + 16.dp)) {
            item(key = "hero") {
                PpHero {
                    Row(
                        Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).height(64.dp).padding(start = 16.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        PpAvatar(storeName.ifBlank { "Toko" }, size = 40.dp)
                        Column(Modifier.weight(1f)) {
                            Text("Dashboard Merchant", style = Pp.type.xs, color = Color.White.copy(alpha = 0.8f))
                            Text(storeName.ifBlank { "Tokomu" }, style = Pp.type.title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        ready?.let { LevelBadge(it.level.current, onHero = true) }
                        NotificationBellButton(onHero = true)
                        if (storeId != null) PpIconButton(Lucide.Store, "Lihat toko publik", { app.nav.open(MerchantStoreRoute(storeId)) }, glass = true)
                    }
                    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp)) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Sisa Saldo", style = Pp.type.sm, color = Color.White.copy(alpha = 0.85f))
                                if (ready == null) PpSkeleton(Modifier.size(180.dp, 36.dp))
                                else MaskedAmount(ready.balance, visible, Pp.type.display.copy(fontSize = Pp.type.display.fontSize * 1.1f), Color.White)
                            }
                            PpIconButton(if (visible) Lucide.EyeOff else Lucide.Eye, if (visible) "Sembunyikan nominal" else "Tampilkan nominal", { visible = !visible }, glass = true)
                        }
                        Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.14f)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Pendapatan ${periodLabels[period]}", style = Pp.type.xs, color = Color.White.copy(alpha = 0.85f), maxLines = 1)
                                if (ready == null) PpSkeleton(Modifier.size(90.dp, 18.dp)) else MaskedAmount(ready.revenue.current, visible, Pp.type.bodyStrong, Color.White)
                            }
                            PpButton(
                                "Tarik Saldo", { withdrawing = true }, Modifier.weight(1f),
                                variant = PpButtonVariant.OnHero, icon = Lucide.ArrowUpRight, enabled = wallet.state is Load.Ready,
                            )
                        }
                    }
                }
            }
            item(key = "period") {
                PpChipRow(Modifier.padding(top = 14.dp)) {
                    DashboardPeriods.forEach { days -> PpChip(periodLabels.getValue(days), period == days, { period = days }) }
                }
            }
            item(key = "quick") {
                QuickActions(Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp), storeId)
            }
            item(key = "body") {
                LoadContent(overview, loading = { DashboardSkeleton() }) { data -> DashboardBody(data, period) }
            }
        }
    }
    val readyWallet: MerchantWallet? = (wallet.state as? Load.Ready)?.value
    if (withdrawing && readyWallet != null) WithdrawSheet(readyWallet, onDismiss = { withdrawing = false }, onDone = { withdrawing = false; refresh++ })
}

private data class QuickAction(val label: String, val icon: ImageVector, val tone: BadgeTone, val onClick: () -> Unit)

@Composable
private fun QuickActions(modifier: Modifier, storeId: String?) {
    val app = LocalApp.current
    val actions = listOf(
        QuickAction("Kelas Baru", Lucide.Video, BadgeTone.Blue) { app.nav.open(MerchantClassEditRoute()) },
        QuickAction("Produk", Lucide.Package, BadgeTone.Purple) { app.nav.switchTab(MerchantProductsRoute) },
        QuickAction("Penjualan", Lucide.ReceiptText, BadgeTone.Green) { app.nav.switchTab(MerchantSalesRoute) },
        if (storeId != null) QuickAction("Toko Publik", Lucide.Store, BadgeTone.Amber) { app.nav.open(MerchantStoreRoute(storeId)) }
        else QuickAction("Lainnya", Lucide.Menu, BadgeTone.Amber) { app.nav.switchTab(MerchantMoreRoute) },
    )
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        actions.forEachIndexed { i, a ->
            Column(
                Modifier.weight(1f).staggerIn(i).pressable(a.onClick, label = a.label),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val (bg, fg) = toneColors(a.tone)
                Box(Modifier.size(54.dp).clip(RoundedCornerShape(18.dp)).background(bg), contentAlignment = Alignment.Center) { Icon(a.icon, null, tint = fg, modifier = Modifier.size(22.dp)) }
                Text(a.label, style = Pp.type.xsStrong, color = Pp.colors.text, maxLines = 1)
            }
        }
    }
}

@Composable
private fun DashboardBody(data: MerchantOverview, period: Int) {
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("Total Siswa", data.students.current.toInt().toString(), Lucide.Users, BadgeTone.Blue, Modifier.weight(1f).staggerIn(0)) { ChangeNote(data.students) }
            MetricCard("Transaksi", data.transactions.current.toInt().toString(), Lucide.ShoppingBag, BadgeTone.Green, Modifier.weight(1f).staggerIn(1)) { ChangeNote(data.transactions) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("Kelas & Produk", data.catalogTotal.toString(), Lucide.BookOpen, BadgeTone.Purple, Modifier.weight(1f).staggerIn(2)) {
                Text(if (data.catalogNewInPeriod > 0) "+${data.catalogNewInPeriod} baru periode ini" else "Tidak ada yang baru", style = Pp.type.xs, color = Pp.colors.text2)
            }
            MetricCard("Rating", data.ratingAverage?.let(::formatDecimal) ?: "–", Lucide.Star, BadgeTone.Amber, Modifier.weight(1f).staggerIn(3)) {
                Text(if (data.reviewCount > 0) "dari ${data.reviewCount} ulasan" else "Belum ada ulasan", style = Pp.type.xs, color = Pp.colors.text2)
            }
        }
        PpCard(Modifier.fillMaxWidth().staggerIn(4)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        PpText("Transaksi & Revenue", Pp.type.h3, heading = true)
                        Text("${periodLabels[period]} terakhir", style = Pp.type.xs, color = Pp.colors.text2)
                    }
                    PpBadge(formatRupiah(data.revenue.current), BadgeTone.Blue)
                }
                val values = chartValues(data, period)
                BarChart(values.map { it.second }, "Grafik pendapatan ${periodLabels[period]}: total ${formatRupiah(data.revenue.current)}")
                if (values.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth()) {
                        Text(values.first().first, style = Pp.type.xs, color = Pp.colors.text3, modifier = Modifier.weight(1f))
                        Text(values.last().first, style = Pp.type.xs, color = Pp.colors.text3)
                    }
                }
                ChangeNote(data.revenue)
            }
        }
        LevelCard(data, Modifier.staggerIn(5))
        data.latestReview?.let { review ->
            PpCard(Modifier.fillMaxWidth().staggerIn(6)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PpText("Ulasan Terbaru", Pp.type.h3, heading = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                        PpAvatar(review.reviewerName, size = 36.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row {
                                Text(review.reviewerName, style = Pp.type.smStrong, color = Pp.colors.text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("★".repeat(review.rating.coerceIn(0, 5)), style = Pp.type.sm, color = Pp.colors.star)
                            }
                            Text(review.itemTitle, style = Pp.type.xs, color = Pp.colors.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            review.comment?.takeIf { it.isNotBlank() }?.let { Text(it, style = Pp.type.sm, color = Pp.colors.text, maxLines = 3, overflow = TextOverflow.Ellipsis) }
                        }
                    }
                }
            }
        }
        if (data.activities.isNotEmpty()) {
            PpSectionHeader("Aktivitas Terbaru", Modifier.padding(start = 0.dp))
            PpGroup {
                data.activities.forEachIndexed { i, activity ->
                    if (i > 0) PpDivider()
                    ActivityRow(activity)
                }
            }
        }
    }
}

/** Revenue per day for short periods; monthly sums for the year view, so bars stay readable on a phone. */
private fun chartValues(data: MerchantOverview, period: Int): List<Pair<String, Double>> {
    if (period <= 30) return data.chart.map { formatDate(it.date).substringBeforeLast(' ') to it.revenue }
    val bucket = if (period == 365) 30 else 7
    return data.chart.chunked(bucket).map { chunk -> formatDate(chunk.first().date).substringBeforeLast(' ') to chunk.sumOf { it.revenue } }
}

@Composable
private fun MetricCard(label: String, value: String, icon: ImageVector, tone: BadgeTone, modifier: Modifier, note: @Composable () -> Unit) {
    PpCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, null, tint = toneColors(tone).second, modifier = Modifier.size(22.dp))
            Text(value, style = Pp.type.h2, color = Pp.colors.text, maxLines = 1)
            Text(label, style = Pp.type.sm, color = Pp.colors.text2)
            note()
        }
    }
}

@Composable
private fun LevelCard(data: MerchantOverview, modifier: Modifier) {
    val level = data.level
    val next = nextLevel(level)
    PpCard(modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("LEVEL MERCHANT", style = Pp.type.xsStrong, color = Pp.colors.text2)
                    PpText(levelLabel(level.current), Pp.type.h2, heading = true)
                }
                next?.let { PpBadge("Menuju ${it.first}", BadgeTone.Purple, icon = Lucide.TrendingUp) }
            }
            if (next != null && next.second > 0) {
                PpProgress((level.currentMonthRevenue / next.second).toFloat())
                val short = (next.second - level.currentMonthRevenue).coerceAtLeast(0.0)
                Text(
                    "Pendapatan bulan ini ${formatRupiah(level.currentMonthRevenue)}. Kurang ${formatRupiah(short)} lagi menuju ${next.first}.",
                    style = Pp.type.sm, color = Pp.colors.text2,
                )
            } else {
                Text("Kamu sudah di level tertinggi.", style = Pp.type.sm, color = Pp.colors.text2)
            }
            if (level.storageQuotaBytes > 0) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Lucide.HardDrive, null, tint = Pp.colors.text2, modifier = Modifier.size(16.dp))
                    Text("Penyimpanan ${bytesLabel(level.storageUsedBytes)} dari ${bytesLabel(level.storageQuotaBytes)}", style = Pp.type.xs, color = Pp.colors.text2, modifier = Modifier.weight(1f))
                }
                PpProgress((level.storageUsedBytes.toDouble() / level.storageQuotaBytes).toFloat(), height = 6.dp)
            }
        }
    }
}

@Composable
private fun ActivityRow(activity: MerchantActivity) {
    val (icon, tone, verb) = when (activity.type) {
        "enrollment" -> Triple(Lucide.UserPlus, BadgeTone.Blue, "bergabung di")
        "review" -> Triple(Lucide.MessageSquare, BadgeTone.Amber, "mengulas")
        else -> Triple(Lucide.ShoppingBag, BadgeTone.Green, "membeli")
    }
    PpListRow(
        "${activity.actorName} $verb",
        subtitle = activity.itemTitle + (activity.rating?.let { " · ★ $it" } ?: ""),
        icon = icon,
        tone = tone,
        trailing = { Text(formatDate(activity.occurredAt).substringBeforeLast(' '), style = Pp.type.xs, color = Pp.colors.text3) },
    )
}

@Composable
private fun DashboardSkeleton() {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { repeat(2) { PpSkeleton(Modifier.weight(1f).height(120.dp), RoundedCornerShape(22.dp)) } }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { repeat(2) { PpSkeleton(Modifier.weight(1f).height(120.dp), RoundedCornerShape(22.dp)) } }
        PpSkeleton(Modifier.fillMaxWidth().height(200.dp), RoundedCornerShape(22.dp))
    }
}
