package com.getmobilestack.kmp.pintar.feature.learning

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.CalendarClock
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.ChevronUp
import com.composables.icons.lucide.CircleCheck
import com.composables.icons.lucide.CirclePlay
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.ExternalLink
import com.composables.icons.lucide.FileText
import com.composables.icons.lucide.Info
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Play
import com.composables.icons.lucide.Radio
import com.composables.icons.lucide.Video
import com.composables.icons.lucide.X
import com.getmobilestack.kmp.pintar.app.LoadContent
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.PublicProfileRoute
import com.getmobilestack.kmp.pintar.app.MeetingRoute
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
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpShapes
import com.getmobilestack.kmp.pintar.designsystem.PpSkeleton
import com.getmobilestack.kmp.pintar.designsystem.PpTabs
import com.getmobilestack.kmp.pintar.designsystem.PpText
import com.getmobilestack.kmp.pintar.designsystem.PpTopBar
import com.getmobilestack.kmp.pintar.designsystem.formatDate
import com.getmobilestack.kmp.pintar.designsystem.formatWibTime
import com.getmobilestack.kmp.pintar.designsystem.ppShadow
import com.getmobilestack.kmp.pintar.designsystem.pressable
import com.getmobilestack.kmp.pintar.designsystem.sharedCover
import com.getmobilestack.kmp.pintar.designsystem.toneColors
import com.getmobilestack.kmp.pintar.learning.LearningClass
import com.getmobilestack.kmp.pintar.learning.LearningMeeting
import com.getmobilestack.kmp.pintar.learning.LearningResource
import com.getmobilestack.kmp.pintar.learning.LearningVideo
import com.getmobilestack.kmp.pintar.learning.VideoPlayback
import com.getmobilestack.kmp.pintar.learning.playback
import com.getmobilestack.kmp.pintar.learning.safeLearningUrl
import com.getmobilestack.kmp.pintar.text.UserText
import com.getmobilestack.kmp.pintar.ui.LearningVideoPlayer
import kotlinx.coroutines.launch

private val learnTabs = listOf("Materi", "Meeting", "Tugas", "Nilai", "Sertifikat", "Diskusi")

/**
 * Learning view of an owned class or bootcamp. Signed media links expire, so a file video or resource is opened
 * only after reloading the class for fresh links (as the PM's screen did).
 */
@Composable
fun LearnScreen(classId: String, kind: String) {
    val app = LocalApp.current
    val session by app.session.session.collectAsState()
    val token = session?.token
    PpScreen {
        if (token == null) {
            Column { PpTopBar("Belajar", onBack = app.nav::back); SignInPrompt("Masuk untuk belajar", "Materi kelas tersedia untuk peserta terdaftar.") }
            return@PpScreen
        }
        val course = rememberLoad(token, classId) { unlessNotOwned { app.graph.learning.getClass(token, classId) } }
        LoadContent(course, loading = { Column { PpTopBar(onBack = app.nav::back); LearnSkeleton() } }) { data ->
            if (data == null) {
                val bootcamp = kind == "bootcamp"
                NotOwnedState(
                    "Belajar",
                    if (bootcamp) "Kamu belum terdaftar di bootcamp ini." else "Kamu belum terdaftar di kelas ini.",
                    "Materi, tugas, dan diskusi tersedia untuk peserta terdaftar.",
                    "Kembali",
                ) { app.nav.back() }
            } else {
                LearnContent(data, kind, token, onReplace = { fresh -> course.update { fresh } })
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LearnContent(course: LearningClass, kind: String, token: String, onReplace: (LearningClass) -> Unit) {
    val app = LocalApp.current
    val uri = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val isBootcamp = kind == "bootcamp"
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var selectedVideoId by rememberSaveable { mutableStateOf<String?>(null) }
    var activePlayback by remember { mutableStateOf<VideoPlayback?>(null) }
    var refreshing by remember { mutableStateOf(false) }
    val saving = remember { mutableStateOf(setOf<String>()) }
    val allVideos = course.chapters.flatMap { it.videos }
    val selectedVideo = allVideos.firstOrNull { it.id == selectedVideoId }
    val nextVideo = course.nextVideo?.let { next -> allVideos.firstOrNull { it.id == next.id } } ?: allVideos.firstOrNull { !it.completed } ?: allVideos.firstOrNull()

    fun openVideo(video: LearningVideo) {
        when (val playback = video.playback()) {
            null -> app.alert("Video belum tersedia.")
            is VideoPlayback.External -> uri.openUri(playback.url)
            is VideoPlayback.YouTube -> {
                selectedVideoId = video.id
                activePlayback = playback
            }
            is VideoPlayback.File -> {
                refreshing = true
                scope.launch {
                    runCatching { app.graph.learning.getClass(token, course.id) }
                        .onSuccess { fresh ->
                            onReplace(fresh)
                            val freshPlayback = fresh.chapters.flatMap { it.videos }.firstOrNull { it.id == video.id }?.playback()
                            if (freshPlayback is VideoPlayback.File || freshPlayback is VideoPlayback.YouTube) {
                                selectedVideoId = video.id
                                activePlayback = freshPlayback
                            } else {
                                app.alert("Video belum tersedia.")
                            }
                        }
                        .onFailure { app.failure(it) }
                    refreshing = false
                }
            }
        }
    }

    fun complete(video: LearningVideo) {
        if (video.completed || video.id in saving.value) return
        saving.value = saving.value + video.id
        scope.launch {
            runCatching {
                app.graph.learning.completeVideo(token, video.id)
                app.graph.learning.getClass(token, course.id)
            }.onSuccess { fresh -> onReplace(fresh); app.message("Video ditandai selesai") }
                .onFailure { app.failure(it) }
            saving.value = saving.value - video.id
        }
    }

    fun openResource(resource: LearningResource) {
        refreshing = true
        scope.launch {
            runCatching { app.graph.learning.getClass(token, course.id) }
                .onSuccess { fresh ->
                    // Do not replace the course state here so downloading a file never rotates the active video's signed URL.
                    val updated = fresh.chapters.flatMap { it.files }.firstOrNull { it.id == resource.id }
                    val link = safeLearningUrl(updated?.downloadUrl ?: updated?.url)
                    if (link != null) uri.openUri(link) else app.alert("File belum tersedia.")
                }
                .onFailure { app.failure(it) }
            refreshing = false
        }
    }

    val currentPlayback = if (!isBootcamp) activePlayback else null

    Column(Modifier.fillMaxSize()) {
        PpTopBar(
            if (isBootcamp) "Bootcamp" else "Belajar",
            onBack = app.nav::back,
            actions = {
                if (currentPlayback != null) {
                    PpIconButton(Lucide.X, "Tutup pemutar video", { selectedVideoId = null; activePlayback = null })
                }
            },
        )
        if (currentPlayback != null) {
            // Pin the active player outside LazyColumn so scrolling through chapters or discussions never disposes playback.
            Box(
                Modifier
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 8.dp)
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .ppShadow(PpShapes.card, Pp.colors)
                    .clip(RoundedCornerShape(24.dp)),
            ) {
                LearningVideoPlayer(currentPlayback, Modifier.fillMaxSize(), onEnded = { selectedVideo?.let(::complete) })
            }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(bottom = 40.dp)) {
            if (isBootcamp || currentPlayback == null) {
                item(key = "media") {
                    if (isBootcamp) {
                        BootcampHeader(course.meetings) { meeting -> app.nav.open(MeetingRoute(meeting.id)) }
                    } else {
                        Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().aspectRatio(16f / 9f).ppShadow(PpShapes.card, Pp.colors).clip(RoundedCornerShape(24.dp)).sharedCover(course.id)) {
                            PlayerPoster(nextVideo, refreshing) { nextVideo?.let(::openVideo) }
                        }
                    }
                }
            }
        item(key = "summary") {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PpBadge(learningTypeLabel(kind), if (isBootcamp) BadgeTone.Live else BadgeTone.Blue, icon = if (isBootcamp) Lucide.Radio else Lucide.CirclePlay)
                    if (course.progress >= 100) PpBadge("Selesai", BadgeTone.Green, icon = Lucide.CircleCheck)
                }
                PpText(course.title, Pp.type.h1, heading = true)
                if (course.mentors.isNotEmpty()) {
                    val nav = LocalApp.current.nav
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        course.mentors.forEach { mentor ->
                            val profile = mentor.userId?.takeIf { it.isNotBlank() }
                            Row(
                                Modifier.clip(RoundedCornerShape(14.dp)).pressable(profile?.let { id -> { nav.open(PublicProfileRoute(id)) } }, label = "Profil ${mentor.name}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                PpAvatar(mentor.name, size = 26.dp, imageUrl = mentor.avatarUrl)
                                Text(mentor.name, style = Pp.type.smStrong, color = if (profile != null) Pp.colors.primary else Pp.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PpProgress(course.progress / 100f, Modifier.weight(1f))
                    Text("${course.progress}%", style = Pp.type.smStrong, color = Pp.colors.text)
                }
                selectedVideo?.let { Text("Sedang diputar: ${it.title}", style = Pp.type.sm, color = Pp.colors.text2) }
            }
        }
        item(key = "tabs") { PpTabs(learnTabs, tab, { tab = it }) }
        item(key = "panel") {
            Box(Modifier.padding(top = 14.dp)) {
                AnimatedContent(tab, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "learnTab") { current ->
                    when (current) {
                        0 -> MaterialsTab(course, selectedVideoId, saving.value, refreshing, ::openVideo, ::complete, ::openResource)
                        1 -> MeetingsTab(course.meetings, isBootcamp) { app.nav.open(MeetingRoute(it.id)) }
                        2 -> AssignmentsPanel(course.id, token)
                        3 -> GradesPanel(course.id, token)
                        4 -> CertificatePanel(course, token)
                        else -> DiscussionPanel(course.id, token)
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun PlayerPoster(next: LearningVideo?, loading: Boolean, onPlay: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Pp.colors.hero).pressable(if (next != null) onPlay else null, label = next?.let { "Putar ${it.title}" }), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
            Box(Modifier.size(64.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.92f)), contentAlignment = Alignment.Center) {
                if (loading) CircularProgressIndicator(Modifier.size(26.dp), color = Color(0xFF1D4ED8), strokeWidth = 3.dp)
                else Icon(Lucide.Play, null, tint = Color(0xFF1D4ED8), modifier = Modifier.size(28.dp))
            }
            Text(next?.let { "Putar: ${it.title}" } ?: "Belum ada video", style = Pp.type.smStrong, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun BootcampHeader(meetings: List<LearningMeeting>, onOpen: (LearningMeeting) -> Unit) {
    val uri = LocalUriHandler.current
    val next = meetings.firstOrNull { it.status != "completed" }
    Column(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth().ppShadow(PpShapes.card, Pp.colors, 18.dp).clip(PpShapes.card).background(Pp.colors.hero).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PpBadge("LIVE BOOTCAMP", BadgeTone.Live, icon = Lucide.Radio)
            Text("${meetings.size} sesi", style = Pp.type.xs, color = Color.White.copy(alpha = 0.85f))
        }
        Text("Sesi berikutnya", style = Pp.type.sm, color = Color.White.copy(alpha = 0.85f))
        if (next == null) {
            Text(if (meetings.isEmpty()) "Belum ada jadwal" else "Semua sesi sudah selesai", style = Pp.type.title, color = Color.White)
        } else {
            Text(next.title, style = Pp.type.title, color = Color.White)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Lucide.CalendarClock, null, tint = Color.White, modifier = Modifier.size(16.dp))
                Text(listOfNotNull(next.date?.let { formatDate(it) }, next.time?.let { formatWibTime(it) }).joinToString(" · ").ifBlank { "Jadwal menyusul" }, style = Pp.type.sm, color = Color.White)
            }
            val live = safeLearningUrl(next.liveUrl)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (live != null) PpButton("Gabung Sesi Live", { uri.openUri(live) }, Modifier.weight(1f), variant = PpButtonVariant.OnHero, icon = Lucide.Video)
                PpButton("Detail", { onOpen(next) }, if (live == null) Modifier.weight(1f) else Modifier, variant = PpButtonVariant.OnHero)
            }
        }
    }
}

@Composable
private fun MaterialsTab(
    course: LearningClass,
    selectedVideoId: String?,
    saving: Set<String>,
    refreshing: Boolean,
    onPlay: (LearningVideo) -> Unit,
    onComplete: (LearningVideo) -> Unit,
    onResource: (LearningResource) -> Unit,
) {
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        course.instructions?.takeIf { it.isNotBlank() }?.let { instructions ->
            PpCard(Modifier.fillMaxWidth(), color = Pp.colors.primarySoft) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Lucide.Info, null, tint = Pp.colors.primary, modifier = Modifier.size(20.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Petunjuk dari merchant", style = Pp.type.smStrong, color = Pp.colors.text)
                        UserText(instructions, style = Pp.type.sm, color = Pp.colors.text, linkColor = Pp.colors.primary)
                    }
                }
            }
        }
        if (course.chapters.isEmpty()) PpEmptyState(Lucide.FileText, "Materi belum tersedia", subtitle = "Merchant belum menambahkan bab.")
        course.chapters.forEachIndexed { index, chapter ->
            val done = chapter.videos.count { it.completed }
            Expandable(
                chapter.title,
                subtitle = "${chapter.videos.size} video · ${chapter.files.size} resource" + if (chapter.videos.isNotEmpty()) " · $done selesai" else "",
                number = index + 1,
                initiallyOpen = chapter.videos.any { it.id == selectedVideoId } || (selectedVideoId == null && index == course.chapters.indexOfFirst { ch -> ch.videos.any { !it.completed } }),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    chapter.description?.takeIf { it.isNotBlank() }?.let { UserText(it, style = Pp.type.sm, color = Pp.colors.text2, linkColor = Pp.colors.primary, modifier = Modifier.padding(bottom = 6.dp)) }
                    chapter.videos.forEach { video ->
                        VideoRow(video, playing = video.id == selectedVideoId, saving = video.id in saving, enabled = !refreshing, onPlay = { onPlay(video) }, onComplete = { onComplete(video) })
                    }
                    chapter.files.forEach { file ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).pressable(if (refreshing) null else ({ onResource(file) }), label = "Buka ${file.name}").padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(Pp.colors.purpleSoft), contentAlignment = Alignment.Center) { Icon(Lucide.FileText, null, tint = Pp.colors.purple, modifier = Modifier.size(18.dp)) }
                            Column(Modifier.weight(1f)) {
                                Text(file.name, style = Pp.type.smStrong, color = Pp.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(file.type?.uppercase() ?: "Resource", style = Pp.type.xs, color = Pp.colors.text2)
                            }
                            Icon(Lucide.Download, null, tint = Pp.colors.primary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoRow(video: LearningVideo, playing: Boolean, saving: Boolean, enabled: Boolean, onPlay: () -> Unit, onComplete: () -> Unit) {
    val c = Pp.colors
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (playing) c.primarySoft else Color.Transparent)
            .pressable(if (enabled) onPlay else null, label = "Putar ${video.title}").padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(if (video.completed) Lucide.CircleCheck else Lucide.CirclePlay, if (video.completed) "Selesai" else null, tint = if (video.completed) c.success else c.primary, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f)) {
            Text(video.title, style = Pp.type.smStrong, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(listOfNotNull("Video", video.duration).joinToString(" · ") + if (video.playback() is VideoPlayback.External) " · tautan luar" else "", style = Pp.type.xs, color = c.text2)
        }
        when {
            video.playback() is VideoPlayback.External -> Icon(Lucide.ExternalLink, null, tint = c.text3, modifier = Modifier.size(18.dp))
            !video.completed -> {
                if (saving) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = c.primary)
                else PpIconButton(Lucide.CircleCheck, "Tandai ${video.title} selesai", onComplete, size = 36.dp, tint = c.text3)
            }
        }
    }
}

@Composable
private fun MeetingsTab(meetings: List<LearningMeeting>, isBootcamp: Boolean, onOpen: (LearningMeeting) -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (meetings.isEmpty()) {
            PpEmptyState(Lucide.Video, "Belum ada sesi live", subtitle = if (isBootcamp) "Jadwal sesi akan muncul di sini." else "Kelas video ini tidak memiliki sesi live.")
        }
        meetings.forEach { meeting ->
            val completed = meeting.status == "completed"
            PpCard(Modifier.fillMaxWidth(), onClick = { onOpen(meeting) }, onClickLabel = "Buka ${meeting.title}") {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(if (completed) Pp.colors.surface2 else Pp.colors.dangerSoft), contentAlignment = Alignment.Center) {
                        Icon(Lucide.Video, null, tint = if (completed) Pp.colors.text2 else Pp.colors.danger, modifier = Modifier.size(20.dp))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(meeting.title, style = Pp.type.bodyStrong, color = Pp.colors.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(listOfNotNull(meeting.date?.let { formatDate(it) }, meeting.time?.let { formatWibTime(it) }).joinToString(" · ").ifBlank { "Jadwal menyusul" }, style = Pp.type.xs, color = Pp.colors.text2)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PpBadge(if (completed) "Selesai" else "Akan datang", if (completed) BadgeTone.Neutral else BadgeTone.Blue)
                            attendanceLabel(meeting.attendanceStatus)?.let { (label, tone) -> PpBadge(label, tone) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Expandable(title: String, subtitle: String? = null, number: Int? = null, initiallyOpen: Boolean = false, content: @Composable () -> Unit) {
    var open by rememberSaveable(title) { mutableStateOf(initiallyOpen) }
    PpCard(Modifier.fillMaxWidth().animateContentSize(), padding = PaddingValues(0.dp)) {
        Column {
            Row(
                Modifier.fillMaxWidth().pressable({ open = !open }, label = if (open) "Tutup $title" else "Buka $title").padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                number?.let {
                    val (bg, fg) = toneColors(BadgeTone.Blue)
                    Box(Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(bg), contentAlignment = Alignment.Center) { Text("$it", style = Pp.type.smStrong, color = fg) }
                }
                Column(Modifier.weight(1f)) {
                    Text(title, style = Pp.type.bodyStrong, color = Pp.colors.text)
                    subtitle?.let { Text(it, style = Pp.type.xs, color = Pp.colors.text2) }
                }
                Icon(if (open) Lucide.ChevronUp else Lucide.ChevronDown, null, tint = Pp.colors.text3)
            }
            if (open) Box(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp)) { content() }
        }
    }
}

@Composable
private fun LearnSkeleton() {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PpSkeleton(Modifier.fillMaxWidth().aspectRatio(16f / 9f), RoundedCornerShape(24.dp))
        PpSkeleton(Modifier.size(160.dp, 22.dp))
        PpSkeleton(Modifier.fillMaxWidth().height(30.dp))
        PpSkeleton(Modifier.fillMaxWidth().height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { repeat(4) { PpSkeleton(Modifier.weight(1f).height(38.dp), PpShapes.chip) } }
        repeat(3) { PpSkeleton(Modifier.fillMaxWidth().height(64.dp), PpShapes.card) }
    }
}
