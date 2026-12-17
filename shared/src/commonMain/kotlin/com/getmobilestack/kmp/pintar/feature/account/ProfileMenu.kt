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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.CircleUserRound
import com.composables.icons.lucide.LayoutDashboard
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Presentation
import com.composables.icons.lucide.Settings
import com.composables.icons.lucide.Store
import com.getmobilestack.kmp.pintar.account.AccountProfile
import com.getmobilestack.kmp.pintar.app.AccountRoute
import com.getmobilestack.kmp.pintar.app.MerchantProfileRoute
import com.getmobilestack.kmp.pintar.app.MerchantRegisterRoute
import com.getmobilestack.kmp.pintar.app.SettingsRoute
import com.getmobilestack.kmp.pintar.app.Workspace
import com.getmobilestack.kmp.pintar.designsystem.BadgeTone
import com.getmobilestack.kmp.pintar.designsystem.FloatingNavMargin
import com.getmobilestack.kmp.pintar.designsystem.FloatingNavTop
import com.getmobilestack.kmp.pintar.designsystem.PlatformBackHandler
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpDivider
import com.getmobilestack.kmp.pintar.designsystem.PpGroup
import com.getmobilestack.kmp.pintar.designsystem.PpListRow

/**
 * One choice in the profile menu of the learner Akun tab. The choices mirror the web's profile dropdown
 * (`components/navbar.tsx`): profiles and dashboards are separate entries (owner, 2026-12-17).
 */
sealed interface ProfileMenuEntry {
    data object Account : ProfileMenuEntry
    data class MerchantProfile(val merchantId: String) : ProfileMenuEntry
    data object MerchantDashboard : ProfileMenuEntry
    data object MentorDashboard : ProfileMenuEntry
    data object Settings : ProfileMenuEntry
    data object MerchantSignUp : ProfileMenuEntry
}

/** Where a choice leads. */
sealed interface ProfileDestination {
    /** A learner tab. */
    data class Tab(val route: Any) : ProfileDestination

    /** A page opened over the current screen, without changing mode; back returns to that screen. */
    data class Page(val route: Any) : ProfileDestination

    /** A switch to [workspace], showing its first tab, like opening a dashboard on the web. */
    data class Mode(val workspace: Workspace) : ProfileDestination
}

fun destinationOf(choice: ProfileMenuEntry): ProfileDestination = when (choice) {
    ProfileMenuEntry.Account -> ProfileDestination.Tab(AccountRoute)
    is ProfileMenuEntry.MerchantProfile -> ProfileDestination.Page(MerchantProfileRoute(choice.merchantId))
    ProfileMenuEntry.MerchantDashboard -> ProfileDestination.Mode(Workspace.Merchant)
    ProfileMenuEntry.MentorDashboard -> ProfileDestination.Mode(Workspace.Mentor)
    ProfileMenuEntry.Settings -> ProfileDestination.Page(SettingsRoute)
    ProfileMenuEntry.MerchantSignUp -> ProfileDestination.Page(MerchantRegisterRoute)
}

/**
 * Choices for the Akun tab, in the web dropdown's order, from the signed-in profile. Signed out or before the profile
 * loads ([profile] null) there is only [ProfileMenuEntry.Account], so the tab opens the Akun page directly; every
 * signed-in account gets the menu, as on the web (owner, 2026-12-17).
 */
fun profileMenuEntries(profile: AccountProfile?): List<ProfileMenuEntry> = buildList {
    add(ProfileMenuEntry.Account)
    if (profile == null) return@buildList
    val merchantId = profile.merchantId?.takeIf { it.isNotBlank() }
    if (profile.isMerchant && merchantId != null) add(ProfileMenuEntry.MerchantProfile(merchantId))
    if (profile.isMerchant) add(ProfileMenuEntry.MerchantDashboard)
    if (profile.isMentor) add(ProfileMenuEntry.MentorDashboard)
    add(ProfileMenuEntry.Settings)
    if (!profile.isMerchant) add(ProfileMenuEntry.MerchantSignUp)
}

/**
 * Whether a tap on the Akun tab opens the menu: only in learner mode, where the tab lives (Merchant and Mentor modes
 * keep "Kembali ke Mode Siswa", owner 2026-12-16), and only when [entries] offer more than the Akun page.
 */
fun profileMenuAvailable(workspace: Workspace, entries: List<ProfileMenuEntry>): Boolean =
    workspace == Workspace.Learner && entries.size > 1

/**
 * The profile menu, opening upward from the Akun tab. Draw it before the floating nav bar in the same box, so the
 * bar stays on top and a second tap on Akun reaches the tab and closes the menu.
 */
@Composable
fun BoxScope.ProfileMenuOverlay(
    visible: Boolean,
    entries: List<ProfileMenuEntry>,
    onChoose: (ProfileMenuEntry) -> Unit,
    onDismiss: () -> Unit,
) {
    PlatformBackHandler(enabled = visible, onBack = onDismiss)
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
        PpGroup(Modifier.width(272.dp).semantics { paneTitle = "Pilih profil" }) {
            Text("Pilih profil", style = Pp.type.xs, color = Pp.colors.text2, modifier = Modifier.padding(start = 16.dp, top = 10.dp, bottom = 2.dp))
            entries.forEachIndexed { index, entry ->
                if (index > 0) PpDivider()
                when (entry) {
                    ProfileMenuEntry.Account -> PpListRow(
                        "Profil Pengguna", subtitle = "Aktivitas dan ruang kerja", icon = Lucide.CircleUserRound,
                        showChevron = false, onClick = { onChoose(entry) },
                    )
                    is ProfileMenuEntry.MerchantProfile -> PpListRow(
                        "Profil Merchant", subtitle = "Toko kamu dan produk yang dipublikasikan", icon = Lucide.Store,
                        tone = BadgeTone.Amber, showChevron = false, onClick = { onChoose(entry) },
                    )
                    ProfileMenuEntry.MerchantDashboard -> PpListRow(
                        "Dashboard Merchant", subtitle = "Pindah ke mode merchant", icon = Lucide.LayoutDashboard,
                        tone = BadgeTone.Amber, showChevron = false, onClick = { onChoose(entry) },
                    )
                    ProfileMenuEntry.MentorDashboard -> PpListRow(
                        "Dashboard Mentor", subtitle = "Pindah ke mode mentor", icon = Lucide.Presentation,
                        tone = BadgeTone.Purple, showChevron = false, onClick = { onChoose(entry) },
                    )
                    ProfileMenuEntry.Settings -> PpListRow(
                        "Pengaturan", subtitle = "Profil, notifikasi, keamanan, dan tampilan", icon = Lucide.Settings,
                        showChevron = false, onClick = { onChoose(entry) },
                    )
                    ProfileMenuEntry.MerchantSignUp -> PpListRow(
                        "Daftar Sebagai Merchant", subtitle = "Jual kelas, bootcamp, dan produk digital", icon = Lucide.Store,
                        tone = BadgeTone.Blue, showChevron = false, onClick = { onChoose(entry) },
                    )
                }
            }
        }
    }
}
