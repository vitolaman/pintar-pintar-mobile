package com.getmobilestack.kmp.pintar.feature.learning

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.BookOpen
import com.composables.icons.lucide.Briefcase
import com.composables.icons.lucide.CirclePlay
import com.composables.icons.lucide.Compass
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.LayoutGrid
import com.composables.icons.lucide.LogIn
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Play
import com.composables.icons.lucide.Radio
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.UserPlus
import com.composables.icons.lucide.Users
import com.getmobilestack.kmp.pintar.account.LearningItem
import com.getmobilestack.kmp.pintar.app.CommunityRoute
import com.getmobilestack.kmp.pintar.app.ExploreRoute
import com.getmobilestack.kmp.pintar.app.JobsRoute
import com.getmobilestack.kmp.pintar.app.LearnRoute
import com.getmobilestack.kmp.pintar.app.LoadContent
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.LoginRoute
import com.getmobilestack.kmp.pintar.app.OwnedProductRoute
import com.getmobilestack.kmp.pintar.app.RegisterRoute
import com.getmobilestack.kmp.pintar.app.SearchRoute
import com.getmobilestack.kmp.pintar.app.rememberLoad
import com.getmobilestack.kmp.pintar.designsystem.BadgeTone
import com.getmobilestack.kmp.pintar.designsystem.FloatingNavSpace
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpBadge
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.designsystem.PpButtonVariant
import com.getmobilestack.kmp.pintar.designsystem.PpChip
import com.getmobilestack.kmp.pintar.designsystem.PpChipRow
import com.getmobilestack.kmp.pintar.designsystem.PpDivider
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState
import com.getmobilestack.kmp.pintar.designsystem.PpGroup
import com.getmobilestack.kmp.pintar.designsystem.PpHero
import com.getmobilestack.kmp.pintar.designsystem.PpIconButton
import com.getmobilestack.kmp.pintar.designsystem.PpListRow
import com.getmobilestack.kmp.pintar.designsystem.PpProgress
import com.getmobilestack.kmp.pintar.designsystem.PpRemoteImage
import com.getmobilestack.kmp.pintar.designsystem.PpRing
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpSectionHeader
import com.getmobilestack.kmp.pintar.designsystem.PpShapes
import com.getmobilestack.kmp.pintar.designsystem.PpSkeleton
import com.getmobilestack.kmp.pintar.designsystem.PpText
import com.getmobilestack.kmp.pintar.designsystem.PpTopBar
import com.getmobilestack.kmp.pintar.designsystem.ppShadow
import com.getmobilestack.kmp.pintar.designsystem.pressable
import com.getmobilestack.kmp.pintar.designsystem.sharedCover
import com.getmobilestack.kmp.pintar.designsystem.staggerIn
import com.getmobilestack.kmp.resources.Res
import com.getmobilestack.kmp.resources.hero_learning
import com.getmobilestack.kmp.resources.logo_pintar_white
import org.jetbrains.compose.resources.painterResource

private enum class PortalFilter(val label: String, val type: String?, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    All("Semua", null, Lucide.LayoutGrid),
    Classes("Kelas Video", "kelas", Lucide.CirclePlay),
    Bootcamps("Live Bootcamp", "bootcamp", Lucide.Radio),
    Digital("Produk Digital", "digital", Lucide.Download),
}

/** Opens an owned item: digital products show their files, classes open the learning view. */
internal fun openLearningItem(item: LearningItem, open: (Any) -> Unit) {
    if (item.itemType == "digital") open(OwnedProductRoute(item.itemId)) else open(LearnRoute(item.itemId, item.itemType))
}

@Composable
fun PortalScreen() {
    val app = LocalApp.current
    val session by app.session.session.collectAsState()
    val profile by app.session.profile.collectAsState()
    val token = session?.token
    PpScreen(lightStatusIcons = token == null || Pp.colors.isDark) {
        if (token == null) {
            SignedOutPortal()
            return@PpScreen
        }
        Column(Modifier.fillMaxSize()) {
            PpTopBar("Portal Saya", actions = {
                PpIconButton(Lucide.Search, "Cari kelas", { app.nav.open(SearchRoute) })
            })
            val learning = rememberLoad(token) { app.graph.account.getLearning(token) }
            var filter by rememberSaveable { mutableIntStateOf(0) }
            LoadContent(learning, loading = { PortalSkeleton() }) { items ->
                if (items.isEmpty()) {
                    PpEmptyState(
                        Lucide.BookOpen, "Belum ada yang dipelajari",
                        subtitle = "Kelas, bootcamp, dan produk digital yang kamu ikuti akan tampil di sini.",
                        actionLabel = "Jelajahi Katalog", onAction = { app.nav.switchTab(ExploreRoute()) },
                    )
                    return@LoadContent
                }
                val selected = PortalFilter.entries[filter]
                val shown = items.filter { selected.type == null || it.itemType == selected.type }
                LazyColumn(contentPadding = PaddingValues(bottom = FloatingNavSpace + 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    item(key = "hero") { PortalHero(profile?.name, items) { openLearningItem(it, app.nav::open) } }
                    item(key = "filters") {
                        PpChipRow {
                            PortalFilter.entries.forEachIndexed { i, f ->
                                val count = items.count { f.type == null || it.itemType == f.type }
                                PpChip("${f.label} ($count)", i == filter, { filter = i }, icon = f.icon)
                            }
                        }
                    }
                    if (shown.isEmpty()) {
                        item(key = "empty") { PpEmptyState(selected.icon, "Belum ada ${selected.label.lowercase()}", subtitle = "Item yang kamu ikuti akan muncul di sini.") }
                    }
                    items(shown, key = { it.accessId }) { item ->
                        LearningCard(item, Modifier.padding(horizontal = 16.dp).staggerIn(shown.indexOf(item))) { openLearningItem(item, app.nav::open) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SignedOutPortal() {
    val app = LocalApp.current
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = FloatingNavSpace + 16.dp)) {
        item(key = "welcome-hero") {
            PpHero(
                bottomRadius = 34.dp,
                image = {
                    Image(
                        painterResource(Res.drawable.hero_learning), null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                },
            ) {
                Row(
                    Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).padding(horizontal = 16.dp).height(64.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(painterResource(Res.drawable.logo_pintar_white), "Pintar Pintar", Modifier.height(38.dp))
                    Spacer(Modifier.weight(1f))
                    PpIconButton(Lucide.Search, "Cari", { app.nav.open(SearchRoute) }, glass = true)
                }
                Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PpBadge("Portal Belajar Pintar Pintar", BadgeTone.OnImage)
                    PpText("Belajar, Berkarya, dan Berkembang", Pp.type.display.copy(fontSize = Pp.type.h1.fontSize), Color.White, heading = true)
                    Text(
                        "Masuk untuk melanjutkan kelas video, sesi live bootcamp, dan produk digital kamu.",
                        style = Pp.type.sm, color = Color.White.copy(alpha = 0.85f),
                    )
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PpButton("Masuk", { app.nav.open(LoginRoute) }, Modifier.weight(1f), variant = PpButtonVariant.OnHero, icon = Lucide.LogIn)
                        PpButton("Daftar", { app.nav.open(RegisterRoute) }, Modifier.weight(1f), variant = PpButtonVariant.Soft, icon = Lucide.UserPlus)
                    }
                }
            }
        }
        item(key = "explore-links") {
            Column(Modifier.padding(top = 8.dp)) {
                PpSectionHeader("Jelajahi Ekosistem", subtitle = "Lihat katalog, komunitas, dan peluang mengajar")
                PpGroup(Modifier.padding(horizontal = 16.dp)) {
                    PpListRow(
                        "Jelajahi Katalog",
                        subtitle = "Kelas video, live bootcamp, dan produk digital",
                        icon = Lucide.Compass,
                        tone = BadgeTone.Blue,
                        onClick = { app.nav.switchTab(ExploreRoute()) },
                    )
                    PpDivider()
                    PpListRow(
                        "Komunitas",
                        subtitle = "Diskusi dan tanya jawab sesama pembelajar",
                        icon = Lucide.Users,
                        tone = BadgeTone.Purple,
                        onClick = { app.nav.switchTab(CommunityRoute) },
                    )
                    PpDivider()
                    PpListRow(
                        "Bursa Karir",
                        subtitle = "Lowongan mengajar dan peluang jadi mentor",
                        icon = Lucide.Briefcase,
                        tone = BadgeTone.Green,
                        onClick = { app.nav.switchTab(JobsRoute) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PortalHero(name: String?, items: List<LearningItem>, onOpen: (LearningItem) -> Unit) {
    val current = items.firstOrNull { it.progress in 1..99 } ?: items.firstOrNull { it.progress < 100 && it.itemType != "digital" } ?: items.first()
    Column(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth().ppShadow(PpShapes.card, Pp.colors, 18.dp).clip(PpShapes.card).background(Pp.colors.hero).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(name?.let { "Halo, ${it.substringBefore(' ')} 👋" } ?: "Halo 👋", style = Pp.type.sm, color = Color.White.copy(alpha = 0.85f))
            Text("Lanjutkan belajarmu", style = Pp.type.h2, color = Color.White)
        }
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.14f)).border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(18.dp))
                .pressable({ onOpen(current) }, label = "Lanjutkan ${current.title}").padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PpRemoteImage(current.coverUrl, null, Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)))
            Column(Modifier.weight(1f)) {
                Text("${learningTypeLabel(current.itemType)} · ${current.progress}%", style = Pp.type.xs, color = Color.White.copy(alpha = 0.8f))
                Text(current.title, style = Pp.type.bodyStrong, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Box(Modifier.size(48.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                Icon(Lucide.Play, null, tint = Color(0xFF1D4ED8), modifier = Modifier.size(22.dp))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("bootcamp" to "Bootcamp", "kelas" to "Kelas Video", "digital" to "Produk Digital").forEach { (type, label) ->
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.14f)).border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(16.dp))
                        .padding(12.dp).semantics(mergeDescendants = true) {},
                ) {
                    Text(items.count { it.itemType == type }.toString(), style = Pp.type.h2, color = Color.White)
                    Text(label, style = Pp.type.xs, color = Color.White.copy(alpha = 0.85f), maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun LearningCard(item: LearningItem, modifier: Modifier = Modifier, onOpen: () -> Unit) {
    val c = Pp.colors
    val digital = item.itemType == "digital"
    Column(modifier.fillMaxWidth().ppShadow(PpShapes.card, c).clip(PpShapes.card).background(c.surface).pressable(onOpen, label = "Buka ${item.title}")) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).sharedCover(item.itemId)) {
            PpRemoteImage(item.coverUrl, null, Modifier.fillMaxSize(), whole = true)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.4f to Color.Transparent, 1f to Color(0xD9050B1A))))
            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PpBadge(if (item.itemType == "bootcamp") "LIVE" else learningTypeLabel(item.itemType), if (item.itemType == "bootcamp") BadgeTone.Live else BadgeTone.OnImage, icon = if (item.itemType == "bootcamp") Lucide.Radio else null)
                if (item.progress >= 100) PpBadge("Selesai", BadgeTone.Green)
            }
            Text(item.title, style = Pp.type.title, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.align(Alignment.BottomStart).padding(14.dp))
        }
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (digital) {
                Column(Modifier.weight(1f)) {
                    Text("File siap diunduh", style = Pp.type.smStrong, color = c.text)
                    Text("Buka untuk melihat dan mengunduh file", style = Pp.type.xs, color = c.text2)
                }
                PpButton("Buka File", onOpen, small = true, icon = Lucide.Download)
            } else {
                PpRing(item.progress / 100f, "${item.progress}%", size = 46.dp, stroke = 5.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        when {
                            item.progress >= 100 -> "Kamu sudah menyelesaikan materi"
                            item.progress > 0 -> "Sedang berjalan"
                            else -> "Belum dimulai"
                        },
                        style = Pp.type.smStrong, color = c.text,
                    )
                    PpProgress(item.progress / 100f, height = 6.dp)
                }
                PpButton(if (item.progress >= 100) "Ulas" else if (item.progress > 0) "Lanjut" else "Mulai", onOpen, small = true, icon = Lucide.Play)
            }
        }
    }
}

@Composable
private fun PortalSkeleton() {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        PpSkeleton(Modifier.fillMaxWidth().height(210.dp), PpShapes.card)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { repeat(3) { PpSkeleton(Modifier.weight(1f).height(38.dp), PpShapes.chip) } }
        repeat(2) { PpSkeleton(Modifier.fillMaxWidth().height(250.dp), PpShapes.card) }
    }
}
