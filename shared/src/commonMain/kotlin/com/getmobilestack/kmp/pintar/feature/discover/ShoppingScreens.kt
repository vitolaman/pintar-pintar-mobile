package com.getmobilestack.kmp.pintar.feature.discover

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.CreditCard
import com.composables.icons.lucide.Heart
import com.composables.icons.lucide.Info
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.ReceiptText
import com.composables.icons.lucide.ShieldCheck
import com.composables.icons.lucide.ShoppingCart
import com.composables.icons.lucide.Tag
import com.composables.icons.lucide.TicketPercent
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.X
import com.getmobilestack.kmp.pintar.app.CartRoute
import com.getmobilestack.kmp.pintar.app.CheckoutRoute
import com.getmobilestack.kmp.pintar.app.OrderPaymentRoute
import com.getmobilestack.kmp.pintar.app.ExploreRoute
import com.getmobilestack.kmp.pintar.app.Load
import com.getmobilestack.kmp.pintar.app.LoadContent
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.PromoRoute
import com.getmobilestack.kmp.pintar.app.rememberLoad
import com.getmobilestack.kmp.pintar.app.userMessage
import com.getmobilestack.kmp.pintar.designsystem.BadgeTone
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpBadge
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.designsystem.PpButtonVariant
import com.getmobilestack.kmp.pintar.designsystem.PpCard
import com.getmobilestack.kmp.pintar.designsystem.PpChip
import com.getmobilestack.kmp.pintar.designsystem.PpChipRow
import com.getmobilestack.kmp.pintar.designsystem.PpDivider
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState
import com.getmobilestack.kmp.pintar.designsystem.PpIconButton
import com.getmobilestack.kmp.pintar.designsystem.PpPrice
import com.getmobilestack.kmp.pintar.designsystem.PpRemoteImage
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpSheet
import com.getmobilestack.kmp.pintar.designsystem.PpShapes
import com.getmobilestack.kmp.pintar.designsystem.PpSkeleton
import com.getmobilestack.kmp.pintar.designsystem.PpStickyBar
import com.getmobilestack.kmp.pintar.designsystem.PpText
import com.getmobilestack.kmp.pintar.designsystem.PpTextField
import com.getmobilestack.kmp.pintar.designsystem.PpTopBar
import com.getmobilestack.kmp.pintar.designsystem.formatDate
import com.getmobilestack.kmp.pintar.designsystem.formatPrice
import com.getmobilestack.kmp.pintar.designsystem.formatRupiah
import com.getmobilestack.kmp.pintar.designsystem.pressable
import com.getmobilestack.kmp.pintar.designsystem.sharedCover
import com.getmobilestack.kmp.pintar.designsystem.staggerIn
import com.getmobilestack.kmp.pintar.shopping.OrderAwaitingPaymentException
import com.getmobilestack.kmp.pintar.shopping.OrderRepository
import com.getmobilestack.kmp.pintar.shopping.checkoutErrorMessage
import com.getmobilestack.kmp.pintar.shopping.Cart
import com.getmobilestack.kmp.pintar.shopping.CheckoutPreview
import com.getmobilestack.kmp.pintar.shopping.OrderStatus
import com.getmobilestack.kmp.pintar.shopping.OrderSummary
import com.getmobilestack.kmp.pintar.shopping.PublicVoucher
import com.getmobilestack.kmp.pintar.shopping.ShoppingEntry
import com.getmobilestack.kmp.pintar.shopping.ShoppingProduct
import com.getmobilestack.kmp.pintar.shopping.reconcileCartSelection
import com.getmobilestack.kmp.pintar.shopping.selectedCartEntries
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private fun ShoppingProduct.isOpenable() = type in setOf("kelas", "class", "bootcamp", "digital")
private fun ShoppingProduct.typeLabel() = when (type) {
    "bootcamp" -> "Live Bootcamp"
    "digital" -> "Produk Digital"
    "bundle" -> "Paket"
    else -> "Kelas Video"
}

/** Thumbnail + title + merchant + price, shared by wishlist and cart rows. */
@Composable
private fun ProductLine(product: ShoppingProduct, modifier: Modifier = Modifier, trailing: @Composable () -> Unit = {}) {
    val app = LocalApp.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PpRemoteImage(
            product.imageUrl, null,
            Modifier.size(76.dp).clip(PpShapes.thumb).sharedCover(product.id)
                .then(if (product.isOpenable()) Modifier.pressable({ app.nav.open(productRoute(product.id, product.type)) }, label = "Buka ${product.title}") else Modifier),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(product.typeLabel() + (product.merchantName?.let { " · $it" } ?: ""), style = Pp.type.xs, color = if (product.type == "bootcamp") Pp.colors.danger else Pp.colors.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(product.title, style = Pp.type.bodyStrong, color = if (product.isAvailable) Pp.colors.text else Pp.colors.text3, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (product.isAvailable) PpPrice(product.price, style = Pp.type.bodyStrong) else PpBadge("Tidak tersedia", BadgeTone.Amber)
        }
        trailing()
    }
}

/* ---------------- Wishlist ---------------- */

@Composable
fun WishlistScreen() {
    val app = LocalApp.current
    val session by app.session.session.collectAsState()
    val scope = rememberCoroutineScope()
    val removed = remember { mutableStateListOf<String>() }
    val busy = remember { mutableStateListOf<String>() }
    val wishlist = rememberLoad(session?.token) { session?.token?.let { app.graph.shopping.getWishlist(it, 1) } }
    var more by remember { mutableStateOf<List<ShoppingEntry>>(emptyList()) }
    var nextPage by remember { mutableStateOf(2) }
    val wishList = rememberLazyListState()
    val first = (wishlist.state as? Load.Ready)?.value
    val hasMore = first != null && nextPage <= first.meta.totalPages
    val nearEnd by remember { derivedStateOf { (wishList.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) >= wishList.layoutInfo.totalItemsCount - 3 } }
    LaunchedEffect(nearEnd, hasMore) {
        val token = session?.token ?: return@LaunchedEffect
        if (nearEnd && hasMore) runCatching { app.graph.shopping.getWishlist(token, nextPage) }.onSuccess { more = more + it.data; nextPage++ }
    }
    PpScreen {
        Column {
            PpTopBar("Wishlist", onBack = app.nav::back, actions = { PpIconButton(Lucide.ShoppingCart, "Keranjang", { if (app.requireToken() != null) app.nav.open(CartRoute) }) })
            if (session == null) {
                SignInPrompt("Masuk untuk melihat wishlist", "Simpan kelas dan produk favoritmu agar mudah ditemukan lagi.")
                return@Column
            }
            LoadContent(wishlist, loading = { ListSkeleton() }) { page ->
                val entries = (page?.data.orEmpty() + more).distinctBy { it.id }
                if (entries.none { it.id !in removed }) {
                    PpEmptyState(Lucide.Heart, "Wishlist masih kosong", subtitle = "Tekan ikon hati di halaman produk untuk menyimpannya.", actionLabel = "Jelajahi", onAction = { app.nav.open(ExploreRoute()) })
                    return@LoadContent
                }
                LazyColumn(state = wishList, contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(entries, key = { _, e -> e.id }) { i, entry ->
                        AnimatedVisibility(entry.id !in removed, exit = shrinkVertically() + fadeOut()) {
                            PpCard(Modifier.fillMaxWidth().staggerIn(i), padding = PaddingValues(10.dp)) {
                                ProductLine(entry.item) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        PpIconButton(Lucide.Heart, "Hapus dari wishlist", {
                                            val token = app.requireToken() ?: return@PpIconButton
                                            removed.add(entry.id)
                                            scope.launch {
                                                runCatching { app.graph.shopping.removeFromWishlist(token, entry.id) }
                                                    .onSuccess { app.message("Dihapus dari wishlist") }
                                                    .onFailure { removed.remove(entry.id); app.message(userMessage(it)) }
                                            }
                                        }, tint = Color(0xFFFF4D6D), size = 38.dp)
                                        if (entry.item.isAvailable) PpIconButton(Lucide.ShoppingCart, "Pindahkan ke keranjang", {
                                            val token = app.requireToken() ?: return@PpIconButton
                                            busy.add(entry.id)
                                            scope.launch {
                                                runCatching {
                                                    app.graph.shopping.addToCart(token, entry.item.id)
                                                    app.graph.shopping.removeFromWishlist(token, entry.id)
                                                }.onSuccess { removed.add(entry.id); app.message("Dipindahkan ke keranjang") }
                                                    .onFailure { app.message(userMessage(it)) }
                                                busy.remove(entry.id)
                                            }
                                        }, tint = Pp.colors.primary, size = 38.dp)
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

/* ---------------- Cart ---------------- */

@Composable
fun CartScreen() {
    val app = LocalApp.current
    val session by app.session.session.collectAsState()
    val scope = rememberCoroutineScope()
    var cart by remember { mutableStateOf<Cart?>(null) }
    var selected by remember { mutableStateOf<Set<String>?>(null) }
    val loaded = rememberLoad(session?.token) { session?.token?.let { app.graph.shopping.getCart(it) } }
    LaunchedEffect(loaded.state) {
        (loaded.state as? Load.Ready)?.value?.let { c ->
            cart = c
            selected = reconcileCartSelection(c.items, selected ?: c.items.map { it.id }.toSet())
        }
    }
    fun remove(entry: ShoppingEntry) {
        val token = app.requireToken() ?: return
        scope.launch {
            runCatching { app.graph.shopping.removeFromCart(token, entry.id) }
                .onSuccess { c -> cart = c; selected = reconcileCartSelection(c.items, selected.orEmpty()); app.message("Dihapus dari keranjang") }
                .onFailure { app.message(userMessage(it)) }
        }
    }

    PpScreen {
        Column {
            PpTopBar("Keranjang", onBack = app.nav::back)
            if (session == null) {
                SignInPrompt("Masuk untuk melihat keranjang", "Keranjangmu tersimpan di akun dan tersinkron dengan website.")
                return@Column
            }
            LoadContent(loaded, loading = { ListSkeleton() }) {
                val entries = cart?.items.orEmpty()
                if (entries.isEmpty()) {
                    PpEmptyState(Lucide.ShoppingCart, "Keranjang masih kosong", subtitle = "Yuk, temukan kelas atau produk yang kamu butuhkan.", actionLabel = "Jelajahi", onAction = { app.nav.open(ExploreRoute()) })
                    return@LoadContent
                }
                val available = entries.filter { it.item.isAvailable }
                val sel = selected.orEmpty()
                LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 140.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item(key = "all") {
                        val all = available.isNotEmpty() && available.all { it.id in sel }
                        Row(
                            Modifier.fillMaxWidth().pressable({ selected = if (all) emptySet() else available.map { it.id }.toSet() }, role = Role.Checkbox, label = "Pilih semua").padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SelectDot(all, null)
                            Text("Pilih semua (${sel.size}/${available.size})", style = Pp.type.smStrong, color = Pp.colors.text)
                        }
                    }
                    itemsIndexed(entries, key = { _, e -> e.id }) { i, entry ->
                        val on = entry.id in sel
                        PpCard(Modifier.fillMaxWidth().staggerIn(i), padding = PaddingValues(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                SelectDot(on, if (entry.item.isAvailable) ({ selected = if (on) sel - entry.id else sel + entry.id }) else null, entry.item.title)
                                ProductLine(entry.item, Modifier.weight(1f)) {
                                    PpIconButton(Lucide.Trash2, "Hapus ${entry.item.title} dari keranjang", { remove(entry) }, tint = Pp.colors.text3, size = 38.dp)
                                }
                            }
                        }
                    }
                }
            }
        }
        val entries = cart?.items.orEmpty()
        if (session != null && entries.isNotEmpty()) {
            val picked = selectedCartEntries(entries, selected.orEmpty())
            PpStickyBar {
                Column(Modifier.weight(1f)) {
                    Text("Subtotal (${picked.size} produk)", style = Pp.type.xs, color = Pp.colors.text2)
                    Text(formatRupiah(picked.sumOf { it.item.price }), style = Pp.type.price, color = Pp.colors.primary)
                }
                PpButton("Checkout", { app.nav.open(CheckoutRoute(picked.joinToString(",") { it.item.id })) }, enabled = picked.isNotEmpty())
            }
        }
    }
}

/** Round check used for cart selection (B uses filled blue circles). */
@Composable
private fun SelectDot(on: Boolean, onToggle: (() -> Unit)?, label: String? = null) {
    val c = Pp.colors
    val bg by animateColorAsState(if (on) c.primary else Color.Transparent, label = "dot")
    Box(
        Modifier.size(26.dp).clip(CircleShape).background(bg)
            .border(2.dp, if (on) c.primary else c.border, CircleShape)
            .then(if (onToggle != null) Modifier.pressable(onToggle, role = Role.Checkbox, label = label?.let { "Pilih $it" }) else Modifier)
            .semantics { selected = on; stateDescription = if (on) "Dipilih" else "Tidak dipilih" },
        contentAlignment = Alignment.Center,
    ) { if (on) Icon(Lucide.Check, null, tint = Color.White, modifier = Modifier.size(16.dp)) }
}

/* ---------------- Checkout: preview, then the order and its Duitku payment in the app ---------------- */

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CheckoutScreen(route: CheckoutRoute) {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    var creating by remember { mutableStateOf(false) }
    val ids = remember(route) { route.itemIds.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct() }
    var codes by remember { mutableStateOf<List<String>>(emptyList()) }
    var codeInput by remember { mutableStateOf("") }
    var codeError by remember { mutableStateOf<String?>(null) }
    var showVouchers by remember { mutableStateOf(false) }
    val token = app.session.token
    val preview = rememberLoad(codes, token) {
        val t = token ?: throw com.getmobilestack.kmp.pintar.account.AccountApiException(401, "")
        app.graph.shopping.previewCheckout(t, ids, codes)
    }
    LaunchedEffect(preview.state) {
        val p = (preview.state as? Load.Ready)?.value ?: return@LaunchedEffect
        val rejected = p.rejectedCodes.firstOrNull { it.code.equals(codes.lastOrNull(), true) }
        if (rejected != null) {
            codeError = "${rejected.code}: " + com.getmobilestack.kmp.pintar.shopping.codeRejectionMessage(rejected.reason)
            codes = codes.filterNot { it.equals(rejected.code, true) }
        }
    }
    fun apply(code: String) {
        val c = code.trim().uppercase()
        if (c.isEmpty()) return
        if (codes.any { it.equals(c, true) }) { codeError = "Kode ini sudah dipakai."; return }
        if (codes.size >= 2) { codeError = "Maksimal 2 kode: satu kode diskon dan satu voucher."; return }
        codeError = null
        codes = codes + c
        codeInput = ""
    }

    PpScreen {
        Column {
            PpTopBar("Checkout", onBack = app.nav::back)
            if (token == null) {
                SignInPrompt("Masuk untuk checkout", "Pesananmu tersimpan di akun kamu.")
                return@Column
            }
            LoadContent(preview, loading = { ListSkeleton() }) { p ->
                LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 150.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item(key = "items") {
                        PpCard(Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    PpText("Produk yang Dibeli", Pp.type.h3, modifier = Modifier.weight(1f), heading = true)
                                    PpBadge("${p.items.size} item", BadgeTone.Blue)
                                }
                                p.items.forEach { item ->
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(item.title, style = Pp.type.sm, color = Pp.colors.text, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(formatPrice(item.price), style = Pp.type.smStrong, color = Pp.colors.text)
                                            if (item.discountAmount > 0) Text("- ${formatRupiah(item.discountAmount)}", style = Pp.type.xs, color = Pp.colors.success)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item(key = "code") {
                        PpCard(Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Lucide.Tag, null, tint = Pp.colors.primary, modifier = Modifier.size(18.dp))
                                    PpText("Kode Diskon", Pp.type.h3, heading = true)
                                }
                                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PpTextField(codeInput, { codeInput = it.take(32) }, Modifier.weight(1f), placeholder = "Masukkan kode", error = codeError)
                                    PpButton("Pakai", { apply(codeInput) }, variant = PpButtonVariant.Secondary, enabled = codeInput.isNotBlank())
                                }
                                if (p.codes.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    p.codes.forEach { applied -> PpChip("${applied.code} · -${formatRupiah(applied.discountAmount)}", true, { codes = codes.filterNot { it.equals(applied.code, true) } }, icon = Lucide.X) }
                                }
                            }
                        }
                    }
                    item(key = "vouchers") {
                        val usable = p.claimedVouchers + p.recommendedVouchers.filter { r -> p.claimedVouchers.none { it.id == r.id } }
                        PpCard(Modifier.fillMaxWidth(), onClick = { showVouchers = true }, onClickLabel = "Pilih voucher") {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Pp.colors.warningSoft), contentAlignment = Alignment.Center) { Icon(Lucide.TicketPercent, null, tint = Pp.colors.warning) }
                                Column(Modifier.weight(1f)) {
                                    Text("Voucher", style = Pp.type.bodyStrong, color = Pp.colors.text)
                                    Text(if (usable.isEmpty()) "Belum ada voucher untuk pesanan ini" else "${p.claimedVouchers.size} diklaim · ${usable.size} bisa dipakai", style = Pp.type.xs, color = Pp.colors.text2)
                                }
                                Icon(Lucide.ChevronRight, null, tint = Pp.colors.text3)
                            }
                        }
                    }
                    item(key = "summary") { Summary(p) }
                    item(key = "note") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Lucide.Info, null, tint = Pp.colors.text2, modifier = Modifier.size(16.dp))
                            Text(
                                if (p.totalAmount <= 0.0) "Pesanan gratis langsung aktif tanpa pembayaran." else "Setelah pesanan dibuat, kamu memilih metode pembayaran di halaman Duitku tanpa keluar dari aplikasi.",
                                style = Pp.type.xs, color = Pp.colors.text2,
                            )
                        }
                    }
                }
                if (showVouchers) VoucherPicker(p, codes, onPick = { apply(it.code); showVouchers = false }, onDismiss = { showVouchers = false })
            }
        }
        (preview.state as? Load.Ready)?.value?.let { p ->
            PpStickyBar {
                Column(Modifier.weight(1f)) {
                    Text("Total bayar", style = Pp.type.xs, color = Pp.colors.text2)
                    Text(formatPrice(p.totalAmount), style = Pp.type.price, color = Pp.colors.primary)
                }
                PpButton(
                    if (p.totalAmount <= 0.0) "Dapatkan Gratis" else "Bayar Sekarang",
                    {
                        val t = app.requireToken() ?: return@PpButton
                        creating = true
                        scope.launch {
                            try {
                                val order = app.graph.orders.create(t, p.items.map { it.itemId }.ifEmpty { ids }, codes)
                                // A free order is paid at once; a paid one opens its Duitku page on the status screen.
                                app.nav.replace(OrderPaymentRoute(order.id, pay = order.status == OrderStatus.PENDING.apiValue))
                            } catch (cancel: CancellationException) {
                                throw cancel
                            } catch (error: Throwable) {
                                if (error is com.getmobilestack.kmp.pintar.account.AccountApiException && error.statusCode == 401) app.session.onUnauthorized()
                                app.message(checkoutErrorMessage(error))
                                val pending = (error as? OrderAwaitingPaymentException)?.orderId
                                if (pending != null) app.nav.replace(OrderPaymentRoute(pending))
                            } finally {
                                creating = false
                            }
                        }
                    },
                    loading = creating,
                    enabled = p.rejectedCodes.isEmpty() && p.items.isNotEmpty(),
                )
            }
        }
    }
}

@Composable
private fun Summary(p: CheckoutPreview) {
    PpCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PpText("Ringkasan", Pp.type.h3, heading = true)
            SummaryLine("Subtotal", formatRupiah(p.subtotal))
            p.codes.forEach { SummaryLine("Kode ${it.code}", "- ${formatRupiah(it.discountAmount)}", Pp.colors.success) }
            if (p.codes.isEmpty() && p.discountAmount > 0) SummaryLine("Diskon", "- ${formatRupiah(p.discountAmount)}", Pp.colors.success)
            if (p.platformFeeAmount > 0) SummaryLine("Biaya layanan", formatRupiah(p.platformFeeAmount))
            PpDivider(inset = 0.dp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Total", style = Pp.type.bodyStrong, color = Pp.colors.text, modifier = Modifier.weight(1f))
                Text(formatPrice(p.totalAmount), style = Pp.type.price, color = Pp.colors.primary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Lucide.ShieldCheck, null, tint = Pp.colors.success, modifier = Modifier.size(15.dp))
                Text("Metode pembayaran dipilih di halaman pembayaran Duitku.", style = Pp.type.xs, color = Pp.colors.text2)
            }
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String, valueColor: Color = Pp.colors.text) {
    Row {
        Text(label, style = Pp.type.sm, color = Pp.colors.text2, modifier = Modifier.weight(1f))
        Text(value, style = Pp.type.smStrong, color = valueColor)
    }
}

@Composable
private fun VoucherPicker(p: CheckoutPreview, codes: List<String>, onPick: (PublicVoucher) -> Unit, onDismiss: () -> Unit) {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    val claimedNow = remember { mutableStateListOf<String>() }
    PpSheet(onDismiss, title = "Pilih Voucher") {
        val claimed = p.claimedVouchers
        val recommended = p.recommendedVouchers.filter { r -> claimed.none { it.id == r.id } }
        if (claimed.isEmpty() && recommended.isEmpty()) {
            PpEmptyState(Lucide.TicketPercent, "Belum ada voucher", subtitle = "Klaim voucher di halaman Promo, lalu kembali ke sini.", actionLabel = "Buka Promo", onAction = { onDismiss(); app.nav.open(PromoRoute) })
        }
        claimed.forEach { v ->
            val used = codes.any { it.equals(v.code, true) }
            VoucherTicket(v, selected = used) { if (used) PpBadge("Dipakai", BadgeTone.Blue) else PpButton("Pakai", { onPick(v) }, small = true) }
        }
        if (recommended.isNotEmpty()) Text("Rekomendasi", style = Pp.type.smStrong, color = Pp.colors.text)
        recommended.forEach { v ->
            val isClaimed = v.isClaimed || v.id in claimedNow
            VoucherTicket(v) {
                if (isClaimed) PpButton("Pakai", { onPick(v) }, small = true)
                else PpButton("Klaim", {
                    val token = app.requireToken() ?: return@PpButton
                    scope.launch {
                        runCatching { app.graph.vouchers.claim(token, v.id) }
                            .onSuccess { claimedNow.add(v.id); app.message("Voucher ${v.code} diklaim") }
                            .onFailure { app.message(userMessage(it)) }
                    }
                }, small = true, variant = PpButtonVariant.Soft)
            }
        }
    }
}

/* ---------------- Orders ---------------- */

private val orderFilters = listOf<Pair<String, OrderStatus?>>("Semua" to null) + OrderStatus.entries.map { it.label to it }

private fun statusTone(status: String) = when (OrderStatus.of(status)) {
    OrderStatus.PAID -> BadgeTone.Green
    OrderStatus.PENDING -> BadgeTone.Amber
    OrderStatus.FAILED, OrderStatus.CANCELLED -> BadgeTone.Red
    else -> BadgeTone.Neutral
}

private fun statusLabel(status: String) = OrderStatus.of(status)?.label ?: status

@Composable
fun OrdersScreen() {
    val app = LocalApp.current
    val session by app.session.session.collectAsState()
    val orders = app.graph.orders
    var filter by remember { mutableStateOf<OrderStatus?>(null) }
    var items by remember { mutableStateOf<List<OrderSummary>>(emptyList()) }
    var page by remember { mutableStateOf(1) }
    var hasMore by remember { mutableStateOf(false) }
    var state by remember { mutableStateOf<Load<Unit>>(Load.Loading) }
    var attempt by remember { mutableStateOf(0) }
    var openId by remember { mutableStateOf<String?>(null) }
    val list = rememberLazyListState()
    val token = session?.token
    LaunchedEffect(token, filter, attempt) {
        if (token == null) return@LaunchedEffect
        state = Load.Loading
        state = try {
            val result = orders.list(token, 1, filter)
            items = result.data; page = 1; hasMore = result.meta.page < result.meta.totalPages
            Load.Ready(Unit)
        } catch (c: CancellationException) { throw c } catch (e: Throwable) { Load.Failed(userMessage(e)) }
    }
    val nearEnd by remember { derivedStateOf { (list.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) >= list.layoutInfo.totalItemsCount - 3 } }
    LaunchedEffect(nearEnd, hasMore) {
        if (nearEnd && hasMore && token != null) {
            runCatching { orders.list(token, page + 1, filter) }.onSuccess { r -> items = items + r.data; page = r.meta.page; hasMore = r.meta.page < r.meta.totalPages }
        }
    }

    PpScreen {
        Column {
            PpTopBar("Riwayat Pesanan", onBack = app.nav::back)
            if (session == null) {
                SignInPrompt("Masuk untuk melihat pesanan", "Riwayat pembelianmu tersimpan di akun.")
                return@Column
            }
            PpChipRow { orderFilters.forEach { (label, status) -> PpChip(label, filter == status, { filter = status }) } }
            when (val s = state) {
                Load.Loading -> ListSkeleton()
                is Load.Failed -> PpEmptyState(Lucide.ReceiptText, "Gagal memuat pesanan", subtitle = s.message, actionLabel = "Coba Lagi", onAction = { attempt++ })
                is Load.Ready -> if (items.isEmpty()) {
                    PpEmptyState(Lucide.ReceiptText, if (filter == null) "Belum ada pesanan" else "Tidak ada pesanan ${filter!!.label.lowercase()}", subtitle = "Pesanan yang kamu buat akan tampil di sini.")
                } else {
                    LazyColumn(state = list, contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        itemsIndexed(items, key = { _, o -> o.id }) { i, o ->
                            PpCard(Modifier.fillMaxWidth().staggerIn(i % 10), onClick = { openId = o.id }, onClickLabel = "Detail pesanan ${o.orderNumber}") {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("${o.orderNumber} · ${formatDate(o.createdAt)}", style = Pp.type.xs, color = Pp.colors.text2, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        PpBadge(statusLabel(o.status), statusTone(o.status))
                                    }
                                    Text(o.items.joinToString(", ") { it.title }.ifBlank { "Pesanan" }, style = Pp.type.bodyStrong, color = Pp.colors.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Row {
                                        Text("Total", style = Pp.type.sm, color = Pp.colors.text2, modifier = Modifier.weight(1f))
                                        Text(formatPrice(o.totalAmount), style = Pp.type.bodyStrong, color = Pp.colors.text)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        openId?.let { id -> OrderDetailSheet(id, orders) { openId = null } }
    }
}

@Composable
private fun OrderDetailSheet(id: String, orders: OrderRepository, onDismiss: () -> Unit) {
    val app = LocalApp.current
    val detail = rememberLoad(id) { orders.detail(app.session.token ?: throw com.getmobilestack.kmp.pintar.account.AccountApiException(401, ""), id) }
    PpSheet(onDismiss, title = "Detail Pesanan") {
        LoadContent(detail, loading = { PpSkeleton(Modifier.fillMaxWidth().height(180.dp)) }) { d ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(d.orderNumber, style = Pp.type.bodyStrong, color = Pp.colors.text)
                        Text(formatDate(d.createdAt, withTime = true), style = Pp.type.xs, color = Pp.colors.text2)
                    }
                    PpBadge(statusLabel(d.status), statusTone(d.status))
                }
                d.items.forEach { item ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PpRemoteImage(item.imageUrl, null, Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)))
                        Column(Modifier.weight(1f)) {
                            Text(item.title, style = Pp.type.smStrong, color = Pp.colors.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            item.merchantName?.let { Text(it, style = Pp.type.xs, color = Pp.colors.text2) }
                        }
                        Text(formatPrice(item.price), style = Pp.type.smStrong, color = Pp.colors.text)
                    }
                }
                PpDivider(inset = 0.dp)
                SummaryLine("Subtotal", formatRupiah(d.subtotal))
                d.codes.forEach { SummaryLine(if (it.kind == "voucher") "Voucher ${it.code}" else "Kode ${it.code}", "dipakai", Pp.colors.success) }
                if (d.discountAmount > 0) SummaryLine("Diskon", "- ${formatRupiah(d.discountAmount)}", Pp.colors.success)
                if (d.platformFeeAmount > 0) SummaryLine("Biaya layanan", formatRupiah(d.platformFeeAmount))
                SummaryLine("Total", formatPrice(d.totalAmount))
                d.paymentMethodLabel?.let { SummaryLine("Metode", it) }
                d.paidAt?.let { SummaryLine("Dibayar", formatDate(it, withTime = true)) }
                if (OrderStatus.of(d.status) == OrderStatus.PENDING) {
                    d.expiresAt?.let { Text("Bayar sebelum ${formatDate(it, withTime = true)}", style = Pp.type.xs, color = Pp.colors.warning) }
                    if (d.paymentUrl != null) {
                        PpButton("Lanjut ke Pembayaran", { onDismiss(); app.nav.open(OrderPaymentRoute(d.id, pay = true)) }, Modifier.fillMaxWidth(), icon = Lucide.CreditCard)
                    }
                    PpButton("Lihat Status Pembayaran", { onDismiss(); app.nav.open(OrderPaymentRoute(d.id)) }, Modifier.fillMaxWidth(), variant = PpButtonVariant.Secondary)
                }
            }
        }
    }
}

@Composable
private fun ListSkeleton() {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(4) { PpSkeleton(Modifier.fillMaxWidth().height(96.dp), PpShapes.card) }
    }
}
