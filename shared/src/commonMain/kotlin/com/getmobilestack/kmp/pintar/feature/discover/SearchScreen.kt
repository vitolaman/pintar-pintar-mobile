package com.getmobilestack.kmp.pintar.feature.discover

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.History
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.SearchX
import com.composables.icons.lucide.X
import com.getmobilestack.kmp.pintar.app.ExploreRoute
import com.getmobilestack.kmp.pintar.app.Load
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.MerchantStoreRoute
import com.getmobilestack.kmp.pintar.app.rememberLoad
import com.getmobilestack.kmp.pintar.app.userMessage
import com.getmobilestack.kmp.pintar.catalog.CatalogItem
import com.getmobilestack.kmp.pintar.catalog.CatalogType
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpAvatar
import com.getmobilestack.kmp.pintar.designsystem.PpChip
import com.getmobilestack.kmp.pintar.designsystem.PpDivider
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState
import com.getmobilestack.kmp.pintar.designsystem.PpGroup
import com.getmobilestack.kmp.pintar.designsystem.PpIconButton
import com.getmobilestack.kmp.pintar.designsystem.PpListRow
import com.getmobilestack.kmp.pintar.designsystem.PpProductRow
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpSectionHeader
import com.getmobilestack.kmp.pintar.designsystem.PpShapes
import com.getmobilestack.kmp.pintar.designsystem.PpSkeleton
import com.getmobilestack.kmp.pintar.designsystem.ppShadow
import com.getmobilestack.kmp.pintar.designsystem.staggerIn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/** Recent queries for this app session only; nothing is persisted or sent anywhere. */
private val recentQueries = mutableStateListOf<String>()

private fun rememberQuery(query: String) {
    val q = query.trim()
    if (q.isEmpty()) return
    recentQueries.removeAll { it.equals(q, ignoreCase = true) }
    recentQueries.add(0, q)
    while (recentQueries.size > 8) recentQueries.removeAt(recentQueries.lastIndex)
}

private sealed interface SearchState {
    data object Idle : SearchState
    data object Loading : SearchState
    data class Results(val query: String, val items: List<CatalogItem>, val more: Boolean) : SearchState
    data class Failed(val message: String) : SearchState
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen() {
    val app = LocalApp.current
    var query by rememberSaveable { mutableStateOf("") }
    var state by remember { mutableStateOf<SearchState>(SearchState.Idle) }
    var attempt by remember { mutableStateOf(0) }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val categories = rememberLoad { app.graph.catalog.getCategories() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    LaunchedEffect(query, attempt) {
        val q = query.trim()
        if (q.length < 2) { state = SearchState.Idle; return@LaunchedEffect }
        delay(350)
        state = SearchState.Loading
        state = try {
            val page = app.graph.catalog.getItems(CatalogType.ALL, q, 1)
            SearchState.Results(q, page.data, page.meta.page < page.meta.totalPages)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Throwable) {
            SearchState.Failed(userMessage(error))
        }
    }

    PpScreen {
        Column {
            Row(
                Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PpIconButton(Lucide.ArrowLeft, "Kembali", app.nav::back)
                Row(
                    Modifier.weight(1f).height(50.dp).ppShadow(PpShapes.button, Pp.colors, 10.dp).clip(PpShapes.button).background(Pp.colors.surface)
                        .border(1.5.dp, Pp.colors.primary, PpShapes.button).padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Lucide.Search, null, tint = Pp.colors.text3, modifier = Modifier.size(19.dp))
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) Text("Cari kelas, bootcamp, DWG, Excel…", style = Pp.type.body, color = Pp.colors.text3, maxLines = 1)
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it.take(100) },
                            singleLine = true,
                            textStyle = Pp.type.body.copy(color = Pp.colors.text),
                            cursorBrush = SolidColor(Pp.colors.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { rememberQuery(query); keyboard?.hide() }),
                            modifier = Modifier.fillMaxWidth().focusRequester(focus).semantics { contentDescription = "Kata kunci pencarian" },
                        )
                    }
                    if (query.isNotEmpty()) PpIconButton(Lucide.X, "Hapus kata kunci", { query = "" }, size = 32.dp, tint = Pp.colors.text3)
                }
            }
            LazyColumn(contentPadding = PaddingValues(bottom = 32.dp)) {
                when (val s = state) {
                    SearchState.Idle -> {
                        if (recentQueries.isNotEmpty()) item {
                            PpSectionHeader("Pencarian terakhir", actionLabel = "Hapus", onAction = { recentQueries.clear() })
                            FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                recentQueries.forEach { q -> PpChip(q, false, { query = q }, icon = Lucide.History) }
                            }
                        }
                        val cats = (categories.state as? Load.Ready)?.value.orEmpty()
                        if (cats.isNotEmpty()) item {
                            PpSectionHeader("Jelajahi kategori")
                            FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                cats.forEach { cat -> PpChip(cat.name, false, { app.nav.open(ExploreRoute(category = cat.slug)) }) }
                            }
                        }
                        if (recentQueries.isEmpty() && cats.isEmpty()) item {
                            PpEmptyState(Lucide.Search, "Cari apa hari ini?", subtitle = "Ketik minimal 2 huruf untuk mencari kelas, bootcamp, atau produk digital.")
                        }
                    }
                    SearchState.Loading -> items(5) {
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            PpSkeleton(Modifier.size(84.dp, 72.dp), PpShapes.thumb)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                PpSkeleton(Modifier.size(120.dp, 12.dp)); PpSkeleton(Modifier.size(200.dp, 16.dp)); PpSkeleton(Modifier.size(90.dp, 14.dp))
                            }
                        }
                    }
                    is SearchState.Failed -> item {
                        PpEmptyState(Lucide.SearchX, "Pencarian gagal", subtitle = s.message, actionLabel = "Coba Lagi", onAction = { attempt++ })
                    }
                    is SearchState.Results -> {
                        if (s.items.isEmpty()) item {
                            PpEmptyState(Lucide.SearchX, "Tidak ada hasil untuk \"${s.query}\"", subtitle = "Coba kata kunci lain atau jelajahi kategori.", actionLabel = "Jelajahi Katalog", onAction = { app.nav.open(ExploreRoute()) })
                        } else {
                            item { PpSectionHeader("Hasil untuk \"${s.query}\"", subtitle = "${s.items.size}${if (s.more) "+" else ""} produk") }
                            item {
                                PpGroup(Modifier.padding(horizontal = 16.dp)) {
                                    s.items.forEachIndexed { i, item ->
                                        if (i > 0) PpDivider(inset = 112.dp)
                                        PpProductRow(item.toCard(), { rememberQuery(s.query); app.nav.open(productRoute(item.id, item.type)) }, Modifier.staggerIn(i))
                                    }
                                }
                            }
                            if (s.more) item {
                                Box(Modifier.fillMaxWidth().padding(top = 12.dp), contentAlignment = Alignment.Center) {
                                    PpChip("Lihat semua hasil di Jelajahi", false, { app.nav.open(ExploreRoute()) })
                                }
                            }
                            val merchants = s.items.mapNotNull { item -> item.merchant.id?.let { it to item.merchant.name } }.distinctBy { it.first }
                            if (merchants.isNotEmpty()) item {
                                PpSectionHeader("Merchant")
                                PpGroup(Modifier.padding(horizontal = 16.dp)) {
                                    merchants.forEachIndexed { i, (id, name) ->
                                        if (i > 0) PpDivider()
                                        PpListRow(name, subtitle = "Lihat toko", leading = { PpAvatar(name) }, onClick = { app.nav.open(MerchantStoreRoute(id)) })
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
