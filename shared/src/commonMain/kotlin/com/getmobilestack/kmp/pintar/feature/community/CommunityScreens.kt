package com.getmobilestack.kmp.pintar.feature.community

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Hourglass
import com.composables.icons.lucide.ImagePlus
import com.composables.icons.lucide.LogOut
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.MessagesSquare
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.Send
import com.composables.icons.lucide.UserCheck
import com.composables.icons.lucide.UserPlus
import com.composables.icons.lucide.Users
import com.composables.icons.lucide.X
import com.getmobilestack.kmp.pintar.account.avatarFileError
import com.getmobilestack.kmp.pintar.app.BackFrame
import com.getmobilestack.kmp.pintar.app.GroupRoute
import com.getmobilestack.kmp.pintar.app.Load
import com.getmobilestack.kmp.pintar.app.LoadContent
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.ThreadRoute
import com.getmobilestack.kmp.pintar.app.appendPage
import com.getmobilestack.kmp.pintar.app.rememberLoad
import com.getmobilestack.kmp.pintar.app.userMessage
import com.getmobilestack.kmp.pintar.community.CommunityGroup
import com.getmobilestack.kmp.pintar.community.CommunityThread
import com.getmobilestack.kmp.pintar.community.ReportTargetType
import com.getmobilestack.kmp.pintar.designsystem.BadgeTone
import com.getmobilestack.kmp.pintar.designsystem.FloatingNavSpace
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpAvatar
import com.getmobilestack.kmp.pintar.designsystem.PpBadge
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.designsystem.PpButtonVariant
import com.getmobilestack.kmp.pintar.designsystem.PpCard
import com.getmobilestack.kmp.pintar.designsystem.PpChip
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState
import com.getmobilestack.kmp.pintar.designsystem.PpIconButton
import com.getmobilestack.kmp.pintar.designsystem.PpListRow
import com.getmobilestack.kmp.pintar.designsystem.PpRemoteImage
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpSearchBar
import com.getmobilestack.kmp.pintar.designsystem.PpSectionHeader
import com.getmobilestack.kmp.pintar.designsystem.PpSheet
import com.getmobilestack.kmp.pintar.designsystem.PpShapes
import com.getmobilestack.kmp.pintar.designsystem.PpSkeleton
import com.getmobilestack.kmp.pintar.designsystem.PpStickyBar
import com.getmobilestack.kmp.pintar.designsystem.PpTabs
import com.getmobilestack.kmp.pintar.designsystem.PpText
import com.getmobilestack.kmp.pintar.designsystem.PpTextField
import com.getmobilestack.kmp.pintar.designsystem.PpTopBar
import com.getmobilestack.kmp.pintar.designsystem.formatRelative
import com.getmobilestack.kmp.pintar.app.currentEpochMillis
import com.getmobilestack.kmp.pintar.designsystem.ppShadow
import com.getmobilestack.kmp.pintar.designsystem.pressable
import com.getmobilestack.kmp.pintar.designsystem.rememberListScrolled
import com.getmobilestack.kmp.pintar.designsystem.staggerIn
import com.getmobilestack.kmp.pintar.text.TextLimits
import io.github.vinceglb.filekit.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.core.PickerType
import io.github.vinceglb.filekit.core.PlatformFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/* ---------------- Paging ---------------- */

/** Accumulating pages for "Muat lebih banyak" lists. */
internal class Paged<T>(private val scope: CoroutineScope, private val itemId: (T) -> String, private val load: suspend (page: Int) -> Pair<List<T>, Int>) {
    val items = mutableStateListOf<T>()
    var page by mutableIntStateOf(0)
        private set
    var totalPages by mutableIntStateOf(1)
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    val hasMore get() = page < totalPages
    private var job: Job? = null

    fun more() {
        if (loading || !hasMore) return
        loading = true
        job = scope.launch {
            runCatching { load(page + 1) }
                .onSuccess { (list, total) -> val rows = appendPage(items.toList(), list, itemId); items.addAll(rows.drop(items.size)); page += 1; totalPages = maxOf(total, 1); error = null }
                .onFailure { if (it is CancellationException) throw it; error = userMessage(it) }
            loading = false
        }
    }

    fun reload() {
        job?.cancel()
        items.clear(); page = 0; totalPages = 1; error = null; loading = false
        more()
    }
}

@Composable
internal fun <T> rememberPaged(vararg keys: Any?, itemId: (T) -> String, load: suspend (page: Int) -> Pair<List<T>, Int>): Paged<T> {
    val scope = rememberCoroutineScope()
    val current by rememberUpdatedState(load)
    val paged = remember(*keys) { Paged(scope, itemId) { page -> current(page) } }
    LaunchedEffect(paged) { paged.reload() }
    return paged
}

internal fun LazyListScope.pagedFooter(paged: Paged<*>) {
    item(key = "paged-footer") {
        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
            when {
                paged.loading -> PpSkeleton(Modifier.fillMaxWidth().height(90.dp), PpShapes.card)
                paged.error != null -> PpButton("Coba Lagi", { if (paged.items.isEmpty()) paged.reload() else paged.more() }, variant = PpButtonVariant.Soft)
                paged.hasMore && paged.items.isNotEmpty() -> PpButton("Muat lebih banyak", paged::more, variant = PpButtonVariant.Soft)
            }
        }
    }
}

/* ---------------- Community tab ---------------- */

@Composable
fun CommunityScreen() {
    val app = LocalApp.current
    val session by app.session.session.collectAsState()
    val token = session?.token
    var tab by rememberSaveable { mutableIntStateOf(if (token != null) 0 else 1) }
    var query by rememberSaveable { mutableStateOf("") }
    var appliedQuery by rememberSaveable { mutableStateOf("") }
    var creating by remember { mutableStateOf(false) }
    var moderationMenu by remember { mutableStateOf<ModerationTarget?>(null) }
    LaunchedEffect(query) { delay(400); appliedQuery = query.trim() }
    val joined = tab == 0
    val currentUserId = session?.user?.id
    val groups = rememberPaged(token, joined, appliedQuery, app.moderationRevision, itemId = { it.id }) { page ->
        if (joined && token == null) emptyList<CommunityGroup>() to 1
        else app.graph.community.groups(token, page, appliedQuery, joined).let { it.data to it.meta.totalPages }
    }
    val feed = rememberLoad(token, app.moderationRevision) { app.graph.community.threads(token, null, 1).data }
    val listState = rememberLazyListState()

    PpScreen(statusBarScrim = rememberListScrolled(listState)) {
        LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(bottom = FloatingNavSpace + 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item(key = "bar") {
                PpTopBar("Komunitas", actions = { PpIconButton(Lucide.Plus, "Buat grup", { if (app.requireToken() != null) creating = true }) })
            }
            item(key = "hero") {
                Column(
                    Modifier.padding(horizontal = 16.dp).fillMaxWidth().ppShadow(PpShapes.card, Pp.colors, 18.dp).clip(PpShapes.card).background(Pp.colors.hero).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PpText("Tumbuh bersama", Pp.type.h2, Color.White, heading = true)
                    Text("Berbagi pengetahuan, bertanya, dan tumbuh bersama komunitas Pintar Pintar.", style = Pp.type.sm, color = Color.White.copy(alpha = 0.85f))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PpButton("Buat Grup", { if (app.requireToken() != null) creating = true }, variant = PpButtonVariant.OnHero, icon = Lucide.Plus, small = true)
                        Row(
                            Modifier.height(40.dp).clip(PpShapes.button).background(Color.White.copy(alpha = 0.16f)).border(1.dp, Color.White.copy(alpha = 0.25f), PpShapes.button)
                                .pressable({ tab = 1 }, label = "Jelajahi grup").padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Lucide.Search, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Text("Cari grup", style = Pp.type.smStrong, color = Color.White)
                        }
                    }
                }
            }
            item(key = "tabs") { PpTabs(listOf("Grup Diikuti", "Jelajahi Grup"), tab, { tab = it }) }
            if (tab == 1) {
                item(key = "search") { PpSearchBar("Cari grup komunitas", Modifier.padding(horizontal = 16.dp), value = query, onValueChange = { query = it.take(100) }) }
            }
            if (joined && token == null) {
                item(key = "signin") {
                    PpEmptyState(Lucide.Users, "Masuk untuk melihat grupmu", subtitle = "Grup yang kamu ikuti akan muncul di sini.", actionLabel = "Masuk", onAction = { app.requireToken() })
                }
            } else {
                if (!groups.loading && groups.error == null && groups.items.isEmpty()) {
                    item(key = "empty") {
                        if (joined) PpEmptyState(Lucide.Users, "Belum ikut grup", subtitle = "Jelajahi grup dan bergabung dengan komunitas yang cocok.", actionLabel = "Jelajahi Grup", onAction = { tab = 1 })
                        else PpEmptyState(Lucide.Search, "Grup tidak ditemukan", subtitle = if (appliedQuery.isBlank()) "Belum ada grup publik." else "Coba kata kunci lain.")
                    }
                }
                itemsIndexed(groups.items, key = { _, g -> "g-" + g.id }) { i, g ->
                    val moderateGroup = if (g.owner.id != currentUserId) {
                        {
                            moderationMenu = ModerationTarget(
                                report = ReportTarget(ReportTargetType.GROUP, g.id, "Grup"),
                                block = BlockTarget(g.owner.id, g.owner.name),
                            )
                        }
                    } else null
                    GroupCard(g, Modifier.padding(horizontal = 16.dp).staggerIn(i), onModerate = moderateGroup) { app.nav.open(GroupRoute(g.id)) }
                }
                pagedFooter(groups)
            }
            val recent = (feed.state as? Load.Ready)?.value.orEmpty()
            if (recent.isNotEmpty()) {
                item(key = "feed-title") { PpSectionHeader("Diskusi terbaru", subtitle = "Dari grup yang bisa kamu baca") }
                itemsIndexed(recent.take(5), key = { _, t -> "t-" + t.id }) { i, t ->
                    ThreadCard(
                        t,
                        Modifier.padding(horizontal = 16.dp).staggerIn(i),
                        showGroup = true,
                        onOpen = { app.nav.open(ThreadRoute(t.id)) },
                        onModerate = {
                            moderationMenu = ModerationTarget(
                                report = ReportTarget(ReportTargetType.THREAD, t.id, "Diskusi"),
                                block = BlockTarget(t.author.id, t.author.name),
                            )
                        },
                    )
                }
            }
        }
    }
    if (creating) CreateGroupSheet(onDismiss = { creating = false }) { created -> creating = false; groups.reload(); app.nav.open(GroupRoute(created.id)) }
    ModerationSheets(moderationMenu, onDismissMenu = { moderationMenu = null }) { blockedUserId ->
        groups.items.removeAll { it.owner.id == blockedUserId }
        feed.update { list -> list.filterNot { it.author.id == blockedUserId } }
    }
}

@Composable
private fun CreateGroupSheet(onDismiss: () -> Unit, onCreated: (CommunityGroup) -> Unit) {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var access by remember { mutableStateOf("public") }
    var image by remember { mutableStateOf<PlatformFile?>(null) }
    var imageError by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val picker = rememberFilePickerLauncher(type = PickerType.Image, title = "Pilih gambar grup") { file ->
        if (file != null) {
            imageError = avatarFileError(file.name, file.getSize() ?: 1L)
            image = file.takeIf { imageError == null }
        }
    }
    PpSheet(onDismiss = { if (!busy) onDismiss() }, title = "Buat Grup") {
        PpTextField(name, { name = it.take(80) }, label = "Nama grup", placeholder = "Contoh: Komunitas Teknik Sipil")
        PpTextField(description, { description = it.take(500) }, label = "Deskripsi", placeholder = "Tentang apa grup ini?", singleLine = false, minLines = 3)
        Text("Akses", style = Pp.type.smStrong, color = Pp.colors.text)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PpChip("Publik", access == "public", { access = "public" })
            PpChip("Perlu persetujuan", access == "request", { access = "request" })
        }
        Row(
            Modifier.fillMaxWidth().clip(PpShapes.input).border(1.5.dp, if (imageError != null) Pp.colors.danger else Pp.colors.border, PpShapes.input)
                .pressable({ picker.launch() }, label = "Pilih gambar grup").padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Lucide.ImagePlus, null, tint = Pp.colors.primary)
            Column(Modifier.weight(1f)) {
                Text(image?.name ?: "Pilih gambar grup", style = Pp.type.bodyStrong, color = Pp.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(imageError ?: "PNG, JPG, atau WEBP hingga 2 MB", style = Pp.type.xs, color = if (imageError != null) Pp.colors.danger else Pp.colors.text2)
            }
        }
        PpButton("Buat Grup", {
            val token = app.session.token ?: return@PpButton
            val file = image ?: return@PpButton
            busy = true
            scope.launch {
                runCatching {
                    val bytes = file.readBytes()
                    avatarFileError(file.name, bytes.size.toLong())?.let { throw IllegalArgumentException(it) }
                    val asset = app.graph.avatarUploader.upload(token, file.name, bytes)
                    app.graph.community.createGroup(token, name.trim(), description.trim(), access, asset)
                }.onSuccess { app.message("Grup dibuat"); onCreated(it) }
                    .onFailure { app.failure(it) }
                busy = false
            }
        }, Modifier.fillMaxWidth(), enabled = name.isNotBlank() && image != null, loading = busy)
    }
}

/* ---------------- Group ---------------- */

@Composable
fun GroupScreen(groupId: String) {
    val app = LocalApp.current
    val session by app.session.session.collectAsState()
    val token = session?.token
    val scope = rememberCoroutineScope()
    val group = rememberLoad(groupId, token, app.moderationRevision) { app.graph.community.group(token, groupId) }
    val threads = rememberPaged(groupId, token, app.moderationRevision, itemId = { it.id }) { page -> app.graph.community.threads(token, groupId, page).let { it.data to it.meta.totalPages } }
    var busy by remember { mutableStateOf(false) }
    var composing by remember { mutableStateOf(false) }
    var showRequests by remember { mutableStateOf(false) }
    var confirmLeave by remember { mutableStateOf(false) }
    var moderationMenu by remember { mutableStateOf<ModerationTarget?>(null) }
    val currentUserId = session?.user?.id
    val listState = rememberLazyListState()

    PpScreen(statusBarScrim = rememberListScrolled(listState)) {
        LoadContent(group, frame = { BackFrame(body = it) }, loading = { PpSkeleton(Modifier.padding(16.dp).fillMaxWidth().height(220.dp), PpShapes.card) }) { g ->
            val member = g.membership in setOf("member", "owner")
            val canRead = member || g.access == "public"
            LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item(key = "head") {
                    Column {
                        PpTopBar(
                            onBack = app.nav::back,
                            actions = {
                                if (g.owner.id != currentUserId) {
                                    ModerationMenuButton(
                                        onClick = {
                                            moderationMenu = ModerationTarget(
                                                report = ReportTarget(ReportTargetType.GROUP, g.id, "Grup"),
                                                block = BlockTarget(g.owner.id, g.owner.name),
                                            )
                                        },
                                        contentDescription = "Opsi grup ${g.name}",
                                    )
                                }
                            },
                        )
                        Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(120.dp).clip(PpShapes.card).background(Pp.colors.hero)) {
                            g.imageUrl?.let { PpRemoteImage(it, null, Modifier.fillMaxSize()) }
                        }
                        Box(Modifier.padding(start = 32.dp).offset(y = (-32).dp).size(64.dp).ppShadow(RoundedCornerShape(20.dp), Pp.colors, 10.dp).clip(RoundedCornerShape(20.dp)).background(Pp.colors.surface), contentAlignment = Alignment.Center) {
                            Icon(Lucide.Users, null, tint = Pp.colors.primary, modifier = Modifier.size(28.dp))
                        }
                        Column(Modifier.padding(horizontal = 16.dp).offset(y = (-20).dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            PpText(g.name, Pp.type.h1, heading = true)
                            g.description?.takeIf { it.isNotBlank() }?.let { Text(it, style = Pp.type.body, color = Pp.colors.text2) }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${g.memberCount} anggota · ${accessLabel(g.access)} · oleh ${g.owner.name}", style = Pp.type.sm, color = Pp.colors.text2, modifier = Modifier.weight(1f), maxLines = 2)
                                MembershipButton(g, busy) {
                                    val t = app.requireToken() ?: return@MembershipButton
                                    when (g.membership) {
                                        "owner", "pending" -> Unit
                                        "member" -> confirmLeave = true
                                        else -> {
                                            busy = true
                                            scope.launch {
                                                runCatching { app.graph.community.join(t, g.id) }
                                                    .onSuccess { app.message(if (g.access == "public") "Kamu bergabung dengan grup" else "Permintaan bergabung dikirim"); group.retry(); threads.reload() }
                                                    .onFailure { app.failure(it) }
                                                busy = false
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (g.membership == "owner") {
                    item(key = "requests") {
                        PpCard(Modifier.padding(horizontal = 16.dp).fillMaxWidth(), onClick = { showRequests = true }, onClickLabel = "Lihat permintaan bergabung", padding = PaddingValues(0.dp)) {
                            PpListRow("Permintaan bergabung", subtitle = if (g.access == "public") "Grup publik: anggota langsung bergabung" else "Setujui atau tolak calon anggota", icon = Lucide.UserCheck, onClick = { showRequests = true })
                        }
                    }
                }
                if (member) {
                    item(key = "composer") {
                        PpCard(Modifier.padding(horizontal = 16.dp).fillMaxWidth(), onClick = { composing = true }, onClickLabel = "Tulis diskusi", padding = PaddingValues(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                PpAvatar(session?.user?.name ?: "?", size = 38.dp)
                                Text("Tulis sesuatu untuk grup…", style = Pp.type.body, color = Pp.colors.text3, modifier = Modifier.weight(1f))
                                Icon(Lucide.Send, null, tint = Pp.colors.primary)
                            }
                        }
                    }
                }
                if (!canRead) {
                    item(key = "locked") { PpEmptyState(Lucide.Hourglass, "Diskusi khusus anggota", subtitle = if (g.membership == "pending") "Permintaanmu sedang menunggu persetujuan pemilik grup." else "Minta bergabung untuk membaca diskusi grup ini.") }
                } else {
                    if (!threads.loading && threads.error == null && threads.items.isEmpty()) {
                        item(key = "empty") { PpEmptyState(Lucide.MessagesSquare, "Belum ada diskusi", subtitle = if (member) "Mulai diskusi pertama di grup ini." else "Gabung untuk memulai diskusi.") }
                    }
                    itemsIndexed(threads.items, key = { _, t -> t.id }) { i, t ->
                        ThreadCard(
                            t,
                            Modifier.padding(horizontal = 16.dp).staggerIn(i),
                            onOpen = { app.nav.open(ThreadRoute(t.id)) },
                            onDeleted = threads::reload,
                            onModerate = {
                                moderationMenu = ModerationTarget(
                                    report = ReportTarget(ReportTargetType.THREAD, t.id, "Diskusi"),
                                    block = BlockTarget(t.author.id, t.author.name),
                                )
                            },
                        )
                    }
                    pagedFooter(threads)
                }
            }
            if (composing) NewThreadSheet(g, onDismiss = { composing = false }) { composing = false; threads.reload() }
            if (showRequests) RequestsSheet(g, onDismiss = { showRequests = false }) { group.retry() }
            if (confirmLeave) {
                PpSheet(onDismiss = { if (!busy) confirmLeave = false }, title = "Keluar dari grup?") {
                    Text("Kamu tidak akan menerima diskusi dari ${g.name}. Kamu bisa bergabung lagi nanti.", style = Pp.type.body, color = Pp.colors.text2)
                    PpButton("Keluar dari Grup", {
                        val t = app.session.token ?: return@PpButton
                        busy = true
                        scope.launch {
                            runCatching { app.graph.community.leave(t, g.id) }
                                .onSuccess { confirmLeave = false; app.message("Kamu keluar dari grup"); group.retry() }
                                .onFailure { app.failure(it) }
                            busy = false
                        }
                    }, Modifier.fillMaxWidth(), variant = PpButtonVariant.Danger, icon = Lucide.LogOut, loading = busy)
                    PpButton("Batal", { confirmLeave = false }, Modifier.fillMaxWidth(), variant = PpButtonVariant.Ghost)
                }
            }
            ModerationSheets(moderationMenu, onDismissMenu = { moderationMenu = null }) { blockedUserId ->
                if (blockedUserId == g.owner.id) app.nav.back()
                else threads.items.removeAll { it.author.id == blockedUserId }
            }
        }
    }
}

@Composable
private fun MembershipButton(g: CommunityGroup, busy: Boolean, onClick: () -> Unit) {
    when (g.membership) {
        "owner" -> PpBadge("Pemilik", BadgeTone.Blue)
        "member" -> PpButton("Tergabung", onClick, variant = PpButtonVariant.Secondary, icon = Lucide.Check, small = true)
        "pending" -> PpButton("Menunggu", onClick, variant = PpButtonVariant.Soft, icon = Lucide.Hourglass, small = true, enabled = false)
        else -> PpButton(if (g.access == "public") "Gabung" else "Minta Gabung", onClick, icon = Lucide.UserPlus, small = true, loading = busy)
    }
}

@Composable
private fun NewThreadSheet(group: CommunityGroup, onDismiss: () -> Unit, onPosted: () -> Unit) {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    var content by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    PpSheet(onDismiss = { if (!busy) onDismiss() }, title = "Tulis untuk ${group.name}") {
        PpTextField(content, { content = it.take(TextLimits.TEACHING_TEXT) }, placeholder = "Bagikan pertanyaan, info, atau pengalamanmu", singleLine = false, minLines = 5, hint = "${content.length}/${TextLimits.TEACHING_TEXT}")
        PpButton("Kirim", {
            val token = app.session.token ?: return@PpButton
            busy = true
            scope.launch {
                runCatching { app.graph.community.createThread(token, group.id, content.trim()) }
                    .onSuccess { app.message("Diskusi dikirim"); onPosted() }
                    .onFailure { app.failure(it) }
                busy = false
            }
        }, Modifier.fillMaxWidth(), enabled = content.isNotBlank(), loading = busy, icon = Lucide.Send)
    }
}

@Composable
private fun RequestsSheet(group: CommunityGroup, onDismiss: () -> Unit, onChanged: () -> Unit) {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    val token = app.session.token ?: return
    val requests = rememberLoad(group.id) { app.graph.community.requests(token, group.id) }
    var deciding by remember { mutableStateOf<String?>(null) }
    PpSheet(onDismiss = onDismiss, title = "Permintaan bergabung") {
        LoadContent(requests, loading = { PpSkeleton(Modifier.fillMaxWidth().height(120.dp), PpShapes.card) }) { list ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (list.isEmpty()) Text("Tidak ada permintaan yang menunggu.", style = Pp.type.body, color = Pp.colors.text2)
                list.forEach { req ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PpAvatar(req.user.name, size = 38.dp, imageUrl = req.user.avatarUrl)
                        Text(req.user.name, style = Pp.type.bodyStrong, color = Pp.colors.text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        listOf(false, true).forEach { accept ->
                            PpIconButton(if (accept) Lucide.Check else Lucide.X, (if (accept) "Setujui " else "Tolak ") + req.user.name, {
                                if (deciding != null) return@PpIconButton
                                deciding = req.user.id
                                scope.launch {
                                    runCatching { app.graph.community.decide(token, group.id, req.user.id, accept) }
                                        .onSuccess { app.message(if (accept) "${req.user.name} disetujui" else "Permintaan ditolak"); requests.update { it - req }; onChanged() }
                                        .onFailure { app.failure(it) }
                                    deciding = null
                                }
                            }, size = 38.dp, tint = if (accept) Pp.colors.success else Pp.colors.danger)
                        }
                    }
                }
            }
        }
    }
}

/* ---------------- Thread ---------------- */

@Composable
fun ThreadScreen(threadId: String) {
    val app = LocalApp.current
    val session by app.session.session.collectAsState()
    val token = session?.token
    val scope = rememberCoroutineScope()
    val thread = rememberLoad(threadId, token, app.moderationRevision) { app.graph.community.thread(token, threadId) }
    val loadedThread = (thread.state as? Load.Ready)?.value
    val groupId = loadedThread?.group?.id
    val groupState = rememberLoad(groupId, token, app.moderationRevision) {
        if (token != null && groupId != null) runCatching { app.graph.community.group(token, groupId) }.getOrNull() else null
    }
    val groupInfo = (groupState.state as? Load.Ready)?.value
    var reply by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var joining by remember { mutableStateOf(false) }
    var confirmDeleteReplyId by remember { mutableStateOf<String?>(null) }
    var deletingReplyId by remember { mutableStateOf<String?>(null) }
    var moderationMenu by remember { mutableStateOf<ModerationTarget?>(null) }
    val currentUserId = session?.user?.id
    val isGroupMember = groupInfo == null || groupInfo.membership in setOf("member", "owner")
    val isGroupOwner = groupInfo?.membership == "owner"
    val listState = rememberLazyListState()
    PpScreen(statusBarScrim = rememberListScrolled(listState)) {
        LoadContent(thread, frame = { BackFrame("Diskusi", it) }, loading = { PpSkeleton(Modifier.padding(16.dp).fillMaxWidth().height(200.dp), PpShapes.card) }) { t ->
            LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(bottom = 120.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item { PpTopBar(t.group?.name ?: "Diskusi", onBack = app.nav::back) }
                item {
                    ThreadCard(
                        t,
                        Modifier.padding(horizontal = 16.dp),
                        expanded = true,
                        onDeleted = { app.nav.back() },
                        onModerate = {
                            moderationMenu = ModerationTarget(
                                report = ReportTarget(ReportTargetType.THREAD, t.id, "Diskusi"),
                                block = BlockTarget(t.author.id, t.author.name),
                            )
                        },
                    )
                }
                item { PpSectionHeader("Balasan (${t.replies.size})") }
                if (t.replies.isEmpty()) item { Text("Belum ada balasan. Jadilah yang pertama.", style = Pp.type.sm, color = Pp.colors.text2, modifier = Modifier.padding(horizontal = 16.dp)) }
                itemsIndexed(t.replies, key = { _, r -> r.id }) { i, r ->
                    val canDeleteReply = token != null && (r.author.id == currentUserId || isGroupOwner)
                    Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth().staggerIn(i), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PpAvatar(r.author.name, size = 34.dp, imageUrl = r.author.avatarUrl)
                        Column(Modifier.weight(1f).clip(RoundedCornerShape(topStart = 4.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 18.dp)).background(Pp.colors.surface).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(r.author.name, style = Pp.type.smStrong, color = Pp.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                r.author.badge?.takeIf { it != "Siswa" }?.let { PpBadge(it, BadgeTone.Blue) }
                                Box(Modifier.weight(1f))
                                if (r.author.id != currentUserId) {
                                    ModerationMenuButton(
                                        onClick = {
                                            moderationMenu = ModerationTarget(
                                                report = ReportTarget(ReportTargetType.REPLY, r.id, "Balasan"),
                                                block = BlockTarget(r.author.id, r.author.name),
                                            )
                                        },
                                        contentDescription = "Opsi balasan ${r.author.name}",
                                    )
                                }
                            }
                            Text(r.content, style = Pp.type.body, color = Pp.colors.text)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(formatRelative(r.createdAt, remember { currentEpochMillis() }), style = Pp.type.xs, color = Pp.colors.text3, modifier = Modifier.weight(1f))
                                if (canDeleteReply) {
                                    val confirming = confirmDeleteReplyId == r.id
                                    PpButton(
                                        if (confirming) "Ya, hapus" else "Hapus",
                                        onClick = {
                                            if (!confirming) { confirmDeleteReplyId = r.id; return@PpButton }
                                            deletingReplyId = r.id
                                            scope.launch {
                                                runCatching { app.graph.community.deleteReply(token, r.id) }
                                                    .onSuccess {
                                                        confirmDeleteReplyId = null
                                                        app.message("Balasan dihapus")
                                                        thread.update { cur -> cur.copy(replies = cur.replies.filterNot { it.id == r.id }, replyCount = maxOf(0, cur.replyCount - 1)) }
                                                    }
                                                    .onFailure { app.failure(it) }
                                                deletingReplyId = null
                                            }
                                        },
                                        variant = if (confirming) PpButtonVariant.Danger else PpButtonVariant.Ghost,
                                        small = true,
                                        loading = deletingReplyId == r.id,
                                        enabled = deletingReplyId == null || deletingReplyId == r.id,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            ModerationSheets(moderationMenu, onDismissMenu = { moderationMenu = null }) { blockedUserId ->
                if (blockedUserId == t.author.id) app.nav.back()
                else thread.update { it.copy(replies = it.replies.filterNot { rep -> rep.author.id == blockedUserId }) }
            }
            PpStickyBar {
                when {
                    token == null -> {
                        PpButton("Masuk untuk membalas", { app.requireToken() }, Modifier.weight(1f), variant = PpButtonVariant.Soft)
                    }
                    !isGroupMember && groupInfo?.membership == "pending" -> {
                        PpButton("Menunggu persetujuan grup", {}, Modifier.weight(1f), variant = PpButtonVariant.Soft, icon = Lucide.Hourglass, enabled = false)
                    }
                    !isGroupMember -> {
                        val targetGroup = groupInfo!!
                        PpButton(
                            if (targetGroup.access == "public") "Gabung Grup untuk Membalas" else "Minta Gabung untuk Membalas",
                            onClick = {
                                joining = true
                                scope.launch {
                                    runCatching { app.graph.community.join(token, targetGroup.id) }
                                        .onSuccess {
                                            app.message(if (targetGroup.access == "public") "Kamu bergabung dengan grup" else "Permintaan bergabung dikirim")
                                            groupState.retry()
                                        }
                                        .onFailure { app.failure(it) }
                                    joining = false
                                }
                            },
                            modifier = Modifier.weight(1f),
                            icon = Lucide.UserPlus,
                            loading = joining,
                        )
                    }
                    else -> {
                        Box(Modifier.weight(1f)) { PpTextField(reply, { reply = it.take(TextLimits.REPLY) }, placeholder = "Tulis balasan…") }
                        PpIconButton(Lucide.Send, "Kirim balasan", {
                            if (reply.isBlank() || busy) return@PpIconButton
                            busy = true
                            scope.launch {
                                runCatching { app.graph.community.reply(token, t.id, reply.trim()) }
                                    .onSuccess { reply = ""; thread.retry() }
                                    .onFailure { app.failure(it) }
                                busy = false
                            }
                        }, tint = Pp.colors.primary)
                    }
                }
            }
        }
    }
}
