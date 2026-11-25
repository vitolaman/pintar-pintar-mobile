package com.getmobilestack.kmp.pintar.feature.merchant

import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.getmobilestack.kmp.pintar.app.userMessage
import com.getmobilestack.kmp.pintar.designsystem.PpSwitchRow
import com.getmobilestack.kmp.pintar.dashboard.MerchantStore
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ArrowLeftRight
import com.composables.icons.lucide.Award
import com.composables.icons.lucide.Briefcase
import com.composables.icons.lucide.ChartColumn
import com.composables.icons.lucide.GraduationCap
import com.composables.icons.lucide.Layers
import com.composables.icons.lucide.LogOut
import com.composables.icons.lucide.Crown
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Settings
import com.composables.icons.lucide.Store
import com.composables.icons.lucide.TicketPercent
import com.composables.icons.lucide.Users
import com.getmobilestack.kmp.pintar.app.HomeRoute
import com.getmobilestack.kmp.pintar.app.Load
import com.getmobilestack.kmp.pintar.app.LoadContent
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.MentorHomeRoute
import com.getmobilestack.kmp.pintar.app.MerchantAnalyticsRoute
import com.getmobilestack.kmp.pintar.app.MerchantCustomersRoute
import com.getmobilestack.kmp.pintar.app.MerchantStoreRoute
import com.getmobilestack.kmp.pintar.app.ProSubscriptionRoute
import com.getmobilestack.kmp.pintar.app.Workspace
import com.getmobilestack.kmp.pintar.app.rememberLoad
import com.getmobilestack.kmp.pintar.dashboard.AnalyticsMetric
import com.getmobilestack.kmp.pintar.designsystem.BadgeTone
import com.getmobilestack.kmp.pintar.designsystem.FloatingNavSpace
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpAvatar
import com.getmobilestack.kmp.pintar.designsystem.PpBadge
import com.getmobilestack.kmp.pintar.designsystem.PpCard
import com.getmobilestack.kmp.pintar.designsystem.PpDivider
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState
import com.getmobilestack.kmp.pintar.designsystem.PpGroup
import com.getmobilestack.kmp.pintar.designsystem.PpListRow
import com.getmobilestack.kmp.pintar.designsystem.PpProgress
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpSectionHeader
import com.getmobilestack.kmp.pintar.designsystem.PpSkeleton
import com.getmobilestack.kmp.pintar.designsystem.PpTabs
import com.getmobilestack.kmp.pintar.designsystem.PpText
import com.getmobilestack.kmp.pintar.designsystem.PpTopBar
import com.getmobilestack.kmp.pintar.designsystem.formatDate
import com.getmobilestack.kmp.pintar.designsystem.formatDecimal
import com.getmobilestack.kmp.pintar.designsystem.formatRupiah
import com.getmobilestack.kmp.pintar.designsystem.staggerIn

/** "Lainnya" tab: secondary merchant pages, website-only tools and workspace switching. */
@Composable
fun MerchantMoreScreen() {
    val app = LocalApp.current
    val repos = rememberMerchantRepos()
    val profile by app.session.profile.collectAsState()
    val store = rememberLoad(app.session.token) { app.session.token?.let { repos.wallet.store(it) } }
    PpScreen {
        Column {
            PpTopBar("Lainnya")
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = FloatingNavSpace + 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                val s = (store.state as? Load.Ready)?.value
                PpCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        PpAvatar(s?.storeName ?: profile?.name ?: "Toko", size = 52.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(s?.storeName ?: "Tokomu", style = Pp.type.title, color = Pp.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                s?.let { LevelBadge(it.level.current) }
                                if (s?.isPro == true) PpBadge("Pro", BadgeTone.Purple)
                            }
                        }
                    }
                }
                PpGroup {
                    PpListRow("Pelanggan", subtitle = "Pembeli dan progres belajarnya", icon = Lucide.Users, onClick = { app.nav.open(MerchantCustomersRoute) })
                    PpDivider()
                    PpListRow("Analitik", subtitle = "Konversi, retensi, dan pendapatan bulanan", icon = Lucide.ChartColumn, tone = BadgeTone.Purple, onClick = { app.nav.open(MerchantAnalyticsRoute) })
                    // As on the web, Pro is bought here only to renew; other merchants request Pro from the website.
                    if (s?.isPro == true) {
                        PpDivider()
                        PpListRow("Langganan Pro", subtitle = "Status dan perpanjangan Pro", icon = Lucide.Crown, tone = BadgeTone.Purple, onClick = { app.nav.open(ProSubscriptionRoute) })
                    }
                    s?.id?.let { id ->
                        PpDivider()
                        PpListRow("Lihat Toko Publik", subtitle = "Halaman toko seperti dilihat pembeli", icon = Lucide.Store, tone = BadgeTone.Amber, onClick = { app.nav.open(MerchantStoreRoute(id)) })
                    }
                }
                s?.let { PlatformFeeCard(it) { saved -> store.update { _ -> saved } } }
                PpSectionHeader("Kelola di website", Modifier.padding(start = 0.dp))
                PpGroup {
                    WebsiteRow("Diskon & Voucher", "Kode diskon dan voucher toko", "merchant/discount-voucher", Lucide.TicketPercent, BadgeTone.Green)
                    PpDivider()
                    WebsiteRow("Bundling", "Paket kelas dan produk digital", "merchant/bundling", Lucide.Layers, BadgeTone.Purple)
                    PpDivider()
                    WebsiteRow("Lowongan Mentor", "Buka lowongan dan kelola pelamar", "merchant/job-posting", Lucide.Briefcase, BadgeTone.Blue)
                    PpDivider()
                    WebsiteRow("Pengaturan Toko", "Profil toko, rekening, notifikasi, level & Pro", "merchant/settings", Lucide.Settings)
                }
                PpGroup {
                    PpListRow("Kembali ke Mode Siswa", subtitle = "Beranda, kelas, dan portal belajar", icon = Lucide.GraduationCap, tone = BadgeTone.Blue, onClick = {
                        app.session.switchWorkspace(Workspace.Learner)
                        app.nav.resetTo(HomeRoute)
                    })
                    if (profile?.isMentor == true) {
                        PpDivider()
                        PpListRow("Mode Mentor", subtitle = "Kelas yang kamu ajar", icon = Lucide.ArrowLeftRight, tone = BadgeTone.Purple, onClick = {
                            if (app.session.switchWorkspace(Workspace.Mentor)) app.nav.resetTo(MentorHomeRoute)
                        })
                    }
                    PpDivider()
                    PpListRow("Keluar", icon = Lucide.LogOut, tone = BadgeTone.Red, showChevron = false, onClick = {
                        app.session.signOut()
                        app.nav.resetTo(HomeRoute)
                    })
                }
            }
        }
    }
}

/** "Fee Platform" setting of the web's store settings: charge the platform fee to buyers or absorb it. */
@Composable
private fun PlatformFeeCard(store: MerchantStore, onSaved: (MerchantStore) -> Unit) {
    val app = LocalApp.current
    val repos = rememberMerchantRepos()
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    val saved = store.platformFeePaidBy
    PpCard(Modifier.fillMaxWidth(), padding = PaddingValues(vertical = 6.dp)) {
        Column {
            PpSwitchRow(
                "Bebankan fee platform ke pelanggan",
                checked = saved == "buyer",
                onCheckedChange = { chargeBuyer ->
                    val token = app.requireToken() ?: return@PpSwitchRow
                    saving = true
                    scope.launch {
                        runCatching { repos.wallet.setPlatformFeePayer(token, if (chargeBuyer) "buyer" else "merchant") }
                            .onSuccess {
                                onSaved(it)
                                app.message(if (it.platformFeePaidBy == "buyer") "Fee platform ditambahkan ke total pembayaran pelanggan untuk checkout baru." else "Fee platform dipotong dari pendapatanmu untuk checkout baru.")
                            }
                            .onFailure { app.message(userMessage(it)) }
                        saving = false
                    }
                },
                subtitle = "Fee Platform",
                enabled = saved != null && !saving,
            )
            Text(
                "Membebankan fee platform ke pelanggan dapat mempengaruhi pelanggan menyelesaikan checkout, harap dipertimbangkan dengan matang.",
                Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                style = Pp.type.xs,
                color = Pp.colors.text2,
            )
        }
    }
}

@Composable
fun MerchantCustomersScreen() {
    val app = LocalApp.current
    val repos = rememberMerchantRepos()
    val token = app.session.token
    val customers = rememberPaged(token, "customers") { page -> repos.insights.customers(token ?: error("signed out"), page).let { it.data to it.meta.totalPages } }
    PpScreen {
        Column {
            PpTopBar("Pelanggan", onBack = app.nav::back)
            if (token == null) { SignInRequired(); return@Column }
            LazyColumn(contentPadding = PaddingValues(bottom = 32.dp)) {
                when {
                    customers.initialLoading -> items(5) { PpSkeleton(Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().height(80.dp), RoundedCornerShape(22.dp)) }
                    customers.items.isEmpty() -> item {
                        if (customers.error != null) PpEmptyState(Lucide.Users, "Gagal memuat pelanggan", subtitle = customers.error, actionLabel = "Coba Lagi", onAction = customers.refresh)
                        else PpEmptyState(Lucide.Users, "Belum ada pelanggan", subtitle = "Pembeli kelas dan produkmu akan tampil di sini.")
                    }
                    else -> {
                        itemsIndexed(customers.items, key = { _, c -> c.id }) { index, customer ->
                            PpCard(Modifier.padding(horizontal = 16.dp, vertical = 5.dp).fillMaxWidth().staggerIn(index)) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        PpAvatar(customer.name, size = 40.dp)
                                        Column(Modifier.weight(1f)) {
                                            Text(customer.name, style = Pp.type.bodyStrong, color = Pp.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("Sejak ${formatDate(customer.joinedAt)}", style = Pp.type.xs, color = Pp.colors.text2)
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(formatRupiah(customer.totalSpent), style = Pp.type.bodyStrong, color = Pp.colors.primary)
                                            Text("${customer.classesEnrolled} kelas", style = Pp.type.xs, color = Pp.colors.text2)
                                        }
                                    }
                                    if (customer.classesEnrolled > 0) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            PpProgress((customer.completionRate / 100).toFloat(), Modifier.weight(1f), height = 6.dp)
                                            Text("${customer.completionRate.toInt()}% selesai", style = Pp.type.xs, color = Pp.colors.text2)
                                        }
                                    }
                                }
                            }
                        }
                        item { PagedFooter(customers) }
                    }
                }
            }
        }
    }
}

private val summaryPeriods = listOf("today" to "Hari Ini", "month" to "Bulan Ini", "year" to "Tahun Ini")
private val monthShort = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")

@Composable
fun MerchantAnalyticsScreen() {
    val app = LocalApp.current
    val repos = rememberMerchantRepos()
    val token = app.session.token
    var period by rememberSaveable { mutableIntStateOf(1) }
    val summary = rememberLoad(token, period) { app.graph.dashboard.merchantAnalytics(token ?: error("signed out"), summaryPeriods[period].first) }
    val daily = rememberLoad(token) { repos.insights.dailySales(token ?: error("signed out")) }
    val monthly = rememberLoad(token) { repos.insights.monthlyRevenue(token ?: error("signed out")) }
    PpScreen {
        Column {
            PpTopBar("Analitik", onBack = app.nav::back)
            if (token == null) { SignInRequired(); return@Column }
            Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                PpTabs(summaryPeriods.map { it.second }, period, { period = it })
                LoadContent(summary, loading = { PpSkeleton(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(110.dp), RoundedCornerShape(22.dp)) }) { s ->
                    Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SummaryCard("Konversi", s.conversionRate, percent = true, Modifier.weight(1f).staggerIn(0))
                        SummaryCard("Retensi", s.retentionRate, percent = true, Modifier.weight(1f).staggerIn(1))
                        SummaryCard("Rata-rata Order", s.averageOrderValue, percent = false, Modifier.weight(1f).staggerIn(2))
                    }
                }
                PpCard(Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        PpText("Penjualan Harian", Pp.type.h3, heading = true)
                        LoadContent(daily, loading = { PpSkeleton(Modifier.fillMaxWidth().height(120.dp)) }) { d ->
                            val total = d.days.sumOf { it.revenue }
                            Text("${d.month} · ${d.days.sumOf { it.transactions }} transaksi · ${formatRupiah(total)}", style = Pp.type.xs, color = Pp.colors.text2)
                            BarChart(d.days.map { it.revenue }, "Pendapatan harian ${d.month}, total ${formatRupiah(total)}")
                        }
                    }
                }
                PpCard(Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        PpText("Pendapatan Bulanan", Pp.type.h3, heading = true)
                        LoadContent(monthly, loading = { PpSkeleton(Modifier.fillMaxWidth().height(120.dp)) }) { m ->
                            val total = m.months.sumOf { it.total }
                            Text("Tahun ${m.year} · ${formatRupiah(total)}", style = Pp.type.xs, color = Pp.colors.text2)
                            BarChart(m.months.sortedBy { it.month }.map { it.total }, "Pendapatan bulanan ${m.year}, total ${formatRupiah(total)}")
                            Row(Modifier.fillMaxWidth()) {
                                Text(monthShort.first(), style = Pp.type.xs, color = Pp.colors.text3, modifier = Modifier.weight(1f))
                                Text(monthShort.last(), style = Pp.type.xs, color = Pp.colors.text3)
                            }
                        }
                    }
                }
                Column(Modifier.padding(horizontal = 16.dp)) {
                    PpCard(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
                        WebsiteRow("Pertumbuhan siswa", "Grafik lengkap di website", "merchant/analytics", Lucide.Award, BadgeTone.Purple)
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(label: String, metric: AnalyticsMetric, percent: Boolean, modifier: Modifier) {
    PpCard(modifier, padding = PaddingValues(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = Pp.type.xs, color = Pp.colors.text2, maxLines = 1)
            val value = metric.value
            Text(
                when {
                    value == null -> "–"
                    percent -> formatDecimal(value) + "%"
                    else -> formatRupiah(value)
                },
                style = Pp.type.bodyStrong, color = Pp.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            metric.changePercent?.let { change ->
                Text("${if (change >= 0) "+" else ""}${formatDecimal(change)}%", style = Pp.type.xs, color = if (change >= 0) Pp.colors.success else Pp.colors.danger)
            }
        }
    }
}
