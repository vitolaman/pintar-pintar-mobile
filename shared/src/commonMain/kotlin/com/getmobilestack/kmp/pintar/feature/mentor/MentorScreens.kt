package com.getmobilestack.kmp.pintar.feature.mentor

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
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.BookOpen
import com.composables.icons.lucide.Briefcase
import com.composables.icons.lucide.CalendarClock
import com.composables.icons.lucide.ExternalLink
import com.composables.icons.lucide.GraduationCap
import com.composables.icons.lucide.Inbox
import com.composables.icons.lucide.LifeBuoy
import com.composables.icons.lucide.LogOut
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.MessageSquare
import com.composables.icons.lucide.MessagesSquare
import com.composables.icons.lucide.Settings
import com.composables.icons.lucide.Star
import com.composables.icons.lucide.Store
import com.composables.icons.lucide.UserRound
import com.composables.icons.lucide.Users
import com.getmobilestack.kmp.pintar.app.HelpRoute
import com.getmobilestack.kmp.pintar.app.PortalRoute
import com.getmobilestack.kmp.pintar.app.JobsRoute
import com.getmobilestack.kmp.pintar.app.Load
import com.getmobilestack.kmp.pintar.app.LoadContent
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.MentorClassesRoute
import com.getmobilestack.kmp.pintar.app.MentorDiscussionRoute
import com.getmobilestack.kmp.pintar.app.MentorProfileRoute
import com.getmobilestack.kmp.pintar.app.SettingsRoute
import com.getmobilestack.kmp.pintar.app.Workspace
import com.getmobilestack.kmp.pintar.app.allPages
import com.getmobilestack.kmp.pintar.app.rememberLoad
import com.getmobilestack.kmp.pintar.app.rootOf
import com.getmobilestack.kmp.pintar.dashboard.ApiMentorWorkspaceRepository
import com.getmobilestack.kmp.pintar.dashboard.MentorClass
import com.getmobilestack.kmp.pintar.dashboard.MentorDashboard
import com.getmobilestack.kmp.pintar.designsystem.BadgeTone
import com.getmobilestack.kmp.pintar.designsystem.FloatingNavSpace
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpAvatar
import com.getmobilestack.kmp.pintar.designsystem.PpBadge
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.designsystem.PpButtonVariant
import com.getmobilestack.kmp.pintar.designsystem.PpCard
import com.getmobilestack.kmp.pintar.designsystem.PpChip
import com.getmobilestack.kmp.pintar.designsystem.PpChipRow
import com.getmobilestack.kmp.pintar.designsystem.PpDivider
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState
import com.getmobilestack.kmp.pintar.designsystem.PpGroup
import com.getmobilestack.kmp.pintar.designsystem.PpHero
import com.getmobilestack.kmp.pintar.designsystem.PpIconButton
import com.getmobilestack.kmp.pintar.designsystem.PpListRow
import com.getmobilestack.kmp.pintar.designsystem.PpRemoteImage
import com.getmobilestack.kmp.pintar.designsystem.PpRing
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpSearchBar
import com.getmobilestack.kmp.pintar.designsystem.PpSectionHeader
import com.getmobilestack.kmp.pintar.designsystem.PpSheet
import com.getmobilestack.kmp.pintar.designsystem.PpSkeleton
import com.getmobilestack.kmp.pintar.designsystem.PpText
import com.getmobilestack.kmp.pintar.designsystem.PpTopBar
import com.getmobilestack.kmp.pintar.designsystem.formatDate
import com.getmobilestack.kmp.pintar.designsystem.formatWibTime
import com.getmobilestack.kmp.pintar.designsystem.formatDecimal
import com.getmobilestack.kmp.pintar.designsystem.rememberListScrolled
import com.getmobilestack.kmp.pintar.designsystem.staggerIn
import com.getmobilestack.kmp.pintar.designsystem.toneColors
import com.getmobilestack.kmp.pintar.feature.account.GroupLabel
import com.getmobilestack.kmp.pintar.feature.account.HeroBar
import com.getmobilestack.kmp.pintar.feature.account.NotificationBellButton
import com.getmobilestack.kmp.pintar.feature.account.signOut

/* ---------------- Beranda (dashboard) ---------------- */

@Composable
fun MentorHomeScreen() {
    val app = LocalApp.current
    val profile by app.session.profile.collectAsState()
    val dashboard = rememberLoad(app.session.token) { app.requireToken()?.let { app.graph.dashboard.mentorDashboard(it) } ?: error("Belum masuk") }
    PpScreen {
        LazyColumn(contentPadding = PaddingValues(bottom = FloatingNavSpace + 16.dp)) {
            item(key = "hero") {
                PpHero {
                    HeroBar("Ruang Mentor") {
                        NotificationBellButton(onHero = true)
                        PpIconButton(Lucide.MessagesSquare, "Diskusi", { app.nav.switchTab(MentorDiscussionRoute) }, glass = true)
                    }
                    Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(profile?.name?.substringBefore(' ')?.let { "Halo, $it 👋" } ?: "Halo 👋", style = Pp.type.sm, color = Color.White.copy(alpha = 0.85f))
                        PpText("Ringkasan mengajarmu", Pp.type.h1, Color.White, heading = true)
                        HeroStats((dashboard.state as? Load.Ready)?.value)
                    }
                }
            }
            item(key = "content") {
                LoadContent(dashboard, loading = { HomeSkeleton() }) { data -> MentorHomeContent(data) }
            }
        }
    }
}

@Composable
private fun HeroStats(data: MentorDashboard?) {
    val tiles = data?.stats?.let {
        listOf(it.activeClasses.toString() to "Kelas Aktif", it.totalStudents.toString() to "Siswa", it.upcomingSessions.toString() to "Sesi 7 Hari", (if (it.reviewCount > 0) formatDecimal(it.rating) else "–") to "Rating")
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(4) { i ->
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.14f)).padding(vertical = 10.dp, horizontal = 4.dp).semantics(mergeDescendants = true) {},
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (tiles == null) PpSkeleton(Modifier.size(30.dp, 20.dp))
                else {
                    Text(tiles[i].first, style = Pp.type.h3, color = Color.White, maxLines = 1)
                    Text(tiles[i].second, style = Pp.type.xs, color = Color.White.copy(alpha = 0.85f), maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun MentorHomeContent(data: MentorDashboard) {
    val app = LocalApp.current
    Column {
        PpSectionHeader("Sesi Mendatang", subtitle = "Jadwal live 7 hari ke depan")
        if (data.upcomingSessions.isEmpty()) {
            PpCard(Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Lucide.CalendarClock, null, tint = Pp.colors.text3)
                    Text("Belum ada sesi terjadwal dalam 7 hari ke depan.", style = Pp.type.sm, color = Pp.colors.text2)
                }
            }
        }
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            data.upcomingSessions.forEachIndexed { i, session ->
                PpCard(Modifier.fillMaxWidth().staggerIn(i), padding = PaddingValues(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        DateTile(session.date)
                        Column(Modifier.weight(1f)) {
                            Text(session.title, style = Pp.type.bodyStrong, color = Pp.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(session.classTitle, style = Pp.type.sm, color = Pp.colors.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(listOfNotNull(formatDate(session.date), session.time?.let { formatWibTime(it) }).joinToString(" · "), style = Pp.type.xs, color = Pp.colors.primary)
                        }
                    }
                }
            }
        }
        if (data.classProgress.isNotEmpty()) {
            PpSectionHeader("Progres Kelas", actionLabel = "Semua Kelas", onAction = { app.nav.switchTab(MentorClassesRoute) })
            PpGroup(Modifier.padding(horizontal = 16.dp)) {
                data.classProgress.forEachIndexed { i, cls ->
                    if (i > 0) PpDivider()
                    val percent = cls.averageProgress.coerceIn(0.0, 100.0)
                    PpListRow(
                        cls.title,
                        subtitle = "${cls.enrolledCount} siswa · rata-rata ${percent.toInt()}% selesai",
                        leading = { PpRing((percent / 100).toFloat(), "${percent.toInt()}%", size = 46.dp, stroke = 5.dp) },
                        showChevron = false,
                    )
                }
            }
        }
        PpSectionHeader("Pesan Terbaru", actionLabel = "Buka Diskusi", onAction = { app.nav.switchTab(MentorDiscussionRoute) })
        if (data.recentMessages.isEmpty()) {
            PpEmptyState(Lucide.MessageSquare, "Belum ada pesan", subtitle = "Pertanyaan siswa di diskusi kelas akan muncul di sini.")
        } else {
            PpGroup(Modifier.padding(horizontal = 16.dp)) {
                data.recentMessages.forEachIndexed { i, message ->
                    if (i > 0) PpDivider()
                    PpListRow(
                        message.userName,
                        subtitle = "${message.content}\n${message.classTitle}",
                        leading = { PpAvatar(message.userName, size = 40.dp) },
                        onClick = { app.nav.switchTab(MentorDiscussionRoute) },
                    )
                }
            }
        }
        PpCard(Modifier.padding(16.dp).fillMaxWidth(), onClick = { app.nav.open(JobsRoute) }, onClickLabel = "Buka Bursa Karir") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val (bg, fg) = toneColors(BadgeTone.Purple)
                Box(Modifier.size(46.dp).clip(RoundedCornerShape(16.dp)).background(bg), contentAlignment = Alignment.Center) { Icon(Lucide.Briefcase, null, tint = fg) }
                Column(Modifier.weight(1f)) {
                    Text("Cari kelas baru untuk diajar", style = Pp.type.bodyStrong, color = Pp.colors.text)
                    Text("Lowongan mentor dari merchant di Bursa Karir", style = Pp.type.sm, color = Pp.colors.text2)
                }
            }
        }
    }
}

private val monthShort = listOf("JAN", "FEB", "MAR", "APR", "MEI", "JUN", "JUL", "AGU", "SEP", "OKT", "NOV", "DES")

/** Calendar tile: day number over the month abbreviation. */
@Composable
private fun DateTile(isoDate: String) {
    val match = Regex("""\d{4}-(\d{2})-(\d{2})""").find(isoDate)
    val day = match?.groupValues?.get(2)?.trimStart('0') ?: "–"
    val month = match?.groupValues?.get(1)?.toIntOrNull()?.let { monthShort.getOrNull(it - 1) } ?: ""
    Column(
        Modifier.width(52.dp).clip(RoundedCornerShape(16.dp)).background(Pp.colors.hero).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(day, style = Pp.type.h3, color = Color.White)
        Text(month, style = Pp.type.xsStrong, color = Color.White.copy(alpha = 0.85f))
    }
}

@Composable
private fun HomeSkeleton() {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PpSkeleton(Modifier.size(160.dp, 22.dp))
        repeat(3) { PpSkeleton(Modifier.fillMaxWidth().height(72.dp), RoundedCornerShape(22.dp)) }
    }
}

/* ---------------- Kelas ---------------- */

private val classFilters = listOf(null to "Semua", "kelas" to "Kelas Video", "bootcamp" to "Live Bootcamp")

@Composable
fun MentorClassesScreen() {
    val app = LocalApp.current
    val repository = remember(app) { ApiMentorWorkspaceRepository(app.graph.client) }
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<MentorClass?>(null) }
    val classes = rememberLoad(app.session.token) { app.requireToken()?.let { repository.classes(it) } ?: emptyList() }
    val listState = rememberLazyListState()
    PpScreen(statusBarScrim = rememberListScrolled(listState)) {
        LazyColumn(state = listState, contentPadding = PaddingValues(bottom = FloatingNavSpace + 16.dp)) {
            item(key = "top") {
                PpTopBar("Kelas yang Kamu Ajar")
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PpSearchBar("Cari kelas atau merchant", Modifier.padding(horizontal = 16.dp), value = query, onValueChange = { query = it.take(100) })
                    PpChipRow { classFilters.forEach { (value, label) -> PpChip(label, filter == value, { filter = value }) } }
                }
            }
            when (val state = classes.state) {
                Load.Loading -> item { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { repeat(3) { PpSkeleton(Modifier.fillMaxWidth().height(96.dp), RoundedCornerShape(22.dp)) } } }
                is Load.Failed -> item { LoadContent(classes, loading = {}) {} }
                is Load.Ready -> {
                    val terms = query.trim().lowercase()
                    val visible = state.value.filter { (filter == null || it.type == filter) && (terms.isEmpty() || it.title.lowercase().contains(terms) || it.merchant.name.lowercase().contains(terms)) }
                    if (visible.isEmpty()) item {
                        PpEmptyState(
                            Lucide.BookOpen,
                            if (state.value.isEmpty()) "Belum ada kelas" else "Tidak ada yang cocok",
                            subtitle = if (state.value.isEmpty()) "Kelas muncul di sini setelah merchant menambahkan kamu sebagai mentor." else "Ubah kata kunci atau filter.",
                            actionLabel = if (state.value.isEmpty()) "Cari Lowongan" else null,
                            onAction = { app.nav.open(JobsRoute) },
                        )
                    }
                    itemsIndexed(visible, key = { _, it -> it.id }) { i, cls ->
                        MentorClassCard(cls, Modifier.padding(horizontal = 16.dp, vertical = 6.dp).staggerIn(i)) { selected = cls }
                    }
                }
            }
        }
    }
    selected?.let { cls ->
        PpSheet(onDismiss = { selected = null }, title = cls.title) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { RoleBadge(cls.role); StatusBadge(cls.status) }
            Text(listOfNotNull(cls.merchant.name, cls.studentsCount?.let { "$it siswa" }, cls.threadCount?.let { "$it diskusi" }).joinToString(" · "), style = Pp.type.sm, color = Pp.colors.text2)
            PpButton("Buka Diskusi Kelas", { selected = null; app.nav.open(MentorClassDiscussionRoute(cls.id, cls.title)) }, Modifier.fillMaxWidth(), icon = Lucide.MessagesSquare)
        }
    }
}

@Composable
private fun MentorClassCard(cls: MentorClass, modifier: Modifier, onClick: () -> Unit) {
    PpCard(modifier.fillMaxWidth(), onClick = onClick, onClickLabel = "Buka ${cls.title}", padding = PaddingValues(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            PpRemoteImage(cls.coverUrl, null, Modifier.size(84.dp, 84.dp).clip(RoundedCornerShape(16.dp)))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RoleBadge(cls.role)
                    if (cls.type == "bootcamp") PpBadge("Live", BadgeTone.Live) else PpBadge("Video", BadgeTone.Blue)
                }
                Text(cls.title, style = Pp.type.bodyStrong, color = Pp.colors.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Meta(Lucide.Store, cls.merchant.name, Modifier.weight(1f, fill = false))
                    cls.studentsCount?.let { Meta(Lucide.Users, it.toString()) }
                    cls.threadCount?.let { Meta(Lucide.MessageSquare, it.toString()) }
                }
            }
        }
    }
}

@Composable
private fun Meta(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, null, tint = Pp.colors.text3, modifier = Modifier.size(14.dp))
        Text(text, style = Pp.type.xs, color = Pp.colors.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun RoleBadge(role: String) = when (role) {
    "lead" -> PpBadge("Mentor Utama", BadgeTone.Purple)
    "assistant" -> PpBadge("Asisten", BadgeTone.Neutral)
    else -> PpBadge(role, BadgeTone.Neutral)
}

@Composable
private fun StatusBadge(status: String) = when (status) {
    "published" -> PpBadge("Terbit", BadgeTone.Green)
    "draft" -> PpBadge("Draf", BadgeTone.Amber)
    "archived" -> PpBadge("Diarsipkan", BadgeTone.Neutral)
    else -> PpBadge(status, BadgeTone.Neutral)
}

/* ---------------- Lamaran ---------------- */

private val applicationSteps = listOf("review" to "Review", "interview" to "Wawancara", "result" to "Hasil")

@Composable
fun MentorApplicationsScreen() {
    val app = LocalApp.current
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val applications = rememberLoad(app.session.token) {
        app.requireToken()?.let { token ->
            allPages({ it.id }) { page -> app.graph.jobApplications.applications(token, page).let { it.data.applications to it.meta.totalPages } }
        } ?: emptyList()
    }
    val filters = listOf<Pair<String, (String) -> Boolean>>(
        "Semua" to { _ -> true },
        "Review" to { s -> s == "review" },
        "Wawancara" to { s -> s == "interview" },
        "Hasil" to { s -> s == "accepted" || s == "rejected" },
    )
    val listState = rememberLazyListState()
    PpScreen(statusBarScrim = rememberListScrolled(listState)) {
        LazyColumn(state = listState, contentPadding = PaddingValues(bottom = FloatingNavSpace + 16.dp)) {
            item(key = "top") {
                PpTopBar("Progres Lamaran", actions = { PpIconButton(Lucide.Briefcase, "Bursa Karir", { app.nav.open(JobsRoute) }) })
                PpChipRow { filters.forEachIndexed { i, (label, _) -> PpChip(label, filter == i, { filter = i }) } }
            }
            when (val state = applications.state) {
                Load.Loading -> item { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { repeat(3) { PpSkeleton(Modifier.fillMaxWidth().height(130.dp), RoundedCornerShape(22.dp)) } } }
                is Load.Failed -> item { LoadContent(applications, loading = {}) {} }
                is Load.Ready -> {
                    val visible = state.value.filter { filters[filter].second(it.status) }
                    if (visible.isEmpty()) item {
                        PpEmptyState(Lucide.Inbox, "Belum ada lamaran", subtitle = "Lamar lowongan mentor dari merchant di Bursa Karir.", actionLabel = "Buka Bursa Karir", onAction = { app.nav.open(JobsRoute) })
                    }
                    itemsIndexed(visible, key = { _, it -> it.id }) { i, application ->
                        PpCard(Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().staggerIn(i)) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Column(Modifier.weight(1f)) {
                                        Text(application.job.title, style = Pp.type.bodyStrong, color = Pp.colors.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text("${application.merchant.name} · dikirim ${formatDate(application.createdAt)}", style = Pp.type.sm, color = Pp.colors.text2)
                                    }
                                    ApplicationStatusBadge(application.status)
                                }
                                StepIndicator(application.status)
                                if (application.status == "interview" && application.interviewAt != null) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Lucide.CalendarClock, null, tint = Pp.colors.primary, modifier = Modifier.size(18.dp))
                                        Text("Wawancara ${formatDate(application.interviewAt, withTime = true)}", style = Pp.type.smStrong, color = Pp.colors.text)
                                    }
                                    application.interviewUrl?.let { link ->
                                        PpButton("Buka Link Wawancara", { uri.openUri(link) }, Modifier.fillMaxWidth(), variant = PpButtonVariant.Soft, icon = Lucide.ExternalLink, small = true)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ApplicationStatusBadge(status: String) = when (status) {
    "review" -> PpBadge("Dalam Review", BadgeTone.Amber)
    "interview" -> PpBadge("Wawancara", BadgeTone.Blue)
    "accepted" -> PpBadge("Diterima", BadgeTone.Green)
    "rejected" -> PpBadge("Belum Lolos", BadgeTone.Red)
    else -> PpBadge(status, BadgeTone.Neutral)
}

/** Review → Wawancara → Hasil, filled up to the current stage. */
@Composable
private fun StepIndicator(status: String) {
    val reached = when (status) {
        "review" -> 0
        "interview" -> 1
        "accepted", "rejected" -> 2
        else -> 0
    }
    val c = Pp.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        applicationSteps.forEachIndexed { i, (_, label) ->
            val done = i <= reached
            val color = if (i == 2 && status == "rejected") c.danger else if (done) c.primary else c.border
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.semantics(mergeDescendants = true) {}) {
                Box(Modifier.size(14.dp).clip(CircleShape).background(color))
                Text(label, style = Pp.type.xs, color = if (done) c.text else c.text3)
            }
            if (i < applicationSteps.lastIndex) {
                Box(Modifier.weight(1f).padding(horizontal = 4.dp).padding(bottom = 14.dp).height(3.dp).clip(RoundedCornerShape(50)).background(if (i < reached) c.primary else c.border))
            }
        }
    }
}

/* ---------------- Akun mentor ---------------- */

@Composable
fun MentorAccountScreen() {
    val app = LocalApp.current
    val profile by app.session.profile.collectAsState()
    val mentor = rememberLoad(app.session.token) { app.requireToken()?.let { app.graph.dashboard.mentorProfile(it) } }
    PpScreen {
        LazyColumn(contentPadding = PaddingValues(bottom = FloatingNavSpace + 16.dp)) {
            item(key = "hero") {
                PpHero {
                    HeroBar("Akun Mentor") { PpIconButton(Lucide.Settings, "Pengaturan", { app.nav.open(SettingsRoute) }, glass = true) }
                    Row(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(Modifier.size(68.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)).padding(3.dp)) {
                            profile?.let { PpAvatar(it.name, size = 62.dp, imageUrl = it.avatarUrl) }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            PpText(profile?.name ?: "", Pp.type.h2, Color.White, maxLines = 1, heading = true)
                            val m = (mentor.state as? Load.Ready)?.value
                            Text(m?.headline ?: "Mentor Pintar Pintar", style = Pp.type.sm, color = Color.White.copy(alpha = 0.85f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                            if (m != null && m.skills.isNotEmpty()) {
                                Text(m.skills.take(3).joinToString(" · "), style = Pp.type.xs, color = Color.White.copy(alpha = 0.75f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
            item(key = "incomplete") {
                val m = (mentor.state as? Load.Ready)?.value
                if (m != null && !m.registrationComplete) IncompleteRegistrationCard(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp))
            }
            item(key = "rows") {
                Column(Modifier.padding(horizontal = 16.dp).padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GroupLabel("Profil")
                    PpGroup {
                        PpListRow("Profil Mentor", subtitle = "Headline, keahlian, dan pengalaman", icon = Lucide.UserRound, onClick = { app.nav.open(MentorProfileRoute) })
                        PpDivider()
                        PpListRow("Bursa Karir", subtitle = "Lowongan mentor dari merchant", icon = Lucide.Briefcase, tone = BadgeTone.Purple, onClick = { app.nav.open(JobsRoute) })
                    }
                    GroupLabel("Ruang Kerja")
                    PpGroup {
                        PpListRow("Kembali ke Mode Siswa", subtitle = "Portal belajar, komunitas, dan karir", icon = Lucide.GraduationCap, onClick = {
                            app.session.switchWorkspace(Workspace.Learner)
                            app.nav.resetTo(PortalRoute)
                        })
                        if (profile?.isMerchant == true) {
                            PpDivider()
                            PpListRow("Mode Merchant", subtitle = "Kelas, produk, penjualan, dan saldo", icon = Lucide.Store, onClick = {
                                if (app.session.switchWorkspace(Workspace.Merchant)) app.nav.resetTo(rootOf(Workspace.Merchant))
                            })
                        }
                    }
                    GroupLabel("Lainnya")
                    PpGroup {
                        PpListRow("Pengaturan", icon = Lucide.Settings, onClick = { app.nav.open(SettingsRoute) })
                        PpDivider()
                        PpListRow("Pusat Bantuan", icon = Lucide.LifeBuoy, onClick = { app.nav.open(HelpRoute) })
                        PpDivider()
                        PpListRow("Keluar", icon = Lucide.LogOut, tone = BadgeTone.Red, showChevron = false, onClick = { signOut(app) })
                    }
                }
            }
        }
    }
}

@Composable
fun IncompleteRegistrationCard(modifier: Modifier = Modifier) {
    val app = LocalApp.current
    PpCard(modifier.fillMaxWidth(), color = Pp.colors.warningSoft) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Lucide.Star, null, tint = Pp.colors.warning, modifier = Modifier.size(18.dp))
                Text("Lengkapi pendaftaran mentor", style = Pp.type.bodyStrong, color = Pp.colors.text)
            }
            Text("Unggah CV dan Sertifikat Keahlian agar profil mentormu lengkap.", style = Pp.type.sm, color = Pp.colors.text2)
            PpButton("Lengkapi Sekarang", { app.nav.open(com.getmobilestack.kmp.pintar.app.MentorRegisterRoute) }, small = true)
        }
    }
}
