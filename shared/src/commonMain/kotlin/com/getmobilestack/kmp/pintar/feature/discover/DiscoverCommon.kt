package com.getmobilestack.kmp.pintar.feature.discover

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.LogIn
import com.composables.icons.lucide.Lucide
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.LoginRoute
import com.getmobilestack.kmp.pintar.app.RegisterRoute
import com.getmobilestack.kmp.pintar.designsystem.BadgeTone
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpBadge
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.designsystem.PpButtonVariant
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState
import com.getmobilestack.kmp.pintar.designsystem.PpShapes
import com.getmobilestack.kmp.pintar.designsystem.formatDate
import com.getmobilestack.kmp.pintar.designsystem.formatDecimal
import com.getmobilestack.kmp.pintar.designsystem.formatRupiah
import com.getmobilestack.kmp.pintar.designsystem.ppShadow
import com.getmobilestack.kmp.pintar.shopping.PublicVoucher

/** Shown in place of personal content when the user is signed out. */
@Composable
fun SignInPrompt(title: String, subtitle: String, modifier: Modifier = Modifier) {
    val app = LocalApp.current
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        PpEmptyState(Lucide.LogIn, title, subtitle = subtitle, actionLabel = "Masuk", onAction = { app.nav.open(LoginRoute) })
        PpButton("Belum punya akun? Daftar", { app.nav.open(RegisterRoute) }, variant = PpButtonVariant.Ghost, small = true)
    }
}

/** "Rp 20.000" or "10%" off, capped amount noted for percentages. */
fun voucherValue(v: PublicVoucher): String =
    if (v.discountType == "percentage") "${formatDecimal(v.discountValue)}%" else formatRupiah(v.discountValue).replace("Rp ", "Rp ")

fun voucherTerms(v: PublicVoucher): String = buildList {
    add(v.minimumPurchase?.takeIf { it > 0 }?.let { "Min. belanja ${formatRupiah(it)}" } ?: "Tanpa minimal belanja")
    v.maximumDiscount?.takeIf { it > 0 && v.discountType == "percentage" }?.let { add("maks. ${formatRupiah(it)}") }
}.joinToString(" · ")

fun voucherUntil(v: PublicVoucher): String = v.endsAt?.let { "s/d ${formatDate(it)}" } ?: "Tanpa batas waktu"

/** Ticket-style voucher card of design B: blue stub with the value, notch, details and an action slot. */
@Composable
fun VoucherTicket(v: PublicVoucher, modifier: Modifier = Modifier, selected: Boolean = false, action: @Composable () -> Unit) {
    val c = Pp.colors
    Row(
        modifier
            .fillMaxWidth()
            .height(104.dp)
            .ppShadow(PpShapes.card, c)
            .clip(PpShapes.card)
            .background(c.surface)
            .then(if (selected) Modifier.border(2.dp, c.primary, PpShapes.card) else Modifier)
            .semantics(mergeDescendants = true) { contentDescription = "Voucher ${v.code}, potongan ${voucherValue(v)}, ${voucherTerms(v)}, ${voucherUntil(v)}" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(98.dp).fillMaxHeight().background(c.primaryGradient), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(voucherValue(v), style = Pp.type.title, color = androidx.compose.ui.graphics.Color.White, textAlign = TextAlign.Center, maxLines = 1)
                Text("potongan", style = Pp.type.xs, color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f))
            }
            Box(Modifier.align(Alignment.CenterEnd).offset(x = 9.dp).size(18.dp).clip(CircleShape).background(c.bg))
        }
        Column(Modifier.weight(1f).padding(start = 18.dp, end = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(v.code, style = Pp.type.bodyStrong, color = c.text, maxLines = 1)
            Text("${v.merchantName} · ${voucherTerms(v)}", style = Pp.type.xs, color = c.text2, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(voucherUntil(v), style = Pp.type.xs, color = c.text3, maxLines = 1)
        }
        Box(Modifier.padding(end = 12.dp)) { action() }
    }
}

@Composable
fun ClaimedBadge() = PpBadge("Diklaim", BadgeTone.Green)
