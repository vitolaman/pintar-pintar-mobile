package com.getmobilestack.kmp.pintar.feature.learning

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.LogIn
import com.composables.icons.lucide.Lucide
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.LoginRoute
import com.getmobilestack.kmp.pintar.designsystem.BadgeTone
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState

/** Learning item types from the API: kelas (video class), bootcamp (live), digital (digital product). */
internal fun learningTypeLabel(type: String): String = when (type) {
    "bootcamp" -> "Live Bootcamp"
    "digital" -> "Produk Digital"
    else -> "Kelas Video"
}

internal fun learningTypeTone(type: String): BadgeTone = when (type) {
    "bootcamp" -> BadgeTone.Live
    "digital" -> BadgeTone.Green
    else -> BadgeTone.Blue
}

/** Learner-facing label and tone for an assignment submission status. */
internal fun submissionLabel(status: String?, isPastDue: Boolean): Pair<String, BadgeTone> = when (status) {
    "graded" -> "Dinilai" to BadgeTone.Green
    "submitted" -> "Terkirim" to BadgeTone.Blue
    else -> if (isPastDue) "Terlewat" to BadgeTone.Red else "Belum dikerjakan" to BadgeTone.Amber
}

internal fun attendanceLabel(status: String?): Pair<String, BadgeTone>? = when (status) {
    "hadir" -> "Hadir" to BadgeTone.Green
    "izin" -> "Izin" to BadgeTone.Amber
    "alpa" -> "Tidak hadir" to BadgeTone.Red
    else -> null
}

/** Score without trailing zeros: 85.0 → "85", 87.5 → "87,5". */
internal fun formatScore(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else ((value * 10).toLong() / 10.0).toString().replace('.', ',')

/** Shown in place of signed-in content. */
@Composable
internal fun SignInPrompt(title: String, subtitle: String, modifier: Modifier = Modifier) {
    val app = LocalApp.current
    Column(modifier.fillMaxWidth().padding(top = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        PpEmptyState(Lucide.LogIn, title, subtitle = subtitle, actionLabel = "Masuk", onAction = { app.nav.open(LoginRoute) })
    }
}

@Composable
internal fun InfoLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = Pp.type.sm, color = Pp.colors.text2)
        Text(value, style = Pp.type.smStrong, color = Pp.colors.text)
    }
}
