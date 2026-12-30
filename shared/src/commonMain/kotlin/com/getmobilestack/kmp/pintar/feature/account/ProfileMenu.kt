package com.getmobilestack.kmp.pintar.feature.account

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.ArrowLeftRight
import com.composables.icons.lucide.CircleUserRound
import com.composables.icons.lucide.LayoutDashboard
import com.composables.icons.lucide.LogOut
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Menu
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Presentation
import com.composables.icons.lucide.Settings
import com.composables.icons.lucide.Store
import com.composables.icons.lucide.UserRound
import com.getmobilestack.kmp.pintar.account.AccountProfile
import com.getmobilestack.kmp.pintar.account.SavedAccount
import com.getmobilestack.kmp.pintar.app.AccountRoute
import com.getmobilestack.kmp.pintar.app.MentorAccountRoute
import com.getmobilestack.kmp.pintar.app.MerchantMoreRoute
import com.getmobilestack.kmp.pintar.app.MerchantProfileRoute
import com.getmobilestack.kmp.pintar.app.MerchantRegisterRoute
import com.getmobilestack.kmp.pintar.app.SettingsRoute
import com.getmobilestack.kmp.pintar.app.Workspace
import com.getmobilestack.kmp.pintar.designsystem.BadgeTone
import com.getmobilestack.kmp.pintar.designsystem.FloatingNavMargin
import com.getmobilestack.kmp.pintar.designsystem.FloatingNavTop
import com.getmobilestack.kmp.pintar.designsystem.PlatformBackHandler
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpAvatar
import com.getmobilestack.kmp.pintar.designsystem.PpBadge
import com.getmobilestack.kmp.pintar.designsystem.PpDivider
import com.getmobilestack.kmp.pintar.designsystem.PpGroup
import com.getmobilestack.kmp.pintar.designsystem.PpIconButton
import com.getmobilestack.kmp.pintar.designsystem.PpListRow

/**
 * One choice in the account menu that the last tab opens in every mode. The choices mirror the web's dropdown, which
 * is the same in the general, merchant and mentor areas (`components/navbar*.tsx`); each mode adds its own page,
 * which its last tab no longer opens directly (owner, 2026-12-17).
 */
sealed interface ProfileMenuEntry {
    data object Account : ProfileMenuEntry
    data class MerchantProfile(val merchantId: String) : ProfileMenuEntry
    data object MerchantDashboard : ProfileMenuEntry
    data object MerchantMenu : ProfileMenuEntry
    data object MentorDashboard : ProfileMenuEntry
    data object MentorAccount : ProfileMenuEntry
    data object Settings : ProfileMenuEntry
    data object MerchantSignUp : ProfileMenuEntry
    data object SignOut : ProfileMenuEntry
}

/** Where a choice leads. */
sealed interface ProfileDestination {
    /** A tab of the current mode. */
    data class Tab(val route: Any) : ProfileDestination

    /** A page opened over the current screen, without changing mode; back returns to that screen. */
    data class Page(val route: Any) : ProfileDestination

    /** A switch to [workspace], showing [tab] (null: its first tab), like opening a dashboard on the web. */
    data class Mode(val workspace: Workspace, val tab: Any? = null) : ProfileDestination

    data object SignOut : ProfileDestination
}

fun destinationOf(choice: ProfileMenuEntry, workspace: Workspace): ProfileDestination = when (choice) {
    ProfileMenuEntry.Account ->
        if (workspace == Workspace.Learner) ProfileDestination.Tab(AccountRoute) else ProfileDestination.Mode(Workspace.Learner, AccountRoute)
    is ProfileMenuEntry.MerchantProfile -> ProfileDestination.Page(MerchantProfileRoute(choice.merchantId))
    ProfileMenuEntry.MerchantDashboard -> ProfileDestination.Mode(Workspace.Merchant)
    ProfileMenuEntry.MerchantMenu -> ProfileDestination.Tab(MerchantMoreRoute)
    ProfileMenuEntry.MentorDashboard -> ProfileDestination.Mode(Workspace.Mentor)
    ProfileMenuEntry.MentorAccount -> ProfileDestination.Tab(MentorAccountRoute)
    ProfileMenuEntry.Settings -> ProfileDestination.Page(SettingsRoute)
    ProfileMenuEntry.MerchantSignUp -> ProfileDestination.Page(MerchantRegisterRoute)
    ProfileMenuEntry.SignOut -> ProfileDestination.SignOut
}

/**
 * Choices in the web dropdown's order, from the signed-in profile and the active [workspace]. Signed out or before the
 * profile loads ([profile] null) there is only [ProfileMenuEntry.Account], so the tab opens its page directly.
 */
fun profileMenuEntries(profile: AccountProfile?, workspace: Workspace): List<ProfileMenuEntry> = buildList {
    add(ProfileMenuEntry.Account)
    if (profile == null) return@buildList
    val merchantId = profile.merchantId?.takeIf { it.isNotBlank() }
    if (profile.isMerchant && merchantId != null) add(ProfileMenuEntry.MerchantProfile(merchantId))
    if (profile.isMerchant) {
        add(ProfileMenuEntry.MerchantDashboard)
        if (workspace == Workspace.Merchant) add(ProfileMenuEntry.MerchantMenu)
    }
    if (profile.isMentor) {
        add(ProfileMenuEntry.MentorDashboard)
        if (workspace == Workspace.Mentor) add(ProfileMenuEntry.MentorAccount)
    }
    add(ProfileMenuEntry.Settings)
    if (!profile.isMerchant) add(ProfileMenuEntry.MerchantSignUp)
    add(ProfileMenuEntry.SignOut)
}

/** Whether the last tab opens the menu: for a signed-in person whose profile has loaded, in every mode. */
fun profileMenuAvailable(entries: List<ProfileMenuEntry>): Boolean = entries.size > 1

/** Whether [entry] is the dashboard of the mode the person is in, marked in the menu like the web's highlight. */
fun isActiveMode(entry: ProfileMenuEntry, workspace: Workspace): Boolean =
    (entry == ProfileMenuEntry.MerchantDashboard && workspace == Workspace.Merchant) ||
        (entry == ProfileMenuEntry.MentorDashboard && workspace == Workspace.Mentor)

/**
 * The account menu, opening upward from the last tab. It starts with the account and "Ganti akun", which lists
 * [otherAccounts] and "Tambah akun" (the web's `account-menu-header.tsx`). Draw it before the floating nav bar in the
 * same box, so the bar stays on top and a second tap on the tab reaches it and closes the menu.
 */
@Composable
fun BoxScope.ProfileMenuOverlay(
    visible: Boolean,
    profile: AccountProfile?,
    entries: List<ProfileMenuEntry>,
    workspace: Workspace,
    otherAccounts: List<SavedAccount>,
    switchingAccountId: String?,
    onChoose: (ProfileMenuEntry) -> Unit,
    onSwitchAccount: (String) -> Unit,
    onAddAccount: () -> Unit,
    onDismiss: () -> Unit,
) {
    var showAccounts by remember { mutableStateOf(false) }
    LaunchedEffect(visible) { if (!visible) showAccounts = false }
    PlatformBackHandler(enabled = visible) { if (showAccounts) showAccounts = false else onDismiss() }
    AnimatedVisibility(visible, Modifier.matchParentSize(), enter = fadeIn(tween(180)), exit = fadeOut(tween(150))) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.28f))
                .clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = "Tutup menu", onClick = onDismiss),
        )
    }
    val origin = TransformOrigin(0.9f, 1f)
    AnimatedVisibility(
        visible,
        Modifier
            .align(Alignment.BottomEnd)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(end = FloatingNavMargin, bottom = FloatingNavTop + 8.dp),
        enter = fadeIn(tween(160)) + scaleIn(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium), initialScale = 0.85f, transformOrigin = origin),
        exit = fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.9f, transformOrigin = origin),
    ) {
        // Leave room for the status bar; a long menu (merchant and mentor) scrolls on short screens.
        BoxWithConstraints {
            PpGroup(Modifier.width(292.dp).heightIn(max = maxHeight - 56.dp).semantics { paneTitle = "Menu akun" }) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    AccountHeader(profile, showAccounts) {
                        when {
                            showAccounts -> showAccounts = false
                            otherAccounts.isEmpty() -> onAddAccount()
                            else -> showAccounts = true
                        }
                    }
                    PpDivider()
                    if (showAccounts) {
                        AccountList(otherAccounts, switchingAccountId, onSwitchAccount, onAddAccount)
                    } else {
                        entries.forEachIndexed { index, entry ->
                            if (index > 0) PpDivider()
                            MenuRow(entry, workspace) { onChoose(entry) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountHeader(profile: AccountProfile?, showingAccounts: Boolean, onToggle: () -> Unit) {
    val name = profile?.name?.takeIf { it.isNotBlank() } ?: "Pengguna"
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PpAvatar(name, size = 40.dp, imageUrl = profile?.avatarUrl)
        Column(Modifier.weight(1f)) {
            Text(name, style = Pp.type.bodyStrong, color = Pp.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            profile?.email?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = Pp.type.xs, color = Pp.colors.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        PpIconButton(
            if (showingAccounts) Lucide.ArrowLeft else Lucide.ArrowLeftRight,
            if (showingAccounts) "Kembali ke menu" else "Ganti akun",
            onToggle,
        )
    }
}

@Composable
private fun AccountList(
    accounts: List<SavedAccount>,
    switchingAccountId: String?,
    onSwitch: (String) -> Unit,
    onAdd: () -> Unit,
) {
    Text("Ganti akun", style = Pp.type.xs, color = Pp.colors.text2, modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 2.dp))
    accounts.forEach { account ->
        val user = account.session.user
        val name = user.name.ifBlank { "Pengguna" }
        val switching = switchingAccountId == account.id
        PpListRow(
            name,
            subtitle = user.email.takeIf { it.isNotBlank() },
            leading = { PpAvatar(name, size = 38.dp, imageUrl = account.avatarUrl) },
            trailing = if (switching) {
                { CircularProgressIndicator(Modifier.size(18.dp).semantics { contentDescription = "Mengganti akun" }, color = Pp.colors.primary, strokeWidth = 2.dp) }
            } else {
                null
            },
            showChevron = false,
            onClick = if (switchingAccountId == null) ({ onSwitch(account.id) }) else null,
        )
        PpDivider()
    }
    PpListRow("Tambah akun", icon = Lucide.Plus, showChevron = false, onClick = if (switchingAccountId == null) onAdd else null)
}

@Composable
private fun MenuRow(entry: ProfileMenuEntry, workspace: Workspace, onClick: () -> Unit) {
    val active = isActiveMode(entry, workspace)
    val activeMark: (@Composable RowScope.() -> Unit)? =
        if (active) ({ PpBadge("Aktif", BadgeTone.Green) }) else null
    when (entry) {
        ProfileMenuEntry.Account -> PpListRow(
            "Profil Pengguna",
            subtitle = if (workspace == Workspace.Learner) "Aktivitas, sertifikat, dan lamaran" else "Kembali ke mode siswa",
            icon = Lucide.CircleUserRound, showChevron = false, onClick = onClick,
        )
        is ProfileMenuEntry.MerchantProfile -> PpListRow(
            "Profil Merchant", subtitle = "Toko kamu dan produk yang dipublikasikan", icon = Lucide.Store,
            tone = BadgeTone.Amber, showChevron = false, onClick = onClick,
        )
        ProfileMenuEntry.MerchantDashboard -> PpListRow(
            "Dashboard Merchant", subtitle = if (active) "Kembali ke Dashboard" else "Pindah ke mode merchant",
            icon = Lucide.LayoutDashboard, tone = BadgeTone.Amber, trailing = activeMark, showChevron = false, onClick = onClick,
        )
        ProfileMenuEntry.MerchantMenu -> PpListRow(
            "Menu Merchant", subtitle = "Pelanggan, analitik, dan kelola di website", icon = Lucide.Menu,
            tone = BadgeTone.Amber, showChevron = false, onClick = onClick,
        )
        ProfileMenuEntry.MentorDashboard -> PpListRow(
            "Dashboard Mentor", subtitle = if (active) "Kembali ke Beranda" else "Pindah ke mode mentor",
            icon = Lucide.Presentation, tone = BadgeTone.Purple, trailing = activeMark, showChevron = false, onClick = onClick,
        )
        ProfileMenuEntry.MentorAccount -> PpListRow(
            "Akun Mentor", subtitle = "Profil mentor dan bursa karir", icon = Lucide.UserRound,
            tone = BadgeTone.Purple, showChevron = false, onClick = onClick,
        )
        ProfileMenuEntry.Settings -> PpListRow(
            "Pengaturan", subtitle = "Profil, notifikasi, keamanan, dan tampilan", icon = Lucide.Settings,
            showChevron = false, onClick = onClick,
        )
        ProfileMenuEntry.MerchantSignUp -> PpListRow(
            "Daftar Sebagai Merchant", subtitle = "Jual kelas, bootcamp, dan produk digital", icon = Lucide.Store,
            tone = BadgeTone.Blue, showChevron = false, onClick = onClick,
        )
        ProfileMenuEntry.SignOut -> PpListRow("Keluar", icon = Lucide.LogOut, tone = BadgeTone.Red, showChevron = false, onClick = onClick)
    }
}
