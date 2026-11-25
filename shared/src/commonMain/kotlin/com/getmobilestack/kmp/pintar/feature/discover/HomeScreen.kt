package com.getmobilestack.kmp.pintar.feature.discover

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ArrowRight
import com.composables.icons.lucide.Briefcase
import com.composables.icons.lucide.CirclePlay
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.Heart
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Package
import com.composables.icons.lucide.Play
import com.composables.icons.lucide.Quote
import com.composables.icons.lucide.Radio
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.ShoppingCart
import com.composables.icons.lucide.Sparkles
import com.composables.icons.lucide.TicketPercent
import com.getmobilestack.kmp.pintar.app.BundlesRoute
import com.getmobilestack.kmp.pintar.app.CartRoute
import com.getmobilestack.kmp.pintar.app.ExploreRoute
import com.getmobilestack.kmp.pintar.app.JobsRoute
import com.getmobilestack.kmp.pintar.app.LearnRoute
import com.getmobilestack.kmp.pintar.app.Load
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.MerchantRegisterRoute
import com.getmobilestack.kmp.pintar.app.OwnedProductRoute
import com.getmobilestack.kmp.pintar.app.PromoRoute
import com.getmobilestack.kmp.pintar.app.SearchRoute
import com.getmobilestack.kmp.pintar.app.WishlistRoute
import com.getmobilestack.kmp.pintar.app.Workspace
import com.getmobilestack.kmp.pintar.app.rememberLoad
import com.getmobilestack.kmp.pintar.app.rootOf
import com.getmobilestack.kmp.pintar.catalog.CatalogItem
import com.getmobilestack.kmp.pintar.catalog.FeaturedSection
import com.getmobilestack.kmp.pintar.designsystem.BadgeTone
import com.getmobilestack.kmp.pintar.designsystem.FloatingNavSpace
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpBadge
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.designsystem.PpButtonVariant
import com.getmobilestack.kmp.pintar.designsystem.PpCard
import com.getmobilestack.kmp.pintar.designsystem.PpHero
import com.getmobilestack.kmp.pintar.designsystem.PpIconButton
import com.getmobilestack.kmp.pintar.designsystem.PpProductCard
import com.getmobilestack.kmp.pintar.designsystem.PpProgress
import com.getmobilestack.kmp.pintar.designsystem.PpRemoteImage
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpSectionHeader
import com.getmobilestack.kmp.pintar.designsystem.PpShapes
import com.getmobilestack.kmp.pintar.designsystem.PpSkeleton
import com.getmobilestack.kmp.pintar.designsystem.PpText
import com.getmobilestack.kmp.pintar.designsystem.formatCount
import com.getmobilestack.kmp.pintar.designsystem.formatDecimal
import com.getmobilestack.kmp.pintar.designsystem.pressable
import com.getmobilestack.kmp.pintar.designsystem.staggerIn
import com.getmobilestack.kmp.pintar.designsystem.toneColors
import com.getmobilestack.kmp.resources.Res
import com.getmobilestack.kmp.resources.hero_learning
import com.getmobilestack.kmp.resources.logo_pintar_white
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import org.jetbrains.compose.resources.painterResource

private data class Shortcut(val label: String, val icon: ImageVector, val tone: BadgeTone, val badge: String?, val route: Any)

private val shortcuts = listOf(
    Shortcut("Kelas Video", Lucide.CirclePlay, BadgeTone.Blue, null, ExploreRoute(type = "kelas")),
    Shortcut("Live Bootcamp", Lucide.Radio, BadgeTone.Red, "Live", ExploreRoute(type = "bootcamp")),
    Shortcut("Produk Digital", Lucide.Download, BadgeTone.Green, null, ExploreRoute(type = "digital")),
    Shortcut("Promo", Lucide.TicketPercent, BadgeTone.Amber, null, PromoRoute),
    Shortcut("Paket Hemat", Lucide.Package, BadgeTone.Purple, null, BundlesRoute),
    Shortcut("Karir", Lucide.Briefcase, BadgeTone.Blue, null, JobsRoute),
)

@Composable
fun HomeScreen() {
    val app = LocalApp.current
    val session by app.session.session.collectAsState()
    val profile by app.session.profile.collectAsState()
    val signedIn = session != null
    val stats = rememberLoad { app.graph.home.statistics() }
    val featured = rememberLoad {
        coroutineScope {
            FeaturedSection.entries.map { section -> section to async { runCatching { app.graph.home.featured(section) }.getOrDefault(emptyList()) } }
                .associate { (section, deferred) -> section to deferred.await() }
        }
    }
    val testimonials = rememberLoad { app.graph.home.testimonials() }
    val learning = rememberLoad(session?.token) { session?.token?.let { app.graph.account.getLearning(it) } ?: emptyList() }
    val cart = rememberLoad(session?.token) { session?.token?.let { app.graph.shopping.getCart(it).itemCount } ?: 0 }
    val list = rememberLazyListState()
    val heroScroll by remember { derivedStateOf { if (list.firstVisibleItemIndex == 0) list.firstVisibleItemScrollOffset.toFloat() else 1000f } }

    PpScreen {
        LazyColumn(state = list, contentPadding = PaddingValues(bottom = FloatingNavSpace + 16.dp)) {
            item(key = "hero") {
                val continueItem = (learning.state as? Load.Ready)?.value?.firstOrNull { it.progress < 100 } ?: (learning.state as? Load.Ready)?.value?.firstOrNull()
                Column {
                    PpHero(
                        bottomRadius = 34.dp,
                        image = {
                            Image(
                                painterResource(Res.drawable.hero_learning), null, contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().graphicsLayer { translationY = heroScroll * 0.4f },
                            )
                        },
                    ) {
                        HomeTopBar(cartCount = (cart.state as? Load.Ready)?.value ?: 0)
                        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = if (continueItem != null) 84.dp else 26.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                if (profile != null) "Halo, ${profile!!.name.substringBefore(' ')} 👋" else "🚀 Ekosistem Edukasi & Kreatif",
                                style = Pp.type.sm, color = Color.White.copy(alpha = 0.85f),
                            )
                            Text("Belajar, Berkarya, dan Dapatkan Penghasilan", style = Pp.type.display.copy(fontSize = Pp.type.h1.fontSize), color = Color.White)
                            HeroSearch { app.nav.open(SearchRoute) }
                            HeroStats(stats.state)
                        }
                    }
                    if (continueItem != null) {
                        PpCard(
                            Modifier.padding(horizontal = 16.dp).offset(y = (-58).dp).fillMaxWidth(),
                            onClick = {
                                if (continueItem.itemType == "digital") app.nav.open(OwnedProductRoute(continueItem.itemId))
                                else app.nav.open(LearnRoute(continueItem.itemId, continueItem.itemType))
                            },
                            onClickLabel = "Lanjutkan ${continueItem.title}",
                            padding = PaddingValues(12.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                PpRemoteImage(continueItem.coverUrl, null, Modifier.size(64.dp).clip(RoundedCornerShape(18.dp)))
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        if (continueItem.itemType == "bootcamp") PpBadge("Live", BadgeTone.Live)
                                        Text("Lanjutkan belajar", style = Pp.type.xs, color = Pp.colors.text2)
                                    }
                                    Text(continueItem.title, style = Pp.type.bodyStrong, color = Pp.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    PpProgress(continueItem.progress / 100f, height = 6.dp)
                                }
                                Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Pp.colors.primaryGradient), contentAlignment = Alignment.Center) {
                                    Icon(Lucide.Play, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
            item(key = "shortcuts") {
                ShortcutGrid(Modifier.padding(top = if ((learning.state as? Load.Ready)?.value?.isNotEmpty() == true) 0.dp else 20.dp)) { app.nav.open(it) }
            }
            FeaturedSection.entries.forEachIndexed { index, section ->
                item(key = "section-${section.name}") {
                    val items = (featured.state as? Load.Ready)?.value?.get(section)
                    if (featured.state is Load.Loading || !items.isNullOrEmpty()) {
                        Column(Modifier.staggerIn(index + 1)) {
                            PpSectionHeader(
                                section.title,
                                subtitle = when (section) {
                                    FeaturedSection.BOOTCAMPS -> "Belajar intensif bersama mentor"
                                    FeaturedSection.CLASSES -> "Belajar mandiri dengan materi terstruktur"
                                    FeaturedSection.DIGITAL -> "Template, e-book, dan file proyek"
                                },
                                actionLabel = "Lihat Semua",
                                onAction = { app.nav.open(ExploreRoute(type = section.type.apiValue)) },
                            )
                            ProductRail(items) { item -> app.nav.open(productRoute(item.id, item.type)) }
                        }
                    }
                }
            }
            item(key = "merchant-banner") {
                MerchantBanner(
                    isMerchant = profile?.isMerchant == true,
                    onRegister = { app.nav.open(MerchantRegisterRoute) },
                    onDashboard = { if (app.session.switchWorkspace(Workspace.Merchant)) app.nav.resetTo(rootOf(Workspace.Merchant)) },
                )
            }
            item(key = "testimonials") {
                val list2 = (testimonials.state as? Load.Ready)?.value.orEmpty()
                if (list2.isNotEmpty()) {
                    PpSectionHeader("Kata Mereka", subtitle = "Pengalaman belajar dari pengguna Pintar Pintar")
                    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(list2, key = { it.id }) { t ->
                            PpCard(Modifier.width(280.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Lucide.Quote, null, tint = Pp.colors.primary, modifier = Modifier.size(22.dp))
                                    Text(t.comment, style = Pp.type.sm, color = Pp.colors.text, maxLines = 4, overflow = TextOverflow.Ellipsis)
                                    Text("★".repeat(t.rating.coerceIn(0, 5)), style = Pp.type.sm, color = Pp.colors.star)
                                    Text(t.userName, style = Pp.type.smStrong, color = Pp.colors.text)
                                    Text(t.classTitle, style = Pp.type.xs, color = Pp.colors.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
            item(key = "careers") {
                PpSectionHeader("Peluang Mengajar & Jadi Mentor", actionLabel = "Bursa Karir", onAction = { app.nav.open(JobsRoute) })
                PpCard(Modifier.padding(horizontal = 16.dp).fillMaxWidth(), onClick = { app.nav.open(JobsRoute) }, onClickLabel = "Buka Bursa Karir") {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        val (bg, fg) = toneColors(BadgeTone.Blue)
                        Box(Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(bg), contentAlignment = Alignment.Center) { Icon(Lucide.Briefcase, null, tint = fg) }
                        Column(Modifier.weight(1f)) {
                            Text("Bursa Karir", style = Pp.type.bodyStrong, color = Pp.colors.text)
                            Text("Lowongan mentor dan asisten dari merchant", style = Pp.type.sm, color = Pp.colors.text2)
                        }
                        Icon(Lucide.ArrowRight, null, tint = Pp.colors.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeTopBar(cartCount: Int) {
    val app = LocalApp.current
    Row(
        Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).padding(horizontal = 16.dp).height(64.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Image(painterResource(Res.drawable.logo_pintar_white), "Pintar Pintar", Modifier.height(38.dp))
        Spacer(Modifier.weight(1f))
        PpIconButton(Lucide.Search, "Cari", { app.nav.open(SearchRoute) }, glass = true)
        PpIconButton(Lucide.Heart, "Wishlist", { if (app.requireToken() != null) app.nav.open(WishlistRoute) }, glass = true)
        PpIconButton(Lucide.ShoppingCart, "Keranjang", { if (app.requireToken() != null) app.nav.open(CartRoute) }, glass = true, badge = cartCount)
    }
}

@Composable
private fun HeroSearch(onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(52.dp).clip(PpShapes.button).background(Color.White).pressable(onClick, label = "Cari kelas, bootcamp, atau produk").padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(Lucide.Search, null, tint = Color(0xFF94A0BB), modifier = Modifier.size(19.dp))
        Text("Cari kelas, bootcamp, DWG, Excel…", style = Pp.type.body, color = Color(0xFF94A0BB), maxLines = 1)
    }
}

@Composable
private fun HeroStats(state: Load<com.getmobilestack.kmp.pintar.catalog.HomeStatistics>) {
    val tiles = (state as? Load.Ready)?.value?.let {
        listOf(formatCount(it.activeStudents) to "Siswa Aktif", formatCount(it.learningProducts) to "Kelas & Bootcamp", formatCount(it.digitalProducts) to "Produk Digital", formatDecimal(it.platformRating) to "Rating")
    }
    // Equal tiles: the tallest label sets the row height, values stay on the top line and every label is centred in
    // the space below, so one two-line label ("Kelas & Bootcamp") does not put the others out of line.
    Row(Modifier.fillMaxWidth().padding(top = 4.dp).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(4) { i ->
            Column(
                Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.14f)).padding(vertical = 10.dp, horizontal = 4.dp)
                    .semantics(mergeDescendants = true) {},
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (tiles == null) {
                    PpSkeleton(Modifier.size(32.dp, 18.dp))
                } else {
                    val labelStyle = Pp.type.xs.copy(fontSize = Pp.type.xs.fontSize * 0.95f)
                    Text(tiles[i].first, style = Pp.type.h3.copy(fontSize = Pp.type.title.fontSize), color = Color.White, maxLines = 1)
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(tiles[i].second, style = labelStyle, color = Color.White.copy(alpha = 0.85f), maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortcutGrid(modifier: Modifier = Modifier, onOpen: (Any) -> Unit) {
    Column(modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        shortcuts.chunked(3).forEachIndexed { row, chunk ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                chunk.forEachIndexed { col, s ->
                    PpCard(Modifier.weight(1f).staggerIn(row * 3 + col), onClick = { onOpen(s.route) }, onClickLabel = s.label, padding = PaddingValues(vertical = 14.dp, horizontal = 6.dp)) {
                        Box(Modifier.fillMaxWidth()) {
                            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                val (bg, fg) = toneColors(s.tone)
                                Box(Modifier.size(46.dp).clip(RoundedCornerShape(16.dp)).background(bg), contentAlignment = Alignment.Center) { Icon(s.icon, null, tint = fg, modifier = Modifier.size(22.dp)) }
                                Text(s.label, style = Pp.type.xsStrong.copy(fontSize = Pp.type.sm.fontSize * 0.92f), color = Pp.colors.text, maxLines = 1)
                            }
                            s.badge?.let { PpBadge(it, if (it == "Live") BadgeTone.Red else BadgeTone.Green, modifier = Modifier.align(Alignment.TopEnd)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProductRail(items: List<CatalogItem>?, onOpen: (CatalogItem) -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (items == null) {
            items(3) { PpSkeleton(Modifier.width(228.dp).aspectRatio(0.8f), PpShapes.card) }
        } else {
            items(items, key = { it.id }) { item -> PpProductCard(item.toCard(), { onOpen(item) }, width = 228.dp) }
        }
    }
}

@Composable
private fun MerchantBanner(isMerchant: Boolean, onRegister: () -> Unit, onDashboard: () -> Unit) {
    Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 28.dp).fillMaxWidth().clip(PpShapes.card).background(Pp.colors.hero).padding(20.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PpBadge("Program Merchant", BadgeTone.OnImage, icon = Lucide.Sparkles)
            PpText("Punya skill? Ubah jadi penghasilan.", Pp.type.h2, Color.White, heading = true)
            Text("Jual kelas, bootcamp, atau produk digitalmu ke pengguna Pintar Pintar.", style = Pp.type.sm, color = Color.White.copy(alpha = 0.85f))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Gratis daftar", "Dashboard lengkap").forEach { PpBadge(it, BadgeTone.OnImage) }
            }
            if (isMerchant) PpButton("Buka Dashboard Merchant", onDashboard, variant = PpButtonVariant.OnHero, trailingIcon = Lucide.ArrowRight)
            else PpButton("Daftar sebagai Merchant", onRegister, variant = PpButtonVariant.OnHero, trailingIcon = Lucide.ArrowRight)
        }
    }
}
