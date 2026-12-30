package com.getmobilestack.kmp.pintar.feature.mentor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.BookOpen
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Megaphone
import com.composables.icons.lucide.MessageSquare
import com.composables.icons.lucide.Send
import com.getmobilestack.kmp.pintar.app.JobsRoute
import com.getmobilestack.kmp.pintar.app.Load
import com.getmobilestack.kmp.pintar.app.LoadContent
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.allPages
import com.getmobilestack.kmp.pintar.app.rememberLoad
import com.getmobilestack.kmp.pintar.dashboard.ApiMentorWorkspaceRepository
import com.getmobilestack.kmp.pintar.designsystem.BadgeTone
import com.getmobilestack.kmp.pintar.designsystem.FloatingNavSpace
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpAvatar
import com.getmobilestack.kmp.pintar.designsystem.PpBadge
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.designsystem.PpCard
import com.getmobilestack.kmp.pintar.designsystem.PpChip
import com.getmobilestack.kmp.pintar.designsystem.PpChipRow
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState
import com.getmobilestack.kmp.pintar.designsystem.PpIconButton
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpSheet
import com.getmobilestack.kmp.pintar.designsystem.PpSkeleton
import com.getmobilestack.kmp.pintar.designsystem.PpText
import com.getmobilestack.kmp.pintar.designsystem.PpTextField
import com.getmobilestack.kmp.pintar.designsystem.PpTopBar
import com.getmobilestack.kmp.pintar.designsystem.formatDate
import com.getmobilestack.kmp.pintar.designsystem.staggerIn
import com.getmobilestack.kmp.pintar.feature.account.StatusBanner
import com.getmobilestack.kmp.pintar.feature.account.rememberSubmit
import com.getmobilestack.kmp.pintar.community.ReportTargetType
import com.getmobilestack.kmp.pintar.feature.community.BlockTarget
import com.getmobilestack.kmp.pintar.feature.community.ModerationMenuButton
import com.getmobilestack.kmp.pintar.feature.community.ModerationSheets
import com.getmobilestack.kmp.pintar.feature.community.ModerationTarget
import com.getmobilestack.kmp.pintar.feature.community.ReportTarget
import com.getmobilestack.kmp.pintar.learning.DiscussionThread
import com.getmobilestack.kmp.pintar.text.TextLimits
import kotlinx.serialization.Serializable

/** Discussion of one class, opened from the class list. */
@Serializable data class MentorClassDiscussionRoute(val classId: String, val title: String)

/** Diskusi tab: pick a class, read and answer its threads, post announcements. */
@Composable
fun MentorDiscussionScreen() {
    val app = LocalApp.current
    val repository = remember(app) { ApiMentorWorkspaceRepository(app.graph.client) }
    val classes = rememberLoad(app.session.token) { app.requireToken()?.let { repository.classes(it) } ?: emptyList() }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    PpScreen {
        Column {
            PpTopBar("Diskusi Kelas")
            LoadContent(classes, loading = { Column(Modifier.padding(16.dp)) { PpSkeleton(Modifier.fillMaxWidth().height(40.dp)) } }) { list ->
                if (list.isEmpty()) {
                    PpEmptyState(Lucide.BookOpen, "Belum ada kelas", subtitle = "Diskusi muncul setelah kamu mengajar sebuah kelas.", actionLabel = "Cari Lowongan", onAction = { app.nav.open(JobsRoute) })
                } else {
                    val current = list.firstOrNull { it.id == selectedId } ?: list.first()
                    PpChipRow { list.forEach { cls -> PpChip(cls.title, cls.id == current.id, { selectedId = cls.id }) } }
                    ClassThreads(current.id, current.title, bottomPadding = FloatingNavSpace)
                }
            }
        }
    }
}

@Composable
fun MentorClassDiscussionScreen(route: MentorClassDiscussionRoute) {
    val app = LocalApp.current
    PpScreen {
        Column {
            PpTopBar(route.title, onBack = app.nav::back)
            ClassThreads(route.classId, route.title, bottomPadding = 24.dp)
        }
    }
}

@Composable
private fun ClassThreads(classId: String, classTitle: String, bottomPadding: androidx.compose.ui.unit.Dp) {
    val app = LocalApp.current
    val session by app.session.session.collectAsState()
    val currentUserId = session?.user?.id
    val threads = rememberLoad(classId, app.session.token, app.moderationRevision) {
        app.requireToken()?.let { token ->
            allPages({ it.id }) { page -> app.graph.classWorkspace.threads(token, classId, page).let { it.data to it.meta.totalPages } }
        } ?: emptyList()
    }
    var open by remember(classId) { mutableStateOf<DiscussionThread?>(null) }
    var compose by remember { mutableStateOf(false) }
    var moderationMenu by remember { mutableStateOf<ModerationTarget?>(null) }
    LazyColumn(contentPadding = PaddingValues(top = 8.dp, bottom = bottomPadding + 16.dp)) {
        item(key = "announce") {
            PpButton("Buat Pengumuman", { compose = true }, Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth(), icon = Lucide.Megaphone)
        }
        when (val state = threads.state) {
            Load.Loading -> item { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { repeat(3) { PpSkeleton(Modifier.fillMaxWidth().height(96.dp), RoundedCornerShape(22.dp)) } } }
            is Load.Failed -> item { LoadContent(threads, loading = {}) {} }
            is Load.Ready -> {
                if (state.value.isEmpty()) item { PpEmptyState(Lucide.MessageSquare, "Belum ada diskusi", subtitle = "Pertanyaan siswa di $classTitle akan muncul di sini.") }
                itemsIndexed(state.value, key = { _, it -> it.id }) { i, thread ->
                    val authorId = thread.author.id
                    val canModerate = authorId == null || authorId != currentUserId
                    PpCard(Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().staggerIn(i), onClick = { open = thread }, onClickLabel = "Buka diskusi ${thread.title}") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                PpAvatar(thread.author.name, size = 34.dp, imageUrl = thread.author.avatarUrl)
                                Column(Modifier.weight(1f)) {
                                    Text(thread.author.name, style = Pp.type.smStrong, color = Pp.colors.text, maxLines = 1)
                                    thread.createdAt?.let { Text(formatDate(it), style = Pp.type.xs, color = Pp.colors.text2) }
                                }
                                thread.badge?.let { PpBadge(it, BadgeTone.Purple) }
                                if (canModerate) {
                                    ModerationMenuButton(
                                        onClick = {
                                            moderationMenu = ModerationTarget(
                                                report = ReportTarget(ReportTargetType.DISCUSSION, thread.id, "Diskusi"),
                                                block = authorId?.let { BlockTarget(it, thread.author.name) },
                                            )
                                        },
                                        contentDescription = "Opsi diskusi ${thread.author.name}",
                                    )
                                }
                            }
                            Text(thread.title, style = Pp.type.bodyStrong, color = Pp.colors.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(thread.content, style = Pp.type.sm, color = Pp.colors.text2, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Lucide.MessageSquare, null, tint = Pp.colors.text3, modifier = Modifier.size(15.dp))
                                Text("${thread.commentCount} balasan", style = Pp.type.xs, color = Pp.colors.text2)
                            }
                        }
                    }
                }
            }
        }
    }
    open?.let { thread ->
        ThreadSheet(
            thread,
            currentUserId = currentUserId,
            onDismiss = { open = null },
            onReplied = threads.retry,
            onModerate = { target ->
                open = null
                moderationMenu = target
            },
        )
    }
    if (compose) AnnouncementSheet(classId, onDismiss = { compose = false }, onPosted = threads.retry)
    ModerationSheets(moderationMenu, onDismissMenu = { moderationMenu = null }) { blockedUserId ->
        threads.update { list ->
            list.filterNot { it.author.id == blockedUserId }.map { thread ->
                val remaining = thread.comments.filterNot { it.author.id == blockedUserId }
                thread.copy(comments = remaining, commentCount = remaining.size)
            }
        }
    }
}

@Composable
private fun ThreadSheet(
    thread: DiscussionThread,
    currentUserId: String?,
    onDismiss: () -> Unit,
    onReplied: () -> Unit,
    onModerate: (ModerationTarget) -> Unit,
) {
    val app = LocalApp.current
    var reply by remember { mutableStateOf("") }
    val submit = rememberSubmit()
    PpSheet(onDismiss = onDismiss, title = thread.title) {
        Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(thread.content, style = Pp.type.body, color = Pp.colors.text)
            if (thread.comments.isEmpty()) Text("Belum ada balasan.", style = Pp.type.sm, color = Pp.colors.text2)
            thread.comments.forEach { comment ->
                val commentAuthorId = comment.author.id
                val canModerate = commentAuthorId == null || commentAuthorId != currentUserId
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                    PpAvatar(comment.author.name, size = 30.dp, imageUrl = comment.author.avatarUrl)
                    Column(Modifier.weight(1f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(comment.author.name, style = Pp.type.smStrong, color = Pp.colors.text)
                            if (comment.author.role.isNotBlank() && comment.author.role != "student") PpBadge("Mentor", BadgeTone.Purple)
                        }
                        Text(comment.content, style = Pp.type.sm, color = Pp.colors.text)
                    }
                    if (canModerate) {
                        ModerationMenuButton(
                            onClick = {
                                onModerate(
                                    ModerationTarget(
                                        report = ReportTarget(ReportTargetType.DISCUSSION, comment.id, "Balasan"),
                                        block = commentAuthorId?.let { BlockTarget(it, comment.author.name) },
                                    ),
                                )
                            },
                            contentDescription = "Opsi balasan ${comment.author.name}",
                        )
                    }
                }
            }
        }
        StatusBanner(submit.error)
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PpTextField(reply, { reply = it.take(TextLimits.REPLY) }, Modifier.weight(1f), placeholder = "Tulis balasan", singleLine = false, minLines = 1, enabled = !submit.busy)
            PpIconButton(Lucide.Send, "Kirim balasan", {
                val token = app.requireToken() ?: return@PpIconButton
                if (reply.isBlank()) return@PpIconButton
                submit.launch {
                    app.graph.classWorkspace.addComment(token, thread.id, reply.trim())
                    reply = ""
                    app.message("Balasan terkirim")
                    onReplied()
                    onDismiss()
                }
            }, tint = Pp.colors.primary)
        }
    }
}

@Composable
private fun AnnouncementSheet(classId: String, onDismiss: () -> Unit, onPosted: () -> Unit) {
    val app = LocalApp.current
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    val submit = rememberSubmit()
    LaunchedEffect(Unit) { submit.error = null }
    PpSheet(onDismiss = onDismiss, title = "Buat Pengumuman") {
        PpText("Pengumuman tampil di diskusi kelas untuk semua siswa.", Pp.type.sm, Pp.colors.text2)
        StatusBanner(submit.error)
        PpTextField(title, { title = it.take(160) }, label = "Judul", placeholder = "Contoh: Jadwal sesi minggu depan", enabled = !submit.busy)
        PpTextField(content, { content = it.take(TextLimits.TEACHING_TEXT) }, label = "Isi", placeholder = "Tulis pengumuman", singleLine = false, minLines = 4, enabled = !submit.busy)
        PpButton("Kirim Pengumuman", {
            val token = app.requireToken() ?: return@PpButton
            submit.launch {
                app.graph.classWorkspace.createThread(token, classId, title.trim(), content.trim())
                app.message("Pengumuman terkirim")
                onPosted()
                onDismiss()
            }
        }, Modifier.fillMaxWidth(), icon = Lucide.Send, enabled = title.isNotBlank() && content.isNotBlank(), loading = submit.busy)
    }
}
