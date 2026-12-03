package com.getmobilestack.kmp.pintar.feature.learning

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.composables.icons.lucide.Award
import com.composables.icons.lucide.ClipboardList
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.ExternalLink
import com.composables.icons.lucide.FileUp
import com.composables.icons.lucide.ListChecks
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.MessageCircle
import com.composables.icons.lucide.MessagesSquare
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Send
import com.composables.icons.lucide.ShieldCheck
import com.getmobilestack.kmp.pintar.app.LoadContent
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.QuizRoute
import com.getmobilestack.kmp.pintar.app.rememberLoad
import com.getmobilestack.kmp.pintar.designsystem.BadgeTone
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpAvatar
import com.getmobilestack.kmp.pintar.designsystem.PpBadge
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.designsystem.PpButtonVariant
import com.getmobilestack.kmp.pintar.designsystem.PpCard
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState
import com.getmobilestack.kmp.pintar.designsystem.PpIconButton
import com.getmobilestack.kmp.pintar.designsystem.PpProgress
import com.getmobilestack.kmp.pintar.designsystem.PpRing
import com.getmobilestack.kmp.pintar.designsystem.PpSheet
import com.getmobilestack.kmp.pintar.designsystem.PpShapes
import com.getmobilestack.kmp.pintar.designsystem.PpSkeleton
import com.getmobilestack.kmp.pintar.designsystem.PpText
import com.getmobilestack.kmp.pintar.designsystem.PpTextField
import com.getmobilestack.kmp.pintar.designsystem.formatDate
import com.getmobilestack.kmp.pintar.designsystem.ppShadow
import com.getmobilestack.kmp.pintar.designsystem.staggerIn
import com.getmobilestack.kmp.pintar.designsystem.toneColors
import com.getmobilestack.kmp.pintar.community.ReportTargetType
import com.getmobilestack.kmp.pintar.feature.community.BlockTarget
import com.getmobilestack.kmp.pintar.feature.community.ModerationMenuButton
import com.getmobilestack.kmp.pintar.feature.community.ModerationSheets
import com.getmobilestack.kmp.pintar.feature.community.ModerationTarget
import com.getmobilestack.kmp.pintar.feature.community.ReportTarget
import com.getmobilestack.kmp.pintar.learning.Assignment
import com.getmobilestack.kmp.pintar.learning.CertificateView
import com.getmobilestack.kmp.pintar.certificate.TemplateCertificate
import com.getmobilestack.kmp.pintar.learning.DiscussionThread
import com.getmobilestack.kmp.pintar.learning.LearningClass
import com.getmobilestack.kmp.pintar.learning.certificateView
import com.getmobilestack.kmp.resources.Res
import com.getmobilestack.kmp.resources.logo_pintar
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource

@Composable
private fun PanelSkeleton() {
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(3) { PpSkeleton(Modifier.fillMaxWidth().height(76.dp), PpShapes.card) }
    }
}

/* ---------------- Tugas ---------------- */

@Composable
internal fun AssignmentsPanel(classId: String, token: String) {
    val app = LocalApp.current
    val assignments = rememberLoad(classId, token) { app.graph.assignments.list(token, classId) }
    LoadContent(assignments, loading = { PanelSkeleton() }) { list ->
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (list.isEmpty()) PpEmptyState(Lucide.ClipboardList, "Belum ada tugas", subtitle = "Tugas dan quiz dari mentor akan muncul di sini.")
            list.forEachIndexed { i, a -> AssignmentCard(a, Modifier.staggerIn(i)) { openAssignment(a, classId, app.nav::open) } }
        }
    }
}

internal fun openAssignment(a: Assignment, classId: String, open: (Any) -> Unit) {
    if (a.type == "quiz") open(QuizRoute(classId, a.id)) else open(AssignmentDetailRoute(classId, a.id))
}

@Composable
internal fun AssignmentCard(a: Assignment, modifier: Modifier = Modifier, onOpen: () -> Unit) {
    val quiz = a.type == "quiz"
    val (status, tone) = submissionLabel(a.submission?.status, a.isPastDue)
    PpCard(modifier.fillMaxWidth(), onClick = onOpen, onClickLabel = "Buka ${a.title}") {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val (bg, fg) = toneColors(if (quiz) BadgeTone.Purple else BadgeTone.Blue)
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(bg), contentAlignment = Alignment.Center) {
                Icon(if (quiz) Lucide.ListChecks else Lucide.FileUp, null, tint = fg, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(a.title, style = Pp.type.bodyStrong, color = Pp.colors.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    (if (quiz) "Quiz · ${a.questionCount} soal" else "Tugas File") + (a.due?.let { " · Tenggat ${formatDate(it, withTime = true)}" } ?: ""),
                    style = Pp.type.xs, color = Pp.colors.text2, maxLines = 2,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PpBadge(status, tone)
                    a.submission?.score?.let { PpBadge("Nilai ${formatScore(it)}", BadgeTone.Green) }
                    if (a.submission?.isLate == true) PpBadge("Terlambat", BadgeTone.Amber)
                }
            }
        }
    }
}

/* ---------------- Nilai ---------------- */

@Composable
internal fun GradesPanel(classId: String, token: String) {
    val app = LocalApp.current
    val grades = rememberLoad(classId, token) { app.graph.classWorkspace.grades(token, classId) }
    LoadContent(grades, loading = { PanelSkeleton() }) { g ->
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PpCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    PpRing(((g.averageScore ?: 0.0) / 100.0).toFloat(), g.averageScore?.let(::formatScore) ?: "-", size = 72.dp, stroke = 8.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Rata-rata nilai", style = Pp.type.h3, color = Pp.colors.text)
                        Text(if (g.averageScore == null) "Belum ada tugas yang dinilai." else "Dihitung dari tugas yang sudah dinilai.", style = Pp.type.sm, color = Pp.colors.text2)
                        g.participation?.let { InfoLine("Kehadiran", "${formatScore(it)}%") }
                    }
                }
            }
            if (g.assignments.isEmpty()) PpEmptyState(Lucide.ListChecks, "Belum ada penilaian", subtitle = "Nilai tugas akan muncul setelah mentor menilai.")
            g.assignments.forEachIndexed { i, grade ->
                val (label, tone) = submissionLabel(grade.status.takeUnless { it == "not_submitted" }, false)
                PpCard(Modifier.fillMaxWidth().staggerIn(i)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(grade.title, style = Pp.type.bodyStrong, color = Pp.colors.text, modifier = Modifier.weight(1f))
                            if (grade.score != null) Text(formatScore(grade.score), style = Pp.type.h2, color = Pp.colors.primary) else PpBadge(label, tone)
                        }
                        grade.feedback?.takeIf { it.isNotBlank() }?.let { Text("Catatan mentor: $it", style = Pp.type.sm, color = Pp.colors.text2) }
                    }
                }
            }
        }
    }
}

/* ---------------- Sertifikat ---------------- */

@Composable
internal fun CertificatePanel(course: LearningClass, token: String) {
    val app = LocalApp.current
    val uri = LocalUriHandler.current
    val certificate = course.certificate
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when (val view = certificateView(certificate)) {
            null -> {
                if (certificate == null) {
                    PpEmptyState(Lucide.Award, "Sertifikat belum tersedia", subtitle = "Merchant belum mengaktifkan sertifikat untuk kelas ini.")
                } else {
                    PpCard(Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                PpRing((certificate.progress / 100.0).toFloat(), "${certificate.progress.toInt()}%", size = 64.dp, stroke = 7.dp)
                                Column(Modifier.weight(1f)) {
                                    Text(if (certificate.status == "issued") "Sertifikat sedang disiapkan" else "Progres menuju sertifikat", style = Pp.type.h3, color = Pp.colors.text)
                                    Text("Sertifikat dikirim merchant setelah syarat terpenuhi.", style = Pp.type.sm, color = Pp.colors.text2)
                                }
                            }
                            certificate.requirements?.let { r ->
                                InfoLine("Kehadiran", "${certificate.attendancePercent?.let(::formatScore) ?: "-"}% dari min. ${formatScore(r.minAttendancePercent)}%")
                                InfoLine("Rata-rata nilai", "${certificate.averageScore?.let(::formatScore) ?: "-"} dari min. ${formatScore(r.minScore)}")
                            }
                            if (certificate.assignmentCount > 0) InfoLine("Tugas dinilai", "${certificate.gradedAssignments} dari ${certificate.assignmentCount}")
                            PpProgress((certificate.progress / 100.0).toFloat())
                        }
                    }
                }
            }
            is CertificateView.Template -> {
                TemplateCertificate(view.template.let { t -> if (t.certificateNumber == null) t.copy(certificateNumber = view.number) else t })
                PpCard(Modifier.fillMaxWidth(), padding = PaddingValues(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Lucide.ShieldCheck, null, tint = Pp.colors.primary)
                        Column(Modifier.weight(1f)) {
                            Text("Kode verifikasi", style = Pp.type.smStrong, color = Pp.colors.text)
                            Text(view.template.verificationCode, style = Pp.type.sm, color = Pp.colors.text2)
                        }
                    }
                }
            }
            is CertificateView.Link -> CertificateAction("Sertifikat diterbitkan", "Merchant membagikan sertifikat melalui tautan.", certificate?.certificateNumber, "Buka Sertifikat", Lucide.ExternalLink) { uri.openUri(view.url) }
            is CertificateView.File -> CertificateAction("Sertifikat diterbitkan", "Unduh file sertifikat kamu.", certificate?.certificateNumber, "Unduh Sertifikat", Lucide.Download) { uri.openUri(view.url) }
        }
    }
}

@Composable
private fun CertificateAction(title: String, subtitle: String, number: String?, action: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    PpCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val (bg, fg) = toneColors(BadgeTone.Green)
                Box(Modifier.size(52.dp).clip(RoundedCornerShape(18.dp)).background(bg), contentAlignment = Alignment.Center) { Icon(Lucide.Award, null, tint = fg, modifier = Modifier.size(26.dp)) }
                Column(Modifier.weight(1f)) {
                    Text(title, style = Pp.type.h3, color = Pp.colors.text)
                    Text(subtitle, style = Pp.type.sm, color = Pp.colors.text2)
                    number?.let { Text("No. $it", style = Pp.type.xsStrong, color = Pp.colors.primary) }
                }
            }
            PpButton(action, onClick, Modifier.fillMaxWidth(), icon = icon)
        }
    }
}

/* ---------------- Diskusi ---------------- */

@Composable
internal fun DiscussionPanel(classId: String, token: String) {
    val app = LocalApp.current
    val session by app.session.session.collectAsState()
    val currentUserId = session?.user?.id
    val scope = rememberCoroutineScope()
    val threads = rememberLoad(classId, token, app.moderationRevision) { app.graph.classWorkspace.threads(token, classId, 1).data }
    var composing by remember { mutableStateOf(false) }
    var moderationMenu by remember { mutableStateOf<ModerationTarget?>(null) }
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PpButton("Mulai Diskusi", { composing = true }, Modifier.fillMaxWidth(), variant = PpButtonVariant.Soft, icon = Lucide.Plus)
        LoadContent(threads, loading = { PanelSkeleton() }) { list ->
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (list.isEmpty()) PpEmptyState(Lucide.MessagesSquare, "Belum ada diskusi", subtitle = "Ajukan pertanyaan ke mentor dan teman sekelas.")
                list.forEachIndexed { i, thread ->
                    ClassThreadCard(
                        thread,
                        token,
                        currentUserId,
                        Modifier.staggerIn(i),
                        onChanged = threads.retry,
                        onModerate = { moderationMenu = it },
                    )
                }
            }
        }
    }
    ModerationSheets(moderationMenu, onDismissMenu = { moderationMenu = null }) { blockedUserId ->
        threads.update { list ->
            list.filterNot { it.author.id == blockedUserId }.map { thread ->
                val remaining = thread.comments.filterNot { it.author.id == blockedUserId }
                thread.copy(comments = remaining, commentCount = remaining.size)
            }
        }
    }
    if (composing) {
        var title by remember { mutableStateOf("") }
        var content by remember { mutableStateOf("") }
        var busy by remember { mutableStateOf(false) }
        PpSheet(onDismiss = { if (!busy) composing = false }, title = "Mulai Diskusi") {
            PpTextField(title, { title = it.take(200) }, label = "Judul", placeholder = "Contoh: Pertanyaan tentang Bab 2")
            PpTextField(content, { content = it.take(5000) }, label = "Isi", placeholder = "Tulis pertanyaan atau pendapatmu", singleLine = false, minLines = 4)
            PpButton("Kirim", {
                busy = true
                scope.launch {
                    runCatching { app.graph.classWorkspace.createThread(token, classId, title.trim(), content.trim()) }
                        .onSuccess { composing = false; app.message("Diskusi dikirim"); threads.retry() }
                        .onFailure { app.failure(it) }
                    busy = false
                }
            }, Modifier.fillMaxWidth(), enabled = title.isNotBlank() && content.isNotBlank(), loading = busy, icon = Lucide.Send)
        }
    }
}

@Composable
private fun ClassThreadCard(
    thread: DiscussionThread,
    token: String,
    currentUserId: String?,
    modifier: Modifier = Modifier,
    onChanged: () -> Unit,
    onModerate: (ModerationTarget) -> Unit,
) {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    var open by remember { mutableStateOf(false) }
    var reply by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val threadAuthorId = thread.author.id
    val canModerateThread = threadAuthorId == null || threadAuthorId != currentUserId
    PpCard(modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PpAvatar(thread.author.name, size = 36.dp, imageUrl = thread.author.avatarUrl)
                Column(Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(thread.author.name, style = Pp.type.smStrong, color = Pp.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (thread.author.role.isNotBlank() && thread.author.role != "student") PpBadge(roleLabel(thread.author.role), BadgeTone.Blue)
                    }
                    thread.createdAt?.let { Text(formatDate(it, withTime = true), style = Pp.type.xs, color = Pp.colors.text2) }
                }
                thread.badge?.let { PpBadge(it, BadgeTone.Amber) }
                if (canModerateThread) {
                    ModerationMenuButton(
                        onClick = {
                            onModerate(
                                ModerationTarget(
                                    report = ReportTarget(ReportTargetType.DISCUSSION, thread.id, "Diskusi"),
                                    block = threadAuthorId?.let { BlockTarget(it, thread.author.name) },
                                ),
                            )
                        },
                        contentDescription = "Opsi diskusi ${thread.author.name}",
                    )
                }
            }
            PpText(thread.title, Pp.type.bodyStrong)
            Text(thread.content, style = Pp.type.sm, color = Pp.colors.text)
            Row(
                Modifier.clip(RoundedCornerShape(10.dp)).padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PpIconButton(Lucide.MessageCircle, if (open) "Sembunyikan balasan" else "Lihat balasan", { open = !open }, size = 32.dp, tint = Pp.colors.primary)
                Text("${thread.commentCount} balasan", style = Pp.type.smStrong, color = Pp.colors.primary)
            }
            if (open) {
                thread.comments.forEach { c ->
                    val commentAuthorId = c.author.id
                    val canModerateComment = commentAuthorId == null || commentAuthorId != currentUserId
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Pp.colors.surface2).padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PpAvatar(c.author.name, size = 28.dp, imageUrl = c.author.avatarUrl)
                        Column(Modifier.weight(1f)) {
                            Text(c.author.name, style = Pp.type.xsStrong, color = Pp.colors.text)
                            Text(c.content, style = Pp.type.sm, color = Pp.colors.text)
                        }
                        if (canModerateComment) {
                            ModerationMenuButton(
                                onClick = {
                                    onModerate(
                                        ModerationTarget(
                                            report = ReportTarget(ReportTargetType.DISCUSSION, c.id, "Balasan"),
                                            block = commentAuthorId?.let { BlockTarget(it, c.author.name) },
                                        ),
                                    )
                                },
                                contentDescription = "Opsi balasan ${c.author.name}",
                            )
                        }
                    }
                }
                PpTextField(reply, { reply = it.take(2000) }, placeholder = "Tulis balasan…", trailing = {
                    PpIconButton(Lucide.Send, "Kirim balasan", {
                        if (reply.isBlank() || busy) return@PpIconButton
                        busy = true
                        scope.launch {
                            runCatching { app.graph.classWorkspace.addComment(token, thread.id, reply.trim()) }
                                .onSuccess { reply = ""; onChanged() }
                                .onFailure { app.failure(it) }
                            busy = false
                        }
                    }, size = 36.dp, tint = Pp.colors.primary)
                })
            }
        }
    }
}

private fun roleLabel(role: String) = when (role) {
    "mentor", "tutor" -> "Mentor"
    "merchant", "owner" -> "Merchant"
    else -> role.replaceFirstChar { it.uppercase() }
}
