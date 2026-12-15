package com.getmobilestack.kmp.pintar.feature.merchant

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Crown
import com.composables.icons.lucide.Lucide
import com.getmobilestack.kmp.pintar.app.LoadContent
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.rememberLoad
import com.getmobilestack.kmp.pintar.designsystem.BadgeTone
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpBadge
import com.getmobilestack.kmp.pintar.designsystem.PpCard
import com.getmobilestack.kmp.pintar.designsystem.PpDivider
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpShapes
import com.getmobilestack.kmp.pintar.designsystem.PpSkeleton
import com.getmobilestack.kmp.pintar.designsystem.PpText
import com.getmobilestack.kmp.pintar.designsystem.PpTopBar
import com.getmobilestack.kmp.pintar.designsystem.formatDate
import com.getmobilestack.kmp.pintar.shopping.ProSubscription

/** Read-only Pro subscription status for a merchant (active, grace, upcoming and past periods). */
@Composable
fun ProSubscriptionScreen() {
    val app = LocalApp.current
    val session by app.session.session.collectAsState()
    val token = session?.token

    PpScreen {
        Column {
            PpTopBar("Langganan Pro", onBack = app.nav::back)
            if (token == null) {
                PpEmptyState(Lucide.Crown, "Masuk ke akun merchant", subtitle = "Status langganan Pro terhubung ke toko kamu.")
                return@Column
            }
            val subscription = rememberLoad(token) { app.graph.pro.subscription(token) }
            LoadContent(
                subscription,
                loading = {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        PpSkeleton(Modifier.fillMaxWidth().height(140.dp), PpShapes.card)
                        PpSkeleton(Modifier.fillMaxWidth().height(120.dp), PpShapes.card)
                    }
                },
            ) { status ->
                Column(
                    Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SubscriptionCard(status)
                    if (status.history.isNotEmpty()) {
                        PpCard(Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                PpText("Riwayat Periode", Pp.type.h3, heading = true)
                                status.history.forEachIndexed { index, period ->
                                    if (index > 0) PpDivider(inset = 0.dp)
                                    StatusLine(
                                        period.planName ?: "Pro",
                                        "${formatDate(period.startsAt)} – ${formatDate(period.endsAt)}",
                                    )
                                }
                            }
                        }
                    }
                }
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
                PpBadge(
                    if (status.isPro) "Aktif" else if (status.inGrace) "Tenggang" else "Tidak aktif",
                    if (status.isPro) BadgeTone.Green else if (status.inGrace) BadgeTone.Amber else BadgeTone.Neutral,
                )
            }
            status.current?.let { period ->
                PpDivider(inset = 0.dp)
                period.planName?.let { StatusLine("Paket", it) }
                StatusLine("Periode aktif", "${formatDate(period.startsAt)} – ${formatDate(period.endsAt)}")
            }
            if (status.upcoming.isNotEmpty()) {
                PpDivider(inset = 0.dp)
                status.upcoming.forEach { period ->
                    StatusLine(period.planName ?: "Periode berikutnya", "${formatDate(period.startsAt)} – ${formatDate(period.endsAt)}")
                }
            }
        }
    }
}

@Composable
private fun StatusLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, style = Pp.type.sm, color = Pp.colors.text2, modifier = Modifier.weight(1f))
        Text(value, style = Pp.type.smStrong, color = Pp.colors.text)
    }
}
