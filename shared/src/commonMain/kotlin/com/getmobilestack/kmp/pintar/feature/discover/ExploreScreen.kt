package com.getmobilestack.kmp.pintar.feature.discover

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ArrowUpDown
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.SearchX
import com.composables.icons.lucide.ShoppingCart
import com.composables.icons.lucide.SlidersHorizontal
import com.composables.icons.lucide.X
import com.getmobilestack.kmp.pintar.app.CartRoute
import com.getmobilestack.kmp.pintar.app.ExploreRoute
import com.getmobilestack.kmp.pintar.app.Load
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.rememberLoad
import com.getmobilestack.kmp.pintar.catalog.CatalogCategory
import com.getmobilestack.kmp.pintar.catalog.CatalogLoader
import com.getmobilestack.kmp.pintar.catalog.CatalogSort
import com.getmobilestack.kmp.pintar.catalog.CatalogState
import com.getmobilestack.kmp.pintar.catalog.CatalogType
import com.getmobilestack.kmp.pintar.designsystem.FloatingNavSpace
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.designsystem.PpButtonVariant
import com.getmobilestack.kmp.pintar.designsystem.PpChip
import com.getmobilestack.kmp.pintar.designsystem.PpChipRow
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState
import com.getmobilestack.kmp.pintar.designsystem.PpIconButton
import com.getmobilestack.kmp.pintar.designsystem.PpProductCard
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpSearchBar
import com.getmobilestack.kmp.pintar.designsystem.PpShapes
import com.getmobilestack.kmp.pintar.designsystem.PpSheet
import com.getmobilestack.kmp.pintar.designsystem.PpSkeleton
import com.getmobilestack.kmp.pintar.designsystem.PpTabs
import com.getmobilestack.kmp.pintar.designsystem.PpText
import com.getmobilestack.kmp.pintar.designsystem.staggerIn
import kotlinx.coroutines.delay

private val typeTabs = listOf(CatalogType.ALL to "Semua", CatalogType.CLASS to "Kelas Video", CatalogType.BOOTCAMP to "Bootcamp", CatalogType.DIGITAL to "Digital")
private val levels = listOf("Pemula", "Menengah", "Mahir")
private val fileFormats = listOf("pdf" to "PDF", "dwg" to "DWG", "excel" to "Excel", "powerpoint" to "PowerPoint", "word" to "Word", "zip" to "ZIP")

private fun typeOf(value: String?): CatalogType = CatalogType.entries.firstOrNull { it.apiValue == value } ?: CatalogType.ALL

/** Keeps the loaded catalog across navigation, so returning from a product keeps results and scroll position. */
private class ExploreModel(initial: CatalogState) : ViewModel() {
    var state by mutableStateOf(initial)
    var loadedKey: List<Any?>? = null
}

@Composable
fun ExploreScreen(route: ExploreRoute) {
    val app = LocalApp.current
    val loader = remember { CatalogLoader(app.graph.catalog) }
    val model = viewModel { ExploreModel(CatalogState(type = typeOf(route.type), category = route.category, loading = true)) }
    var state by model::state
    var query by rememberSaveable { mutableStateOf(model.state.search) }
    var showFilters by remember { mutableStateOf(false) }
    val categories = rememberLoad { app.graph.catalog.getCategories() }
    val session by app.session.session.collectAsState()
    val cartCount = rememberLoad(session?.token) { session?.token?.let { app.graph.shopping.getCart(it).itemCount } ?: 0 }
    val grid = rememberLazyGridState()
    var reload by remember { mutableIntStateOf(0) }

    // Reload from page 1 whenever a filter changes; the search text is debounced.
    val filterKey = listOf(state.type, state.category, state.subcategory, state.level, state.fileFormat, state.sort, state.search, reload)
    LaunchedEffect(filterKey) {
        if (model.loadedKey == filterKey && state.items.isNotEmpty()) return@LaunchedEffect
        state = state.copy(loading = true, error = false)
        state = loader.load(state)
        if (!state.error) model.loadedKey = filterKey
    }
    LaunchedEffect(query) {
        delay(400)
        if (query.trim() != state.search) state = state.copy(search = query.trim())
    }
    val nearEnd by remember { derivedStateOf { (grid.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) >= grid.layoutInfo.totalItemsCount - 4 } }
    LaunchedEffect(nearEnd, state.hasMore, state.loading) {
        if (nearEnd && state.hasMore && !state.loading && state.items.isNotEmpty()) {
            state = state.copy(loading = true)
            state = loader.load(state, append = true)
        }
    }

    PpScreen {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            state = grid,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = FloatingNavSpace + 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(2) }, key = "header") {
                Column(Modifier.padding(horizontal = 0.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        PpText("Jelajahi", Pp.type.h1, modifier = Modifier.weight(1f), heading = true)
                        PpIconButton(Lucide.SlidersHorizontal, "Filter dan urutkan", { showFilters = true })
                        PpIconButton(Lucide.ShoppingCart, "Keranjang", { if (app.requireToken() != null) app.nav.open(CartRoute) }, badge = (cartCount.state as? Load.Ready)?.value)
                    }
                    PpSearchBar("Cari kelas, bootcamp, DWG, Excel…", value = query, onValueChange = { query = it.take(100) }, onSearch = { state = state.copy(search = query.trim()) })
                }
            }
            item(span = { GridItemSpan(2) }, key = "tabs") {
                Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Full-bleed strip: cancel the grid's horizontal padding.
                    Column(Modifier.fillMaxWidth().layoutBleed()) {
                        PpTabs(typeTabs.map { it.second }, typeTabs.indexOfFirst { it.first == state.type }, { state = state.copy(type = typeTabs[it].first, fileFormat = if (typeTabs[it].first == CatalogType.DIGITAL || typeTabs[it].first == CatalogType.ALL) state.fileFormat else null) })
                    }
                    ActiveFilters(state, (categories.state as? Load.Ready)?.value.orEmpty(), onChange = { state = it })
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (state.loading && state.items.isEmpty()) "Memuat…" else "${state.items.size}${if (state.hasMore) "+" else ""} produk",
                            style = Pp.type.sm, color = Pp.colors.text2, modifier = Modifier.weight(1f),
                        )
                        PpChip(state.sort.label, false, { showFilters = true }, icon = Lucide.ArrowUpDown)
                    }
                }
            }
            if (state.items.isEmpty() && state.loading) {
                items(6) { PpSkeleton(Modifier.fillMaxWidth().aspectRatio(0.8f), PpShapes.card) }
            } else if (state.items.isEmpty() && state.error) {
                item(span = { GridItemSpan(2) }) {
                    PpEmptyState(Lucide.SearchX, "Gagal memuat katalog", subtitle = "Periksa koneksi internet kamu.", actionLabel = "Coba Lagi", onAction = { reload++ })
                }
            } else if (state.items.isEmpty()) {
                item(span = { GridItemSpan(2) }) {
                    PpEmptyState(Lucide.SearchX, "Produk tidak ditemukan", subtitle = "Coba kata kunci atau filter lain.", actionLabel = "Reset Filter", onAction = { query = ""; state = CatalogState(type = state.type, loading = true) })
                }
            } else {
                itemsIndexed(state.items, key = { _, it -> "${it.type}-${it.id}" }) { index, item ->
                    PpProductCard(item.toCard(), { app.nav.open(productRoute(item.id, item.type)) }, Modifier.staggerIn(index % 20), compact = true)
                }
                if (state.loading && state.hasMore) items(2) { PpSkeleton(Modifier.fillMaxWidth().aspectRatio(0.8f), PpShapes.card) }
            }
        }
        if (showFilters) {
            FilterSheet(
                state = state,
                categories = (categories.state as? Load.Ready)?.value.orEmpty(),
                onApply = { state = it; showFilters = false },
                onDismiss = { showFilters = false },
            )
        }
    }
}

/** Lets a full-width strip inside the padded grid reach the screen edges (cancels the 16dp grid padding). */
private fun Modifier.layoutBleed(): Modifier = layout { measurable, constraints ->
    val extra = 32.dp.roundToPx()
    val placeable = measurable.measure(constraints.copy(maxWidth = constraints.maxWidth + extra, minWidth = constraints.minWidth + extra))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-extra / 2, 0) }
}

@Composable
private fun ActiveFilters(state: CatalogState, categories: List<CatalogCategory>, onChange: (CatalogState) -> Unit) {
    val chips = buildList {
        state.category?.let { slug -> add((categories.firstOrNull { it.slug == slug }?.name ?: slug) to state.copy(category = null, subcategory = null)) }
        state.subcategory?.let { slug -> add((categories.flatMap { it.children }.firstOrNull { it.slug == slug }?.name ?: slug) to state.copy(subcategory = null)) }
        state.level?.let { add(it to state.copy(level = null)) }
        state.fileFormat?.let { f -> add((fileFormats.firstOrNull { it.first == f }?.second ?: f) to state.copy(fileFormat = null)) }
    }
    if (chips.isEmpty()) return
    Column(Modifier.layoutBleed()) {
        PpChipRow {
            chips.forEach { (label, next) -> PpChip(label, true, { onChange(next) }, icon = Lucide.X) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterSheet(state: CatalogState, categories: List<CatalogCategory>, onApply: (CatalogState) -> Unit, onDismiss: () -> Unit) {
    var draft by remember { mutableStateOf(state) }
    PpSheet(onDismiss, title = "Filter & Urutkan") {
        @Composable
        fun Group(title: String, content: @Composable () -> Unit) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(title, style = Pp.type.smStrong, color = Pp.colors.text)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
            }
        }
        if (categories.isNotEmpty()) {
            Group("Kategori") {
                categories.forEach { cat -> PpChip(cat.name, draft.category == cat.slug, { draft = if (draft.category == cat.slug) draft.copy(category = null, subcategory = null) else draft.copy(category = cat.slug, subcategory = null) }) }
            }
            categories.firstOrNull { it.slug == draft.category }?.children?.takeIf { it.isNotEmpty() }?.let { subs ->
                Group("Subkategori") {
                    subs.forEach { sub -> PpChip(sub.name, draft.subcategory == sub.slug, { draft = draft.copy(subcategory = if (draft.subcategory == sub.slug) null else sub.slug) }) }
                }
            }
        }
        if (draft.type != CatalogType.DIGITAL) {
            Group("Level") { levels.forEach { lv -> PpChip(lv, draft.level == lv, { draft = draft.copy(level = if (draft.level == lv) null else lv) }) } }
        }
        if (draft.type == CatalogType.DIGITAL || draft.type == CatalogType.ALL) {
            Group("Format File") { fileFormats.forEach { (value, label) -> PpChip(label, draft.fileFormat == value, { draft = draft.copy(fileFormat = if (draft.fileFormat == value) null else value) }) } }
        }
        Group("Urutkan") { CatalogSort.entries.forEach { s -> PpChip(s.label, draft.sort == s, { draft = draft.copy(sort = s) }) } }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PpButton("Reset", { draft = CatalogState(type = draft.type) }, variant = PpButtonVariant.Secondary)
            PpButton("Terapkan", { onApply(draft) }, Modifier.weight(1f))
        }
    }
}
