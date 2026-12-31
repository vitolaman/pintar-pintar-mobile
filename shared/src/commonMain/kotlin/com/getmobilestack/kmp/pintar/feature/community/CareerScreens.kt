package com.getmobilestack.kmp.pintar.feature.community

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Bookmark
import com.composables.icons.lucide.BookmarkCheck
import com.composables.icons.lucide.Briefcase
import com.composables.icons.lucide.CalendarCheck
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ClipboardList
import com.composables.icons.lucide.Clock
import com.composables.icons.lucide.FileUp
import com.composables.icons.lucide.Hourglass
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.MapPin
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.Send
import com.composables.icons.lucide.Share2
import com.composables.icons.lucide.Tag
import com.composables.icons.lucide.Video
import com.composables.icons.lucide.Wallet
import com.getmobilestack.kmp.pintar.app.ApplicationsRoute
import com.getmobilestack.kmp.pintar.app.BackFrame
import com.getmobilestack.kmp.pintar.app.JobRoute
import com.getmobilestack.kmp.pintar.app.JobsRoute
import com.getmobilestack.kmp.pintar.app.LoadContent
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.MerchantStoreRoute
import com.getmobilestack.kmp.pintar.app.WebConfig
import com.getmobilestack.kmp.pintar.app.Workspace
import com.getmobilestack.kmp.pintar.app.rememberLoad
import com.getmobilestack.kmp.pintar.designsystem.BadgeTone
import com.getmobilestack.kmp.pintar.designsystem.FloatingNavSpace
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpAvatar
import com.getmobilestack.kmp.pintar.designsystem.PpBadge
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.designsystem.PpButtonVariant
import com.getmobilestack.kmp.pintar.designsystem.PpCard
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState
import com.getmobilestack.kmp.pintar.designsystem.PpIconButton
import com.getmobilestack.kmp.pintar.designsystem.PpListRow
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpSearchBar
import com.getmobilestack.kmp.pintar.designsystem.PpSheet
import com.getmobilestack.kmp.pintar.designsystem.PpShapes
import com.getmobilestack.kmp.pintar.designsystem.PpSkeleton
import com.getmobilestack.kmp.pintar.designsystem.PpStat
import com.getmobilestack.kmp.pintar.designsystem.PpStickyBar
import com.getmobilestack.kmp.pintar.designsystem.PpTabs
import com.getmobilestack.kmp.pintar.designsystem.PpText
import com.getmobilestack.kmp.pintar.designsystem.PpTextField
import com.getmobilestack.kmp.pintar.designsystem.PpTopBar
import com.getmobilestack.kmp.pintar.designsystem.formatDate
import com.getmobilestack.kmp.pintar.designsystem.ppShadow
import com.getmobilestack.kmp.pintar.designsystem.pressable
import com.getmobilestack.kmp.pintar.designsystem.rememberListScrolled
import com.getmobilestack.kmp.pintar.designsystem.staggerIn
import com.getmobilestack.kmp.pintar.designsystem.toneColors
import com.getmobilestack.kmp.pintar.jobs.ApplyJob
import com.getmobilestack.kmp.pintar.jobs.Job
import com.getmobilestack.kmp.pintar.jobs.JobApplication
import com.getmobilestack.kmp.pintar.jobs.canApply
import com.getmobilestack.kmp.pintar.jobs.cvFileError
import com.getmobilestack.kmp.pintar.learning.safeLearningUrl
import io.github.vinceglb.filekit.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.core.PickerType
import io.github.vinceglb.filekit.core.PlatformFile
import io.ktor.http.encodeURLPathPart
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/* ---------------- Job board ---------------- */

@Composable
fun JobsScreen() {
    val app = LocalApp.current
    val session by app.session.session.collectAsState()
    val workspace by app.session.workspace.collectAsState()
    val isTab = workspace == Workspace.Learner
    val token = session?.token
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    var applied by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(query) { delay(400); applied = query.trim() }
    var board by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val available = rememberPaged(applied, token, itemId = { it.id }) { page ->
        app.graph.jobs.search(applied, page, token).let { board = it.data.activeJobs to it.data.recruitingMerchants; it.data.jobs to it.meta.totalPages }
    }
    val saved = rememberPaged(token, tab, itemId = { it.id }) { page ->
        if (token == null || tab != 1) emptyList<Job>() to 1 else app.graph.jobs.saved(token, page).let { it.data to it.meta.totalPages }
    }
    val list = if (tab == 0) available else saved
    val listState = rememberLazyListState()

    PpScreen(statusBarScrim = rememberListScrolled(listState)) {
        LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(bottom = if (isTab) FloatingNavSpace + 16.dp else 40.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item(key = "bar") {
                PpTopBar("Bursa Karir", onBack = if (isTab) null else app.nav::back, actions = {
                    PpIconButton(Lucide.ClipboardList, "Lamaran saya", { if (app.requireToken() != null) app.nav.open(ApplicationsRoute) })
                })
            }
            item(key = "hero") {
                Column(
                    Modifier.padding(horizontal = 16.dp).fillMaxWidth().ppShadow(PpShapes.card, Pp.colors, 18.dp).clip(PpShapes.card).background(Pp.colors.hero).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PpBadge("BURSA KARIR & REKRUTMEN TUTOR", BadgeTone.OnImage, icon = Lucide.Briefcase)
                    PpText("Peluang Mengajar & Jadi Mentor", Pp.type.h2, Color.White, heading = true)
                    Text("Jelajahi lowongan mentor dan bangun karier bersama merchant di Pintar Pintar.", style = Pp.type.sm, color = Color.White.copy(alpha = 0.85f))
                    board?.let { (jobs, merchants) ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassStat("$jobs", "Lowongan aktif", Lucide.Briefcase, Modifier.weight(1f))
                            GlassStat("$merchants", "Merchant merekrut", Lucide.Wallet, Modifier.weight(1f))
                        }
                    }
                }
            }
            item(key = "search") { PpSearchBar("Cari posisi, skill, atau merchant", Modifier.padding(horizontal = 16.dp), value = query, onValueChange = { query = it.take(100) }) }
            item(key = "tabs") { PpTabs(listOf("Tersedia", "Tersimpan"), tab, { tab = it }) }
            if (tab == 1 && token == null) {
                item(key = "signin") { PpEmptyState(Lucide.Bookmark, "Masuk untuk menyimpan lowongan", actionLabel = "Masuk", onAction = { app.requireToken() }) }
            } else {
                if (!list.loading && list.error == null && list.items.isEmpty()) {
                    item(key = "empty") {
                        if (tab == 0) PpEmptyState(Lucide.Search, "Lowongan tidak ditemukan", subtitle = if (applied.isBlank()) "Belum ada lowongan aktif." else "Coba kata kunci lain.")
                        else PpEmptyState(Lucide.Bookmark, "Belum ada lowongan tersimpan", subtitle = "Simpan lowongan untuk dibaca nanti.")
                    }
                }
                itemsIndexed(list.items, key = { _, j -> j.id }) { i, job ->
                    JobCard(job, Modifier.padding(horizontal = 16.dp).staggerIn(i)) { app.nav.open(JobRoute(job.id)) }
                }
                pagedFooter(list)
            }
        }
    }
}

@Composable
private fun GlassStat(value: String, label: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Row(
        modifier.clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.14f)).border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(16.dp)).padding(12.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
        Column {
            Text(value, style = Pp.type.h3, color = Color.White)
            Text(label, style = Pp.type.xs, color = Color.White.copy(alpha = 0.85f), maxLines = 1)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun JobCard(job: Job, modifier: Modifier = Modifier, onOpen: () -> Unit) {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    var saved by remember(job.id, job.isSaved) { mutableStateOf(job.isSaved) }
    PpCard(modifier.fillMaxWidth(), onClick = onOpen, onClickLabel = "Buka lowongan ${job.title}") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PpAvatar(job.merchant.name, size = 46.dp, imageUrl = job.merchant.logoUrl)
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(job.title, style = Pp.type.title, color = Pp.colors.text, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        if (job.isNew) PpBadge("Baru", BadgeTone.Green)
                    }
                    Text(listOfNotNull(job.merchant.name, job.location).joinToString(" · "), style = Pp.type.sm, color = Pp.colors.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                PpIconButton(if (saved) Lucide.BookmarkCheck else Lucide.Bookmark, if (saved) "Hapus dari tersimpan" else "Simpan lowongan", {
                    val token = app.requireToken() ?: return@PpIconButton
                    val target = !saved
                    saved = target
                    scope.launch {
                        runCatching { app.graph.jobs.setSaved(token, job.id, target) }
                            .onSuccess { app.message(if (target) "Lowongan disimpan" else "Dihapus dari tersimpan") }
                            .onFailure { saved = !target; app.failure(it) }
                    }
                }, tint = if (saved) Pp.colors.primary else Pp.colors.text2)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                job.salary?.let { PpBadge(it, BadgeTone.Green, icon = Lucide.Wallet) }
                PpBadge("${job.contractType} / ${job.workType}", BadgeTone.Blue, icon = Lucide.MapPin)
                job.category?.let { PpBadge(it, icon = Lucide.Tag) }
                if (!job.canApply()) PpBadge("Ditutup", BadgeTone.Red)
            }
            Text(
                listOfNotNull(job.createdAt?.let { "Diposting ${formatDate(it)}" }, job.requirements.lineSequence().firstOrNull { it.isNotBlank() }?.trim()).joinToString(" · "),
                style = Pp.type.xs, color = Pp.colors.text2, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/* ---------------- Job detail ---------------- */

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JobScreen(jobId: String) {
    val app = LocalApp.current
    val uri = LocalUriHandler.current
    val session by app.session.session.collectAsState()
    val token = session?.token
    val scope = rememberCoroutineScope()
    val job = rememberLoad(jobId, token) { app.graph.jobs.detail(jobId, token) }
    var applying by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    PpScreen(statusBarScrim = rememberListScrolled(listState)) {
        LoadContent(job, frame = { BackFrame(body = it) }, loading = { PpSkeleton(Modifier.padding(16.dp).fillMaxWidth().height(260.dp), PpShapes.card) }) { j ->
            var saved by remember(j.id, j.isSaved) { mutableStateOf(j.isSaved) }
            LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(bottom = 120.dp)) {
                item {
                    PpTopBar(onBack = app.nav::back, actions = {
                        PpIconButton(if (saved) Lucide.BookmarkCheck else Lucide.Bookmark, if (saved) "Hapus dari tersimpan" else "Simpan lowongan", {
                            val t = app.requireToken() ?: return@PpIconButton
                            val target = !saved
                            saved = target
                            scope.launch {
                                runCatching { app.graph.jobs.setSaved(t, j.id, target) }
                                    .onSuccess { app.message(if (target) "Lowongan disimpan" else "Dihapus dari tersimpan") }
                                    .onFailure { saved = !target; app.failure(it) }
                            }
                        }, tint = if (saved) Pp.colors.primary else null)
                        PpIconButton(Lucide.Share2, "Bagikan lowongan", { uri.openUri(WebConfig.url("job-board/${j.id.encodeURLPathPart()}")) })
                    })
                }
                item {
                    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            PpAvatar(j.merchant.name, size = 56.dp, imageUrl = j.merchant.logoUrl)
                            Column(Modifier.weight(1f)) {
                                Text(j.merchant.name, style = Pp.type.sm, color = Pp.colors.text2)
                                PpText(j.title, Pp.type.h2, heading = true)
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            j.category?.let { PpBadge(it, BadgeTone.Blue, icon = Lucide.Tag) }
                            j.createdAt?.let { PpBadge("Diposting ${formatDate(it)}", icon = Lucide.Clock) }
                            if (!j.canApply()) PpBadge("Lowongan ditutup", BadgeTone.Red)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PpStat(j.salary ?: "Tidak dicantumkan", "Kompensasi", Modifier.weight(1f), icon = Lucide.Wallet, tone = BadgeTone.Green)
                            PpStat("${j.contractType} / ${j.workType}", j.location ?: "Lokasi fleksibel", Modifier.weight(1f), icon = Lucide.MapPin)
                        }
                        PpCard(Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                PpText("Persyaratan", Pp.type.h3, heading = true)
                                j.requirements.lines().filter { it.isNotBlank() }.forEach { Text("• ${it.trim().removePrefix("-").removePrefix("•").trim()}", style = Pp.type.body, color = Pp.colors.text) }
                            }
                        }
                        if (j.skills.isNotEmpty()) {
                            PpCard(Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PpText("Skill", Pp.type.h3, heading = true)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { j.skills.forEach { PpBadge(it, BadgeTone.Blue) } }
                                }
                            }
                        }
                        PpCard(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
                            PpListRow(j.merchant.name, subtitle = "Lihat profil merchant", leading = { PpAvatar(j.merchant.name, size = 40.dp, imageUrl = j.merchant.logoUrl) },
                                onClick = j.merchant.id?.let { id -> { app.nav.open(MerchantStoreRoute(id)) } })
                        }
                    }
                }
            }
            PpStickyBar {
                PpButton(
                    if (j.canApply()) "Easy Apply" else "Lowongan ditutup",
                    { if (app.requireToken() != null) applying = true },
                    Modifier.weight(1f), icon = Lucide.Send, enabled = j.canApply(),
                )
            }
            if (applying) ApplySheet(j, onDismiss = { applying = false }) { applying = false; app.nav.open(ApplicationsRoute) }
        }
    }
}

@Composable
private fun ApplySheet(job: Job, onDismiss: () -> Unit, onApplied: () -> Unit) {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    val profile by app.session.profile.collectAsState()
    var name by remember { mutableStateOf(profile?.name.orEmpty()) }
    var email by remember { mutableStateOf(profile?.email.orEmpty()) }
    var phone by remember { mutableStateOf(profile?.phone.orEmpty()) }
    var linkedin by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var cv by remember { mutableStateOf<PlatformFile?>(null) }
    var cvError by remember { mutableStateOf<String?>(null) }
    var cvAsset by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val picker = rememberFilePickerLauncher(type = PickerType.File(extensions = listOf("pdf", "doc", "docx")), title = "Pilih CV") { file ->
        if (file != null) {
            cvError = cvFileError(file.name, file.getSize() ?: 1L)
            cv = file.takeIf { cvError == null }
            cvAsset = null
        }
    }
    PpSheet(onDismiss = { if (!busy) onDismiss() }, title = "Lamar ${job.title}") {
        PpTextField(name, { name = it.take(150) }, label = "Nama lengkap")
        PpTextField(email, { email = it.take(254) }, label = "Email", keyboardType = KeyboardType.Email)
        PpTextField(phone, { phone = it.take(32) }, label = "No. HP", placeholder = "08…", keyboardType = KeyboardType.Phone)
        PpTextField(linkedin, { linkedin = it.take(500) }, label = "LinkedIn (opsional)", placeholder = "https://linkedin.com/in/…", keyboardType = KeyboardType.Uri)
        Row(
            Modifier.fillMaxWidth().clip(PpShapes.input).border(1.5.dp, if (cvError != null) Pp.colors.danger else Pp.colors.border, PpShapes.input)
                .pressable({ picker.launch() }, label = "Pilih CV").padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val (bg, fg) = toneColors(BadgeTone.Blue)
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(bg), contentAlignment = Alignment.Center) { Icon(Lucide.FileUp, null, tint = fg, modifier = Modifier.size(18.dp)) }
            Column(Modifier.weight(1f)) {
                Text(cv?.name ?: "Unggah CV", style = Pp.type.bodyStrong, color = Pp.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(cvError ?: "PDF, DOC, atau DOCX hingga 10 MB", style = Pp.type.xs, color = if (cvError != null) Pp.colors.danger else Pp.colors.text2)
            }
        }
        PpTextField(note, { note = it.take(1000) }, label = "Catatan untuk merchant (opsional)", singleLine = false, minLines = 3)
        PpButton("Kirim Lamaran", {
            val token = app.session.token ?: return@PpButton
            val file = cv ?: return@PpButton
            busy = true
            scope.launch {
                runCatching {
                    val asset = cvAsset ?: run {
                        val bytes = file.readBytes()
                        cvFileError(file.name, bytes.size.toLong())?.let { throw IllegalArgumentException(it) }
                        app.graph.jobApplications.uploadCv(token, file.name, bytes).also { cvAsset = it }
                    }
                    app.graph.jobApplications.apply(token, job.id, ApplyJob(name.trim(), email.trim(), phone.trim(), linkedin.trim().ifBlank { null }, asset, note.trim().ifBlank { null }))
                }.onSuccess { app.message("Lamaran terkirim"); onApplied() }
                    .onFailure { app.failure(it) }
                busy = false
            }
        }, Modifier.fillMaxWidth(), enabled = name.isNotBlank() && email.isNotBlank() && phone.isNotBlank() && cv != null, loading = busy, icon = Lucide.Send)
    }
}

/* ---------------- Applications ---------------- */

private val steps = listOf("Dikirim", "Review", "Wawancara", "Hasil")

private fun stepOf(status: String) = when (status) {
    "review" -> 1
    "interview" -> 2
    "accepted", "rejected" -> 3
    else -> 0
}

private fun statusLabel(status: String): Pair<String, BadgeTone> = when (status) {
    "review" -> "Dalam Review" to BadgeTone.Amber
    "interview" -> "Wawancara" to BadgeTone.Purple
    "accepted" -> "Diterima" to BadgeTone.Green
    "rejected" -> "Ditolak" to BadgeTone.Red
    else -> status to BadgeTone.Neutral
}

@Composable
fun ApplicationsScreen() {
    val app = LocalApp.current
    val session by app.session.session.collectAsState()
    val workspace by app.session.workspace.collectAsState()
    val isTab = workspace == Workspace.Learner
    val token = session?.token
    val listState = rememberLazyListState()
    PpScreen(statusBarScrim = rememberListScrolled(listState)) {
        if (token == null) {
            Column { PpTopBar("Progress Lamaran", onBack = app.nav::back); PpEmptyState(Lucide.ClipboardList, "Masuk untuk melihat lamaran", actionLabel = "Masuk", onAction = { app.requireToken() }) }
            return@PpScreen
        }
        val list = rememberPaged(token, itemId = { it.id }) { page -> app.graph.jobApplications.applications(token, page).let { it.data.applications to it.meta.totalPages } }
        LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { PpTopBar("Progress Lamaran", onBack = app.nav::back) }
            if (list.items.isNotEmpty()) {
                item {
                    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PpStat("${list.items.size}${if (list.hasMore) "+" else ""}", "Total Lamaran", Modifier.weight(1f), icon = Lucide.Send)
                            PpStat("${list.items.count { it.status == "review" }}", "Dalam Review", Modifier.weight(1f), icon = Lucide.Hourglass, tone = BadgeTone.Amber)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PpStat("${list.items.count { it.status == "interview" }}", "Wawancara", Modifier.weight(1f), icon = Lucide.CalendarCheck, tone = BadgeTone.Purple)
                            PpStat("${list.items.count { it.status == "accepted" }}", "Diterima", Modifier.weight(1f), icon = Lucide.Check, tone = BadgeTone.Green)
                        }
                    }
                }
            }
            if (!list.loading && list.error == null && list.items.isEmpty()) {
                item { PpEmptyState(Lucide.Briefcase, "Belum ada lamaran", subtitle = "Lamar lowongan mentor di Bursa Karir.", actionLabel = "Cari Lowongan", onAction = { app.nav.open(JobsRoute) }) }
            }
            itemsIndexed(list.items, key = { _, a -> a.id }) { i, a -> ApplicationCard(a, Modifier.padding(horizontal = 16.dp).staggerIn(i)) { app.nav.open(JobRoute(a.job.id)) } }
            pagedFooter(list)
            if (list.items.isNotEmpty()) {
                item { PpButton("Cari Lowongan Lain", { app.nav.open(JobsRoute) }, Modifier.padding(horizontal = 16.dp).fillMaxWidth(), variant = PpButtonVariant.Soft, icon = Lucide.Search) }
            }
        }
    }
}

@Composable
private fun ApplicationCard(a: JobApplication, modifier: Modifier = Modifier, onOpen: () -> Unit) {
    val uri = LocalUriHandler.current
    val (label, tone) = statusLabel(a.status)
    val step = stepOf(a.status)
    PpCard(modifier.fillMaxWidth(), onClick = onOpen, onClickLabel = "Buka lowongan ${a.job.title}") {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PpAvatar(a.merchant.name, size = 44.dp, imageUrl = a.merchant.logoUrl)
                Column(Modifier.weight(1f)) {
                    Text(a.job.title, style = Pp.type.bodyStrong, color = Pp.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${a.merchant.name} · Dilamar ${formatDate(a.createdAt)}", style = Pp.type.xs, color = Pp.colors.text2, maxLines = 2)
                }
                PpBadge(label, tone)
            }
            StepIndicator(step, rejected = a.status == "rejected")
            a.interviewAt?.let { at ->
                Row(
                    Modifier.fillMaxWidth().clip(PpShapes.input).background(Pp.colors.purpleSoft).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Lucide.CalendarCheck, null, tint = Pp.colors.purple, modifier = Modifier.size(18.dp))
                    Text("Wawancara ${formatDate(at, withTime = true)}", style = Pp.type.smStrong, color = Pp.colors.text, modifier = Modifier.weight(1f))
                    safeLearningUrl(a.interviewUrl)?.let { link -> PpButton("Gabung", { uri.openUri(link) }, small = true, icon = Lucide.Video) }
                }
            }
        }
    }
}

@Composable
private fun StepIndicator(current: Int, rejected: Boolean) {
    val c = Pp.colors
    Column(Modifier.semantics(mergeDescendants = true) { contentDescription = "Tahap ${current + 1} dari ${steps.size}: ${steps[current]}" }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            steps.indices.forEach { i ->
                val done = i < current || (i == current && i == steps.lastIndex)
                val active = i == current
                val color = if (rejected && i == steps.lastIndex) c.danger else c.primary
                Box(
                    Modifier.size(if (active) 24.dp else 20.dp).clip(CircleShape)
                        .background(if (done) color else c.surface)
                        .border(2.dp, if (done || active) color else c.border, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { if (done) Icon(Lucide.Check, null, tint = Color.White, modifier = Modifier.size(12.dp)) }
                if (i < steps.lastIndex) Box(Modifier.weight(1f).height(3.dp).background(if (i < current) color else c.border))
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            steps.forEachIndexed { i, s ->
                Text(s, style = Pp.type.xs, color = if (i <= current) c.text else c.text3, modifier = Modifier.width(0.dp).weight(1f), maxLines = 1,
                    textAlign = when (i) { 0 -> androidx.compose.ui.text.style.TextAlign.Start; steps.lastIndex -> androidx.compose.ui.text.style.TextAlign.End; else -> androidx.compose.ui.text.style.TextAlign.Center })
            }
        }
    }
}
