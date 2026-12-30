package com.getmobilestack.kmp.pintar.feature.merchant

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Copy
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Package
import com.composables.icons.lucide.WifiOff
import com.getmobilestack.kmp.pintar.app.Load
import com.getmobilestack.kmp.pintar.app.LoadContent
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.MerchantClassRoute
import com.getmobilestack.kmp.pintar.app.MerchantProductsRoute
import com.getmobilestack.kmp.pintar.app.MerchantProfileRoute
import com.getmobilestack.kmp.pintar.app.WebConfig
import com.getmobilestack.kmp.pintar.app.Workspace
import com.getmobilestack.kmp.pintar.app.rememberLoad
import com.getmobilestack.kmp.pintar.app.rootOf
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.designsystem.PpButtonVariant
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpSkeleton
import com.getmobilestack.kmp.pintar.designsystem.PpTabs
import com.getmobilestack.kmp.pintar.designsystem.PpTopBar
import com.getmobilestack.kmp.pintar.designsystem.staggerIn
import com.getmobilestack.kmp.pintar.designsystem.systemConfirmsCopy
import com.getmobilestack.kmp.pintar.feature.discover.AboutStore
import com.getmobilestack.kmp.pintar.feature.discover.MerchantStorePage
import com.getmobilestack.kmp.pintar.feature.discover.StoreCoverOverlap
import com.getmobilestack.kmp.pintar.feature.discover.StoreHeader
import com.getmobilestack.kmp.pintar.feature.discover.StoreSkeleton
import io.ktor.http.encodeURLPathPart

private val ProfileTabs = listOf("Tentang", "Kelas & Bootcamp", "Produk Digital")

/**
 * The landing page link the web copies for the merchant (`app/merchant/[merchantId]/page.tsx`, "Salin Link"). The app
 * never opens it: that page shows prices and buy buttons (owner, 2026-12-16).
 */
internal fun landingPageUrl(merchantId: String): String =
    WebConfig.url("merchant/${merchantId.encodeURLPathPart()}/link?private=true")

/**
 * The merchant's own store, like the web's owner view: the public header, a copy-link button for the landing page, and
 * published classes and digital products without prices; a row opens its editor (PM, 2026-12-16). As on the web, the
 * profile menu opens it without changing mode (owner, 2026-12-17); Merchant mode also links it from Lainnya and the
 * Dashboard.
 */
@Composable
fun MerchantProfileScreen(route: MerchantProfileRoute) {
    val app = LocalApp.current
    val token = app.session.token
    if (token == null) {
        PpScreen { Column { PpTopBar(onBack = app.nav::back); SignInRequired() } }
        return
    }
    val repos = rememberMerchantRepos()
    val uri = LocalUriHandler.current
    val clipboard = LocalClipboardManager.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val store = rememberLoad(route.merchantId) { app.graph.merchants.storefront(route.merchantId) }
    val classes = rememberPaged(token, "published-classes", itemId = { it.id }) { page ->
        repos.catalog.classes(token, page, publishedOnly = true).let { it.data to it.meta.totalPages }
    }
    val products = rememberPaged(token, "published-digital", itemId = { it.id }) { page ->
        repos.catalog.digitalProducts(token, page, publishedOnly = true).let { it.data to it.meta.totalPages }
    }
    // The Produk tab exists only in Merchant mode, and the page may be open in learner mode.
    val openProductsTab = {
        if (app.session.switchWorkspace(Workspace.Merchant)) {
            app.nav.resetTo(rootOf(Workspace.Merchant))
            app.nav.switchTab(MerchantProductsRoute)
        } else {
            app.alert("Akun kamu belum memiliki akses ke ruang kerja tersebut.")
        }
    }

    MerchantStorePage(store) {
        item(key = "body") {
            LoadContent(store, loading = { StoreSkeleton() }) { data ->
                Column(Modifier.overlapCover(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    StoreHeader(data)
                    PpButton(
                        "Salin Link Landing Page",
                        {
                            clipboard.setText(AnnotatedString(landingPageUrl(route.merchantId)))
                            if (!systemConfirmsCopy) app.message("Link landing page disalin")
                        },
                        Modifier.padding(horizontal = 16.dp),
                        variant = PpButtonVariant.Soft,
                        icon = Lucide.Copy,
                        small = true,
                    )
                }
            }
        }
        item(key = "tabs") { PpTabs(ProfileTabs, tab, { tab = it }, Modifier.padding(top = 16.dp, bottom = 8.dp)) }
        when (tab) {
            0 -> (store.state as? Load.Ready)?.value?.let { data -> item(key = "about") { AboutStore(data) } }
            1 -> publishedItems(classes, "classes", "Belum ada kelas yang dipublikasikan", openProductsTab) { index, item ->
                MerchantClassRow(item, Modifier.staggerIn(index), showStatus = false) { app.nav.open(MerchantClassRoute(item.id)) }
            }
            else -> publishedItems(products, "digital", "Belum ada produk digital yang dipublikasikan", openProductsTab) { index, item ->
                MerchantDigitalRow(item, Modifier.staggerIn(index), showStatus = false) { uri.openUri(WebConfig.url("merchant/digital")) }
            }
        }
    }
}

private fun <T> LazyListScope.publishedItems(
    paged: Paged<T>,
    key: String,
    emptyTitle: String,
    openProductsTab: () -> Unit,
    row: @Composable (Int, T) -> Unit,
) {
    when {
        paged.initialLoading -> items(3, key = { "$key-loading-$it" }) {
            PpSkeleton(Modifier.padding(horizontal = 16.dp, vertical = 5.dp).fillMaxWidth().height(92.dp), RoundedCornerShape(22.dp))
        }
        paged.items.isEmpty() -> item(key = "$key-empty") {
            if (paged.error != null) {
                PpEmptyState(Lucide.WifiOff, "Gagal memuat", subtitle = paged.error, actionLabel = "Coba Lagi", onAction = paged.refresh)
            } else {
                PpEmptyState(Lucide.Package, emptyTitle, subtitle = "Kelola dan publikasikan dari tab Produk.", actionLabel = "Buka Produk", onAction = openProductsTab)
            }
        }
        else -> {
            itemsIndexed(paged.items) { index, item -> Column(Modifier.padding(horizontal = 16.dp, vertical = 5.dp)) { row(index, item) } }
            item(key = "$key-footer") { PagedFooter(paged) }
        }
    }
}

/** Pulls the header up over the cover without leaving the empty space below it that `offset` would. */
private fun Modifier.overlapCover(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val shift = StoreCoverOverlap.roundToPx()
    layout(placeable.width, (placeable.height - shift).coerceAtLeast(0)) { placeable.place(0, -shift) }
}
