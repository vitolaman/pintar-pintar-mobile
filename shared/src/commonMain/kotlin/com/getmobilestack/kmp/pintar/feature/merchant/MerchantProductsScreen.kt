package com.getmobilestack.kmp.pintar.feature.merchant

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.BookOpen
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.Layers
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Package
import com.composables.icons.lucide.Plus
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.MerchantClassEditRoute
import com.getmobilestack.kmp.pintar.app.MerchantClassRoute
import com.getmobilestack.kmp.pintar.app.WebConfig
import com.getmobilestack.kmp.pintar.dashboard.MerchantClass
import com.getmobilestack.kmp.pintar.dashboard.MerchantDigitalProduct
import com.getmobilestack.kmp.pintar.designsystem.BadgeTone
import com.getmobilestack.kmp.pintar.designsystem.FloatingNavSpace
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpBadge
import com.getmobilestack.kmp.pintar.designsystem.PpCard
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState
import com.getmobilestack.kmp.pintar.designsystem.PpIconButton
import com.getmobilestack.kmp.pintar.designsystem.PpRating
import com.getmobilestack.kmp.pintar.designsystem.PpRemoteImage
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpSkeleton
import com.getmobilestack.kmp.pintar.designsystem.PpTabs
import com.getmobilestack.kmp.pintar.designsystem.PpTopBar
import com.getmobilestack.kmp.pintar.designsystem.staggerIn

@Composable
fun MerchantProductsScreen() {
    val app = LocalApp.current
    val repos = rememberMerchantRepos()
    val token = app.session.token
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val uri = LocalUriHandler.current
    val classes = rememberPaged(token, "classes", itemId = { it.id }) { page -> repos.catalog.classes(token ?: error("signed out"), page).let { it.data to it.meta.totalPages } }
    val products = rememberPaged(token, "digital", itemId = { it.id }) { page -> repos.catalog.digitalProducts(token ?: error("signed out"), page).let { it.data to it.meta.totalPages } }

    PpScreen {
        if (token == null) { SignInRequired(); return@PpScreen }
        Column {
            PpTopBar("Produk", actions = {
                PpIconButton(
                    Lucide.Plus,
                    if (tab == 0) "Buat kelas baru" else "Tambah produk digital di website",
                    { if (tab == 0) app.nav.open(MerchantClassEditRoute()) else uri.openUri(WebConfig.url("merchant/digital")) },
                )
            })
            PpTabs(listOf("Kelas", "Produk Digital", "Bundling"), tab, { tab = it })
            Spacer(Modifier.height(8.dp))
            when (tab) {
                0 -> ProductList(
                    classes,
                    emptyTitle = "Belum ada kelas",
                    emptyText = "Buat kelas video atau live bootcamp pertamamu.",
                    emptyAction = "Buat Kelas" to { app.nav.open(MerchantClassEditRoute()) },
                ) { index, item -> MerchantClassRow(item, Modifier.staggerIn(index)) { app.nav.open(MerchantClassRoute(item.id)) } }
                1 -> ProductList(
                    products,
                    emptyTitle = "Belum ada produk digital",
                    emptyText = "Unggah template, e-book, atau file proyek melalui website.",
                    emptyAction = "Buka Website" to { uri.openUri(WebConfig.url("merchant/digital")) },
                ) { index, item -> MerchantDigitalRow(item, Modifier.staggerIn(index)) { uri.openUri(WebConfig.url("merchant/digital")) } }
                else -> Column(Modifier.padding(16.dp)) {
                    PpEmptyState(Lucide.Layers, "Kelola bundling di website", subtitle = "Paket bundling dibuat dan diubah melalui dashboard merchant di website.", actionLabel = "Buka Website", onAction = { uri.openUri(WebConfig.url("merchant/bundling")) })
                }
            }
        }
    }
}

@Composable
private fun <T> ProductList(
    paged: Paged<T>,
    emptyTitle: String,
    emptyText: String,
    emptyAction: Pair<String, () -> Unit>,
    row: @Composable (Int, T) -> Unit,
) {
    LazyColumn(contentPadding = PaddingValues(bottom = FloatingNavSpace + 16.dp)) {
        when {
            paged.initialLoading -> items(4) { PpSkeleton(Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().height(96.dp), RoundedCornerShape(22.dp)) }
            paged.items.isEmpty() -> item {
                if (paged.error != null) PpEmptyState(Lucide.Package, "Gagal memuat", subtitle = paged.error, actionLabel = "Coba Lagi", onAction = paged.refresh)
                else PpEmptyState(Lucide.BookOpen, emptyTitle, subtitle = emptyText, actionLabel = emptyAction.first, onAction = emptyAction.second)
            }
            else -> {
                itemsIndexed(paged.items) { index, item -> Column(Modifier.padding(horizontal = 16.dp, vertical = 5.dp)) { row(index, item) } }
                item { PagedFooter(paged) }
            }
        }
    }
}

/**
 * A class row without a price: in Merchant mode prices appear only in editors (PM, 2026-12-16), so a reviewer browsing
 * a merchant account does not see a priced catalog. [showStatus] is off where every row is published (the merchant
 * profile page).
 */
@Composable
internal fun MerchantClassRow(item: MerchantClass, modifier: Modifier, showStatus: Boolean = true, onClick: () -> Unit) {
    val (label, tone) = classStatus(item.status)
    PpCard(modifier.fillMaxWidth(), onClick = onClick, onClickLabel = "Kelola ${item.title}", padding = PaddingValues(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            PpRemoteImage(item.coverUrl, null, Modifier.size(84.dp, 72.dp).clip(RoundedCornerShape(14.dp)))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PpBadge(if (item.type == "bootcamp") "Live" else "Video", if (item.type == "bootcamp") BadgeTone.Live else BadgeTone.Blue)
                    if (showStatus) PpBadge(label, tone)
                }
                Text(item.title, style = Pp.type.bodyStrong, color = Pp.colors.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** A digital product row, without a price and with [showStatus] as for [MerchantClassRow]. */
@Composable
internal fun MerchantDigitalRow(item: MerchantDigitalProduct, modifier: Modifier, showStatus: Boolean = true, onClick: () -> Unit) {
    PpCard(modifier.fillMaxWidth(), onClick = onClick, onClickLabel = "Ubah ${item.title} di website", padding = PaddingValues(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            PpRemoteImage(item.coverUrl, null, Modifier.size(84.dp, 72.dp).clip(RoundedCornerShape(14.dp)))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (showStatus) PpBadge(if (item.isPublished) "Dipublikasikan" else "Draft", if (item.isPublished) BadgeTone.Green else BadgeTone.Neutral)
                Text(item.title, style = Pp.type.bodyStrong, color = Pp.colors.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${item.downloads} unduhan", style = Pp.type.xs, color = Pp.colors.text2)
                    if (item.rating > 0) PpRating(item.rating)
                }
            }
            androidx.compose.material3.Icon(Lucide.Download, null, tint = Pp.colors.text3, modifier = Modifier.size(18.dp))
        }
    }
}
