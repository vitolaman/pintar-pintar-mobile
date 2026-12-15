package com.getmobilestack.kmp.pintar.app

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import com.composables.icons.lucide.Construction
import com.composables.icons.lucide.Lucide
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpTopBar

/** Temporary screen for a route whose design B screen is not built yet. */
@Composable
fun PlaceholderScreen(title: String, showBack: Boolean = true) {
    val app = LocalApp.current
    PpScreen {
        Column {
            PpTopBar(title, onBack = if (showBack) app.nav::back else null)
            PpEmptyState(Lucide.Construction, "Segera hadir", subtitle = "Layar $title sedang dibangun.")
        }
    }
}
