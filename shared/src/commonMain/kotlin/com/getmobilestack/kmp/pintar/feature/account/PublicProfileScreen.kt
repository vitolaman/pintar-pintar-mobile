package com.getmobilestack.kmp.pintar.feature.account

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Award
import com.composables.icons.lucide.BookOpen
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.UserX
import com.getmobilestack.kmp.pintar.account.PublicProfile
import com.getmobilestack.kmp.pintar.app.LoadContent
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.MerchantStoreRoute
import com.getmobilestack.kmp.pintar.app.PublicProfileRoute
import com.getmobilestack.kmp.pintar.app.rememberLoad
import com.getmobilestack.kmp.pintar.designsystem.BadgeTone
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpAvatar
import com.getmobilestack.kmp.pintar.designsystem.PpBadge
import com.getmobilestack.kmp.pintar.designsystem.PpCard
import com.getmobilestack.kmp.pintar.designsystem.PpDivider
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState
import com.getmobilestack.kmp.pintar.designsystem.PpGroup
import com.getmobilestack.kmp.pintar.designsystem.PpHero
import com.getmobilestack.kmp.pintar.designsystem.PpListRow
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpSkeleton
import com.getmobilestack.kmp.pintar.designsystem.PpText
import com.getmobilestack.kmp.pintar.designsystem.PpTopBar
import com.getmobilestack.kmp.pintar.designsystem.formatDate
import com.getmobilestack.kmp.pintar.designsystem.staggerIn
import com.getmobilestack.kmp.pintar.text.UserText

/** A user's public profile (`GET /api/v1/users/{user_id}/profile`), open without signing in. */
@Composable
fun PublicProfileScreen(route: PublicProfileRoute) {
    val app = LocalApp.current
    val loaded = rememberLoad(route.userId) { app.graph.profiles.publicProfile(route.userId) }
    LoadContent(loaded, loading = {
        PpScreen {
            Column {
                PpTopBar("Profil", onBack = app.nav::back)
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { repeat(5) { PpSkeleton(Modifier.fillMaxWidth().height(64.dp)) } }
            }
        }
    }) { profile ->
        if (profile == null) {
            PpScreen {
                Column {
                    PpTopBar("Profil", onBack = app.nav::back)
                    PpEmptyState(Lucide.UserX, "Profil tidak ditemukan.", Modifier.padding(top = 48.dp), subtitle = "Tautan profil ini salah atau akunnya sudah tidak aktif.")
                }
            }
        } else {
            ProfileContent(profile)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileContent(profile: PublicProfile) {
    val app = LocalApp.current
    PpScreen {
        LazyColumn(contentPadding = PaddingValues(bottom = 32.dp)) {
            item(key = "hero") {
                PpHero {
                    HeroBar(title = "Profil", onBack = app.nav::back)
                    Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Box(Modifier.size(68.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)).padding(3.dp)) {
                                PpAvatar(profile.name, size = 62.dp, imageUrl = profile.avatarUrl)
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                PpText(profile.name, Pp.type.h2, Color.White, maxLines = 2, heading = true)
                                PpBadge(if (profile.isMentor) "Mentor" else "Member", BadgeTone.OnImage)
                            }
                        }
                        profile.headline?.takeIf { it.isNotBlank() }?.let { Text(it, style = Pp.type.smStrong, color = Color.White) }
                        profile.memberSince?.let { Text("Member sejak ${formatDate(it).substringAfter(' ')}", style = Pp.type.xs, color = Color.White.copy(alpha = 0.85f)) }
                    }
                }
            }
            item(key = "about") {
                Column(Modifier.padding(16.dp).staggerIn(0), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    profile.bio?.takeIf { it.isNotBlank() }?.let {
                        PpCard(Modifier.fillMaxWidth()) { UserText(it, style = Pp.type.sm, color = Pp.colors.text, linkColor = Pp.colors.primary) }
                    }
                    GroupLabel("Statistik Pembelajaran")
                    val stats = listOf(
                        profile.learning.bootcamps to "Bootcamp diikuti",
                        profile.learning.videoClasses to "Kelas video diikuti",
                        profile.learning.digitalProducts to "Produk digital dibeli",
                        profile.learning.certificates to "Sertifikat diperoleh",
                    )
                    stats.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { (value, label) ->
                                PpCard(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                                    Column {
                                        Text(value.toString(), style = Pp.type.h2, color = Pp.colors.text)
                                        Text(label, style = Pp.type.xs, color = Pp.colors.text2, minLines = 2, maxLines = 2)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (profile.isMentor) {
                item(key = "mentor") {
                    Column(Modifier.padding(horizontal = 16.dp).staggerIn(1), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        GroupLabel("Keahlian")
                        val skills = profile.mentor?.expertise.orEmpty()
                        if (skills.isEmpty()) Text("Belum ada keahlian.", style = Pp.type.sm, color = Pp.colors.text2)
                        else FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { skills.forEach { PpBadge(it, BadgeTone.Blue) } }
                        GroupLabel("Kelas Mentor")
                        if (profile.teachingClasses.isEmpty()) Text("Belum ada riwayat mengajar.", style = Pp.type.sm, color = Pp.colors.text2)
                        else PpGroup {
                            profile.teachingClasses.forEachIndexed { i, cls ->
                                if (i > 0) PpDivider()
                                val years = "${cls.startYear ?: "-"} – ${cls.endYear ?: "Sekarang"}"
                                val merchant = cls.merchant
                                PpListRow(
                                    cls.title,
                                    subtitle = listOfNotNull(merchant?.name, years, if (cls.status == "active") "Aktif" else "Tidak aktif").joinToString(" · "),
                                    icon = Lucide.BookOpen,
                                    showChevron = merchant != null,
                                    onClick = merchant?.let { m -> { app.nav.open(MerchantStoreRoute(m.id)) } },
                                )
                            }
                        }
                    }
                }
            }
            item(key = "certificates") {
                Column(Modifier.padding(horizontal = 16.dp).padding(top = 16.dp).staggerIn(2), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GroupLabel("Sertifikat")
                    if (profile.certificates.isEmpty()) Text("Belum ada sertifikat.", style = Pp.type.sm, color = Pp.colors.text2)
                    else PpGroup {
                        profile.certificates.forEachIndexed { i, cert ->
                            if (i > 0) PpDivider()
                            PpListRow(
                                cert.classTitle,
                                subtitle = listOfNotNull(cert.issuer, cert.number ?: "Nomor belum tersedia", cert.issuedOn?.let { formatDate(it) } ?: "Tanggal belum tersedia").joinToString(" · "),
                                icon = Lucide.Award,
                                tone = BadgeTone.Green,
                                showChevron = false,
                            )
                        }
                    }
                }
            }
        }
    }
}
