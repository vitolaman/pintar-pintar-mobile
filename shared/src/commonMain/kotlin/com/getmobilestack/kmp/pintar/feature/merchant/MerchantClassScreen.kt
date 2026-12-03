package com.getmobilestack.kmp.pintar.feature.merchant

import com.getmobilestack.kmp.pintar.text.UserText
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Award
import com.composables.icons.lucide.CalendarDays
import com.composables.icons.lucide.CircleCheck
import com.composables.icons.lucide.ClipboardList
import com.composables.icons.lucide.ExternalLink
import com.composables.icons.lucide.GraduationCap
import com.composables.icons.lucide.Link
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.MessagesSquare
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.SquarePen
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.UserCog
import com.composables.icons.lucide.Users
import com.composables.icons.lucide.Video
import com.composables.icons.lucide.Youtube
import com.getmobilestack.kmp.pintar.app.Load
import com.getmobilestack.kmp.pintar.app.LoadContent
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.MerchantClassEditRoute
import com.getmobilestack.kmp.pintar.app.MerchantClassRoute
import com.getmobilestack.kmp.pintar.app.WebConfig
import com.getmobilestack.kmp.pintar.app.rememberLoad
import com.getmobilestack.kmp.pintar.dashboard.ManagedChapter
import com.getmobilestack.kmp.pintar.dashboard.ManagedVideo
import com.getmobilestack.kmp.pintar.dashboard.MerchantClass
import com.getmobilestack.kmp.pintar.designsystem.BadgeTone
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpAvatar
import com.getmobilestack.kmp.pintar.designsystem.PpBadge
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.designsystem.PpButtonVariant
import com.getmobilestack.kmp.pintar.designsystem.PpCard
import com.getmobilestack.kmp.pintar.designsystem.PpDivider
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState
import com.getmobilestack.kmp.pintar.designsystem.PpGroup
import com.getmobilestack.kmp.pintar.designsystem.PpIconButton
import com.getmobilestack.kmp.pintar.designsystem.PpListRow
import com.getmobilestack.kmp.pintar.designsystem.PpProgress
import com.getmobilestack.kmp.pintar.designsystem.PpRemoteImage
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpSheet
import com.getmobilestack.kmp.pintar.designsystem.PpSkeleton
import com.getmobilestack.kmp.pintar.designsystem.PpTabs
import com.getmobilestack.kmp.pintar.designsystem.PpText
import com.getmobilestack.kmp.pintar.designsystem.PpTextField
import com.getmobilestack.kmp.pintar.designsystem.PpTopBar
import com.getmobilestack.kmp.pintar.designsystem.formatDate
import com.getmobilestack.kmp.pintar.designsystem.formatPrice
import com.getmobilestack.kmp.pintar.designsystem.formatRupiah
import com.getmobilestack.kmp.pintar.designsystem.pressable
import com.getmobilestack.kmp.pintar.designsystem.staggerIn
import com.getmobilestack.kmp.pintar.designsystem.toneColors
import com.getmobilestack.kmp.pintar.learning.safeLearningUrl
import kotlinx.coroutines.launch

/** Class manager tabs in web order; `slug` is the web path under merchant/manage-class/<id>/. */
private enum class ManageTab(val label: String, val slug: String) {
    Detail("Detail", "detail"), Materi("Materi", "materi"), Meeting("Meeting", "meeting"), Absensi("Absensi", "absensi"),
    Tugas("Tugas & Nilai", "tugas"), Mentor("Mentor", "tutor"), Siswa("Siswa", "siswa"), Sertifikat("Sertifikat", "sertifikasi"),
    Diskusi("Diskusi", "diskusi"),
}

@Composable
fun MerchantClassScreen(route: MerchantClassRoute) {
    val app = LocalApp.current
    val repos = rememberMerchantRepos()
    val token = app.session.token
    val detail = rememberLoad(route.id, token) { repos.catalog.classDetail(token ?: error("signed out"), route.id) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val list = rememberLazyListState()
    val scrolled by remember { derivedStateOf { list.firstVisibleItemIndex > 0 || list.firstVisibleItemScrollOffset > 160 } }
    val uri = LocalUriHandler.current

    PpScreen(lightStatusIcons = !scrolled || Pp.colors.isDark) {
        if (token == null) { SignInRequired(); return@PpScreen }
        val loadedClass = (detail.state as? Load.Ready)?.value
        val visibleTabs = remember(loadedClass?.type) {
            if (loadedClass?.type == "kelas") ManageTab.entries.filterNot { it == ManageTab.Meeting || it == ManageTab.Absensi }
            else ManageTab.entries
        }
        val activeIndex = tab.coerceIn(0, visibleTabs.lastIndex)
        val current = visibleTabs[activeIndex]
        LazyColumn(state = list, contentPadding = PaddingValues(bottom = 40.dp)) {
            item(key = "header") {
                val cls = loadedClass
                Box(Modifier.fillMaxWidth().height(230.dp).clip(RoundedCornerShape(bottomStart = 34.dp, bottomEnd = 34.dp))) {
                    PpRemoteImage(cls?.coverUrl, null, Modifier.fillMaxSize())
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color(0x80050B1A), 0.45f to Color(0x33050B1A), 1f to Color(0xE6050B1A))))
                    Column(Modifier.align(Alignment.BottomStart).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (cls != null) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PpBadge(itemTypeLabel(cls.type), if (cls.type == "bootcamp") BadgeTone.Live else BadgeTone.OnImage)
                                classStatus(cls.status).let { (label, _) -> PpBadge(label, BadgeTone.OnImage) }
                            }
                            Text(cls.title, style = Pp.type.h2, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        } else {
                            PpSkeleton(Modifier.size(220.dp, 26.dp))
                        }
                    }
                }
            }
            item(key = "tabs") {
                PpTabs(visibleTabs.map { it.label }, activeIndex, { tab = it }, Modifier.padding(top = 14.dp, bottom = 6.dp))
            }
            when (current) {
                ManageTab.Detail -> item(key = "detail") { LoadContent(detail, loading = { TabSkeleton() }) { cls -> DetailTab(cls) } }
                ManageTab.Materi -> materiTab(route.id)
                ManageTab.Meeting -> meetingTab(route.id)
                ManageTab.Siswa -> studentsTab(route.id)
                ManageTab.Tugas -> assignmentsTab(route.id)
                else -> item(key = "web-${current.slug}") { WebOnlyTab(route.id, current) }
            }
        }
        PpTopBar(
            title = if (scrolled) (detail.state as? Load.Ready)?.value?.title ?: "Kelola Kelas" else null,
            onBack = app.nav::back,
            onHero = !scrolled,
            modifier = if (scrolled) Modifier.background(Pp.colors.bg) else Modifier,
            actions = {
                PpIconButton(Lucide.ExternalLink, "Buka di website", { uri.openUri(WebConfig.url("merchant/manage-class/${route.id}/${current.slug}")) }, glass = !scrolled)
                PpIconButton(Lucide.Pencil, "Ubah kelas", { app.nav.open(MerchantClassEditRoute(route.id)) }, glass = !scrolled)
            },
        )
    }
}

@Composable
private fun DetailTab(cls: MerchantClass) {
    val app = LocalApp.current
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PpGroup {
            DetailLine("Tipe", itemTypeLabel(cls.type))
            PpDivider(inset = 16.dp)
            DetailLine("Status", classStatus(cls.status).first)
            PpDivider(inset = 16.dp)
            DetailLine("Kategori skill", cls.skillCategory ?: "Belum diisi")
            cls.level?.let { PpDivider(inset = 16.dp); DetailLine("Level", it) }
            cls.duration?.let { PpDivider(inset = 16.dp); DetailLine("Durasi", it) }
            PpDivider(inset = 16.dp)
            DetailLine("Harga jual", formatPrice(cls.sellingPrice))
            if ((cls.originalPrice ?: 0.0) > cls.sellingPrice) { PpDivider(inset = 16.dp); DetailLine("Harga normal", formatRupiah(cls.originalPrice ?: 0.0)) }
        }
        cls.description?.takeIf { it.isNotBlank() }?.let {
            PpCard(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PpText("Deskripsi", Pp.type.h3, heading = true)
                    UserText(it, style = Pp.type.sm, color = Pp.colors.text, linkColor = Pp.colors.primary)
                }
            }
        }
        PpButton("Ubah Detail Kelas", { app.nav.open(MerchantClassEditRoute(cls.id)) }, Modifier.fillMaxWidth(), variant = PpButtonVariant.Soft, icon = Lucide.SquarePen)
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, style = Pp.type.sm, color = Pp.colors.text2, modifier = Modifier.weight(1f))
        Text(value, style = Pp.type.smStrong, color = Pp.colors.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/* ---------------- Materi ---------------- */

private sealed interface MateriSheet {
    data object AddChapter : MateriSheet
    data class AddVideo(val chapter: ManagedChapter) : MateriSheet
    data class DeleteChapter(val chapter: ManagedChapter) : MateriSheet
    data class DeleteVideo(val chapter: ManagedChapter, val video: ManagedVideo) : MateriSheet
}

private fun LazyListScope.materiTab(classId: String) {
    item(key = "materi") { MateriContent(classId) }
}

@Composable
private fun MateriContent(classId: String) {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    var reload by remember { mutableIntStateOf(0) }
    val chapters = rememberLoad(classId, reload) { app.graph.merchantManagement.chapters(app.session.token ?: error("signed out"), classId) }
    var sheet by remember { mutableStateOf<MateriSheet?>(null) }
    var busy by remember { mutableStateOf(false) }
    val uri = LocalUriHandler.current

    fun run(success: String, action: suspend (String) -> Unit) {
        val token = app.requireToken() ?: return
        busy = true
        scope.launch {
            runCatching { action(token) }
                .onSuccess { app.message(success); sheet = null; reload++ }
                .onFailure { app.failure(it) }
            busy = false
        }
    }

    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PpButton("Tambah BAB", { sheet = MateriSheet.AddChapter }, Modifier.weight(1f), icon = Lucide.Plus, small = true)
            PpButton("Unggah Video", { uri.openUri(WebConfig.url("merchant/manage-class/$classId/materi")) }, Modifier.weight(1f), variant = PpButtonVariant.Secondary, icon = Lucide.ExternalLink, small = true)
        }
        LoadContent(chapters, loading = { TabSkeleton() }) { list ->
            if (list.isEmpty()) {
                PpEmptyState(Lucide.ClipboardList, "Belum ada materi", subtitle = "Tambahkan BAB pertama, lalu isi dengan video YouTube.", actionLabel = "Tambah BAB", onAction = { sheet = MateriSheet.AddChapter })
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                list.forEachIndexed { index, chapter -> ChapterCard(index, chapter, onAddVideo = { sheet = MateriSheet.AddVideo(chapter) }, onDelete = { sheet = MateriSheet.DeleteChapter(chapter) }, onDeleteVideo = { sheet = MateriSheet.DeleteVideo(chapter, it) }) }
            }
        }
    }

    when (val s = sheet) {
        MateriSheet.AddChapter -> TwoFieldSheet(
            title = "Tambah BAB", firstLabel = "Judul BAB", firstPlaceholder = "Contoh: Bab 1 Pengenalan", secondLabel = "Deskripsi (opsional)", secondPlaceholder = "Ringkasan isi BAB",
            busy = busy, onDismiss = { if (!busy) sheet = null },
            validate = { title, desc -> when { title.isBlank() -> "Judul wajib diisi."; title.length > 255 -> "Judul maksimal 255 karakter."; desc.length > 10000 -> "Deskripsi terlalu panjang."; else -> null } },
        ) { title, desc -> run("BAB ditambahkan") { app.graph.merchantManagement.addChapter(it, classId, title, desc) } }
        is MateriSheet.AddVideo -> TwoFieldSheet(
            title = "Tambah Video", subtitle = s.chapter.title, firstLabel = "Judul video", firstPlaceholder = "Contoh: Pengenalan", secondLabel = "Link YouTube", secondPlaceholder = "https://youtube.com/watch?v=…",
            secondIcon = Lucide.Youtube, secondKeyboard = KeyboardType.Uri, singleLineSecond = true, busy = busy, onDismiss = { if (!busy) sheet = null },
            validate = { title, url -> when {
                title.isBlank() -> "Judul wajib diisi."
                title.length > 255 -> "Judul maksimal 255 karakter."
                safeLearningUrl(url)?.startsWith("https://", true) != true -> "Masukkan link https yang valid."
                else -> null
            } },
        ) { title, url -> run("Video ditambahkan") { app.graph.merchantManagement.addVideoLink(it, classId, s.chapter.id, title, url) } }
        is MateriSheet.DeleteChapter -> ConfirmSheet("Hapus BAB?", "\"${s.chapter.title}\" beserta ${s.chapter.videos.size} video di dalamnya akan dihapus.", busy, { sheet = null }) {
            run("BAB dihapus") { app.graph.merchantManagement.deleteChapter(it, classId, s.chapter.id) }
        }
        is MateriSheet.DeleteVideo -> ConfirmSheet("Hapus video?", "\"${s.video.title}\" akan dihapus dari ${s.chapter.title}.", busy, { sheet = null }) {
            run("Video dihapus") { app.graph.merchantManagement.deleteVideo(it, classId, s.chapter.id, s.video.id) }
        }
        null -> Unit
    }
}

@Composable
private fun ChapterCard(index: Int, chapter: ManagedChapter, onAddVideo: () -> Unit, onDelete: () -> Unit, onDeleteVideo: (ManagedVideo) -> Unit) {
    var open by rememberSaveable(chapter.id) { mutableStateOf(index == 0) }
    PpCard(Modifier.fillMaxWidth().staggerIn(index), padding = PaddingValues(0.dp)) {
        Column {
            Row(
                Modifier.fillMaxWidth().pressable({ open = !open }, label = if (open) "Tutup ${chapter.title}" else "Buka ${chapter.title}").padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val (bg, fg) = toneColors(BadgeTone.Blue)
                Box(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(bg), contentAlignment = Alignment.Center) { Text("${index + 1}", style = Pp.type.smStrong, color = fg) }
                Column(Modifier.weight(1f)) {
                    Text(chapter.title, style = Pp.type.bodyStrong, color = Pp.colors.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text("${chapter.videos.size} video", style = Pp.type.xs, color = Pp.colors.text2)
                }
                PpIconButton(Lucide.Trash2, "Hapus ${chapter.title}", onDelete, size = 36.dp, tint = Pp.colors.danger)
            }
            if (open) {
                chapter.videos.forEach { video ->
                    PpDivider(inset = 16.dp)
                    PpListRow(
                        video.title,
                        subtitle = if (video.source == "youtube" || video.youtubeUrl != null) "YouTube" else "Video unggahan",
                        icon = if (video.youtubeUrl != null) Lucide.Youtube else Lucide.Video,
                        tone = if (video.youtubeUrl != null) BadgeTone.Red else BadgeTone.Blue,
                        trailing = { PpIconButton(Lucide.Trash2, "Hapus ${video.title}", { onDeleteVideo(video) }, size = 36.dp, tint = Pp.colors.text3) },
                    )
                }
                Box(Modifier.padding(12.dp)) {
                    PpButton("Tambah Video YouTube", onAddVideo, Modifier.fillMaxWidth(), variant = PpButtonVariant.Soft, icon = Lucide.Youtube, small = true)
                }
            }
        }
    }
}

/* ---------------- Read-only tabs ---------------- */

private fun LazyListScope.meetingTab(classId: String) { item(key = "meeting") { MeetingContent(classId) } }
private fun LazyListScope.studentsTab(classId: String) { item(key = "siswa") { StudentsContent(classId) } }
private fun LazyListScope.assignmentsTab(classId: String) { item(key = "tugas") { AssignmentsContent(classId) } }

@Composable
private fun MeetingContent(classId: String) {
    val app = LocalApp.current
    val repos = rememberMerchantRepos()
    val uri = LocalUriHandler.current
    val meetings = rememberPaged(classId, "meetings") { page -> repos.catalog.meetings(app.session.token ?: error("signed out"), classId, page).let { it.data to it.meta.totalPages } }
    PagedColumn(meetings, Lucide.CalendarDays, "Belum ada sesi", "Jadwalkan sesi live melalui website.") { index, m ->
        PpCard(Modifier.fillMaxWidth().staggerIn(index)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(m.title, style = Pp.type.bodyStrong, color = Pp.colors.text, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (m.status == "completed") PpBadge("Selesai", BadgeTone.Green, icon = Lucide.CircleCheck) else PpBadge("Akan datang", BadgeTone.Blue)
                }
                Text(
                    listOfNotNull(m.date?.let { formatDate(it) }, m.time?.let { it.take(5).replace(':', '.') + " WIB" }, m.durationMinutes?.let { "$it menit" }).joinToString(" · ").ifBlank { "Jadwal belum diatur" },
                    style = Pp.type.sm, color = Pp.colors.text2,
                )
                m.mentor?.name?.takeIf { it.isNotBlank() }?.let { Text("Mentor: $it", style = Pp.type.xs, color = Pp.colors.text2) }
                m.liveUrl?.let { safeLearningUrl(it) }?.let { url ->
                    PpButton("Buka Link Sesi", { uri.openUri(url) }, variant = PpButtonVariant.Soft, icon = Lucide.Link, small = true)
                }
            }
        }
    }
}

@Composable
private fun StudentsContent(classId: String) {
    val app = LocalApp.current
    val repos = rememberMerchantRepos()
    val students = rememberPaged(classId, "students") { page -> repos.catalog.students(app.session.token ?: error("signed out"), classId, page).let { it.data to it.meta.totalPages } }
    PagedColumn(students, Lucide.Users, "Belum ada siswa", "Siswa yang membeli kelas ini akan tampil di sini.") { index, s ->
        PpCard(Modifier.fillMaxWidth().staggerIn(index), padding = PaddingValues(14.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                PpAvatar(s.user.name, size = 40.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(s.user.name, style = Pp.type.bodyStrong, color = Pp.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Bergabung ${formatDate(s.joinDate)}", style = Pp.type.xs, color = Pp.colors.text2)
                    PpProgress((s.progress / 100.0).toFloat(), height = 6.dp)
                }
                Text("${s.progress.toInt()}%", style = Pp.type.smStrong, color = Pp.colors.primary)
            }
        }
    }
}

@Composable
private fun AssignmentsContent(classId: String) {
    val app = LocalApp.current
    val repos = rememberMerchantRepos()
    val uri = LocalUriHandler.current
    val assignments = rememberPaged(classId, "assignments") { page -> repos.catalog.assignments(app.session.token ?: error("signed out"), classId, page).let { it.data to it.meta.totalPages } }
    Column {
        Box(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
            PpCard(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
                WebsiteRow("Nilai dan buat tugas", "Penilaian dan pembuatan tugas tersedia di website", "merchant/manage-class/$classId/tugas", Lucide.GraduationCap, BadgeTone.Purple)
            }
        }
        PagedColumn(assignments, Lucide.ClipboardList, "Belum ada tugas", "Tugas dan quiz kelas ini akan tampil di sini.") { index, a ->
            PpCard(Modifier.fillMaxWidth().staggerIn(index), onClick = { uri.openUri(WebConfig.url("merchant/manage-class/$classId/tugas")) }, onClickLabel = "Nilai ${a.title} di website") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(a.title, style = Pp.type.bodyStrong, color = Pp.colors.text, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        PpBadge(if (a.type == "quiz") "Quiz" else "Tugas File", if (a.type == "quiz") BadgeTone.Purple else BadgeTone.Blue)
                    }
                    a.due?.let { Text("Tenggat ${formatDate(it, withTime = true)}", style = Pp.type.sm, color = Pp.colors.text2) }
                    a.submissionCount?.let { Text("$it pengumpulan", style = Pp.type.xs, color = Pp.colors.text2) }
                }
            }
        }
    }
}

@Composable
private fun <T> PagedColumn(paged: Paged<T>, emptyIcon: androidx.compose.ui.graphics.vector.ImageVector, emptyTitle: String, emptyText: String, row: @Composable (Int, T) -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        when {
            paged.initialLoading -> TabSkeleton()
            paged.items.isEmpty() && paged.error != null -> PpEmptyState(emptyIcon, "Gagal memuat", subtitle = paged.error, actionLabel = "Coba Lagi", onAction = paged.refresh)
            paged.items.isEmpty() -> PpEmptyState(emptyIcon, emptyTitle, subtitle = emptyText)
            else -> {
                paged.items.forEachIndexed { index, item -> row(index, item) }
                PagedFooter(paged)
            }
        }
    }
}

@Composable
private fun WebOnlyTab(classId: String, tab: ManageTab) {
    val (icon, text) = when (tab) {
        ManageTab.Absensi -> Lucide.ClipboardList to "Rekap kehadiran dan status Hadir, Izin, atau Alpa per siswa."
        ManageTab.Mentor -> Lucide.UserCog to "Undang mentor dan atur hak akses materi, meeting, tugas, nilai, dan sertifikat."
        ManageTab.Sertifikat -> Lucide.Award to "Atur template atau tautan sertifikat dan kirim sertifikat ke siswa."
        else -> Lucide.MessagesSquare to "Pengumuman dan diskusi bersama siswa kelas ini."
    }
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PpEmptyState(icon, "Kelola ${tab.label} di website", subtitle = "$text Fitur ini belum tersedia di aplikasi.")
        PpCard(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
            WebsiteRow("Buka ${tab.label}", "Dashboard merchant di website", "merchant/manage-class/$classId/${tab.slug}", icon, BadgeTone.Blue)
        }
    }
}

@Composable
private fun TabSkeleton() {
    Column(Modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(3) { PpSkeleton(Modifier.fillMaxWidth().height(76.dp), RoundedCornerShape(22.dp)) }
    }
}

/* ---------------- Sheets ---------------- */

@Composable
private fun TwoFieldSheet(
    title: String,
    firstLabel: String,
    firstPlaceholder: String,
    secondLabel: String,
    secondPlaceholder: String,
    busy: Boolean,
    onDismiss: () -> Unit,
    validate: (String, String) -> String?,
    subtitle: String? = null,
    secondIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    secondKeyboard: KeyboardType = KeyboardType.Text,
    singleLineSecond: Boolean = false,
    onSubmit: (String, String) -> Unit,
) {
    var first by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    var attempted by remember { mutableStateOf(false) }
    val error = validate(first.trim(), second.trim())
    PpSheet(onDismiss, title = title) {
        subtitle?.let { Text(it, style = Pp.type.sm, color = Pp.colors.text2) }
        PpTextField(first, { first = it.take(255) }, label = firstLabel, placeholder = firstPlaceholder)
        PpTextField(
            second, { second = it }, label = secondLabel, placeholder = secondPlaceholder, leadingIcon = secondIcon,
            singleLine = singleLineSecond, minLines = if (singleLineSecond) 1 else 3, keyboardType = secondKeyboard,
        )
        if (attempted && error != null) Text(error, style = Pp.type.sm, color = Pp.colors.danger)
        PpButton("Simpan", { attempted = true; if (error == null) onSubmit(first.trim(), second.trim()) }, Modifier.fillMaxWidth(), loading = busy)
    }
}

@Composable
private fun ConfirmSheet(title: String, message: String, busy: Boolean, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    PpSheet(onDismiss, title = title) {
        Text(message, style = Pp.type.body, color = Pp.colors.text2)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PpButton("Batal", onDismiss, Modifier.weight(1f), variant = PpButtonVariant.Secondary)
            PpButton("Hapus", onConfirm, Modifier.weight(1f), variant = PpButtonVariant.Danger, icon = Lucide.Trash2, loading = busy)
        }
    }
}
