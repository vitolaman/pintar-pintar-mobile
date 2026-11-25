package com.getmobilestack.kmp.pintar.feature.merchant

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.CreditCard
import com.composables.icons.lucide.Crown
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.ShieldCheck
import com.getmobilestack.kmp.pintar.account.AccountApiException
import com.getmobilestack.kmp.pintar.app.LocalApp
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
import com.getmobilestack.kmp.pintar.designsystem.formatRupiah
import com.getmobilestack.kmp.pintar.designsystem.pressable
import com.getmobilestack.kmp.pintar.feature.discover.PaymentLine
import com.getmobilestack.kmp.pintar.feature.discover.PaymentStatusCard
import com.getmobilestack.kmp.pintar.feature.discover.PaymentWebOverlay
import com.getmobilestack.kmp.pintar.shopping.OrderStatus
import com.getmobilestack.kmp.pintar.shopping.PRO_PAYMENT_WAITING_MESSAGE
import com.getmobilestack.kmp.pintar.shopping.PaymentTone
import com.getmobilestack.kmp.pintar.shopping.ProPaymentWaitingException
import com.getmobilestack.kmp.pintar.shopping.ProPlan
import com.getmobilestack.kmp.pintar.shopping.ProPreview
import com.getmobilestack.kmp.pintar.shopping.ProReceipt
import com.getmobilestack.kmp.pintar.shopping.ProReceiptStore
import com.getmobilestack.kmp.pintar.shopping.ProSubscription
import com.getmobilestack.kmp.pintar.shopping.paymentRecheckDelay
import com.getmobilestack.kmp.pintar.shopping.paymentStatusView
import com.getmobilestack.kmp.pintar.shopping.proPaymentApplied
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Pro subscription for a merchant (web `/payment?type=pro`): current status, renewal plans with the backend
 * preview, the Duitku payment in the app, and the latest checkout made on this device. Pro has no check-payment
 * route, so a pending checkout is confirmed by polling the subscription until it changes.
 */
@Composable
fun ProSubscriptionScreen() {
    val app = LocalApp.current
    val session by app.session.session.collectAsState()
    val profile by app.session.profile.collectAsState()
    val token = session?.token
    val accountId = profile?.id
    val receipts = remember { ProReceiptStore(app.session.preferences) }
    val scope = rememberCoroutineScope()

    var subscription by remember { mutableStateOf<ProSubscription?>(null) }
    var plans by remember { mutableStateOf<List<ProPlan>?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var preview by remember { mutableStateOf<ProPreview?>(null) }
    var previewError by remember { mutableStateOf<String?>(null) }
    var receipt by remember(accountId) { mutableStateOf(accountId?.let { receipts.load(it) }) }
    var payingUrl by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var waiting by remember { mutableStateOf(false) }
    var confirmCancel by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    var checking by remember { mutableStateOf(false) }
    var lastCheckFailed by remember { mutableStateOf(false) }
    var justPaid by remember { mutableStateOf(false) }
    val now by produceState(currentEpochMillis()) {
        while (true) { delay(15_000); value = currentEpochMillis() }
    }

    fun store(next: ProReceipt) {
        receipt = next
        accountId?.let { receipts.save(it, next) }
    }

    LaunchedEffect(token, reload) {
        if (token == null) return@LaunchedEffect
        loadError = null
        try {
            subscription = app.graph.pro.subscription(token)
            val list = app.graph.pro.plans(token)
            plans = list
            if (selectedId == null || list.none { it.id == selectedId }) selectedId = list.firstOrNull()?.id
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Throwable) {
            if (error is AccountApiException && error.statusCode == 401) app.session.onUnauthorized()
            loadError = userMessage(error)
        }
    }
    LaunchedEffect(token, selectedId) {
        val plan = selectedId ?: return@LaunchedEffect
        if (token == null) return@LaunchedEffect
        preview = null
        previewError = null
        try {
            preview = app.graph.pro.preview(token, plan)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Throwable) {
            previewError = (error as? AccountApiException)?.message ?: userMessage(error)
        }
    }

    val current = receipt
    val view = current?.let { paymentStatusView(it.checkout.status, it.checkout.expiresAt, now) }
    val payable = current?.checkout?.status == OrderStatus.PENDING.apiValue && view?.status == OrderStatus.PENDING
    val polling = payable && payingUrl == null && token != null
    LaunchedEffect(polling, attempt) {
        if (!polling || token == null) return@LaunchedEffect
        val wait = paymentRecheckDelay(attempt) ?: return@LaunchedEffect
        delay(wait)
        checking = true
        val ok = try {
            val latest = app.graph.pro.subscription(token)
            subscription = latest
            receipt?.let { r ->
                if (proPaymentApplied(r, latest)) {
                    store(r.copy(checkout = r.checkout.copy(status = OrderStatus.PAID.apiValue)))
                    justPaid = true
                    app.message("Pembayaran Pro berhasil")
                }
            }
            true
        } catch (cancel: CancellationException) {
            checking = false
            throw cancel
        } catch (error: Throwable) {
            false
        }
        checking = false
        lastCheckFailed = !ok
        attempt++
    }
    val exhausted = payable && paymentRecheckDelay(attempt) == null

    fun buy() {
        val t = app.requireToken() ?: return
        val plan = preview ?: return
        busy = true
        waiting = false
        scope.launch {
            try {
                val before = subscription
                val checkout = app.graph.pro.checkout(t, plan.planId)
                store(ProReceipt(checkout, plan.planName, plan.durationMonths, before?.proUntil, before?.isPro == true, before?.current?.id))
                attempt = 0
                lastCheckFailed = false
                when {
                    checkout.status == OrderStatus.PAID.apiValue -> { justPaid = true; reload++ }
                    checkout.status == OrderStatus.PENDING.apiValue && checkout.paymentUrl != null -> payingUrl = checkout.paymentUrl
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: ProPaymentWaitingException) {
                waiting = true
            } catch (error: Throwable) {
                if (error is AccountApiException && error.statusCode == 401) app.session.onUnauthorized()
                app.message((error as? AccountApiException)?.message ?: userMessage(error))
            } finally {
                busy = false
            }
        }
    }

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
            PpTopBar("Langganan Pro", onBack = app.nav::back)
            when {
                token == null -> PpEmptyState(Lucide.Crown, "Masuk ke akun merchant", subtitle = "Langganan Pro terhubung ke toko kamu.")
                subscription == null && loadError != null -> PpEmptyState(Lucide.Crown, "Gagal memuat langganan", subtitle = loadError, actionLabel = "Coba Lagi", onAction = { reload++ })
                subscription == null -> Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PpSkeleton(Modifier.fillMaxWidth().height(140.dp), PpShapes.card)
                    PpSkeleton(Modifier.fillMaxWidth().height(220.dp), PpShapes.card)
                }
                else -> Column(
                    Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SubscriptionCard(subscription!!)
                    if (current != null && view != null && (payable || justPaid)) {
                        PaymentStatusCard(
                            view, payable, checking, lastCheckFailed, exhausted,
                            onCheckAgain = { lastCheckFailed = false; attempt = 0 },
                            description = if (view.tone == PaymentTone.Success) "Pembayaran Pro kamu sudah kami terima." else view.description,
                            failedText = "Status langganan belum bisa dipastikan. Kami akan mencoba lagi otomatis.",
                            exhaustedText = "Status langganan belum berubah. Kalau kamu sudah membayar, tunggu beberapa menit lalu periksa lagi.",
                        )
                        ProReceiptCard(current)
                        if (payable) {
                            current.checkout.expiresAt?.let {
                                Text(
                                    "Batas pembayaran: ${formatDate(it, withTime = true)}", style = Pp.type.xs, color = Pp.colors.text,
                                    modifier = Modifier.fillMaxWidth().clip(PpShapes.cardSmall).background(Pp.colors.warningSoft).padding(12.dp),
                                )
                            }
                            current.checkout.paymentUrl?.let { url ->
                                PpButton("Lanjut ke Pembayaran", { payingUrl = url }, Modifier.fillMaxWidth(), icon = Lucide.CreditCard)
                            }
                            PpButton("Batalkan Pembayaran", { confirmCancel = true }, Modifier.fillMaxWidth(), variant = PpButtonVariant.Ghost, loading = busy)
                        }
                    }
                    if (!payable) {
                        PlanPicker(plans, selectedId, preview, previewError, busy, onSelect = { selectedId = it; waiting = false }, onBuy = ::buy)
                    }
                    if (waiting) WaitingNotice(receipt?.takeIf { payable }, onPay = { url -> payingUrl = url }, onCancel = { confirmCancel = true })
                }
            }
        }
        if (justPaid) PpConfetti()
        val target = current
        if (confirmCancel && target != null) {
            PpSheet({ confirmCancel = false }, title = "Batalkan pembayaran Pro?") {
                Text("Checkout ${target.checkout.transactionNumber} akan dibatalkan. Setelah itu kamu bisa membuat checkout baru.", style = Pp.type.sm, color = Pp.colors.text2)
                PpButton("Ya, Batalkan Pembayaran", {
                    confirmCancel = false
                    val t = token ?: return@PpButton
                    busy = true
                    scope.launch {
                        try {
                            app.graph.pro.cancel(t, target.checkout.transactionId)
                            store(target.copy(checkout = target.checkout.copy(status = OrderStatus.CANCELLED.apiValue)))
                            waiting = false
                            app.message("Pembayaran Pro dibatalkan")
                        } catch (cancel: CancellationException) {
                            throw cancel
                        } catch (error: Throwable) {
                            app.message((error as? AccountApiException)?.message ?: userMessage(error))
                            // Not cancellable any more (paid, expired or cancelled elsewhere): stop offering it.
                            if (error is AccountApiException && error.statusCode in setOf(400, 404)) {
                                store(target.copy(checkout = target.checkout.copy(status = "closed")))
                                waiting = false
                            }
                        } finally {
                            busy = false
                            reload++
                        }
                    }
                }, Modifier.fillMaxWidth(), variant = PpButtonVariant.Danger)
                PpButton("Kembali", { confirmCancel = false }, Modifier.fillMaxWidth(), variant = PpButtonVariant.Secondary)
            }
        }
    }
}

@Composable
private fun SubscriptionCard(status: ProSubscription) {
    val c = Pp.colors
    PpCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(c.primarySoft), contentAlignment = Alignment.Center) {
                    Icon(Lucide.Crown, null, tint = c.primary)
                }
                Column(Modifier.weight(1f)) {
                    PpText("Pintar Pintar Pro", Pp.type.h3, heading = true)
                    Text(
                        when {
                            status.isPro -> "Pro aktif" + (status.proUntil?.let { " sampai ${formatDate(it)}" } ?: "")
                            status.inGrace -> "Masa tenggang" + (status.graceUntil?.let { " sampai ${formatDate(it)}" } ?: "")
                            else -> "Pro tidak aktif"
                        },
                        style = Pp.type.sm, color = c.text2,
                    )
                }
                PpBadge(if (status.isPro) "Aktif" else if (status.inGrace) "Tenggang" else "Tidak aktif", if (status.isPro) BadgeTone.Green else if (status.inGrace) BadgeTone.Amber else BadgeTone.Neutral)
            }
            status.current?.planName?.let { PaymentLine("Paket", it) }
            status.upcoming.forEach { period -> PaymentLine(period.planName ?: "Pro", "${formatDate(period.startsAt)} – ${formatDate(period.endsAt)}") }
        }
    }
}

@Composable
private fun ProReceiptCard(receipt: ProReceipt) {
    PpCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PpText(receipt.planName, Pp.type.h3, heading = true)
            PaymentLine("Masa langganan", "${receipt.durationMonths} bulan")
            PaymentLine("No. transaksi", receipt.checkout.transactionNumber, strong = true)
            PaymentLine("Tanggal", formatDate(receipt.checkout.createdAt, withTime = true))
            PpDivider(inset = 0.dp)
            PaymentLine("Harga paket", formatRupiah(receipt.checkout.amount))
            if (receipt.checkout.discountAmount > 0) PaymentLine("Diskon", "- ${formatRupiah(receipt.checkout.discountAmount)}", Pp.colors.success)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Total pembayaran", style = Pp.type.bodyStrong, color = Pp.colors.text, modifier = Modifier.weight(1f))
                Text(formatRupiah(receipt.checkout.totalAmount), style = Pp.type.price, color = Pp.colors.primary)
            }
        }
    }
}

@Composable
private fun PlanPicker(
    plans: List<ProPlan>?,
    selectedId: String?,
    preview: ProPreview?,
    previewError: String?,
    busy: Boolean,
    onSelect: (String) -> Unit,
    onBuy: () -> Unit,
) {
    val c = Pp.colors
    PpCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PpText("Pilih paket Pro", Pp.type.h3, heading = true)
            when {
                plans == null -> PpSkeleton(Modifier.fillMaxWidth().height(64.dp))
                plans.isEmpty() -> Text("Belum ada paket Pro yang tersedia.", style = Pp.type.sm, color = c.text2)
                else -> plans.forEach { plan ->
                    val on = plan.id == selectedId
                    Row(
                        Modifier.fillMaxWidth().clip(PpShapes.cardSmall)
                            .border(if (on) 2.dp else 1.dp, if (on) c.primary else c.border, PpShapes.cardSmall)
                            .background(if (on) c.primarySoft else c.surface)
                            .pressable({ onSelect(plan.id) }, role = Role.RadioButton, label = plan.name)
                            .semantics { selected = on }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            Modifier.size(22.dp).clip(CircleShape).background(if (on) c.primary else c.surface).border(2.dp, if (on) c.primary else c.border, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) { if (on) Icon(Lucide.Check, null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(14.dp)) }
                        Column(Modifier.weight(1f)) {
                            Text(plan.name, style = Pp.type.bodyStrong, color = c.text)
                            Text("${plan.durationMonths} bulan", style = Pp.type.xs, color = c.text2)
                        }
                        Text(formatRupiah(plan.price), style = Pp.type.smStrong, color = c.primary)
                    }
                }
            }
            previewError?.let { Text(it, style = Pp.type.xs, color = c.danger) }
            preview?.let { p ->
                PpDivider(inset = 0.dp)
                PaymentLine("${p.planName} · ${p.durationMonths} bulan", formatRupiah(p.basePrice))
                if (p.discountAmount > 0) PaymentLine("Diskon", "- ${formatRupiah(p.discountAmount)}", c.success)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Total", style = Pp.type.bodyStrong, color = c.text, modifier = Modifier.weight(1f))
                    Text(formatRupiah(p.totalAmount), style = Pp.type.price, color = c.primary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Lucide.ShieldCheck, null, tint = c.success, modifier = Modifier.size(15.dp))
                    Text("Metode pembayaran dipilih di halaman pembayaran Duitku.", style = Pp.type.xs, color = c.text2)
                }
            }
            PpButton(
                "Lanjutkan Pembayaran Pro", onBuy, Modifier.fillMaxWidth(),
                enabled = preview != null && preview.planId == selectedId, loading = busy,
            )
        }
    }
}

/** 409 on checkout: continue or cancel the waiting payment when this device made it, otherwise explain. */
@Composable
private fun WaitingNotice(receipt: ProReceipt?, onPay: (String) -> Unit, onCancel: () -> Unit) {
    val c = Pp.colors
    Column(
        Modifier.fillMaxWidth().clip(PpShapes.card).background(c.warningSoft).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(PRO_PAYMENT_WAITING_MESSAGE, style = Pp.type.smStrong, color = c.text)
        if (receipt != null) {
            Text(
                "${receipt.planName} · ${formatRupiah(receipt.checkout.totalAmount)}" + (receipt.checkout.expiresAt?.let { " · bayar sebelum ${formatDate(it, withTime = true)}" } ?: ""),
                style = Pp.type.xs, color = c.text,
            )
            receipt.checkout.paymentUrl?.let { url -> PpButton("Lanjut ke Pembayaran", { onPay(url) }, Modifier.fillMaxWidth(), icon = Lucide.CreditCard) }
            PpButton("Batalkan Pembayaran", onCancel, Modifier.fillMaxWidth(), variant = PpButtonVariant.Secondary)
        } else {
            Text(
                "Rincian pembayaran itu tidak tersimpan di perangkat ini. Bayar lewat tombol Bayar sekarang di email pembayaran Pro yang kami kirim, atau tunggu sampai batas waktu pembayarannya berakhir lalu coba lagi.",
                style = Pp.type.xs, color = c.text,
            )
        }
    }
}
