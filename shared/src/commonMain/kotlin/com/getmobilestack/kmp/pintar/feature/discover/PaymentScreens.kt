package com.getmobilestack.kmp.pintar.feature.discover

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.CircleCheck
import com.composables.icons.lucide.CircleX
import com.composables.icons.lucide.CreditCard
import com.composables.icons.lucide.Hourglass
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.ReceiptText
import com.composables.icons.lucide.ShieldCheck
import com.composables.icons.lucide.X
import com.getmobilestack.kmp.pintar.account.AccountApiException
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.OrderPaymentRoute
import com.getmobilestack.kmp.pintar.app.OrdersRoute
import com.getmobilestack.kmp.pintar.app.PortalRoute
import com.getmobilestack.kmp.pintar.app.WebConfig
import com.getmobilestack.kmp.pintar.app.currentEpochMillis
import com.getmobilestack.kmp.pintar.app.userMessage
import com.getmobilestack.kmp.pintar.designsystem.BadgeTone
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpBadge
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.designsystem.PpButtonVariant
import com.getmobilestack.kmp.pintar.designsystem.PpCard
import com.getmobilestack.kmp.pintar.designsystem.PpConfetti
import com.getmobilestack.kmp.pintar.designsystem.PpDivider
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpShapes
import com.getmobilestack.kmp.pintar.designsystem.PpSheet
import com.getmobilestack.kmp.pintar.designsystem.PpSkeleton
import com.getmobilestack.kmp.pintar.designsystem.PpText
import com.getmobilestack.kmp.pintar.designsystem.PpTopBar
import com.getmobilestack.kmp.pintar.designsystem.formatDate
import com.getmobilestack.kmp.pintar.designsystem.formatPrice
import com.getmobilestack.kmp.pintar.designsystem.formatRupiah
import com.getmobilestack.kmp.pintar.shopping.ORDER_NOT_CANCELLABLE
import com.getmobilestack.kmp.pintar.shopping.OrderDetail
import com.getmobilestack.kmp.pintar.shopping.OrderStatus
import com.getmobilestack.kmp.pintar.shopping.PAYMENT_CHECKS_EXHAUSTED_TEXT
import com.getmobilestack.kmp.pintar.shopping.PAYMENT_CHECK_FAILED_TEXT
import com.getmobilestack.kmp.pintar.shopping.PaymentReturn
import com.getmobilestack.kmp.pintar.shopping.PaymentStatusView
import com.getmobilestack.kmp.pintar.shopping.PaymentTone
import com.getmobilestack.kmp.pintar.shopping.paymentRecheckDelay
import com.getmobilestack.kmp.pintar.shopping.paymentStatusView
import com.getmobilestack.kmp.pintar.ui.PaymentWebView
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Full-screen Duitku page inside the app. It replaces the screen content while shown (nothing underneath can be
 * tapped) and finishes on the backend's return URL, the close button or system back.
 */
@Composable
fun PaymentWebOverlay(url: String, onFinished: (PaymentReturn?) -> Unit) {
    var loading by remember(url) { mutableStateOf(true) }
    var finished by remember(url) { mutableStateOf(false) }
    fun finish(result: PaymentReturn?) {
        if (finished) return
        finished = true
        onFinished(result)
    }
    Column(Modifier.fillMaxSize().background(Pp.colors.bg)) {
        PpTopBar("Pembayaran", onBack = { finish(null) }, backIcon = Lucide.X, actions = {
            Row(Modifier.padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Lucide.ShieldCheck, null, tint = Pp.colors.success, modifier = Modifier.size(16.dp))
                Text("Duitku", style = Pp.type.xsStrong, color = Pp.colors.text2)
            }
        })
        Box(Modifier.fillMaxWidth().height(3.dp)) {
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth(), color = Pp.colors.primary, trackColor = Color.Transparent)
        }
        PaymentWebView(
            url = url,
            webBaseUrl = WebConfig.BASE_URL,
            modifier = Modifier.fillMaxWidth().weight(1f).windowInsetsPadding(WindowInsets.navigationBars),
            onLoadingChange = { loading = it },
            onReturn = { finish(it) },
            onClose = { finish(null) },
        )
    }
}

private fun toneBadge(tone: PaymentTone) = when (tone) {
    PaymentTone.Waiting -> BadgeTone.Amber
    PaymentTone.Success -> BadgeTone.Green
    PaymentTone.Ended -> BadgeTone.Neutral
}

/** Status header shared by order and Pro payments: icon, label, explanation and the automatic-check notes. */
@Composable
fun PaymentStatusCard(
    view: PaymentStatusView,
    payable: Boolean,
    checking: Boolean,
    lastCheckFailed: Boolean,
    exhausted: Boolean,
    onCheckAgain: () -> Unit,
    description: String = view.description,
    failedText: String = PAYMENT_CHECK_FAILED_TEXT,
    exhaustedText: String = PAYMENT_CHECKS_EXHAUSTED_TEXT,
) {
    val c = Pp.colors
    val (icon, tint, soft) = when (view.tone) {
        PaymentTone.Waiting -> Triple(Lucide.Hourglass, c.warning, c.warningSoft)
        PaymentTone.Success -> Triple(Lucide.CircleCheck, c.success, c.successSoft)
        PaymentTone.Ended -> Triple(Lucide.CircleX, c.text2, c.surface2)
    }
    PpCard(Modifier.fillMaxWidth()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Box(Modifier.size(56.dp).clip(CircleShape).background(soft), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(28.dp))
            }
            PpBadge(view.label, toneBadge(view.tone))
            Text(description, style = Pp.type.sm, color = c.text2, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            if (payable && checking) Text("Memeriksa status pembayaran...", style = Pp.type.xs, color = c.text3)
            if (payable && lastCheckFailed && !exhausted) Text(failedText, style = Pp.type.xs, color = c.text3)
            if (payable && exhausted) {
                Column(
                    Modifier.fillMaxWidth().clip(PpShapes.cardSmall).background(c.warningSoft).padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(exhaustedText, style = Pp.type.xs, color = c.text)
                    PpButton("Periksa Lagi", onCheckAgain, variant = PpButtonVariant.Secondary, small = true, loading = checking)
                }
            }
        }
    }
}

@Composable
fun PaymentLine(label: String, value: String, valueColor: Color = Pp.colors.text, strong: Boolean = false) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, style = Pp.type.sm, color = Pp.colors.text2, modifier = Modifier.weight(1f))
        Text(value, style = if (strong) Pp.type.smStrong else Pp.type.sm, color = valueColor)
    }
}

private fun orderTypeLabel(type: String) = when (type) {
    "bootcamp" -> "Live Bootcamp"
    "digital" -> "Produk Digital"
    "bundle" -> "Paket"
    else -> "Kelas Video"
}

/**
 * One order's payment page, the app's version of the web `/payment?order_id=`: status with automatic Duitku
 * re-checks while it is pending, the receipt, and the actions the status allows.
 */
@Composable
fun OrderPaymentScreen(route: OrderPaymentRoute) {
    val app = LocalApp.current
    val session by app.session.session.collectAsState()
    val token = session?.token
    val scope = rememberCoroutineScope()
    var order by remember { mutableStateOf<OrderDetail?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var attempt by remember { mutableIntStateOf(0) }
    var checking by remember { mutableStateOf(false) }
    var lastCheckFailed by remember { mutableStateOf(false) }
    var payingUrl by remember { mutableStateOf<String?>(null) }
    var autoOpened by remember { mutableStateOf(false) }
    var confirmCancel by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val now by produceState(currentEpochMillis()) {
        while (true) { delay(15_000); value = currentEpochMillis() }
    }

    LaunchedEffect(token, route.orderId, reload) {
        if (token == null) return@LaunchedEffect
        loadError = null
        try {
            val detail = app.graph.orders.detail(token, route.orderId)
            order = detail
            if (route.pay && !autoOpened) {
                autoOpened = true
                if (detail.status == OrderStatus.PENDING.apiValue) payingUrl = detail.paymentUrl
            }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Throwable) {
            if (error is AccountApiException && error.statusCode == 401) app.session.onUnauthorized()
            if (order == null) loadError = userMessage(error)
        }
    }

    val current = order
    val view = current?.let { paymentStatusView(it.status, it.expiresAt, now) }
    val payable = current?.status == OrderStatus.PENDING.apiValue && view?.status == OrderStatus.PENDING
    // Paused while the Duitku page is open; restarts from the first step when the buyer comes back.
    val polling = payable && payingUrl == null && token != null
    LaunchedEffect(polling, attempt) {
        if (!polling || token == null) return@LaunchedEffect
        val wait = paymentRecheckDelay(attempt) ?: return@LaunchedEffect
        delay(wait)
        checking = true
        val ok = try {
            order = app.graph.orders.checkPayment(token, route.orderId)
            true
        } catch (cancel: CancellationException) {
            checking = false
            throw cancel
        } catch (error: Throwable) {
            if (error is AccountApiException && error.statusCode == 401) app.session.onUnauthorized()
            false
        }
        checking = false
        lastCheckFailed = !ok
        attempt++
    }
    val exhausted = payable && paymentRecheckDelay(attempt) == null
    // Confetti only for a payment completed now (or a free order just created), not for an old paid order.
    var sawPending by remember { mutableStateOf(false) }
    LaunchedEffect(payable) { if (payable) sawPending = true }

    PpScreen {
        val paying = payingUrl
        if (paying != null) {
            PaymentWebOverlay(paying) {
                payingUrl = null
                lastCheckFailed = false
                attempt = 0
            }
            return@PpScreen
        }
        Column {
            PpTopBar("Status Pembayaran", onBack = app.nav::back)
            when {
                token == null -> SignInPrompt("Masuk untuk melihat pesanan", "Status pembayaranmu tersimpan di akun.")
                current == null && loadError != null -> PpEmptyState(Lucide.ReceiptText, "Gagal memuat pesanan", subtitle = loadError, actionLabel = "Coba Lagi", onAction = { reload++ })
                current == null || view == null -> Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PpSkeleton(Modifier.fillMaxWidth().height(190.dp), PpShapes.card)
                    PpSkeleton(Modifier.fillMaxWidth().height(260.dp), PpShapes.card)
                }
                else -> Column(
                    Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    PaymentStatusCard(view, payable, checking, lastCheckFailed, exhausted, onCheckAgain = { lastCheckFailed = false; attempt = 0 })
                    if (payable) current.expiresAt?.let {
                        Text(
                            "Selesaikan pembayaran sebelum ${formatDate(it, withTime = true)}",
                            style = Pp.type.xs, color = Pp.colors.text,
                            modifier = Modifier.fillMaxWidth().clip(PpShapes.cardSmall).background(Pp.colors.warningSoft).padding(12.dp),
                        )
                    }
                    OrderReceipt(current)
                    if (payable && current.paymentUrl != null) {
                        PpButton("Lanjut ke Pembayaran", { payingUrl = current.paymentUrl }, Modifier.fillMaxWidth(), icon = Lucide.CreditCard)
                    }
                    if (payable) {
                        PpButton("Batalkan Pesanan", { confirmCancel = true }, Modifier.fillMaxWidth(), variant = PpButtonVariant.Ghost, loading = busy)
                    }
                    when (view.status) {
                        OrderStatus.PAID -> PpButton(
                            "Buka Portal Saya",
                            {
                                // Leave the finished checkout: the tab it started from returns to the product, not this receipt.
                                app.nav.back()
                                app.nav.switchTab(PortalRoute)
                            },
                            Modifier.fillMaxWidth(),
                        )
                        OrderStatus.EXPIRED, OrderStatus.FAILED, OrderStatus.CANCELLED ->
                            PpButton("Lihat Riwayat Pesanan", { app.nav.replace(OrdersRoute) }, Modifier.fillMaxWidth(), variant = PpButtonVariant.Secondary)
                        else -> Unit
                    }
                    Text("Terima kasih telah berbelanja di Pintar Pintar.", style = Pp.type.xs, color = Pp.colors.text3, modifier = Modifier.align(Alignment.CenterHorizontally))
                }
            }
        }
        if (view?.tone == PaymentTone.Success && (sawPending || route.pay)) PpConfetti()
        if (confirmCancel && current != null) {
            PpSheet({ confirmCancel = false }, title = "Batalkan pesanan ini?") {
                Text("Pesanan ${current.orderNumber} akan dibatalkan dan tidak bisa dibayar lagi.", style = Pp.type.sm, color = Pp.colors.text2)
                PpButton("Ya, Batalkan Pesanan", {
                    confirmCancel = false
                    val t = token ?: return@PpButton
                    busy = true
                    scope.launch {
                        try {
                            app.graph.orders.cancel(t, current.id)
                            order = app.graph.orders.detail(t, current.id)
                            app.message("Pesanan dibatalkan")
                        } catch (cancel: CancellationException) {
                            throw cancel
                        } catch (error: Throwable) {
                            app.message(if (error is AccountApiException && error.statusCode == 400) ORDER_NOT_CANCELLABLE else userMessage(error))
                            reload++
                        } finally {
                            busy = false
                        }
                    }
                }, Modifier.fillMaxWidth(), variant = PpButtonVariant.Danger)
                PpButton("Kembali", { confirmCancel = false }, Modifier.fillMaxWidth(), variant = PpButtonVariant.Secondary)
            }
        }
    }
}

/** Receipt lines of an order: number, date, every item, subtotal, discount, service fee, codes and total. */
@Composable
private fun OrderReceipt(order: OrderDetail) {
    PpCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PpText("Rincian Pesanan", Pp.type.h3, heading = true)
            PaymentLine("No. Pesanan", order.orderNumber, strong = true)
            PaymentLine("Tanggal", formatDate(order.createdAt, withTime = true))
            order.paymentMethodLabel?.let { PaymentLine("Metode", it) }
            order.paidAt?.let { PaymentLine("Dibayar", formatDate(it, withTime = true)) }
            PpDivider(inset = 0.dp)
            order.items.forEach { item -> ReceiptItem(item.title, listOfNotNull(orderTypeLabel(item.type), item.merchantName).joinToString(" · "), item.price) }
            PpDivider(inset = 0.dp)
            PaymentLine("Subtotal", formatRupiah(order.subtotal))
            if (order.discountAmount > 0) PaymentLine("Diskon", "- ${formatRupiah(order.discountAmount)}", Pp.colors.success)
            if (order.platformFeeAmount > 0) PaymentLine("Biaya layanan", formatRupiah(order.platformFeeAmount))
            if (order.codes.isNotEmpty()) PaymentLine("Kode voucher", order.codes.joinToString(", ") { it.code })
            PpDivider(inset = 0.dp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Total", style = Pp.type.bodyStrong, color = Pp.colors.text, modifier = Modifier.weight(1f))
                Text(formatPrice(order.totalAmount), style = Pp.type.price, color = Pp.colors.primary)
            }
        }
    }
}

@Composable
private fun ColumnScope.ReceiptItem(title: String, meta: String, price: Double) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f)) {
            Text(title, style = Pp.type.smStrong, color = Pp.colors.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(meta, style = Pp.type.xs, color = Pp.colors.text2)
        }
        Text(formatPrice(price), style = Pp.type.sm, color = Pp.colors.text)
    }
}
