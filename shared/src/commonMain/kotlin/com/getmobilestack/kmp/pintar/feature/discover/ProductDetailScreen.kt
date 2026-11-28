package com.getmobilestack.kmp.pintar.feature.discover

import com.getmobilestack.kmp.pintar.review.allReviews
import com.getmobilestack.kmp.pintar.app.PublicProfileRoute
import com.getmobilestack.kmp.pintar.text.UserText
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.CalendarDays
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.ChevronUp
import com.composables.icons.lucide.CircleCheck
import com.composables.icons.lucide.CirclePlay
import com.composables.icons.lucide.Clock
import com.composables.icons.lucide.FileText
import com.composables.icons.lucide.Heart
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Paperclip
import com.composables.icons.lucide.Share2
import com.composables.icons.lucide.ShoppingCart
import com.composables.icons.lucide.Star
import com.composables.icons.lucide.Users
import com.composables.icons.lucide.Video
import com.getmobilestack.kmp.pintar.app.CheckoutRoute
import com.getmobilestack.kmp.pintar.app.LearnRoute
import com.getmobilestack.kmp.pintar.app.Load
import com.getmobilestack.kmp.pintar.app.LoadContent
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.MerchantStoreRoute
import com.getmobilestack.kmp.pintar.app.OwnedProductRoute
import com.getmobilestack.kmp.pintar.app.ProductRoute
import com.getmobilestack.kmp.pintar.app.rememberLoad
import com.getmobilestack.kmp.pintar.designsystem.BadgeTone
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpAvatar
import com.getmobilestack.kmp.pintar.designsystem.PpBadge
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.designsystem.PpButtonVariant
import com.getmobilestack.kmp.pintar.designsystem.PpCard
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState
import com.getmobilestack.kmp.pintar.designsystem.PpIconButton
import com.getmobilestack.kmp.pintar.designsystem.PpListRow
import com.getmobilestack.kmp.pintar.designsystem.PpPrice
import com.getmobilestack.kmp.pintar.designsystem.PpProgress
import com.getmobilestack.kmp.pintar.designsystem.PpRemoteImage
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpSkeleton
import com.getmobilestack.kmp.pintar.designsystem.PpStickyBar
import com.getmobilestack.kmp.pintar.designsystem.PpTabs
import com.getmobilestack.kmp.pintar.designsystem.PpText
import com.getmobilestack.kmp.pintar.designsystem.PpTopBar
import com.getmobilestack.kmp.pintar.designsystem.discountPercent
import com.getmobilestack.kmp.pintar.designsystem.formatDate
import com.getmobilestack.kmp.pintar.designsystem.formatDecimal
import com.getmobilestack.kmp.pintar.designsystem.formatRupiah
import com.getmobilestack.kmp.pintar.designsystem.formatWibTime
import com.getmobilestack.kmp.pintar.designsystem.pressable
import com.getmobilestack.kmp.pintar.designsystem.sharedCover
import com.getmobilestack.kmp.pintar.designsystem.staggerIn
import com.getmobilestack.kmp.pintar.designsystem.toneColors
import com.getmobilestack.kmp.pintar.detail.DetailChapter
import com.getmobilestack.kmp.pintar.detail.ProductDetail
import com.getmobilestack.kmp.pintar.detail.ProductKind
import com.getmobilestack.kmp.pintar.detail.ProductReference
import kotlinx.coroutines.launch

@Composable
fun ProductDetailScreen(route: ProductRoute) {
    val app = LocalApp.current
    val reference = remember(route) { route.reference() }
    if (reference == null) {
        PpScreen { Column { PpTopBar(onBack = app.nav::back); PpEmptyState(Lucide.FileText, "Produk tidak dikenal") } }
        return
    }
    val detail = rememberLoad(route.id, app.session.token) { app.graph.productDetail.getDetail(reference, app.session.token) }
    val list = rememberLazyListState()
    val scrolled by remember { derivedStateOf { list.firstVisibleItemIndex > 0 || list.firstVisibleItemScrollOffset > 520 } }

    PpScreen(lightStatusIcons = !scrolled || Pp.colors.isDark) {
        LazyColumn(state = list, contentPadding = PaddingValues(bottom = 120.dp)) {
            item(key = "cover") {
                val parallax by remember { derivedStateOf { if (list.firstVisibleItemIndex == 0) list.firstVisibleItemScrollOffset * 0.4f else 0f } }
                Box(Modifier.fillMaxWidth().height(330.dp).clip(RoundedCornerShape(bottomStart = 34.dp, bottomEnd = 34.dp)).sharedCover(route.id)) {
                    PpRemoteImage((detail.state as? Load.Ready)?.value?.imageUrl, null, Modifier.fillMaxSize().graphicsLayer { translationY = parallax }, whole = true)
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color(0x59050B1A), 0.4f to Color(0x1A050B1A), 1f to Color(0xBF050B1A))))
                    (detail.state as? Load.Ready)?.value?.let { d ->
                        Row(Modifier.align(Alignment.BottomStart).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (reference.kind == ProductKind.BOOTCAMP) PpBadge("● LIVE", BadgeTone.Live) else PpBadge(if (reference.kind == ProductKind.DIGITAL) "Produk Digital" else "Kelas Video", BadgeTone.OnImage)
                            d.studentsCount?.takeIf { it > 0 }?.let { PpBadge("$it siswa", BadgeTone.OnImage) }
                        }
                    }
                }
            }
            item(key = "body") {
                LoadContent(detail, loading = { DetailSkeleton() }) { d -> DetailBody(d, reference) }
            }
        }
        PpTopBar(
            onBack = app.nav::back,
            onHero = !scrolled,
            modifier = if (scrolled) Modifier.background(Pp.colors.bg) else Modifier,
            title = if (scrolled) (detail.state as? Load.Ready)?.value?.title else null,
            actions = {
                val uri = LocalUriHandler.current
                PpIconButton(Lucide.Share2, "Bagikan", { uri.openUri(reference.websiteUrl()) }, glass = !scrolled)
                WishlistButton((detail.state as? Load.Ready)?.value, glass = !scrolled)
            },
        )
        (detail.state as? Load.Ready)?.value?.let { d -> PurchaseBar(d, reference) }
    }
}

@Composable
private fun WishlistButton(detail: ProductDetail?, glass: Boolean) {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    var saved by remember(detail?.id) { mutableStateOf(detail?.inWishlist == true) }
    PpIconButton(
        Lucide.Heart, if (saved) "Sudah di wishlist" else "Tambah ke wishlist",
        onClick = {
            val token = app.requireToken() ?: return@PpIconButton
            if (detail == null || saved) { app.message("Sudah ada di wishlist"); return@PpIconButton }
            saved = true
            scope.launch {
                runCatching { app.graph.shopping.addToWishlist(token, detail.id) }
                    .onSuccess { app.message("Ditambahkan ke wishlist") }
                    .onFailure { saved = false; app.failure(it) }
            }
        },
        glass = glass,
        tint = if (saved) Color(0xFFFF4D6D) else null,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailBody(d: ProductDetail, reference: ProductReference) {
    val app = LocalApp.current
    val isBootcamp = reference.kind == ProductKind.BOOTCAMP
    val isDigital = reference.kind == ProductKind.DIGITAL
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (isBootcamp) PpBadge("Live Bootcamp", BadgeTone.Live) else if (isDigital) PpBadge("Produk Digital", BadgeTone.Green) else PpBadge("Kelas Video", BadgeTone.Blue)
            (d.skillCategory ?: d.category)?.let { PpBadge(it, BadgeTone.Blue) }
            d.level?.let { PpBadge("Level: $it") }
            discountPercent(d.price, d.originalPrice)?.let { PpBadge("Diskon $it%", BadgeTone.Red) }
        }
        PpText(d.title, Pp.type.h1, modifier = Modifier.padding(horizontal = 16.dp), heading = true)
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val facts = buildList<Pair<ImageVector, String>> {
                if (isBootcamp) {
                    add(Lucide.CalendarDays to (d.duration ?: "Jadwal live"))
                    add(Lucide.Video to "${d.meetings.size} sesi")
                } else if (isDigital) {
                    add(Lucide.Paperclip to "${d.files.size} file")
                } else {
                    add(Lucide.Clock to (d.duration ?: "Fleksibel"))
                    add(Lucide.CirclePlay to "${d.chapters.sumOf { it.videos.size }} video")
                }
                d.studentsCount?.let { add(Lucide.Users to "$it siswa") }
                add(Lucide.Star to if (d.rating > 0) formatDecimal(d.rating) else "Belum ada rating")
            }
            facts.forEachIndexed { i, (icon, label) ->
                PpCard(Modifier.weight(1f).staggerIn(i), padding = PaddingValues(vertical = 12.dp, horizontal = 4.dp)) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(icon, null, tint = Pp.colors.primary, modifier = Modifier.size(20.dp))
                        Text(label, style = Pp.type.xsStrong, color = Pp.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        PpCard(Modifier.padding(horizontal = 16.dp).fillMaxWidth(), padding = PaddingValues(0.dp)) {
            PpListRow(
                d.merchant.name,
                subtitle = "Merchant",
                leading = { PpAvatar(d.merchant.name, size = 42.dp) },
                onClick = d.merchant.id?.let { id -> { app.nav.open(MerchantStoreRoute(id)) } },
            )
        }
        val tabs = if (isDigital) listOf("Tentang", "File", "Ulasan") else listOf("Tentang", "Materi", "Ulasan")
        PpTabs(tabs, tab, { tab = it })
        Box(Modifier.animateContentSize()) {
            when (tab) {
                0 -> AboutTab(d, isBootcamp)
                1 -> if (isDigital) FilesTab(d) else CurriculumTab(d.chapters)
                else -> ReviewsTab(reference)
            }
        }
    }
}

@Composable
private fun AboutTab(d: ProductDetail, isBootcamp: Boolean) {
    val app = LocalApp.current
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        d.description?.takeIf { it.isNotBlank() }?.let { UserText(it, style = Pp.type.body, color = Pp.colors.text, linkColor = Pp.colors.primary) }
        if (d.learningOutcomes.isNotEmpty()) {
            PpCard(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PpText("Yang akan kamu pelajari", Pp.type.h3, heading = true)
                    d.learningOutcomes.forEach { outcome ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Lucide.CircleCheck, null, tint = Pp.colors.success, modifier = Modifier.size(18.dp))
                            Text(outcome, style = Pp.type.sm, color = Pp.colors.text)
                        }
                    }
                }
            }
        }
        if (d.requirements.isNotEmpty()) {
            PpCard(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PpText("Prasyarat", Pp.type.h3, heading = true)
                    d.requirements.forEach { Text("• $it", style = Pp.type.sm, color = Pp.colors.text) }
                }
            }
        }
        if (d.mentors.isNotEmpty()) {
            PpCard(Modifier.fillMaxWidth(), padding = PaddingValues(vertical = 8.dp)) {
                Column {
                    PpText("Mentor", Pp.type.h3, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp), heading = true)
                    d.mentors.forEach { m ->
                        val profile = m.userId?.takeIf { it.isNotBlank() }
                        PpListRow(m.name, subtitle = m.headline, leading = { PpAvatar(m.name, imageUrl = m.avatarUrl) }, showChevron = profile != null, onClick = profile?.let { id -> { app.nav.open(PublicProfileRoute(id)) } })
                    }
                }
            }
        }
        if (isBootcamp && d.meetings.isNotEmpty()) {
            PpCard(Modifier.fillMaxWidth(), padding = PaddingValues(vertical = 8.dp)) {
                Column {
                    PpText("Jadwal Sesi Live", Pp.type.h3, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp), heading = true)
                    d.meetings.forEach { m -> PpListRow(m.title, subtitle = listOfNotNull(m.date?.let { formatDate(it) }, m.time?.let { formatWibTime(it) }).joinToString(" · ").ifBlank { null }, icon = Lucide.Video, tone = BadgeTone.Red) }
                }
            }
        }
        if (d.faqs.isNotEmpty()) {
            PpText("Pertanyaan Umum", Pp.type.h3, heading = true)
            d.faqs.forEach { faq -> Expandable(faq.question) { Text(faq.answer, style = Pp.type.sm, color = Pp.colors.text2) } }
        }
    }
}

@Composable
private fun CurriculumTab(chapters: List<DetailChapter>) {
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PpBadge("Akses Terkunci", BadgeTone.Amber, icon = Lucide.Lock)
            Text("Materi terbuka setelah pembelian.", style = Pp.type.sm, color = Pp.colors.text2)
        }
        if (chapters.isEmpty()) Text("Kurikulum belum tersedia.", style = Pp.type.sm, color = Pp.colors.text2)
        chapters.forEachIndexed { i, ch ->
            Expandable(ch.title, subtitle = "${ch.videos.size} video · ${ch.files.size} resource", number = i + 1, initiallyOpen = i == 0) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ch.videos.forEach { v -> LockedLine(Lucide.CirclePlay, v.title, v.duration) }
                    ch.files.forEach { f -> LockedLine(Lucide.Paperclip, f.name, f.format?.uppercase()) }
                }
            }
        }
    }
}

@Composable
private fun FilesTab(d: ProductDetail) {
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (d.files.isEmpty()) Text("Daftar file belum tersedia.", style = Pp.type.sm, color = Pp.colors.text2)
        d.files.forEach { f -> PpCard(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) { PpListRow(f.name, subtitle = (f.format ?: f.type)?.uppercase() ?: "File", icon = Lucide.FileText, trailing = { Icon(Lucide.Lock, null, tint = Pp.colors.text3, modifier = Modifier.size(18.dp)) }) } }
    }
}

@Composable
private fun LockedLine(icon: ImageVector, title: String, trailing: String?) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, null, tint = Pp.colors.text2, modifier = Modifier.size(17.dp))
        Text(title, style = Pp.type.sm, color = Pp.colors.text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        trailing?.let { Text(it, style = Pp.type.xs, color = Pp.colors.text3) }
        Icon(Lucide.Lock, null, tint = Pp.colors.text3, modifier = Modifier.size(14.dp))
    }
}

/** Accordion card used for chapters and FAQs. */
@Composable
fun Expandable(title: String, subtitle: String? = null, number: Int? = null, initiallyOpen: Boolean = false, content: @Composable () -> Unit) {
    var open by rememberSaveable(title) { mutableStateOf(initiallyOpen) }
    PpCard(Modifier.fillMaxWidth().animateContentSize(), padding = PaddingValues(0.dp)) {
        Column {
            Row(
                Modifier.fillMaxWidth().pressable({ open = !open }, label = if (open) "Tutup $title" else "Buka $title").padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                number?.let {
                    val (bg, fg) = toneColors(BadgeTone.Blue)
                    Box(Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(bg), contentAlignment = Alignment.Center) { Text("$it", style = Pp.type.smStrong, color = fg) }
                }
                Column(Modifier.weight(1f)) {
                    Text(title, style = Pp.type.bodyStrong, color = Pp.colors.text)
                    subtitle?.let { Text(it, style = Pp.type.xs, color = Pp.colors.text2) }
                }
                Icon(if (open) Lucide.ChevronUp else Lucide.ChevronDown, null, tint = Pp.colors.text3)
            }
            if (open) Box(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp)) { content() }
        }
    }
}

@Composable
private fun ReviewsTab(reference: ProductReference) {
    val app = LocalApp.current
    val reviews = rememberLoad(reference.id) { app.graph.reviews.allReviews(reference, app.session.token) }
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LoadContent(reviews, loading = { PpSkeleton(Modifier.fillMaxWidth().height(120.dp)) }) { summary ->
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PpCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(formatDecimal(summary.averageRating), style = Pp.type.display, color = Pp.colors.text)
                            Text("${summary.count} ulasan", style = Pp.type.xs, color = Pp.colors.text2)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            (5 downTo 1).forEach { star ->
                                val share = if (summary.reviews.isEmpty()) 0f else summary.reviews.count { it.rating == star } / summary.reviews.size.toFloat()
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("$star", style = Pp.type.xs, color = Pp.colors.text2)
                                    PpProgress(share, Modifier.weight(1f), height = 6.dp)
                                }
                            }
                        }
                    }
                }
                if (summary.reviews.isEmpty()) Text("Belum ada ulasan.", style = Pp.type.sm, color = Pp.colors.text2)
                summary.reviews.forEachIndexed { i, r ->
                    PpCard(Modifier.fillMaxWidth().staggerIn(i)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                PpAvatar(r.reviewerName, size = 34.dp)
                                Column(Modifier.weight(1f)) {
                                    Text(r.reviewerName, style = Pp.type.smStrong, color = Pp.colors.text)
                                    Text(formatDate(r.createdAt), style = Pp.type.xs, color = Pp.colors.text2)
                                }
                                Text("★".repeat(r.rating.coerceIn(0, 5)), style = Pp.type.sm, color = Pp.colors.star)
                            }
                            r.comment?.let { Text(it, style = Pp.type.sm, color = Pp.colors.text) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailSkeleton() {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PpSkeleton(Modifier.size(180.dp, 22.dp))
        PpSkeleton(Modifier.fillMaxWidth().height(30.dp))
        PpSkeleton(Modifier.fillMaxWidth(0.7f).height(30.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { repeat(4) { PpSkeleton(Modifier.weight(1f).height(64.dp), RoundedCornerShape(16.dp)) } }
        PpSkeleton(Modifier.fillMaxWidth().height(70.dp), RoundedCornerShape(22.dp))
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.PurchaseBar(d: ProductDetail, reference: ProductReference) {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var inCart by remember(d.id) { mutableStateOf(d.inCart) }
    PpStickyBar {
        if (d.isOwned) {
            Column(Modifier.weight(1f)) {
                Text("Sudah kamu miliki", style = Pp.type.xs, color = Pp.colors.text2)
                Text("Akses aktif", style = Pp.type.bodyStrong, color = Pp.colors.success)
            }
            PpButton(
                if (reference.kind == ProductKind.DIGITAL) "Buka File" else "Mulai Belajar",
                onClick = { if (reference.kind == ProductKind.DIGITAL) app.nav.open(OwnedProductRoute(d.id)) else app.nav.open(LearnRoute(d.id, d.type)) },
            )
            return@PpStickyBar
        }
        Column(Modifier.weight(1f)) {
            val discount = discountPercent(d.price, d.originalPrice)
            if (discount != null && d.originalPrice != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(formatRupiah(d.originalPrice), style = Pp.type.xs.copy(textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough), color = Pp.colors.text3)
                    PpBadge("-$discount%", BadgeTone.Red)
                }
            } else {
                Text("Harga", style = Pp.type.xs, color = Pp.colors.text2)
            }
            PpPrice(d.price, style = Pp.type.h3.copy(fontSize = Pp.type.price.fontSize * 1.1f))
        }
        fun addToCart(then: () -> Unit) {
            val token = app.requireToken() ?: return
            if (inCart) { then(); return }
            busy = true
            scope.launch {
                runCatching { app.graph.shopping.addToCart(token, d.id) }
                    .onSuccess { inCart = true; then() }
                    .onFailure { app.failure(it) }
                busy = false
            }
        }
        PpButton(null, { addToCart { app.message("Ditambahkan ke keranjang") } }, variant = PpButtonVariant.Secondary, icon = Lucide.ShoppingCart, contentDescription = "Tambah ke keranjang", enabled = !busy)
        // "Beli Sekarang" checks out this item alone, without putting it in the cart (as on the web).
        PpButton(if (d.price <= 0.0) "Ikuti Gratis" else "Beli Sekarang", { if (app.requireToken() != null) app.nav.open(CheckoutRoute(d.id)) }, enabled = !busy)
    }
}
