package com.getmobilestack.kmp.pintar.feature.account

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.Award
import com.composables.icons.lucide.BookOpen
import com.composables.icons.lucide.Briefcase
import com.composables.icons.lucide.ClipboardList
import com.composables.icons.lucide.FileText
import com.composables.icons.lucide.GraduationCap
import com.composables.icons.lucide.LifeBuoy
import com.composables.icons.lucide.LogIn
import com.composables.icons.lucide.LogOut
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Palette
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Presentation
import com.composables.icons.lucide.Settings
import com.composables.icons.lucide.ShieldCheck
import com.composables.icons.lucide.Store
import com.composables.icons.lucide.UserPlus
import com.getmobilestack.kmp.pintar.account.AccountProfile
import com.getmobilestack.kmp.pintar.account.LearningItem
import com.getmobilestack.kmp.pintar.app.AppScope
import com.getmobilestack.kmp.pintar.app.ApplicationsRoute
import com.getmobilestack.kmp.pintar.app.CertificatesRoute
import com.getmobilestack.kmp.pintar.app.HelpRoute
import com.getmobilestack.kmp.pintar.app.JobsRoute
import com.getmobilestack.kmp.pintar.app.LearningHistoryRoute
import com.getmobilestack.kmp.pintar.app.Load
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.LoginRoute
import com.getmobilestack.kmp.pintar.app.MentorRegisterRoute
import com.getmobilestack.kmp.pintar.app.MerchantRegisterRoute
import com.getmobilestack.kmp.pintar.app.PortalRoute
import com.getmobilestack.kmp.pintar.app.ProfileEditRoute
import com.getmobilestack.kmp.pintar.app.RegisterRoute
import com.getmobilestack.kmp.pintar.app.SettingsRoute
import com.getmobilestack.kmp.pintar.app.ThemeSettingsRoute
import com.getmobilestack.kmp.pintar.app.WebConfig
import com.getmobilestack.kmp.pintar.app.Workspace
import com.getmobilestack.kmp.pintar.app.rememberLoad
import com.getmobilestack.kmp.pintar.app.rootOf
import com.getmobilestack.kmp.pintar.designsystem.BadgeTone
import com.getmobilestack.kmp.pintar.designsystem.FloatingNavSpace
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpAvatar
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.designsystem.PpButtonVariant
import com.getmobilestack.kmp.pintar.designsystem.PpDivider
import com.getmobilestack.kmp.pintar.designsystem.PpGroup
import com.getmobilestack.kmp.pintar.designsystem.PpHero
import com.getmobilestack.kmp.pintar.designsystem.PpIconButton
import com.getmobilestack.kmp.pintar.designsystem.PpListRow
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpSkeleton
import com.getmobilestack.kmp.pintar.designsystem.PpText
import com.getmobilestack.kmp.pintar.designsystem.formatDate
import com.getmobilestack.kmp.pintar.designsystem.staggerIn
import com.getmobilestack.kmp.resources.Res
import com.getmobilestack.kmp.resources.logo_pintar
import org.jetbrains.compose.resources.painterResource

@Composable
fun AccountScreen() {
    val app = LocalApp.current
    val session by app.session.session.collectAsState()
    val profile by app.session.profile.collectAsState()
    val learning = rememberLoad(session?.token) { session?.token?.let { app.graph.account.getLearning(it) } ?: emptyList() }

    PpScreen {
        LazyColumn(contentPadding = PaddingValues(bottom = FloatingNavSpace + 16.dp)) {
            item(key = "hero") {
                if (session == null) SignedOutHero() else ProfileHero(profile, (learning.state as? Load.Ready)?.value)
            }
            if (session == null) {
                item(key = "visitor") {
                    val uri = LocalUriHandler.current
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        PpGroup {
                            PpListRow("Tampilan", subtitle = "Terang, gelap, atau otomatis", icon = Lucide.Palette, tone = BadgeTone.Purple, onClick = { app.nav.open(ThemeSettingsRoute) })
                            PpDivider()
                            PpListRow("Pusat Bantuan", subtitle = "Pertanyaan umum seputar Pintar Pintar", icon = Lucide.LifeBuoy, onClick = { app.nav.open(HelpRoute) })
                        }
                        PpGroup {
                            PpListRow("Kebijakan Privasi", subtitle = "Pengelolaan dan perlindungan data pribadi", icon = Lucide.ShieldCheck, tone = BadgeTone.Blue, onClick = { uri.openUri(WebConfig.url("privasi")) })
                            PpDivider()
                            PpListRow("Syarat & Ketentuan", subtitle = "Ketentuan layanan dan aturan komunitas", icon = Lucide.FileText, onClick = { uri.openUri(WebConfig.url("syarat")) })
                        }
                    }
                }
            } else {
                item(key = "activity") {
                    Column(Modifier.padding(horizontal = 16.dp).padding(top = 18.dp).staggerIn(1), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GroupLabel("Aktivitas")
                        PpGroup {
                            PpListRow("Riwayat Kelas & Produk", subtitle = "Kelas, bootcamp, dan produk yang kamu ikuti", icon = Lucide.BookOpen, onClick = { app.nav.open(LearningHistoryRoute) })
                            PpDivider()
                            PpListRow("Sertifikat Saya", icon = Lucide.Award, tone = BadgeTone.Green, onClick = { app.nav.open(CertificatesRoute) })
                            PpDivider()
                            PpListRow("Lamaran Saya", subtitle = "Pantau status lamaran mentor kamu", icon = Lucide.ClipboardList, tone = BadgeTone.Purple, onClick = { app.nav.open(ApplicationsRoute) })
                        }
                    }
                }
                item(key = "workspace") {
                    Column(Modifier.padding(horizontal = 16.dp).padding(top = 18.dp).staggerIn(2), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GroupLabel("Ruang Kerja")
                        WorkspaceGroup(app, profile)
                    }
                }
                item(key = "more") {
                    Column(Modifier.padding(horizontal = 16.dp).padding(top = 18.dp).staggerIn(3), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GroupLabel("Lainnya")
                        PpGroup {
                            PpListRow("Pengaturan", icon = Lucide.Settings, onClick = { app.nav.open(SettingsRoute) })
                            PpDivider()
                            PpListRow("Pusat Bantuan", icon = Lucide.LifeBuoy, onClick = { app.nav.open(HelpRoute) })
                            PpDivider()
                            PpListRow("Keluar", icon = Lucide.LogOut, tone = BadgeTone.Red, showChevron = false, onClick = { signOut(app) })
                        }
                    }
                }
            }
            item(key = "footer") {
                Text("Pintar Pintar", style = Pp.type.xs, color = Pp.colors.text3, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 20.dp))
            }
        }
    }
}

fun signOut(app: AppScope) {
    app.session.signOut()
    app.nav.resetTo(PortalRoute)
    app.message("Kamu sudah keluar")
}

@Composable
private fun WorkspaceGroup(app: AppScope, profile: AccountProfile?) {
    PpGroup {
        if (profile == null) {
            Box(Modifier.padding(16.dp)) { PpSkeleton(Modifier.fillMaxWidth().height(44.dp)) }
            return@PpGroup
        }
        if (profile.isMerchant) {
            PpListRow(
                "Mode Merchant", subtitle = "Kelas, produk, penjualan, dan saldo", icon = Lucide.Store,
                onClick = { if (app.session.switchWorkspace(Workspace.Merchant)) app.nav.resetTo(rootOf(Workspace.Merchant)) },
            )
        } else {
            PpListRow("Daftar jadi Merchant", subtitle = "Jual kelas, bootcamp, dan produk digital", icon = Lucide.Store, onClick = { app.nav.open(MerchantRegisterRoute) })
        }
        PpDivider()
        if (profile.isMentor) {
            PpListRow(
                "Mode Mentor", subtitle = "Kelas yang kamu ajar, diskusi, dan lamaran", icon = Lucide.Presentation, tone = BadgeTone.Purple,
                onClick = { if (app.session.switchWorkspace(Workspace.Mentor)) app.nav.resetTo(rootOf(Workspace.Mentor)) },
            )
        } else {
            PpListRow("Daftar jadi Mentor", subtitle = "Ajar kelas dan bootcamp dari merchant", icon = Lucide.GraduationCap, tone = BadgeTone.Purple, onClick = { app.nav.open(MentorRegisterRoute) })
        }
    }
}

@Composable
private fun ProfileHero(profile: AccountProfile?, learning: List<LearningItem>?) {
    val app = LocalApp.current
    PpHero {
        HeroBar(title = "Akun") { PpIconButton(Lucide.Settings, "Pengaturan", { app.nav.open(SettingsRoute) }, glass = true) }
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.size(68.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)).padding(3.dp)) {
                    if (profile != null) PpAvatar(profile.name, size = 62.dp, imageUrl = profile.avatarUrl)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (profile == null) {
                        PpSkeleton(Modifier.size(160.dp, 22.dp))
                    } else {
                        PpText(profile.name, Pp.type.h2, Color.White, maxLines = 1, heading = true)
                        Text(
                            profile.memberSince?.let { "Member sejak ${formatDate(it).substringAfter(' ')}" } ?: profile.email,
                            style = Pp.type.sm, color = Color.White.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                PpButton(null, { app.nav.open(ProfileEditRoute) }, variant = PpButtonVariant.OnHero, icon = Lucide.Pencil, small = true, contentDescription = "Edit profil")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val stats = learning?.let { items ->
                    listOf(
                        items.count { it.itemType == "bootcamp" } to "Bootcamp",
                        items.count { it.itemType == "kelas" || it.itemType == "class" } to "Kelas Video",
                        items.count { it.itemType == "digital" } to "Produk Digital",
                    )
                }
                repeat(3) { i ->
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.14f)).padding(vertical = 10.dp).semantics(mergeDescendants = true) {},
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (stats == null) PpSkeleton(Modifier.size(28.dp, 20.dp))
                        else {
                            Text(stats[i].first.toString(), style = Pp.type.h3, color = Color.White)
                            Text(stats[i].second, style = Pp.type.xs, color = Color.White.copy(alpha = 0.85f), maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SignedOutHero() {
    val app = LocalApp.current
    PpHero {
        HeroBar(title = "Akun")
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp, top = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.clip(RoundedCornerShape(14.dp)).background(Color.White).padding(horizontal = 10.dp, vertical = 6.dp)) {
                Image(painterResource(Res.drawable.logo_pintar), "Pintar Pintar", Modifier.height(34.dp))
            }
            PpText("Belajar, berkarya, dan berkembang", Pp.type.h2, Color.White, heading = true)
            Text("Masuk untuk melihat kelas, progres belajar, dan sertifikat kamu.", style = Pp.type.sm, color = Color.White.copy(alpha = 0.85f), textAlign = TextAlign.Center)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PpButton("Masuk", { app.nav.open(LoginRoute) }, Modifier.weight(1f), variant = PpButtonVariant.OnHero, icon = Lucide.LogIn)
                PpButton("Daftar", { app.nav.open(RegisterRoute) }, Modifier.weight(1f), variant = PpButtonVariant.Soft, icon = Lucide.UserPlus)
            }
        }
    }
}

/** Title row inside a hero: optional glass back button, white title, glass actions, status bar inset. */
@Composable
fun HeroBar(title: String, onBack: (() -> Unit)? = null, actions: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).height(60.dp).padding(horizontal = if (onBack != null) 8.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (onBack != null) PpIconButton(Lucide.ArrowLeft, "Kembali", onBack, glass = true)
        PpText(title, Pp.type.h3, Color.White, Modifier.weight(1f), heading = true)
        actions()
    }
}
