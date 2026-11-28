package com.getmobilestack.kmp.pintar.feature.discover

import com.getmobilestack.kmp.pintar.text.UserText
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.CirclePlay
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Package
import com.composables.icons.lucide.Radio
import com.composables.icons.lucide.ShoppingCart
import com.composables.icons.lucide.TicketPercent
import com.getmobilestack.kmp.pintar.app.CartRoute
import com.getmobilestack.kmp.pintar.app.LoadContent
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.MerchantStoreRoute
import com.getmobilestack.kmp.pintar.app.rememberLoad
import com.getmobilestack.kmp.pintar.catalog.Bundle
import com.getmobilestack.kmp.pintar.catalog.BundlePage
import com.getmobilestack.kmp.pintar.designsystem.BadgeTone
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpBadge
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.designsystem.PpButtonVariant
import com.getmobilestack.kmp.pintar.designsystem.PpCard
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState
import com.getmobilestack.kmp.pintar.designsystem.PpHero
import com.getmobilestack.kmp.pintar.designsystem.PpIconButton
import com.getmobilestack.kmp.pintar.designsystem.PpPrice
import com.getmobilestack.kmp.pintar.designsystem.PpRemoteImage
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpSectionHeader
import com.getmobilestack.kmp.pintar.designsystem.PpShapes
import com.getmobilestack.kmp.pintar.designsystem.PpSkeleton
import com.getmobilestack.kmp.pintar.designsystem.PpText
import com.getmobilestack.kmp.pintar.designsystem.PpTopBar
import com.getmobilestack.kmp.pintar.designsystem.formatPrice
import com.getmobilestack.kmp.pintar.designsystem.formatRupiah
import com.getmobilestack.kmp.pintar.designsystem.pressable
import com.getmobilestack.kmp.pintar.designsystem.staggerIn
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/* ---------------- Promo ---------------- */

@Composable
fun PromoScreen() {
    val app = LocalApp.current
    val session by app.session.session.collectAsState()
    val vouchers = rememberLoad(session?.token) { app.graph.vouchers.list(session?.token) }
    val promos = rememberLoad {
        coroutineScope {
            listOf("bootcamp" to "Bootcamp", "kelas" to "Kelas Video", "digital" to "Produk Digital")
                .map { (type, title) -> title to async { runCatching { app.graph.promotions.items(type) }.getOrDefault(emptyList()) } }
                .map { (title, deferred) -> title to deferred.await() }
                .filter { it.second.isNotEmpty() }
        }
    }
    val claimed = remember { mutableStateListOf<String>() }
    val busy = remember { mutableStateListOf<String>() }
    val scope = rememberCoroutineScope()

    PpScreen {
        LazyColumn(contentPadding = PaddingValues(bottom = 40.dp)) {
            item(key = "hero") {
                PpHero {
                    PpTopBar(onBack = app.nav::back, onHero = true)
                    Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 26.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PpBadge("Voucher Hemat", BadgeTone.OnImage, icon = Lucide.TicketPercent)
                        PpText("Klaim Voucher & Hemat Lebih Banyak", Pp.type.h1, Color.White, heading = true)
                        Text("Pakai voucher dari merchant favoritmu saat checkout.", style = Pp.type.sm, color = Color.White.copy(alpha = 0.85f))
                    }
                }
            }
            item(key = "vouchers") {
                LoadContent(vouchers, loading = { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { repeat(3) { PpSkeleton(Modifier.fillMaxWidth().height(104.dp), PpShapes.card) } } }) { list ->
                    Column {
                        PpSectionHeader("Voucher Pilihan", subtitle = if (list.isEmpty()) null else "${list.size} voucher tersedia")
                        if (list.isEmpty()) PpEmptyState(Lucide.TicketPercent, "Belum ada voucher", subtitle = "Voucher dari merchant akan tampil di sini.")
                        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            list.forEachIndexed { i, v ->
                                val isClaimed = v.isClaimed || v.id in claimed
                                VoucherTicket(v, Modifier.staggerIn(i)) {
                                    if (isClaimed) ClaimedBadge()
                                    else PpButton("Klaim", {
                                        val token = app.requireToken() ?: return@PpButton
                                        busy.add(v.id)
                                        scope.launch {
                                            runCatching { app.graph.vouchers.claim(token, v.id) }
                                                .onSuccess { claimed.add(v.id); app.message("Voucher ${v.code} diklaim") }
                                                .onFailure { app.failure(it) }
                                            busy.remove(v.id)
                                        }
                                    }, small = true, loading = v.id in busy)
                                }
                            }
                        }
                    }
                }
            }
            item(key = "promos") {
                LoadContent(promos, loading = { Box(Modifier.padding(top = 24.dp)) { ProductRail(null) {} } }) { sections ->
                    Column {
                        sections.forEach { (title, items) ->
                            PpSectionHeader("Promo $title", subtitle = "Harga diskon dari merchant")
                            ProductRail(items) { item -> app.nav.open(productRoute(item.id, item.type)) }
                        }
                    }
                }
            }
        }
    }
}

/* ---------------- Bundles ---------------- */

@Composable
fun BundlesScreen() {
    val app = LocalApp.current
    var pages by remember { mutableStateOf<List<BundlePage>>(emptyList()) }
    var loadingMore by remember { mutableStateOf(false) }
    val first = rememberLoad { app.graph.bundles.list(1) }
    val list = rememberLazyListState()
    val bundles = pages.flatMap { it.data }
    val lastMeta = pages.lastOrNull()?.meta
    val nearEnd by remember { derivedStateOf { (list.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) >= list.layoutInfo.totalItemsCount - 2 } }
    LaunchedEffect(first.state) { (first.state as? com.getmobilestack.kmp.pintar.app.Load.Ready)?.let { pages = listOf(it.value) } }
    LaunchedEffect(nearEnd, lastMeta) {
        val meta = lastMeta ?: return@LaunchedEffect
        if (nearEnd && meta.page < meta.totalPages && !loadingMore) {
            loadingMore = true
            runCatching { app.graph.bundles.list(meta.page + 1) }.onSuccess { pages = pages + it }
            loadingMore = false
        }
    }
    PpScreen {
        Column {
            PpTopBar("Paket Hemat", onBack = app.nav::back, actions = { PpIconButton(Lucide.ShoppingCart, "Keranjang", { if (app.requireToken() != null) app.nav.open(CartRoute) }) })
            LoadContent(first, loading = { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { repeat(2) { PpSkeleton(Modifier.fillMaxWidth().height(260.dp), PpShapes.card) } } }) {
                if (bundles.isEmpty()) {
                    PpEmptyState(Lucide.Package, "Belum ada paket bundling", subtitle = "Paket hemat dari merchant akan tampil di sini.")
                } else {
                    LazyColumn(state = list, contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        itemsIndexed(bundles, key = { _, b -> b.id }) { i, b -> BundleCard(b, Modifier.staggerIn(i % 10)) }
                        if (loadingMore) item { PpSkeleton(Modifier.fillMaxWidth().height(200.dp), PpShapes.card) }
                    }
                }
            }
        }
    }
}

/** Bundle card: cover, discount, item list, price and add-to-cart (the cart accepts bundle ids). */
@Composable
fun BundleCard(b: Bundle, modifier: Modifier = Modifier) {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    PpCard(modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
        Column {
            Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
                PpRemoteImage(b.coverUrl, null, Modifier.fillMaxSize(), whole = true)
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.4f to Color.Transparent, 1f to Color(0xB3050B1A))))
                Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PpBadge("Paket", BadgeTone.OnImage, icon = Lucide.Package)
                    if (b.discountPercent > 0) PpBadge("Hemat ${b.discountPercent}%", BadgeTone.Solid)
                }
                Text(
                    b.merchant.name, style = Pp.type.xs, color = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.align(Alignment.BottomStart).padding(14.dp)
                        .then(if (b.merchant.id != null) Modifier.pressable({ app.nav.open(MerchantStoreRoute(b.merchant.id!!)) }, label = "Buka toko ${b.merchant.name}") else Modifier),
                )
            }
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PpText(b.title, Pp.type.title, maxLines = 2)
                b.description?.takeIf { it.isNotBlank() }?.let { UserText(it, style = Pp.type.sm, color = Pp.colors.text2, linkColor = Pp.colors.primary, maxLines = 2) }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    b.items.forEach { item ->
                        Row(
                            Modifier.fillMaxWidth().pressable({ app.nav.open(productRoute(item.id, item.type)) }, label = "Buka ${item.title}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                when (item.type) { "bootcamp" -> Lucide.Radio; "digital" -> Lucide.Download; else -> Lucide.CirclePlay },
                                null, tint = Pp.colors.primary, modifier = Modifier.size(16.dp),
                            )
                            Text(item.title, style = Pp.type.sm, color = if (item.available) Pp.colors.text else Pp.colors.text3, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(formatPrice(item.price), style = Pp.type.xs, color = Pp.colors.text2)
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        val savings = b.originalPrice - b.price
                        if (savings > 0) Text("Hemat ${formatRupiah(savings)}", style = Pp.type.xsStrong, color = Pp.colors.success)
                        PpPrice(b.price, b.originalPrice)
                    }
                    PpButton("Keranjang", {
                        val token = app.requireToken() ?: return@PpButton
                        busy = true
                        scope.launch {
                            runCatching { app.graph.shopping.addToCart(token, b.id) }
                                .onSuccess { app.message("Paket ditambahkan ke keranjang") }
                                .onFailure { app.failure(it) }
                            busy = false
                        }
                    }, icon = Lucide.ShoppingCart, small = true, loading = busy, variant = PpButtonVariant.Primary)
                }
            }
        }
    }
}
