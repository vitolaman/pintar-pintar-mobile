package com.getmobilestack.kmp.pintar.feature.discover

import com.getmobilestack.kmp.pintar.text.UserText
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.BookOpen
import com.composables.icons.lucide.CalendarDays
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.MapPin
import com.composables.icons.lucide.Package
import com.composables.icons.lucide.Share2
import com.composables.icons.lucide.Store
import com.getmobilestack.kmp.pintar.app.Load
import com.getmobilestack.kmp.pintar.app.LoadContent
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.MerchantStoreRoute
import com.getmobilestack.kmp.pintar.app.WebConfig
import com.getmobilestack.kmp.pintar.app.rememberLoad
import com.getmobilestack.kmp.pintar.catalog.Bundle
import com.composables.icons.lucide.TicketPercent
import com.getmobilestack.kmp.pintar.designsystem.bundleSavingLabel
import com.getmobilestack.kmp.pintar.catalog.CatalogItem
import com.getmobilestack.kmp.pintar.catalog.CatalogType
import com.getmobilestack.kmp.pintar.catalog.MerchantStorefront
import com.getmobilestack.kmp.pintar.designsystem.BadgeTone
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpAvatar
import com.getmobilestack.kmp.pintar.designsystem.PpBadge
import com.getmobilestack.kmp.pintar.designsystem.PpCard
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState
import com.getmobilestack.kmp.pintar.designsystem.PpIconButton
import com.getmobilestack.kmp.pintar.designsystem.PpProductCard
import com.getmobilestack.kmp.pintar.designsystem.PpRemoteImage
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpShapes
import com.getmobilestack.kmp.pintar.designsystem.PpSkeleton
import com.getmobilestack.kmp.pintar.designsystem.PpTabs
import com.getmobilestack.kmp.pintar.designsystem.PpText
import com.getmobilestack.kmp.pintar.designsystem.PpTopBar
import com.getmobilestack.kmp.pintar.designsystem.formatCount
import com.getmobilestack.kmp.pintar.designsystem.formatDate
import com.getmobilestack.kmp.pintar.designsystem.formatDecimal
import com.getmobilestack.kmp.pintar.designsystem.staggerIn
import com.getmobilestack.kmp.resources.Res
import com.getmobilestack.kmp.resources.merchant_banner_default
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import org.jetbrains.compose.resources.painterResource

private class StoreContent(val store: MerchantStorefront, val items: List<CatalogItem>, val bundles: List<Bundle>)

@Composable
fun MerchantStoreScreen(route: MerchantStoreRoute) {
    val app = LocalApp.current
    val content = rememberLoad(route.id) {
        coroutineScope {
            val store = async { app.graph.merchants.storefront(route.id) }
            val items = async { runCatching { app.graph.catalog.getItems(CatalogType.ALL, "", 1, merchantId = route.id).data }.getOrDefault(emptyList()) }
            val bundles = async { runCatching { app.graph.bundles.list(1, route.id).data }.getOrDefault(emptyList()) }
            StoreContent(store.await(), items.await(), bundles.await())
        }
    }
    val list = rememberLazyListState()
    val scrolled by remember { derivedStateOf { list.firstVisibleItemIndex > 0 || list.firstVisibleItemScrollOffset > 240 } }
    val uri = LocalUriHandler.current
    var tab by rememberSaveable { mutableIntStateOf(0) }

    PpScreen(lightStatusIcons = !scrolled || Pp.colors.isDark) {
        LazyColumn(state = list, contentPadding = PaddingValues(bottom = 40.dp)) {
            item(key = "cover") {
                val parallax by remember { derivedStateOf { if (list.firstVisibleItemIndex == 0) list.firstVisibleItemScrollOffset * 0.4f else 0f } }
                val cover = (content.state as? Load.Ready)?.value?.store?.coverUrl
                Box(Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(RoundedCornerShape(bottomStart = 34.dp, bottomEnd = 34.dp))) {
                    val imageModifier = Modifier.fillMaxSize().graphicsLayer { translationY = parallax }
                    if (cover != null) PpRemoteImage(cover, null, imageModifier)
                    else Image(painterResource(Res.drawable.merchant_banner_default), null, imageModifier, contentScale = ContentScale.Crop)
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color(0x33050B1A), 1f to Color(0x99050B1A))))
                }
            }
            item(key = "body") {
                LoadContent(content, loading = { StoreSkeleton() }) { data ->
                    Column(Modifier.offset(y = (-44).dp)) {
                        StoreHeader(data.store)
                        PpTabs(listOf("Tentang", "Kelas", "Produk", "Bundling"), tab, { tab = it }, Modifier.padding(top = 18.dp))
                        Box(Modifier.padding(top = 14.dp)) {
                            when (tab) {
                                0 -> AboutStore(data.store)
                                1 -> ItemGrid(data.items.filter { it.type != "digital" }, "Belum ada kelas atau bootcamp")
                                2 -> ItemGrid(data.items.filter { it.type == "digital" }, "Belum ada produk digital")
                                else -> BundleList(data.bundles)
                            }
                        }
                    }
                }
            }
        }
        PpTopBar(
            title = if (scrolled) (content.state as? Load.Ready)?.value?.store?.name else null,
            onBack = app.nav::back,
            onHero = !scrolled,
            modifier = if (scrolled) Modifier.background(Pp.colors.bg) else Modifier,
            actions = { PpIconButton(Lucide.Share2, "Bagikan toko", { uri.openUri(WebConfig.url("merchant/${route.id}")) }, glass = !scrolled) },
        )
    }
}

@Composable
private fun StoreHeader(store: MerchantStorefront) {
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(92.dp).clip(CircleShape).background(Pp.colors.bg).padding(4.dp)) {
            PpAvatar(store.name, size = 84.dp, imageUrl = store.avatarUrl)
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            PpText(store.name, Pp.type.h1, heading = true)
            store.tagline?.takeIf { it.isNotBlank() }?.let { Text(it, style = Pp.type.sm, color = Pp.colors.text2) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            store.city?.takeIf { it.isNotBlank() }?.let { MetaLine(Lucide.MapPin, it) }
            store.createdAt?.let { MetaLine(Lucide.CalendarDays, "Bergabung ${formatDate(it)}") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                formatCount(store.students) to "Siswa",
                store.classCount.toString() to "Kelas",
                store.productCount.toString() to "Produk",
                (if (store.rating > 0) "★ ${formatDecimal(store.rating)}" else "–") to "${store.reviewCount} ulasan",
            ).forEachIndexed { i, (value, label) ->
                PpCard(Modifier.weight(1f).staggerIn(i), padding = PaddingValues(vertical = 12.dp, horizontal = 4.dp)) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(value, style = Pp.type.title, color = Pp.colors.primary, maxLines = 1)
                        Text(label, style = Pp.type.xs, color = Pp.colors.text2, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun MetaLine(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, null, tint = Pp.colors.text2, modifier = Modifier.size(15.dp))
        Text(text, style = Pp.type.sm, color = Pp.colors.text2)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AboutStore(store: MerchantStorefront) {
    PpCard(Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PpText("Tentang Merchant", Pp.type.h3, heading = true)
            UserText(store.description?.takeIf { it.isNotBlank() } ?: "Merchant ini belum menulis deskripsi toko.", style = Pp.type.sm, color = Pp.colors.text2, linkColor = Pp.colors.primary)
            store.categoryLabel?.let { Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { PpBadge(it, BadgeTone.Blue) } }
            if (store.skills.isNotEmpty()) {
                Text("Bidang", style = Pp.type.smStrong, color = Pp.colors.text)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { store.skills.forEach { PpBadge(it) } }
            }
        }
    }
}

@Composable
private fun ItemGrid(items: List<CatalogItem>, empty: String) {
    val app = LocalApp.current
    if (items.isEmpty()) {
        PpEmptyState(if (empty.contains("produk")) Lucide.Package else Lucide.BookOpen, empty)
        return
    }
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items.chunked(2).forEachIndexed { row, pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEachIndexed { col, item ->
                    PpProductCard(item.toCard(), { app.nav.open(productRoute(item.id, item.type)) }, Modifier.weight(1f).staggerIn(row * 2 + col), compact = true)
                }
                if (pair.size == 1) Box(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun BundleList(bundles: List<Bundle>) {
    if (bundles.isEmpty()) {
        PpEmptyState(Lucide.Store, "Belum ada paket bundling")
        return
    }
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        bundleSavingLabel(bundles.map { it.discountPercent })?.let { PpBadge(it, BadgeTone.Green, icon = Lucide.TicketPercent) }
        bundles.forEachIndexed { i, b -> BundleCard(b, Modifier.staggerIn(i)) }
    }
}

@Composable
private fun StoreSkeleton() {
    Column(Modifier.padding(16.dp).offset(y = (-44).dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PpSkeleton(Modifier.size(92.dp), CircleShape)
        PpSkeleton(Modifier.size(220.dp, 28.dp))
        PpSkeleton(Modifier.size(160.dp, 16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { repeat(4) { PpSkeleton(Modifier.weight(1f).height(60.dp), PpShapes.cardSmall) } }
    }
}
