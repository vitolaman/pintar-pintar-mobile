package com.getmobilestack.kmp.pintar.feature.account

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Bell
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ExternalLink
import com.composables.icons.lucide.FileText
import com.composables.icons.lucide.KeyRound
import com.composables.icons.lucide.LogOut
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Moon
import com.composables.icons.lucide.Palette
import com.composables.icons.lucide.ShieldCheck
import com.composables.icons.lucide.Sun
import com.composables.icons.lucide.SunMoon
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.TriangleAlert
import com.composables.icons.lucide.UserRound
import com.composables.icons.lucide.UserX
import com.getmobilestack.kmp.pintar.account.AccountProfile
import com.getmobilestack.kmp.pintar.app.BlockedUsersRoute
import com.getmobilestack.kmp.pintar.app.DeleteAccountRoute
import com.getmobilestack.kmp.pintar.app.ForgotPasswordRoute
import com.getmobilestack.kmp.pintar.app.PortalRoute
import com.getmobilestack.kmp.pintar.app.LoadContent
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.NotificationSettingsRoute
import com.getmobilestack.kmp.pintar.app.ProfileEditRoute
import com.getmobilestack.kmp.pintar.app.SecuritySettingsRoute
import com.getmobilestack.kmp.pintar.app.ThemeSettingsRoute
import com.getmobilestack.kmp.pintar.app.WebConfig
import com.getmobilestack.kmp.pintar.app.rememberLoad
import com.getmobilestack.kmp.pintar.designsystem.BadgeTone
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpAvatar
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.designsystem.PpButtonVariant
import com.getmobilestack.kmp.pintar.designsystem.PpCard
import com.getmobilestack.kmp.pintar.designsystem.PpDivider
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState
import com.getmobilestack.kmp.pintar.designsystem.PpGroup
import com.getmobilestack.kmp.pintar.designsystem.PpListRow
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpSheet
import com.getmobilestack.kmp.pintar.designsystem.PpSkeleton
import com.getmobilestack.kmp.pintar.designsystem.PpSwitchRow
import com.getmobilestack.kmp.pintar.designsystem.PpText
import com.getmobilestack.kmp.pintar.designsystem.PpTextField
import com.getmobilestack.kmp.pintar.designsystem.PpTopBar
import com.getmobilestack.kmp.pintar.designsystem.ThemeMode
import com.getmobilestack.kmp.pintar.designsystem.formatDate
import com.getmobilestack.kmp.pintar.designsystem.pressable
import com.getmobilestack.kmp.pintar.designsystem.staggerIn
import com.getmobilestack.kmp.pintar.designsystem.toneColors
import kotlinx.coroutines.launch

/** Simple scrolling page with a top bar, for settings lists. */
@Composable
private fun SettingsPage(title: String, content: @Composable () -> Unit) {
    val app = LocalApp.current
    PpScreen {
        Column(Modifier.fillMaxSize()) {
            PpTopBar(title, onBack = app.nav::back)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) { content() }
        }
    }
}

@Composable
fun SettingsScreen() {
    val app = LocalApp.current
    val uri = LocalUriHandler.current
    val session by app.session.session.collectAsState()
    SettingsPage("Pengaturan") {
        PpGroup(Modifier.staggerIn(0)) {
            if (session != null) {
                PpListRow("Profil", subtitle = "Nama, foto, kontak, dan bio", icon = Lucide.UserRound, onClick = { app.nav.open(ProfileEditRoute) })
                PpDivider()
                PpListRow("Notifikasi", subtitle = "Email yang ingin kamu terima", icon = Lucide.Bell, tone = BadgeTone.Amber, onClick = { app.nav.open(NotificationSettingsRoute) })
                PpDivider()
                PpListRow("Keamanan Akun", subtitle = "Kata sandi dan sesi aktif", icon = Lucide.ShieldCheck, tone = BadgeTone.Green, onClick = { app.nav.open(SecuritySettingsRoute) })
                PpDivider()
                PpListRow("Pengguna Diblokir", subtitle = "Kelola akun yang kontennya disembunyikan", icon = Lucide.UserX, tone = BadgeTone.Red, onClick = { app.nav.open(BlockedUsersRoute) })
                PpDivider()
            }
            PpListRow("Tampilan", subtitle = "Terang, gelap, atau otomatis", icon = Lucide.Palette, tone = BadgeTone.Purple, onClick = { app.nav.open(ThemeSettingsRoute) })
        }
        Column(Modifier.staggerIn(1), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            GroupLabel("Hukum & Privasi")
            PpGroup {
                PpListRow("Kebijakan Privasi", subtitle = "Pengelolaan dan perlindungan data pribadi", icon = Lucide.ShieldCheck, tone = BadgeTone.Blue, onClick = { uri.openUri(WebConfig.url("privasi")) })
                PpDivider()
                PpListRow("Syarat & Ketentuan", subtitle = "Ketentuan layanan dan aturan komunitas", icon = Lucide.FileText, onClick = { uri.openUri(WebConfig.url("syarat")) })
            }
        }
        if (session != null) {
            PpGroup(Modifier.staggerIn(2)) {
                PpListRow("Hapus Akun", subtitle = "Menonaktifkan akun secara permanen", icon = Lucide.Trash2, tone = BadgeTone.Red, onClick = { app.nav.open(DeleteAccountRoute) })
            }
        }
    }
}

private val learnerPreferences = listOf(
    "email_order_paid" to "Akses kelas & produk aktif",
    "email_learner_announcement" to "Pengumuman pembelajaran",
    "email_application_submitted" to "Lamaran mentor terkirim",
    "email_merchant_registered" to "Pendaftaran merchant",
    "email_pro_paid" to "Status langganan Pro",
)
private val mentorPreferences = listOf(
    "email_interview_scheduled" to "Jadwal wawancara",
    "email_application_result" to "Hasil lamaran",
    "email_mentor_announcement" to "Pengumuman merchant",
)
private val merchantPreferences = listOf(
    "email_new_sale" to "Transaksi baru",
    "email_new_applicant" to "Lamaran baru",
    "email_merchant_announcement" to "Pengumuman mentor",
    "email_cashflow_success" to "Pembaruan saldo",
)

/** Preference groups shown for a profile: learner always, mentor and merchant only for those roles. */
internal fun preferenceGroups(profile: AccountProfile?): List<Pair<String, List<Pair<String, String>>>> = buildList {
    add("Belajar & Akun" to learnerPreferences)
    if (profile?.isMentor == true) add("Mentor" to mentorPreferences)
    if (profile?.isMerchant == true) add("Merchant" to merchantPreferences)
}

@Composable
fun NotificationSettingsScreen() {
    val app = LocalApp.current
    val profile by app.session.profile.collectAsState()
    val loaded = rememberLoad(app.session.token) { app.requireToken()?.let { app.graph.accountSettings.notificationPreferences(it) } ?: emptyMap() }
    var edits by remember { mutableStateOf<Map<String, Boolean>>(emptyMap()) }
    val submit = rememberSubmit()
    LoadContent(loaded, frame = { body -> SettingsPage("Notifikasi") { body() } }, loading = {
        repeat(5) { PpSkeleton(Modifier.fillMaxWidth().height(52.dp)) }
    }) { stored ->
        val values = stored + edits
        FormScreen("Notifikasi", "Simpan Pengaturan", busy = submit.busy, primaryEnabled = edits.isNotEmpty(), onPrimary = {
            val token = app.requireToken() ?: return@FormScreen
            submit.launch {
                app.graph.accountSettings.updateNotificationPreferences(token, values)
                loaded.update { values }
                edits = emptyMap()
                app.message("Pengaturan notifikasi disimpan")
            }
        }) {
            Text("Pilih email yang ingin kamu terima dari Pintar Pintar.", style = Pp.type.sm, color = Pp.colors.text2)
            StatusBanner(submit.error)
            preferenceGroups(profile).forEach { (title, items) ->
                GroupLabel(title)
                PpGroup {
                    items.forEachIndexed { i, (key, label) ->
                        if (i > 0) PpDivider(inset = 16.dp)
                        PpSwitchRow(label, values[key] ?: false, { edits = edits + (key to it) }, enabled = !submit.busy)
                    }
                }
            }
        }
    }
}

@Composable
fun SecuritySettingsScreen() {
    val app = LocalApp.current
    var current by remember { mutableStateOf("") }
    var next by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var confirmSessions by remember { mutableStateOf(false) }
    val submit = rememberSubmit()
    val strength = passwordStrength(next)
    val nextError = if (next.isNotEmpty() && (next.length < 8 || next.none(Char::isDigit))) "Minimal 8 karakter dan mengandung angka." else null
    val confirmError = if (confirm.isNotEmpty() && confirm != next) "Konfirmasi tidak sama." else null
    val canChange = current.isNotBlank() && next.length in 8..128 && next.any(Char::isDigit) && confirm == next

    SettingsPage("Keamanan Akun") {
        StatusBanner(submit.error)
        PpCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IconTile(Lucide.KeyRound, BadgeTone.Blue)
                    PpText("Ubah Kata Sandi", Pp.type.h3, heading = true)
                }
                PpTextField(current, { current = it.take(128) }, label = "Kata Sandi Saat Ini", password = true, enabled = !submit.busy)
                PpTextField(next, { next = it.take(128) }, label = "Kata Sandi Baru", password = true, error = nextError, enabled = !submit.busy)
                if (next.isNotEmpty()) {
                    val (label, fraction, tone) = strength
                    val color by animateColorAsState(toneColors(tone).second, label = "strength")
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)).background(Pp.colors.surface2)) {
                            Box(Modifier.fillMaxWidth(fraction).height(6.dp).clip(RoundedCornerShape(50)).background(color))
                        }
                        Text("Kekuatan: $label", style = Pp.type.xs, color = Pp.colors.text2)
                    }
                }
                PpTextField(confirm, { confirm = it.take(128) }, label = "Konfirmasi Kata Sandi Baru", password = true, error = confirmError, enabled = !submit.busy)
                PpButton("Ubah Kata Sandi", {
                    val session = app.session.session.value ?: return@PpButton
                    submit.launch {
                        val token = app.graph.accountSettings.changePassword(session.token, current, next)
                        app.session.replaceSession(session.copy(token = token))
                        current = ""; next = ""; confirm = ""
                        app.message("Kata sandi diperbarui")
                    }
                }, Modifier.fillMaxWidth(), enabled = canChange, loading = submit.busy)
                Text("Daftar lewat Google dan belum punya kata sandi?", style = Pp.type.sm, color = Pp.colors.text2)
                PpButton("Buat Kata Sandi lewat Email", { app.nav.open(ForgotPasswordRoute) }, Modifier.fillMaxWidth(), variant = PpButtonVariant.Soft, enabled = !submit.busy)
            }
        }
        PpCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IconTile(Lucide.LogOut, BadgeTone.Amber)
                    PpText("Sesi Aktif", Pp.type.h3, heading = true)
                }
                Text("Keluar dari semua perangkat lain yang sedang masuk ke akun kamu. Perangkat ini tetap masuk.", style = Pp.type.sm, color = Pp.colors.text2)
                PpButton("Akhiri Sesi Lain", { confirmSessions = true }, Modifier.fillMaxWidth(), variant = PpButtonVariant.Secondary, icon = Lucide.LogOut, enabled = !submit.busy)
            }
        }
    }
    if (confirmSessions) {
        PpSheet(onDismiss = { confirmSessions = false }, title = "Akhiri sesi lain?") {
            Text("Perangkat lain harus masuk kembali dengan kata sandi kamu.", style = Pp.type.sm, color = Pp.colors.text2)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PpButton("Batal", { confirmSessions = false }, Modifier.weight(1f), variant = PpButtonVariant.Secondary)
                PpButton("Akhiri", {
                    confirmSessions = false
                    val session = app.session.session.value ?: return@PpButton
                    submit.launch {
                        val token = app.graph.accountSettings.endOtherSessions(session.token)
                        app.session.replaceSession(session.copy(token = token))
                        app.message("Sesi di perangkat lain diakhiri")
                    }
                }, Modifier.weight(1f))
            }
        }
    }
}

/** Rough strength label for the password meter: (label, bar fraction, tone). */
internal fun passwordStrength(password: String): Triple<String, Float, BadgeTone> {
    var score = 0
    if (password.length >= 8) score++
    if (password.length >= 12) score++
    if (password.any(Char::isDigit)) score++
    if (password.any(Char::isUpperCase) && password.any(Char::isLowerCase)) score++
    if (password.any { !it.isLetterOrDigit() }) score++
    return when {
        score <= 1 -> Triple("lemah", 0.3f, BadgeTone.Red)
        score <= 3 -> Triple("sedang", 0.6f, BadgeTone.Amber)
        else -> Triple("kuat", 1f, BadgeTone.Green)
    }
}

@Composable
private fun IconTile(icon: ImageVector, tone: BadgeTone) {
    val (bg, fg) = toneColors(tone)
    Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(bg), contentAlignment = Alignment.Center) { Icon(icon, null, tint = fg, modifier = Modifier.size(19.dp)) }
}

@Composable
fun ThemeSettingsScreen() {
    val app = LocalApp.current
    val mode by app.session.theme.collectAsState()
    SettingsPage("Tampilan") {
        Text("Tema berlaku langsung di seluruh aplikasi.", style = Pp.type.sm, color = Pp.colors.text2)
        listOf(
            Triple(ThemeMode.Light, "Terang", Lucide.Sun) to "Latar terang untuk siang hari",
            Triple(ThemeMode.Dark, "Gelap", Lucide.Moon) to "Nyaman di mata saat malam",
            Triple(ThemeMode.System, "Otomatis", Lucide.SunMoon) to "Mengikuti pengaturan ponsel",
        ).forEachIndexed { i, (option, description) ->
            val (value, label, icon) = option
            val on = mode == value
            val c = Pp.colors
            val border by animateColorAsState(if (on) c.primary else Color.Transparent, label = "themeBorder")
            PpCard(
                Modifier.fillMaxWidth().staggerIn(i).border(2.dp, border, RoundedCornerShape(22.dp)).semantics { selected = on },
                onClick = { app.session.setTheme(value) },
                onClickLabel = "Pilih tema $label",
                padding = PaddingValues(14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    ThemePreview(value)
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(icon, null, tint = c.primary, modifier = Modifier.size(18.dp))
                            Text(label, style = Pp.type.bodyStrong, color = c.text)
                        }
                        Text(description, style = Pp.type.sm, color = c.text2)
                    }
                    Box(
                        Modifier.size(26.dp).clip(RoundedCornerShape(50)).background(if (on) c.primary else Color.Transparent).border(2.dp, if (on) c.primary else c.border, RoundedCornerShape(50)),
                        contentAlignment = Alignment.Center,
                    ) { if (on) Icon(Lucide.Check, null, tint = Color.White, modifier = Modifier.size(16.dp)) }
                }
            }
        }
    }
}

/** Miniature phone showing the theme's background, card and hero colours. */
@Composable
private fun ThemePreview(mode: ThemeMode) {
    val light = Color(0xFFF1F5FF) to Color.White
    val dark = Color(0xFF050B1A) to Color(0xFF0E1730)
    val shape = RoundedCornerShape(12.dp)
    Box(Modifier.size(54.dp, 72.dp).clip(shape).border(1.dp, Pp.colors.border, shape)) {
        Row(Modifier.fillMaxSize()) {
            listOf(if (mode == ThemeMode.Dark) dark else light, if (mode == ThemeMode.Light) light else dark).forEach { (bg, card) ->
                Column(Modifier.weight(1f).fillMaxSize().background(bg).padding(4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(Modifier.fillMaxWidth().height(18.dp).clip(RoundedCornerShape(5.dp)).background(Pp.colors.hero))
                    Box(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(4.dp)).background(card))
                    Box(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(4.dp)).background(card))
                }
            }
        }
    }
}

@Composable
fun DeleteAccountScreen() {
    val app = LocalApp.current
    val uri = LocalUriHandler.current
    var typed by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf(false) }
    val submit = rememberSubmit()
    val phrase = "HAPUS AKUN"
    SettingsPage("Hapus Akun") {
        PpCard(Modifier.fillMaxWidth(), color = Pp.colors.dangerSoft) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Lucide.TriangleAlert, null, tint = Pp.colors.danger, modifier = Modifier.size(24.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PpText("Tindakan ini tidak bisa dibatalkan", Pp.type.bodyStrong, Pp.colors.danger, heading = true)
                    Text(
                        "Akun kamu akan langsung dinonaktifkan, semua sesi aktif keluar, email dibebaskan untuk pendaftaran baru, dan profil Merchant atau Mentor terkait menjadi tidak aktif.",
                        style = Pp.type.sm, color = Pp.colors.text,
                    )
                    Text(
                        "Akses kelas pembeli, riwayat transaksi dan pencairan, sertifikat yang sudah terbit, ulasan, postingan komunitas, lamaran kerja beserta CV, dan berkas terunggah tetap tersimpan sesuai kebijakan retensi. Selesaikan penarikan saldo terlebih dahulu sebelum melanjutkan.",
                        style = Pp.type.xs, color = Pp.colors.text2,
                    )
                    Text(
                        "Untuk bantuan manual atau permintaan hak data pribadi (UU PDP), hubungi info@pintarpintar.id.",
                        style = Pp.type.xs, color = Pp.colors.text2,
                    )
                }
            }
        }
        PpGroup {
            PpListRow(
                "Informasi Penghapusan Akun",
                subtitle = "Lihat rincian data yang dihapus dan dipertahankan",
                icon = Lucide.ExternalLink,
                tone = BadgeTone.Blue,
                onClick = { uri.openUri(WebConfig.url("hapus-akun")) },
            )
        }
        StatusBanner(submit.error)
        PpTextField(typed, { typed = it.uppercase().take(20) }, label = "Ketik $phrase untuk melanjutkan", placeholder = phrase, enabled = !submit.busy)
        PpButton("Hapus Akun Saya", { confirm = true }, Modifier.fillMaxWidth(), variant = PpButtonVariant.Danger, icon = Lucide.Trash2, enabled = typed == phrase && !submit.busy, loading = submit.busy)
    }
    if (confirm) {
        PpSheet(onDismiss = { confirm = false }, title = "Hapus akun sekarang?") {
            Text("Kamu akan keluar dan tidak bisa masuk lagi dengan akun ini.", style = Pp.type.sm, color = Pp.colors.text2)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PpButton("Batal", { confirm = false }, Modifier.weight(1f), variant = PpButtonVariant.Secondary)
                PpButton("Hapus", {
                    confirm = false
                    val token = app.requireToken() ?: return@PpButton
                    submit.launch {
                        app.graph.accountSettings.deleteAccount(token)
                        app.session.signOut()
                        app.nav.resetTo(PortalRoute)
                        app.message("Akun kamu sudah dihapus")
                    }
                }, Modifier.weight(1f), variant = PpButtonVariant.Danger)
            }
        }
    }
}

@Composable
fun BlockedUsersScreen() {
    val app = LocalApp.current
    val session by app.session.session.collectAsState()
    val token = session?.token
    val scope = rememberCoroutineScope()
    var unblockingId by remember { mutableStateOf<String?>(null) }

    if (token == null) {
        SettingsPage("Pengguna Diblokir") {
            PpEmptyState(
                Lucide.UserX,
                "Masuk terlebih dahulu",
                subtitle = "Daftar pengguna yang kamu blokir hanya tersedia saat akun sedang masuk.",
                actionLabel = "Masuk",
                onAction = { app.requireToken() },
            )
        }
        return
    }

    val loaded = rememberLoad(token, app.moderationRevision) { app.graph.community.blockedUsers(token) }
    LoadContent(loaded, frame = { body -> SettingsPage("Pengguna Diblokir") { body() } }, loading = {
        repeat(3) { PpSkeleton(Modifier.fillMaxWidth().height(64.dp)) }
    }) { users ->
        SettingsPage("Pengguna Diblokir") {
            Text(
                "Konten komunitas dan diskusi kelas dari pengguna di bawah ini disembunyikan dari tampilan kamu.",
                style = Pp.type.sm,
                color = Pp.colors.text2,
            )
            if (users.isEmpty()) {
                PpEmptyState(
                    Lucide.ShieldCheck,
                    "Belum ada pengguna diblokir",
                    subtitle = "Akun yang kamu blokir di Komunitas atau Diskusi Kelas akan muncul di sini.",
                )
            } else {
                PpGroup {
                    users.forEachIndexed { index, user ->
                        if (index > 0) PpDivider()
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            PpAvatar(user.name, size = 40.dp, imageUrl = user.avatarUrl)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(user.name, style = Pp.type.bodyStrong, color = Pp.colors.text)
                                Text("Diblokir ${formatDate(user.blockedAt)}", style = Pp.type.xs, color = Pp.colors.text2)
                            }
                            PpButton(
                                "Buka Blokir",
                                onClick = {
                                    if (unblockingId != null) return@PpButton
                                    unblockingId = user.userId
                                    scope.launch {
                                        runCatching { app.graph.community.unblockUser(token, user.userId) }
                                            .onSuccess {
                                                loaded.update { list -> list.filterNot { it.userId == user.userId } }
                                                app.notifyModerationChanged()
                                                app.message("Blokir untuk ${user.name} dibuka")
                                            }
                                            .onFailure { app.failure(it, "Gagal membuka blokir. Coba lagi.") }
                                        unblockingId = null
                                    }
                                },
                                variant = PpButtonVariant.Soft,
                                small = true,
                                loading = unblockingId == user.userId,
                                enabled = unblockingId == null || unblockingId == user.userId,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Option pill row used by forms (single choice). */
@Composable
fun ChoiceCard(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, description: String? = null) {
    val c = Pp.colors
    val border by animateColorAsState(if (selected) c.primary else c.border, label = "choice")
    Row(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) c.primarySoft else c.surface)
            .border(1.5.dp, border, RoundedCornerShape(16.dp))
            .pressable(onClick, role = Role.RadioButton, label = label)
            .semantics { this.selected = selected }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(20.dp).clip(RoundedCornerShape(50)).border(2.dp, if (selected) c.primary else c.border, RoundedCornerShape(50)), contentAlignment = Alignment.Center) {
            if (selected) Box(Modifier.size(10.dp).clip(RoundedCornerShape(50)).background(c.primary))
        }
        Column(Modifier.weight(1f)) {
            Text(label, style = Pp.type.smStrong, color = c.text)
            description?.let { Text(it, style = Pp.type.xs, color = c.text2) }
        }
    }
}

