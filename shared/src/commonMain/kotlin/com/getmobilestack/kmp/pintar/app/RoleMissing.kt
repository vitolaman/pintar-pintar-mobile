package com.getmobilestack.kmp.pintar.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.GraduationCap
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Store
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.designsystem.PpButtonVariant
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState

/** The web's "not registered as merchant/mentor" state: register, or go back to the learner area. */
@Composable
fun RoleMissing(role: Workspace, modifier: Modifier = Modifier) {
    val app = LocalApp.current
    val mentor = role == Workspace.Mentor
    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PpEmptyState(
            if (mentor) Lucide.GraduationCap else Lucide.Store,
            if (mentor) "Akun kamu belum terdaftar sebagai mentor" else "Akun kamu belum terdaftar sebagai merchant",
            subtitle = if (mentor) "Daftar jadi mentor dulu untuk membuka dashboard mentor." else "Daftarkan merchant kamu dulu untuk membuka dashboard merchant.",
            actionLabel = if (mentor) "Daftar Jadi Mentor" else "Daftar Jadi Merchant",
            onAction = {
                app.session.switchWorkspace(Workspace.Learner)
                app.nav.resetTo(PortalRoute)
                app.nav.open(if (mentor) MentorRegisterRoute else MerchantRegisterRoute)
            },
        )
        PpButton("Kembali ke Portal Saya", {
            app.session.switchWorkspace(Workspace.Learner)
            app.nav.resetTo(PortalRoute)
        }, variant = PpButtonVariant.Soft)
    }
}
