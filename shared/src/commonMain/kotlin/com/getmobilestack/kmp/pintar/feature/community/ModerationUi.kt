package com.getmobilestack.kmp.pintar.feature.community

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Ellipsis
import com.composables.icons.lucide.Flag
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.UserX
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.blockErrorMessage
import com.getmobilestack.kmp.pintar.app.reportErrorMessage
import com.getmobilestack.kmp.pintar.community.ReportReason
import com.getmobilestack.kmp.pintar.community.ReportTargetType
import com.getmobilestack.kmp.pintar.designsystem.BadgeTone
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.designsystem.PpButtonVariant
import com.getmobilestack.kmp.pintar.designsystem.PpDivider
import com.getmobilestack.kmp.pintar.designsystem.PpGroup
import com.getmobilestack.kmp.pintar.designsystem.PpIconButton
import com.getmobilestack.kmp.pintar.designsystem.PpListRow
import com.getmobilestack.kmp.pintar.designsystem.PpShapes
import com.getmobilestack.kmp.pintar.designsystem.PpSheet
import com.getmobilestack.kmp.pintar.designsystem.PpTextField
import com.getmobilestack.kmp.pintar.designsystem.pressable
import com.getmobilestack.kmp.pintar.feature.account.StatusBanner
import kotlinx.coroutines.launch

data class ReportTarget(val targetType: ReportTargetType, val targetId: String, val label: String)
data class BlockTarget(val userId: String, val userName: String)
data class ModerationTarget(val report: ReportTarget? = null, val block: BlockTarget? = null)

@Composable
fun ModerationMenuButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = "Opsi konten",
) {
    PpIconButton(Lucide.Ellipsis, contentDescription, onClick, modifier = modifier, size = 34.dp, tint = Pp.colors.text3)
}

/**
 * Coordinates the action picker, report reason form, and block confirmation sheet for UGC moderation.
 * Place once at screen scope to avoid nested modal sheets.
 */
@Composable
fun ModerationSheets(
    menu: ModerationTarget?,
    onDismissMenu: () -> Unit,
    onBlocked: (String) -> Unit,
) {
    val app = LocalApp.current
    var reportTarget by remember { mutableStateOf<ReportTarget?>(null) }
    var blockTarget by remember { mutableStateOf<BlockTarget?>(null) }

    menu?.let { target ->
        PpSheet(onDismiss = onDismissMenu, title = "Opsi Konten") {
            PpGroup {
                target.report?.let { report ->
                    PpListRow(
                        "Laporkan ${report.label}",
                        subtitle = "Laporkan pelanggaran untuk ditinjau dalam 24 jam",
                        icon = Lucide.Flag,
                        tone = BadgeTone.Amber,
                        onClick = {
                            onDismissMenu()
                            if (app.requireToken() != null) reportTarget = report
                        },
                    )
                }
                if (target.report != null && target.block != null) PpDivider()
                target.block?.let { block ->
                    PpListRow(
                        "Blokir Pengguna",
                        subtitle = "Sembunyikan semua konten dari ${block.userName}",
                        icon = Lucide.UserX,
                        tone = BadgeTone.Red,
                        onClick = {
                            onDismissMenu()
                            if (app.requireToken() != null) blockTarget = block
                        },
                    )
                }
            }
            PpButton("Batal", onDismissMenu, Modifier.fillMaxWidth(), variant = PpButtonVariant.Ghost)
        }
    }

    reportTarget?.let { target ->
        ReportContentSheet(target, onDismiss = { reportTarget = null })
    }

    blockTarget?.let { target ->
        BlockUserSheet(
            target = target,
            onDismiss = { blockTarget = null },
            onBlocked = { userId ->
                blockTarget = null
                onBlocked(userId)
            },
        )
    }
}

@Composable
private fun ReportContentSheet(target: ReportTarget, onDismiss: () -> Unit) {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    var reason by remember { mutableStateOf(ReportReason.SPAM) }
    var details by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    PpSheet(onDismiss = { if (!busy) onDismiss() }, title = "Laporkan ${target.label}") {
        Column(
            Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "Pilih alasan pelaporan agar tim moderasi kami dapat menindaklanjuti sesuai Syarat & Ketentuan.",
                style = Pp.type.sm,
                color = Pp.colors.text2,
            )
            StatusBanner(error)
            ReportReason.entries.forEach { option ->
                val selected = option == reason
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(PpShapes.input)
                        .background(if (selected) Pp.colors.primarySoft else Pp.colors.surface2)
                        .border(1.5.dp, if (selected) Pp.colors.primary else Pp.colors.border, PpShapes.input)
                        .semantics { this.selected = selected }
                        .pressable({ if (!busy) reason = option }, label = option.label, role = Role.RadioButton)
                        .padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        Modifier
                            .padding(top = 2.dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .border(2.dp, if (selected) Pp.colors.primary else Pp.colors.text3, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) {
                            Box(Modifier.size(9.dp).clip(CircleShape).background(Pp.colors.primary))
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(option.label, style = Pp.type.smStrong, color = Pp.colors.text)
                        Text(option.description, style = Pp.type.xs, color = Pp.colors.text2)
                    }
                }
            }
            PpTextField(
                value = details,
                onValueChange = { details = it.take(1000) },
                label = "Detail tambahan (opsional)",
                placeholder = "Jelaskan pelanggaran yang kamu temukan...",
                singleLine = false,
                minLines = 3,
                hint = "${details.length}/1000",
                enabled = !busy,
            )
        }
        PpButton(
            text = "Kirim Laporan",
            onClick = {
                val token = app.requireToken() ?: return@PpButton
                busy = true
                error = null
                scope.launch {
                    runCatching {
                        app.graph.community.reportContent(token, target.targetType, target.targetId, reason, details.trim().ifBlank { null })
                    }.onSuccess {
                        app.message("Laporan kamu terkirim dan akan ditinjau tim kami dalam 24 jam.")
                        onDismiss()
                    }.onFailure {
                        error = reportErrorMessage(it)
                    }
                    busy = false
                }
            },
            modifier = Modifier.fillMaxWidth(),
            icon = Lucide.Flag,
            loading = busy,
        )
        PpButton("Batal", { if (!busy) onDismiss() }, Modifier.fillMaxWidth(), variant = PpButtonVariant.Ghost, enabled = !busy)
    }
}

@Composable
private fun BlockUserSheet(target: BlockTarget, onDismiss: () -> Unit, onBlocked: (String) -> Unit) {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    PpSheet(onDismiss = { if (!busy) onDismiss() }, title = "Blokir ${target.userName}?") {
        Text(
            "Semua diskusi, balasan, dan grup milik ${target.userName} akan langsung disembunyikan dari tampilan kamu. Kamu bisa membuka blokir kapan saja di Pengaturan.",
            style = Pp.type.sm,
            color = Pp.colors.text2,
        )
        StatusBanner(error)
        PpButton(
            text = "Blokir Pengguna",
            onClick = {
                val token = app.requireToken() ?: return@PpButton
                busy = true
                error = null
                scope.launch {
                    runCatching { app.graph.community.blockUser(token, target.userId) }
                        .onSuccess {
                            app.notifyModerationChanged()
                            app.message("${target.userName} diblokir. Kontennya disembunyikan dari tampilan kamu.")
                            onBlocked(target.userId)
                        }
                        .onFailure { error = blockErrorMessage(it) }
                    busy = false
                }
            },
            modifier = Modifier.fillMaxWidth(),
            variant = PpButtonVariant.Danger,
            icon = Lucide.UserX,
            loading = busy,
        )
        PpButton("Batal", { if (!busy) onDismiss() }, Modifier.fillMaxWidth(), variant = PpButtonVariant.Ghost, enabled = !busy)
    }
}
