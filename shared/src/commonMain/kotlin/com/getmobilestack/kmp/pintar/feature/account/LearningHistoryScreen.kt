package com.getmobilestack.kmp.pintar.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.BookOpen
import com.composables.icons.lucide.CircleCheck
import com.composables.icons.lucide.CirclePlay
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.LayoutGrid
import com.composables.icons.lucide.LogIn
import com.composables.icons.lucide.Lucide
import com.getmobilestack.kmp.pintar.account.LearningItem
import com.getmobilestack.kmp.pintar.app.ExploreRoute
import com.getmobilestack.kmp.pintar.app.LearnRoute
import com.getmobilestack.kmp.pintar.app.LoadContent
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.LoginRoute
import com.getmobilestack.kmp.pintar.app.OwnedProductRoute
import com.getmobilestack.kmp.pintar.app.rememberLoad
import com.getmobilestack.kmp.pintar.designsystem.BadgeTone
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpBadge
import com.getmobilestack.kmp.pintar.designsystem.PpCard
import com.getmobilestack.kmp.pintar.designsystem.PpChip
import com.getmobilestack.kmp.pintar.designsystem.PpChipRow
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState
import com.getmobilestack.kmp.pintar.designsystem.PpProgress
import com.getmobilestack.kmp.pintar.designsystem.PpRemoteImage
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpShapes
import com.getmobilestack.kmp.pintar.designsystem.PpSkeleton
import com.getmobilestack.kmp.pintar.designsystem.PpTopBar
import com.getmobilestack.kmp.pintar.designsystem.formatDate
import com.getmobilestack.kmp.pintar.designsystem.staggerIn

private enum class HistoryFilter(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    All("Semua", Lucide.LayoutGrid),
    InProgress("Berjalan", Lucide.CirclePlay),
    Completed("Selesai", Lucide.CircleCheck),
    Digital("Produk Digital", Lucide.Download),
}

private fun HistoryFilter.matches(item: LearningItem): Boolean = when (this) {
    HistoryFilter.All -> true
    HistoryFilter.InProgress -> item.itemType != "digital" && item.progress < 100
    HistoryFilter.Completed -> item.itemType != "digital" && (item.progress >= 100 || item.status == "completed")
    HistoryFilter.Digital -> item.itemType == "digital"
}

/** Learner's enrolled classes, bootcamps and digital products with status, progress and dates. */
@Composable
fun LearningHistoryScreen() {
    val app = LocalApp.current
    val session by app.session.session.collectAsState()
    val token = session?.token
    var filter by rememberSaveable { mutableIntStateOf(0) }

    PpScreen {
        Column(Modifier.fillMaxSize()) {
            PpTopBar("Riwayat Kelas & Produk", onBack = app.nav::back)
            if (token == null) {
                PpEmptyState(
                    Lucide.LogIn, "Masuk untuk melihat riwayat",
                    subtitle = "Kelas, bootcamp, dan produk digital yang kamu ikuti akan tampil di sini.",
                    actionLabel = "Masuk", onAction = { app.nav.open(LoginRoute) },
                )
                return@Column
            }
            val learning = rememberLoad(token) { app.graph.account.getLearning(token) }
            LoadContent(learning, loading = { HistorySkeleton() }) { items ->
                if (items.isEmpty()) {
                    PpEmptyState(
                        Lucide.BookOpen, "Belum ada kelas atau produk",
                        subtitle = "Kelas, bootcamp, dan produk digital yang kamu ikuti akan tampil di sini.",
                        actionLabel = "Jelajahi Katalog",
                        onAction = { app.nav.back(); app.nav.switchTab(ExploreRoute()) },
                    )
                    return@LoadContent
                }
                val selected = HistoryFilter.entries[filter]
                val shown = items.filter { selected.matches(it) }
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item(key = "filters") {
                        PpChipRow {
                            HistoryFilter.entries.forEachIndexed { index, f ->
                                val count = items.count { f.matches(it) }
                                PpChip("${f.label} ($count)", index == filter, { filter = index }, icon = f.icon)
                            }
                        }
                    }
                    if (shown.isEmpty()) {
                        item(key = "empty") {
                            PpEmptyState(selected.icon, "Belum ada item ${selected.label.lowercase()}", subtitle = "Coba pilih kategori lain di atas.")
                        }
                    } else {
                        itemsIndexed(shown, key = { _, item -> item.accessId }) { index, item ->
                            HistoryCard(item, Modifier.padding(horizontal = 16.dp).staggerIn(index % 12)) {
                                if (item.itemType == "digital") app.nav.open(OwnedProductRoute(item.itemId))
                                else app.nav.open(LearnRoute(item.itemId, item.itemType))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryCard(item: LearningItem, modifier: Modifier = Modifier, onOpen: () -> Unit) {
    val digital = item.itemType == "digital"
    val completed = !digital && (item.progress >= 100 || item.status == "completed")
    val typeLabel = when (item.itemType) {
        "bootcamp" -> "Live Bootcamp"
        "digital" -> "Produk Digital"
        else -> "Kelas Video"
    }
    val typeTone = when (item.itemType) {
        "bootcamp" -> BadgeTone.Live
        "digital" -> BadgeTone.Green
        else -> BadgeTone.Blue
    }
    val statusBadge = when {
        digital -> "Akses aktif" to BadgeTone.Green
        completed -> "Selesai" to BadgeTone.Green
        item.progress > 0 -> "${item.progress}%" to BadgeTone.Blue
        else -> "Belum dimulai" to BadgeTone.Neutral
    }
    PpCard(modifier.fillMaxWidth(), onClick = onOpen, onClickLabel = "Buka ${item.title}", padding = PaddingValues(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PpRemoteImage(item.coverUrl, null, Modifier.size(68.dp).clip(PpShapes.thumb))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        PpBadge(typeLabel, typeTone)
                        PpBadge(statusBadge.first, statusBadge.second)
                    }
                    Text(item.title, style = Pp.type.bodyStrong, color = Pp.colors.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    val meta = buildList {
                        item.level?.takeIf { it.isNotBlank() }?.let { add(it) }
                        item.lastAccessedAt?.takeIf { it.isNotBlank() }?.let { add("Dibuka ${formatDate(it)}") }
                        item.expiresAt?.takeIf { it.isNotBlank() }?.let { add("s/d ${formatDate(it)}") }
                    }.joinToString(" · ")
                    if (meta.isNotBlank()) Text(meta, style = Pp.type.xs, color = Pp.colors.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (!digital) PpProgress(item.progress / 100f, height = 6.dp)
        }
    }
}

@Composable
private fun HistorySkeleton() {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(4) { PpSkeleton(Modifier.fillMaxWidth().height(104.dp), PpShapes.card) }
    }
}
