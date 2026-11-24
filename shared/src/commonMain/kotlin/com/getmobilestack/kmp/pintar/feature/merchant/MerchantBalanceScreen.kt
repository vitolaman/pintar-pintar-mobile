package com.getmobilestack.kmp.pintar.feature.merchant

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ArrowDownLeft
import com.composables.icons.lucide.ArrowUpRight
import com.composables.icons.lucide.Eye
import com.composables.icons.lucide.EyeOff
import com.composables.icons.lucide.Landmark
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.ReceiptText
import com.composables.icons.lucide.Wallet
import com.getmobilestack.kmp.pintar.app.Load
import com.getmobilestack.kmp.pintar.app.LoadContent
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.rememberLoad
import com.getmobilestack.kmp.pintar.app.userMessage
import com.getmobilestack.kmp.pintar.dashboard.MerchantWallet
import com.getmobilestack.kmp.pintar.dashboard.MinimumWithdrawal
import com.getmobilestack.kmp.pintar.dashboard.PayoutAccount
import com.getmobilestack.kmp.pintar.dashboard.WithdrawalFee
import com.getmobilestack.kmp.pintar.designsystem.BadgeTone
import com.getmobilestack.kmp.pintar.designsystem.FloatingNavSpace
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpBadge
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.designsystem.PpButtonVariant
import com.getmobilestack.kmp.pintar.designsystem.PpCard
import com.getmobilestack.kmp.pintar.designsystem.PpChip
import com.getmobilestack.kmp.pintar.designsystem.PpChipRow
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState
import com.getmobilestack.kmp.pintar.designsystem.PpHero
import com.getmobilestack.kmp.pintar.designsystem.PpIconButton
import com.getmobilestack.kmp.pintar.designsystem.PpListRow
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpSectionHeader
import com.getmobilestack.kmp.pintar.designsystem.PpSheet
import com.getmobilestack.kmp.pintar.designsystem.PpSkeleton
import com.getmobilestack.kmp.pintar.designsystem.PpTabs
import com.getmobilestack.kmp.pintar.designsystem.PpText
import com.getmobilestack.kmp.pintar.designsystem.PpTextField
import com.getmobilestack.kmp.pintar.designsystem.formatDate
import com.getmobilestack.kmp.pintar.designsystem.formatRupiah
import com.getmobilestack.kmp.pintar.designsystem.staggerIn
import com.getmobilestack.kmp.pintar.designsystem.toneColors
import kotlinx.coroutines.launch

@Composable
fun MerchantBalanceScreen() {
    val app = LocalApp.current
    val repos = rememberMerchantRepos()
    val token = app.session.token
    var refresh by remember { mutableIntStateOf(0) }
    val wallet = rememberLoad(token, refresh) { repos.wallet.wallet(token ?: error("signed out")) }
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val type = listOf("all", "income", "withdraw")[filter]
    val history = rememberPaged(token, type, refresh) { page ->
        repos.wallet.history(token ?: error("signed out"), page, type).let { it.data to it.meta.totalPages }
    }
    var visible by rememberSaveable { mutableStateOf(false) }
    var withdrawing by remember { mutableStateOf(false) }

    PpScreen(lightStatusIcons = true) {
        if (token == null) { SignInRequired(); return@PpScreen }
        LazyColumn(contentPadding = PaddingValues(bottom = FloatingNavSpace + 16.dp)) {
            item(key = "hero") {
                PpHero {
                    Row(
                        Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).height(60.dp).padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PpText("Saldo", Pp.type.h3.copy(fontSize = Pp.type.title.fontSize), Color.White, heading = true, modifier = Modifier.weight(1f))
                        PpIconButton(if (visible) Lucide.EyeOff else Lucide.Eye, if (visible) "Sembunyikan saldo" else "Tampilkan saldo", { visible = !visible }, glass = true)
                    }
                    Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Sisa Saldo", style = Pp.type.sm, color = Color.White.copy(alpha = 0.85f))
                        val w = (wallet.state as? Load.Ready)?.value
                        if (w == null) PpSkeleton(Modifier.size(200.dp, 38.dp)) else MaskedAmount(w.earningBalance, visible, Pp.type.display.copy(fontSize = Pp.type.display.fontSize * 1.1f), Color.White)
                        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlassFigure("Saldo Tersedia", w?.settledBalance, visible, Modifier.weight(1f))
                            GlassFigure("Dalam Kliring", w?.clearingBalance, visible, Modifier.weight(1f))
                        }
                        PpButton(
                            "Tarik Saldo", { withdrawing = true }, Modifier.fillMaxWidth().padding(top = 12.dp),
                            variant = PpButtonVariant.OnHero, icon = Lucide.ArrowUpRight, enabled = w != null,
                        )
                    }
                }
            }
            item(key = "totals") {
                (wallet.state as? Load.Ready)?.value?.let { w ->
                    Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TotalCard("Total Pendapatan", w.lifetimeEarnings, Lucide.ArrowDownLeft, BadgeTone.Green, Modifier.weight(1f).staggerIn(0))
                        TotalCard("Berhasil Ditarik", w.totalWithdrawn, Lucide.Landmark, BadgeTone.Purple, Modifier.weight(1f).staggerIn(1))
                    }
                }
                if (wallet.state is Load.Failed) LoadContent(wallet, loading = {}) {}
            }
            item(key = "rules") {
                PpCard(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp).fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Ketentuan penarikan", style = Pp.type.smStrong, color = Pp.colors.text)
                        Text(
                            "Minimal ${formatRupiah(MinimumWithdrawal.toDouble())} dari Saldo Tersedia, biaya ${formatRupiah(WithdrawalFee.toDouble())} per penarikan, diproses manual oleh tim Pintar Pintar.",
                            style = Pp.type.sm, color = Pp.colors.text2,
                        )
                    }
                }
            }
            item(key = "history-head") {
                PpSectionHeader("Riwayat Saldo")
                PpTabs(listOf("Semua", "Masuk", "Penarikan"), filter, { filter = it })
            }
            if (history.initialLoading) {
                items(3) { PpSkeleton(Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().height(64.dp), RoundedCornerShape(16.dp)) }
            } else if (history.items.isEmpty()) {
                item(key = "empty") {
                    if (history.error != null) PpEmptyState(Lucide.Wallet, "Gagal memuat riwayat", subtitle = history.error, actionLabel = "Coba Lagi", onAction = history.refresh)
                    else PpEmptyState(Lucide.ReceiptText, "Belum ada riwayat", subtitle = "Pendapatan dan penarikan Anda akan tampil di sini.")
                }
            } else {
                item(key = "history-top") { androidx.compose.foundation.layout.Spacer(Modifier.height(8.dp)) }
                itemsIndexed(history.items, key = { _, e -> e.type + e.id }) { index, entry ->
                    val income = entry.type == "income"
                    PpCard(Modifier.padding(horizontal = 16.dp, vertical = 5.dp).fillMaxWidth().staggerIn(index), padding = PaddingValues(0.dp)) {
                        PpListRow(
                            entry.description.ifBlank { if (income) "Penjualan" else "Penarikan" },
                            subtitle = formatDate(entry.occurredAt, withTime = true),
                            icon = if (income) Lucide.ArrowDownLeft else Lucide.ArrowUpRight,
                            tone = if (income) BadgeTone.Green else BadgeTone.Purple,
                            trailing = {
                                Column(horizontalAlignment = Alignment.End) {
                                    Text((if (income) "+" else "-") + formatRupiah(entry.amount), style = Pp.type.bodyStrong, color = if (income) Pp.colors.success else Pp.colors.text)
                                    if (!income) withdrawalStatus(entry.status).let { (label, tone) -> PpBadge(label, tone) }
                                }
                            },
                        )
                    }
                }
                item(key = "history-footer") { PagedFooter(history) }
            }
        }
    }
    val readyWallet = (wallet.state as? Load.Ready)?.value
    if (withdrawing && readyWallet != null) {
        WithdrawSheet(readyWallet, onDismiss = { withdrawing = false }, onDone = { withdrawing = false; refresh++ })
    }
}

private fun withdrawalStatus(status: String): Pair<String, BadgeTone> = when (status) {
    "success" -> "Berhasil" to BadgeTone.Green
    "failed" -> "Gagal" to BadgeTone.Red
    else -> "Diproses" to BadgeTone.Amber
}

@Composable
private fun GlassFigure(label: String, amount: Double?, visible: Boolean, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.14f)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = Pp.type.xs, color = Color.White.copy(alpha = 0.85f))
        if (amount == null) PpSkeleton(Modifier.size(90.dp, 18.dp)) else MaskedAmount(amount, visible, Pp.type.bodyStrong, Color.White)
    }
}

@Composable
private fun TotalCard(label: String, amount: Double, icon: androidx.compose.ui.graphics.vector.ImageVector, tone: BadgeTone, modifier: Modifier) {
    PpCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val (bg, fg) = toneColors(tone)
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(bg), contentAlignment = Alignment.Center) { Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp)) }
            Text(formatRupiah(amount), style = Pp.type.bodyStrong, color = Pp.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(label, style = Pp.type.xs, color = Pp.colors.text2)
        }
    }
}

/**
 * "Tarik Saldo" sheet: primary payout account, amount with quick chips, live validation against the
 * withdrawable balance and the backend minimum, and the fee/transfer breakdown before confirming.
 */
@Composable
fun WithdrawSheet(wallet: MerchantWallet, onDismiss: () -> Unit, onDone: () -> Unit) {
    val app = LocalApp.current
    val repos = rememberMerchantRepos()
    val scope = rememberCoroutineScope()
    val accounts = rememberLoad(app.session.token) { repos.wallet.payoutAccounts(app.session.token ?: error("signed out")) }
    var amountText by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var selectedAccount by remember { mutableStateOf<PayoutAccount?>(null) }
    val available = wallet.settledBalance.toLong()
    val amount = amountText.filter(Char::isDigit).take(12).toLongOrNull() ?: 0L
    val error = when {
        amountText.isEmpty() -> null
        amount < MinimumWithdrawal -> "Minimal penarikan ${formatRupiah(MinimumWithdrawal.toDouble())}."
        amount > available -> "Melebihi Saldo Tersedia (${formatRupiah(available.toDouble())})."
        else -> null
    }
    PpSheet(onDismiss, title = "Tarik Saldo") {
        Text("Saldo Tersedia ${formatRupiah(available.toDouble())}", style = Pp.type.sm, color = Pp.colors.text2)
        LoadContent(accounts, loading = { PpSkeleton(Modifier.fillMaxWidth().height(64.dp), RoundedCornerShape(16.dp)) }) { list ->
            val account = selectedAccount ?: list.firstOrNull { it.isPrimary } ?: list.firstOrNull()
            if (account == null) {
                PpEmptyState(Lucide.Landmark, "Belum ada rekening", subtitle = "Tambahkan rekening pencairan di website terlebih dahulu.")
                WebsiteRow("Kelola Rekening", "Pengaturan merchant di website", "merchant/settings", Lucide.Landmark)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    list.forEach { acc ->
                        val on = acc.id == account.id
                        PpCard(Modifier.fillMaxWidth(), onClick = { selectedAccount = acc }, onClickLabel = "Pilih ${acc.bankName}", padding = PaddingValues(0.dp), color = if (on) Pp.colors.primarySoft else null) {
                            PpListRow(
                                "${acc.bankName} ${acc.maskedNumber}",
                                subtitle = acc.holderName,
                                icon = Lucide.Landmark,
                                showChevron = false,
                                trailing = { if (acc.isPrimary) PpBadge("Utama", BadgeTone.Blue) },
                            )
                        }
                    }
                    PpTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter(Char::isDigit).take(12) },
                        label = "Nominal penarikan",
                        placeholder = "Contoh: 500000",
                        keyboardType = KeyboardType.Number,
                        error = error,
                        hint = if (amount > 0) "Ditulis: ${formatRupiah(amount.toDouble())}" else null,
                    )
                    PpChipRow {
                        listOf(MinimumWithdrawal, 500_000L, available).distinct().filter { it in MinimumWithdrawal..available }.forEach { value ->
                            PpChip(if (value == available) "Semua" else formatRupiah(value.toDouble()), amount == value, { amountText = value.toString() })
                        }
                    }
                    if (amount >= MinimumWithdrawal && error == null) {
                        PpCard(Modifier.fillMaxWidth(), color = Pp.colors.surface2) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Line("Nominal", formatRupiah(amount.toDouble()))
                                Line("Biaya penarikan", "-" + formatRupiah(WithdrawalFee.toDouble()))
                                Line("Diterima", formatRupiah((amount - WithdrawalFee).toDouble()), strong = true)
                            }
                        }
                    }
                    PpButton(
                        "Ajukan Penarikan",
                        onClick = {
                            val token = app.requireToken() ?: return@PpButton
                            busy = true
                            scope.launch {
                                runCatching { repos.wallet.withdraw(token, amount, account.id) }
                                    .onSuccess { app.message("Penarikan ${formatRupiah(it.amount)} diajukan"); onDone() }
                                    .onFailure { app.message(userMessage(it)) }
                                busy = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = amount >= MinimumWithdrawal && error == null,
                        loading = busy,
                    )
                }
            }
        }
    }
}

@Composable
private fun Line(label: String, value: String, strong: Boolean = false) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, style = Pp.type.sm, color = Pp.colors.text2, modifier = Modifier.weight(1f))
        Text(value, style = if (strong) Pp.type.bodyStrong else Pp.type.sm, color = Pp.colors.text)
    }
}
