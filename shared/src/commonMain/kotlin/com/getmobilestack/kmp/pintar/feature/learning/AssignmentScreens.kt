package com.getmobilestack.kmp.pintar.feature.learning

import androidx.compose.ui.text.style.TextDecoration
import com.getmobilestack.kmp.pintar.app.BackFrame
import com.getmobilestack.kmp.pintar.app.PublicProfileRoute
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.CalendarClock
import com.composables.icons.lucide.CircleCheck
import com.composables.icons.lucide.ClipboardList
import com.composables.icons.lucide.Clock
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.FileText
import com.composables.icons.lucide.FileUp
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Send
import com.composables.icons.lucide.Upload
import com.composables.icons.lucide.Video
import com.getmobilestack.kmp.pintar.app.LoadContent
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.PortalRoute
import com.getmobilestack.kmp.pintar.app.rememberLoad
import com.getmobilestack.kmp.pintar.designsystem.BadgeTone
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpBadge
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.designsystem.PpButtonVariant
import com.getmobilestack.kmp.pintar.designsystem.PpCard
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState
import com.getmobilestack.kmp.pintar.designsystem.PpProgress
import com.getmobilestack.kmp.pintar.designsystem.PpRemoteImage
import com.getmobilestack.kmp.pintar.designsystem.PpRing
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpShapes
import com.getmobilestack.kmp.pintar.designsystem.PpSkeleton
import com.getmobilestack.kmp.pintar.designsystem.PpStickyBar
import com.getmobilestack.kmp.pintar.designsystem.PpText
import com.getmobilestack.kmp.pintar.designsystem.PpTextField
import com.getmobilestack.kmp.pintar.designsystem.PpTopBar
import com.getmobilestack.kmp.pintar.designsystem.clearStickyBarWhileTyping
import com.getmobilestack.kmp.pintar.designsystem.formatDate
import com.getmobilestack.kmp.pintar.designsystem.formatWibTime
import com.getmobilestack.kmp.pintar.designsystem.pressable
import com.getmobilestack.kmp.pintar.designsystem.rememberListScrolled
import com.getmobilestack.kmp.pintar.designsystem.staggerIn
import com.getmobilestack.kmp.pintar.designsystem.toneColors
import com.getmobilestack.kmp.pintar.learning.Assignment
import com.getmobilestack.kmp.pintar.learning.Question
import com.getmobilestack.kmp.pintar.learning.QuizAnswer
import com.getmobilestack.kmp.pintar.learning.assignmentFileError
import com.getmobilestack.kmp.pintar.learning.safeLearningUrl
import com.getmobilestack.kmp.pintar.text.TextLimits
import com.getmobilestack.kmp.pintar.text.UserText
import io.github.vinceglb.filekit.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.core.PickerType
import io.github.vinceglb.filekit.core.PlatformFile
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

/** File assignment of a class; assignments have no single-item endpoint, so it is read from the class list. */
@Serializable data class AssignmentDetailRoute(val classId: String, val assignmentId: String)

@Composable
private fun SignedIn(title: String, content: @Composable (String) -> Unit) {
    val app = LocalApp.current
    val session by app.session.session.collectAsState()
    val token = session?.token
    if (token == null) {
        PpScreen { Column { PpTopBar(title, onBack = app.nav::back); SignInPrompt("Masuk dulu", "Halaman ini hanya untuk peserta kelas.") } }
    } else {
        content(token)
    }
}

/* ---------------- All assignments of a class ---------------- */

@Composable
fun AssignmentsScreen(classId: String, classTitle: String) = SignedIn("Tugas") { token ->
    val app = LocalApp.current
    val list = rememberLoad(classId, token) { app.graph.assignments.list(token, classId) }
    PpScreen {
        Column(Modifier.fillMaxSize()) {
            PpTopBar("Tugas & Quiz", onBack = app.nav::back)
            Text(classTitle, style = Pp.type.sm, color = Pp.colors.text2, modifier = Modifier.padding(horizontal = 16.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            LoadContent(list, loading = { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { repeat(4) { PpSkeleton(Modifier.fillMaxWidth().height(80.dp), PpShapes.card) } } }) { items ->
                if (items.isEmpty()) {
                    PpEmptyState(Lucide.ClipboardList, "Belum ada tugas", subtitle = "Tugas dan quiz dari mentor akan muncul di sini.")
                } else {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        itemsIndexed(items, key = { _, a -> a.id }) { i, a -> AssignmentCard(a, Modifier.staggerIn(i)) { openAssignment(a, classId, app.nav::open) } }
                    }
                }
            }
        }
    }
}

/* ---------------- File assignment ---------------- */

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssignmentDetailScreen(classId: String, assignmentId: String) = SignedIn("Tugas") { token ->
    val app = LocalApp.current
    val uri = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val list = rememberLoad(classId, token) { app.graph.assignments.list(token, classId) }
    var picked by remember { mutableStateOf<PlatformFile?>(null) }
    var fileError by remember { mutableStateOf<String?>(null) }
    var uploadedAsset by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val picker = rememberFilePickerLauncher(type = PickerType.File(extensions = listOf("pdf", "dwg", "zip")), title = "Pilih file tugas") { file ->
        if (file != null) {
            fileError = assignmentFileError(file.name, file.getSize() ?: 1L)
            picked = file.takeIf { fileError == null }
            uploadedAsset = null
        }
    }
    val listState = rememberLazyListState()
    PpScreen(statusBarScrim = rememberListScrolled(listState)) {
        LoadContent(list, frame = { BackFrame("Tugas", it) }, loading = { PpSkeleton(Modifier.padding(16.dp).fillMaxWidth().height(160.dp), PpShapes.card) }) { items ->
            val a = items.firstOrNull { it.id == assignmentId }
            if (a == null) {
                Column { PpTopBar("Tugas", onBack = app.nav::back); PpEmptyState(Lucide.FileText, "Tugas tidak ditemukan") }
                return@LoadContent
            }
            val submitted = a.submission?.status in setOf("submitted", "graded")
            val locked = submitted && a.isPastDue
            LazyColumn(state = listState, contentPadding = PaddingValues(bottom = 120.dp)) {
                item { PpTopBar(a.title, onBack = app.nav::back) }
                item {
                    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            PpBadge("Tugas File", BadgeTone.Blue, icon = Lucide.FileText)
                            a.due?.let { PpBadge((if (a.isPastDue) "Tenggat berakhir " else "Tenggat ") + formatDate(it, withTime = true), if (a.isPastDue) BadgeTone.Amber else BadgeTone.Neutral, icon = Lucide.Clock) }
                        }
                        PpCard(Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                PpText("Instruksi", Pp.type.h3, heading = true)
                                UserText(a.description?.takeIf { it.isNotBlank() } ?: "Tidak ada instruksi tambahan.", style = Pp.type.body, color = Pp.colors.text, linkColor = Pp.colors.primary)
                                Text("Format: PDF, DWG, atau ZIP · maksimal 20 MB", style = Pp.type.xs, color = Pp.colors.text2)
                            }
                        }
                        val resources = a.resources.ifEmpty { listOfNotNull(a.resource) }
                        resources.forEach { r ->
                            PpCard(Modifier.fillMaxWidth(), onClick = { safeLearningUrl(r.downloadUrl)?.let(uri::openUri) ?: app.alert("File belum tersedia.") }, onClickLabel = "Unduh ${r.name}", padding = PaddingValues(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    FileTile(BadgeTone.Purple)
                                    Text(r.name, style = Pp.type.bodyStrong, color = Pp.colors.text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Icon(Lucide.Download, null, tint = Pp.colors.primary)
                                }
                            }
                        }
                        if (submitted) {
                            Text("File terkirim", style = Pp.type.smStrong, color = Pp.colors.text)
                            PpCard(Modifier.fillMaxWidth(), padding = PaddingValues(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    FileTile(BadgeTone.Red)
                                    Column(Modifier.weight(1f)) {
                                        Text(a.submission?.fileName ?: "File tugas", style = Pp.type.bodyStrong, color = Pp.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(if (a.submission?.isLate == true) "Dikirim setelah tenggat" else "Dikirim sebelum tenggat", style = Pp.type.xs, color = Pp.colors.text2)
                                    }
                                    PpBadge("Terkirim", BadgeTone.Green, icon = Lucide.CircleCheck)
                                }
                            }
                        }
                        a.submission?.score?.let { score ->
                            PpCard(Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                    PpRing((score / 100.0).toFloat(), formatScore(score), size = 60.dp, stroke = 7.dp)
                                    Column(Modifier.weight(1f)) {
                                        Text("Nilai dari mentor", style = Pp.type.h3, color = Pp.colors.text)
                                        a.submission.feedback?.takeIf { it.isNotBlank() }?.let { Text("Catatan: $it", style = Pp.type.sm, color = Pp.colors.text2) }
                                    }
                                }
                            }
                        }
                        when {
                            locked -> LockedNotice()
                            else -> UploadBox(picked, fileError, enabled = !busy) { picker.launch() }
                        }
                    }
                }
            }
            if (!locked) {
                PpStickyBar {
                    PpButton(
                        when {
                            picked != null -> "Kirim ${if (submitted) "Ulang" else "File"}"
                            submitted -> "Ganti File"
                            else -> "Pilih File"
                        },
                        onClick = {
                            val file = picked
                            if (file == null) { picker.launch(); return@PpButton }
                            busy = true
                            scope.launch {
                                runCatching {
                                    val asset = uploadedAsset ?: run {
                                        val bytes = file.readBytes()
                                        assignmentFileError(file.name, bytes.size.toLong())?.let { throw IllegalArgumentException(it) }
                                        app.graph.assignments.uploadFile(token, file.name, bytes).also { uploadedAsset = it }
                                    }
                                    app.graph.assignments.submitFile(token, a.id, asset)
                                }.onSuccess {
                                    picked = null; uploadedAsset = null
                                    app.message("Tugas terkirim")
                                    list.retry()
                                }.onFailure { app.failure(it) }
                                busy = false
                            }
                        },
                        modifier = Modifier.weight(1f),
                        variant = if (picked == null && submitted) PpButtonVariant.Secondary else PpButtonVariant.Primary,
                        icon = if (picked != null) Lucide.Send else Lucide.Upload,
                        loading = busy,
                    )
                }
            }
        }
    }
}

@Composable
private fun FileTile(tone: BadgeTone) {
    val (bg, fg) = toneColors(tone)
    Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(bg), contentAlignment = Alignment.Center) { Icon(Lucide.FileText, null, tint = fg, modifier = Modifier.size(20.dp)) }
}

@Composable
private fun UploadBox(picked: PlatformFile?, error: String?, enabled: Boolean, onPick: () -> Unit) {
    val c = Pp.colors
    Column(
        Modifier.fillMaxWidth().clip(PpShapes.card).border(1.5.dp, if (error != null) c.danger else c.border, PpShapes.card).background(c.surface)
            .pressable(if (enabled) onPick else null, label = "Pilih file tugas").padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val (bg, fg) = toneColors(BadgeTone.Blue)
        Box(Modifier.size(52.dp).clip(RoundedCornerShape(18.dp)).background(bg), contentAlignment = Alignment.Center) { Icon(Lucide.FileUp, null, tint = fg) }
        Text(picked?.name ?: "Ketuk untuk memilih file", style = Pp.type.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(error ?: if (picked != null) "Siap dikirim" else "PDF, DWG, atau ZIP hingga 20 MB", style = Pp.type.xs, color = if (error != null) c.danger else c.text2)
    }
}

@Composable
private fun LockedNotice() {
    val c = Pp.colors
    Column(
        Modifier.fillMaxWidth().clip(PpShapes.card).border(1.5.dp, c.border, PpShapes.card).padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(c.primarySoft), contentAlignment = Alignment.Center) { Icon(Lucide.Lock, null, tint = c.primary) }
        Text("Tenggat sudah lewat", style = Pp.type.bodyStrong, color = c.text)
        Text("File tidak bisa diganti setelah tenggat.", style = Pp.type.xs, color = c.text2)
    }
}

/* ---------------- Quiz ---------------- */

@Composable
fun QuizScreen(classId: String, assignmentId: String) = SignedIn("Quiz") { token ->
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    val quiz = rememberLoad(assignmentId, token) { unlessNotOwned { app.graph.assignments.quiz(token, assignmentId) } }
    val answers = remember { mutableStateMapOf<String, String>() }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<Assignment?>(null) }
    val listState = rememberLazyListState()
    PpScreen(statusBarScrim = rememberListScrolled(listState)) {
        LoadContent(quiz, frame = { BackFrame("Quiz", it) }, loading = { PpSkeleton(Modifier.padding(16.dp).fillMaxWidth().height(240.dp), PpShapes.card) }) { q ->
            if (q == null) {
                NotOwnedState(
                    "Quiz",
                    "Kamu belum terdaftar di kelas untuk quiz ini.",
                    "Quiz hanya bisa dibuka oleh peserta kelasnya. Buka quiz dari halaman kelas kamu di Portal Saya.",
                    "Kembali ke Portal Saya",
                ) { app.nav.switchTab(PortalRoute) }
                return@LoadContent
            }
            val submission = result?.submission ?: q.submission
            val done = submission?.status in setOf("submitted", "graded")
            val answered = q.questions.count { !answers[it.id].isNullOrBlank() }
            LazyColumn(Modifier.clearStickyBarWhileTyping(), state = listState, contentPadding = PaddingValues(bottom = 120.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item { PpTopBar(q.title, onBack = app.nav::back) }
                item {
                    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("QUIZ INTERAKTIF", style = Pp.type.xsStrong, color = Pp.colors.text2, modifier = Modifier.weight(1f))
                            Text(if (done) "Sudah dikirim" else "$answered dari ${q.questions.size} terjawab", style = Pp.type.smStrong, color = Pp.colors.text)
                        }
                        PpProgress(if (done) 1f else if (q.questions.isEmpty()) 0f else answered / q.questions.size.toFloat(), height = 6.dp)
                        q.description?.takeIf { it.isNotBlank() }?.let { UserText(it, style = Pp.type.sm, color = Pp.colors.text2, linkColor = Pp.colors.primary) }
                        q.due?.let { Text("Tenggat ${formatDate(it, withTime = true)}", style = Pp.type.xs, color = Pp.colors.text2) }
                    }
                }
                if (done) {
                    item {
                        PpCard(Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                val score = submission?.score
                                if (score != null) PpRing((score / maxOf(q.totalWeight, 100.0)).toFloat(), formatScore(score), size = 64.dp, stroke = 7.dp)
                                else Box(Modifier.size(64.dp).clip(CircleShape).background(Pp.colors.successSoft), contentAlignment = Alignment.Center) { Icon(Lucide.CircleCheck, null, tint = Pp.colors.success, modifier = Modifier.size(30.dp)) }
                                Column(Modifier.weight(1f)) {
                                    Text(if (score != null) "Quiz sudah dinilai" else "Jawaban terkirim", style = Pp.type.h3, color = Pp.colors.text)
                                    Text(submission?.feedback?.takeIf { it.isNotBlank() } ?: if (score != null) "Nilai kamu sudah tercatat." else "Soal esai akan dinilai oleh mentor.", style = Pp.type.sm, color = Pp.colors.text2)
                                }
                            }
                        }
                    }
                } else {
                    itemsIndexed(q.questions, key = { _, question -> question.id }) { index, question ->
                        QuestionCard(index, question, answers[question.id].orEmpty(), enabled = !busy, modifier = Modifier.padding(horizontal = 16.dp).staggerIn(index)) { answers[question.id] = it }
                    }
                }
            }
            if (!done) {
                PpStickyBar {
                    PpButton(
                        "Kirim Jawaban Quiz",
                        onClick = {
                            busy = true
                            scope.launch {
                                runCatching { app.graph.assignments.submitQuiz(token, assignmentId, q.questions.map { QuizAnswer(it.id, answers.getValue(it.id).trim()) }) }
                                    .onSuccess { result = it; app.message("Jawaban terkirim") }
                                    .onFailure { app.failure(it) }
                                busy = false
                            }
                        },
                        modifier = Modifier.weight(1f),
                        enabled = q.questions.isNotEmpty() && answered == q.questions.size,
                        loading = busy,
                        icon = Lucide.Send,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuestionCard(index: Int, question: Question, answer: String, enabled: Boolean, modifier: Modifier = Modifier, onAnswer: (String) -> Unit) {
    val c = Pp.colors
    val choice = question.type == "multiple_choice"
    PpCard(modifier.fillMaxWidth().animateContentSize()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Pertanyaan ${index + 1} · ${if (choice) "Pilihan ganda" else "Esai"}", style = Pp.type.xs, color = c.text2)
            PpText(question.text, Pp.type.bodyStrong, heading = true)
            if (choice) {
                question.options.orEmpty().forEach { option ->
                    val on = answer == option
                    Row(
                        Modifier.fillMaxWidth().clip(PpShapes.input).background(if (on) c.primarySoft else c.surface).border(1.dp, if (on) c.primary else c.border, PpShapes.input)
                            .pressable(if (enabled) ({ onAnswer(option) }) else null, role = Role.RadioButton, label = option).semantics { selected = on }.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(Modifier.size(20.dp).clip(CircleShape).border(2.dp, if (on) c.primary else c.text3, CircleShape), contentAlignment = Alignment.Center) {
                            if (on) Box(Modifier.size(10.dp).clip(CircleShape).background(c.primary))
                        }
                        Text(option, style = Pp.type.body, color = c.text)
                    }
                }
            } else {
                PpTextField(answer, { onAnswer(it.take(TextLimits.TEACHING_TEXT)) }, placeholder = "Tulis jawabanmu", singleLine = false, minLines = 4, enabled = enabled)
            }
        }
    }
}

/* ---------------- Meeting ---------------- */

@Composable
fun MeetingScreen(meetingId: String) = SignedIn("Sesi Live") { token ->
    val app = LocalApp.current
    val uri = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val meeting = rememberLoad(meetingId, token) { unlessNotOwned { app.graph.classWorkspace.meeting(token, meetingId) } }
    var feedback by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    PpScreen(statusBarScrim = rememberListScrolled(listState)) {
        LoadContent(meeting, frame = { BackFrame("Sesi Live", it) }, loading = { PpSkeleton(Modifier.padding(16.dp).fillMaxWidth().height(200.dp), PpShapes.card) }) { data ->
            if (data == null) {
                // Older notifications still open a session that was cancelled since.
                NotOwnedState(
                    "Sesi Live",
                    "Sesi ini tidak tersedia.",
                    "Sesi sudah dibatalkan atau kamu tidak terdaftar di bootcamp-nya.",
                    "Kembali",
                ) { app.nav.back() }
                return@LoadContent
            }
            val m = data.meeting
            val attended = data.myAttendance
            LazyColumn(state = listState, contentPadding = PaddingValues(bottom = 40.dp)) {
                item { PpTopBar("Sesi Live", onBack = app.nav::back) }
                item {
                    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.fillMaxWidth().clip(PpShapes.card).background(Pp.colors.hero).padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PpBadge(if (m.status == "completed") "Selesai" else "Live Bootcamp", if (m.status == "completed") BadgeTone.OnImage else BadgeTone.Live, icon = Lucide.Video)
                            Text(m.title, style = Pp.type.h2, color = Color.White)
                            data.course?.let { Text(it.title, style = Pp.type.sm, color = Color.White.copy(alpha = 0.85f)) }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Lucide.CalendarClock, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Text(listOfNotNull(m.date?.let { formatDate(it) }, m.time?.let { formatWibTime(it) }).joinToString(" · ").ifBlank { "Jadwal menyusul" }, style = Pp.type.sm, color = Color.White)
                            }
                            val mentors = data.mentorNames.ifEmpty { listOfNotNull(m.mentor?.name) }
                            val leadProfile = m.mentor?.userId?.takeIf { it.isNotBlank() }
                            if (mentors.isNotEmpty()) Text(
                                "Mentor: ${mentors.joinToString(", ")}",
                                Modifier.pressable(leadProfile?.let { id -> { app.nav.open(PublicProfileRoute(id)) } }, label = "Profil mentor"),
                                style = Pp.type.sm.copy(textDecoration = if (leadProfile != null) TextDecoration.Underline else null),
                                color = Color.White.copy(alpha = 0.85f),
                            )
                            safeLearningUrl(m.liveUrl)?.let { link -> PpButton("Gabung Sesi Live", { uri.openUri(link) }, Modifier.fillMaxWidth(), variant = PpButtonVariant.OnHero, icon = Lucide.Video) }
                        }
                        m.content?.takeIf { it.isNotBlank() }?.let {
                            PpCard(Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    PpText("Materi sesi", Pp.type.h3, heading = true)
                                    Text(it, style = Pp.type.body, color = Pp.colors.text)
                                }
                            }
                        }
                        PpCard(Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                PpText("Absensi", Pp.type.h3, heading = true)
                                if (attended != null) {
                                    val (label, tone) = attendanceLabel(attended.status) ?: (attended.status to BadgeTone.Neutral)
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        PpBadge(label, tone, icon = Lucide.CircleCheck)
                                        attended.checkInTime?.let { Text(formatDate(it, withTime = true), style = Pp.type.xs, color = Pp.colors.text2) }
                                    }
                                    attended.feedback?.takeIf { it.isNotBlank() }?.let { Text("Masukanmu: $it", style = Pp.type.sm, color = Pp.colors.text2) }
                                } else if (!m.hasStarted) {
                                    Text("Absensi dibuka saat sesi dimulai.", style = Pp.type.sm, color = Pp.colors.text2)
                                } else {
                                    PpTextField(feedback, { feedback = it.take(TextLimits.SHORT_FORM_TEXT) }, label = "Masukan untuk sesi (opsional)", placeholder = "Apa yang kamu pelajari hari ini?", singleLine = false, minLines = 3)
                                    PpButton("Catat Kehadiran", {
                                        busy = true
                                        scope.launch {
                                            runCatching { app.graph.classWorkspace.checkIn(token, meetingId, feedback.trim().ifBlank { null }) }
                                                .onSuccess { updated -> meeting.update { updated }; app.message("Kehadiran berhasil dicatat 🎉") }
                                                .onFailure { app.failure(it) }
                                            busy = false
                                        }
                                    }, Modifier.fillMaxWidth(), loading = busy, icon = Lucide.CircleCheck)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/* ---------------- Owned digital product ---------------- */

@Composable
fun OwnedProductScreen(productId: String) = SignedIn("Produk Saya") { token ->
    val app = LocalApp.current
    val uri = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val product = rememberLoad(productId, token) { unlessNotOwned { app.graph.learning.getProduct(token, productId) } }
    var busy by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    PpScreen(statusBarScrim = rememberListScrolled(listState)) {
        LoadContent(product, frame = { BackFrame("Produk Saya", it) }, loading = { PpSkeleton(Modifier.padding(16.dp).fillMaxWidth().height(220.dp), PpShapes.card) }) { p ->
            if (p == null) {
                NotOwnedState("Produk Saya", "Kamu belum memiliki akses ke produk ini.", "File dan petunjuk produk tersedia untuk akun yang memiliki akses.", "Kembali") {
                    app.nav.back()
                }
                return@LoadContent
            }
            LazyColumn(state = listState, contentPadding = PaddingValues(bottom = 40.dp)) {
                item { PpTopBar("Produk Saya", onBack = app.nav::back) }
                item {
                    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        PpRemoteImage(p.coverUrl, null, Modifier.fillMaxWidth().height(200.dp).clip(PpShapes.card))
                        PpBadge("Produk Digital", BadgeTone.Green)
                        PpText(p.title, Pp.type.h1, heading = true)
                        p.description?.takeIf { it.isNotBlank() }?.let { UserText(it, style = Pp.type.body, color = Pp.colors.text, linkColor = Pp.colors.primary) }
                        p.instructions?.takeIf { it.isNotBlank() }?.let {
                            PpCard(Modifier.fillMaxWidth(), color = Pp.colors.primarySoft) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Petunjuk dari merchant", style = Pp.type.smStrong, color = Pp.colors.text)
                                    UserText(it, style = Pp.type.sm, color = Pp.colors.text, linkColor = Pp.colors.primary)
                                }
                            }
                        }
                        PpText("File produk", Pp.type.h3, heading = true)
                        val file = p.file
                        if (file == null) {
                            PpEmptyState(Lucide.FileText, "File belum tersedia", subtitle = "Hubungi merchant bila file belum muncul.")
                        } else {
                            PpCard(Modifier.fillMaxWidth(), padding = PaddingValues(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    FileTile(BadgeTone.Green)
                                    Column(Modifier.weight(1f)) {
                                        Text(file.name, style = Pp.type.bodyStrong, color = Pp.colors.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text(listOfNotNull(file.format?.uppercase(), file.size?.let(::formatBytes)).joinToString(" · ").ifBlank { "File" }, style = Pp.type.xs, color = Pp.colors.text2)
                                    }
                                }
                            }
                            PpButton("Unduh File", {
                                // Download links are signed and expire: reload the product for a fresh link first.
                                busy = true
                                scope.launch {
                                    runCatching { app.graph.learning.getProduct(token, productId) }
                                        .onSuccess { fresh -> safeLearningUrl(fresh.file?.downloadUrl)?.let(uri::openUri) ?: app.alert("File belum tersedia.") }
                                        .onFailure { app.failure(it) }
                                    busy = false
                                }
                            }, Modifier.fillMaxWidth(), icon = Lucide.Download, loading = busy)
                        }
                    }
                }
            }
        }
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1_048_576 -> "${(bytes * 10 / 1_048_576) / 10.0} MB".replace('.', ',')
    bytes >= 1024 -> "${bytes / 1024} KB"
    else -> "$bytes B"
}
