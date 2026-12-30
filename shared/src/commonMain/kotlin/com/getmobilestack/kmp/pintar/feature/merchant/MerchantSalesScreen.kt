package com.getmobilestack.kmp.pintar.feature.merchant

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.FileDown
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.ReceiptText
import com.composables.icons.lucide.SearchX
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.WebConfig
import com.getmobilestack.kmp.pintar.dashboard.SaleRecord
import com.getmobilestack.kmp.pintar.dashboard.SaleStatuses
import com.getmobilestack.kmp.pintar.designsystem.FloatingNavSpace
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpBadge
import com.getmobilestack.kmp.pintar.designsystem.PpCard
import com.getmobilestack.kmp.pintar.designsystem.PpChip
import com.getmobilestack.kmp.pintar.designsystem.PpChipRow
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState
import com.getmobilestack.kmp.pintar.designsystem.PpIconButton
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpSearchBar
import com.getmobilestack.kmp.pintar.designsystem.PpSheet
import com.getmobilestack.kmp.pintar.designsystem.PpSkeleton
import com.getmobilestack.kmp.pintar.designsystem.PpTopBar
import com.getmobilestack.kmp.pintar.designsystem.formatDate
import com.getmobilestack.kmp.pintar.designsystem.formatRupiah
import com.getmobilestack.kmp.pintar.designsystem.staggerIn
import kotlinx.coroutines.delay

@Composable
fun MerchantSalesScreen() {
    val app = LocalApp.current
    val repos = rememberMerchantRepos()
    val token = app.session.token
    var query by rememberSaveable { mutableStateOf("") }
    var appliedQuery by rememberSaveable { mutableStateOf("") }
    var status by rememberSaveable { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<SaleRecord?>(null) }
    LaunchedEffect(query) {
        delay(400)
        appliedQuery = query.trim()
    }
    val sales = rememberPaged(token, appliedQuery, status, itemId = { it.id }) { page ->
        repos.insights.sales(token ?: error("signed out"), page, appliedQuery, status).let { it.data to it.meta.totalPages }
    }
    val uri = LocalUriHandler.current

    PpScreen {
        if (token == null) { SignInRequired(); return@PpScreen }
        Column {
            PpTopBar("Penjualan", actions = {
                PpIconButton(Lucide.FileDown, "Ekspor CSV di website", { uri.openUri(WebConfig.url("merchant/sales")) })
            })
            LazyColumn(contentPadding = PaddingValues(bottom = FloatingNavSpace + 16.dp)) {
                item(key = "search") {
                    PpSearchBar("Cari pembeli atau produk", Modifier.padding(horizontal = 16.dp), value = query, onValueChange = { query = it.take(100) })
                    PpChipRow(Modifier.padding(top = 12.dp, bottom = 4.dp)) {
                        PpChip("Semua", status == null, { status = null })
                        SaleStatuses.forEach { s -> PpChip(saleStatus(s).first, status == s, { status = s }) }
                    }
                }
                when {
                    sales.initialLoading -> items(4) { PpSkeleton(Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().height(84.dp), RoundedCornerShape(22.dp)) }
                    sales.items.isEmpty() -> item(key = "empty") {
                        when {
                            sales.error != null -> PpEmptyState(Lucide.ReceiptText, "Gagal memuat penjualan", subtitle = sales.error, actionLabel = "Coba Lagi", onAction = sales.refresh)
                            appliedQuery.isNotEmpty() || status != null -> PpEmptyState(Lucide.SearchX, "Tidak ada hasil", subtitle = "Coba kata kunci atau status lain.")
                            else -> PpEmptyState(Lucide.ReceiptText, "Belum ada penjualan", subtitle = "Penjualan kelas, bootcamp, dan produk digitalmu akan tampil di sini.")
                        }
                    }
                    else -> {
                        itemsIndexed(sales.items, key = { _, s -> s.id }) { index, sale ->
                            SaleCard(sale, Modifier.padding(horizontal = 16.dp, vertical = 5.dp).staggerIn(index)) { selected = sale }
                        }
                        item(key = "footer") { PagedFooter(sales) }
                    }
                }
            }
        }
    }
    selected?.let { sale -> SaleSheet(sale) { selected = null } }
}

@Composable
private fun SaleCard(sale: SaleRecord, modifier: Modifier, onClick: () -> Unit) {
    val (label, tone) = saleStatus(sale.status)
    PpCard(modifier.fillMaxWidth(), onClick = onClick, onClickLabel = "Detail penjualan ${sale.itemTitle}") {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${itemTypeLabel(sale.type)} · ${formatDate(sale.orderedAt)}", style = Pp.type.xs, color = Pp.colors.text2, modifier = Modifier.weight(1f), maxLines = 1)
                PpBadge(label, tone)
            }
            Text(sale.itemTitle, style = Pp.type.bodyStrong, color = Pp.colors.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(sale.buyerName, style = Pp.type.sm, color = Pp.colors.text2, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(formatRupiah(sale.netAmount), style = Pp.type.bodyStrong, color = Pp.colors.primary)
            }
        }
    }
}

@Composable
private fun SaleSheet(sale: SaleRecord, onDismiss: () -> Unit) {
    val (label, tone) = saleStatus(sale.status)
    PpSheet(onDismiss, title = "Detail Penjualan") {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PpBadge(label, tone)
            Text(itemTypeLabel(sale.type), style = Pp.type.sm, color = Pp.colors.text2)
        }
        Text(sale.itemTitle, style = Pp.type.h3, color = Pp.colors.text)
        PpCard(Modifier.fillMaxWidth(), color = Pp.colors.surface2) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SaleLine("Pembeli", sale.buyerName)
                SaleLine("Tanggal", formatDate(sale.orderedAt, withTime = true))
                sale.orderId.takeIf { it.isNotBlank() }?.let { SaleLine("No. pesanan", it.take(8).uppercase()) }
                sale.paymentMethodLabel?.let { SaleLine("Metode", it) }
                sale.couponCode?.let { SaleLine("Kode diskon", it) }
            }
        }
        PpCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SaleLine("Harga", formatRupiah(sale.amount))
                SaleLine(
                    "Biaya platform" + when (sale.platformFeePaidBy) { "buyer" -> " (dibayar pembeli)"; "merchant" -> " (dibayar kamu)"; else -> "" },
                    if (sale.platformFee > 0) "-" + formatRupiah(sale.platformFee) else formatRupiah(0.0),
                )
                SaleLine("Pendapatan bersih", formatRupiah(sale.netAmount), strong = true)
            }
        }
    }
}

@Composable
private fun SaleLine(label: String, value: String, strong: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, style = Pp.type.sm, color = Pp.colors.text2, modifier = Modifier.weight(1f))
        Text(value, style = if (strong) Pp.type.bodyStrong else Pp.type.sm, color = if (strong) Pp.colors.primary else Pp.colors.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
