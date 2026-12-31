package com.getmobilestack.kmp.pintar.feature.account

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Award
import com.composables.icons.lucide.Bell
import com.composables.icons.lucide.BookOpen
import com.composables.icons.lucide.Briefcase
import com.composables.icons.lucide.CalendarClock
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.CircleAlert
import com.composables.icons.lucide.ClipboardList
import com.composables.icons.lucide.Inbox
import com.composables.icons.lucide.ListChecks
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Megaphone
import com.composables.icons.lucide.ShieldCheck
import com.composables.icons.lucide.UserCheck
import com.composables.icons.lucide.Video
import com.getmobilestack.kmp.pintar.app.DeepLinkMapper
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.NotificationsRoute
import com.getmobilestack.kmp.pintar.app.currentEpochMillis
import com.getmobilestack.kmp.pintar.app.userMessage
import com.getmobilestack.kmp.pintar.designsystem.BadgeTone
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.designsystem.PpButtonVariant
import com.getmobilestack.kmp.pintar.designsystem.PpChip
import com.getmobilestack.kmp.pintar.designsystem.PpChipRow
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState
import com.getmobilestack.kmp.pintar.designsystem.PpIconButton
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpShapes
import com.getmobilestack.kmp.pintar.designsystem.PpSkeleton
import com.getmobilestack.kmp.pintar.designsystem.PpTopBar
import com.getmobilestack.kmp.pintar.designsystem.formatRelative
import com.getmobilestack.kmp.pintar.designsystem.pressable
import com.getmobilestack.kmp.pintar.designsystem.staggerIn
import com.getmobilestack.kmp.pintar.designsystem.toneColors
import com.getmobilestack.kmp.pintar.notifications.AppNotification
import kotlinx.coroutines.launch

/** Shared bell button with unread badge, used in Learner, Mentor, and Merchant top bars. */
@Composable
fun NotificationBellButton(onHero: Boolean = false, modifier: Modifier = Modifier) {
    val app = LocalApp.current
    val count = app.unreadNotifications
    val label = if (count > 0) "Notifikasi, $count belum dibaca" else "Notifikasi"
    PpIconButton(
        icon = Lucide.Bell,
        contentDescription = label,
        onClick = { app.nav.open(NotificationsRoute) },
        modifier = modifier,
        glass = onHero,
        badge = count.takeIf { it > 0 },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen() {
    val app = LocalApp.current
    val uriHandler = LocalUriHandler.current
    val session by app.session.session.collectAsState()
    val token = session?.token
    val scope = rememberCoroutineScope()

    var unreadOnly by rememberSaveable { mutableStateOf(false) }
    var items by remember { mutableStateOf<List<AppNotification>>(emptyList()) }
    var page by remember { mutableIntStateOf(1) }
    var totalPage by remember { mutableIntStateOf(1) }
    var initialLoading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var loadingMore by remember { mutableStateOf(false) }
    var markingAll by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    suspend fun fetchPage(targetPage: Int, append: Boolean, isRefresh: Boolean = false) {
        val currentToken = token ?: return
        if (append) {
            loadingMore = true
        } else if (isRefresh) {
            refreshing = true
        } else {
            initialLoading = true
        }
        errorMessage = null

        runCatching {
            app.graph.notifications.list(
                token = currentToken,
                page = targetPage,
                limit = 20,
                unreadOnly = unreadOnly,
            )
        }.onSuccess { result ->
            items = if (append) {
                val existingIds = items.mapTo(HashSet()) { it.id }
                items + result.items.filterNot { it.id in existingIds }
            } else {
                result.items
            }
            page = result.meta.page
            totalPage = result.meta.totalPage.coerceAtLeast(1)
            app.updateUnreadNotifications(result.meta.unreadCount)
        }.onFailure { err ->
            val msg = userMessage(err, "Notifikasi belum dapat dimuat.")
            if (append || isRefresh) {
                app.alert(msg)
            } else {
                errorMessage = msg
            }
        }

        initialLoading = false
        refreshing = false
        loadingMore = false
    }

    LaunchedEffect(token, unreadOnly) {
        if (token == null) {
            items = emptyList()
            initialLoading = false
            return@LaunchedEffect
        }
        fetchPage(targetPage = 1, append = false)
    }

    fun onMarkAllRead() {
        val currentToken = token ?: return
        if (markingAll || app.unreadNotifications <= 0) return
        markingAll = true
        scope.launch {
            runCatching { app.graph.notifications.markAllRead(currentToken) }
                .onSuccess {
                    items = if (unreadOnly) emptyList() else items.map { it.copy(isRead = true) }
                    app.updateUnreadNotifications(0)
                    app.message("Semua notifikasi ditandai dibaca")
                }
                .onFailure { app.failure(it, "Gagal menandai semua notifikasi.") }
            markingAll = false
        }
    }

    fun onItemClick(item: AppNotification) {
        val currentToken = token
        if (!item.isRead && currentToken != null) {
            items = if (unreadOnly) {
                items.filterNot { it.id == item.id }
            } else {
                items.map { if (it.id == item.id) it.copy(isRead = true) else it }
            }
            app.decrementUnreadNotifications()
            app.markNotificationRead(item.id)
        }
        val targetPath = DeepLinkMapper.notificationPath(item.type, item.deepLinkPath, item.refType, item.refId)
        app.handleExternalLink(targetPath) { url -> runCatching { uriHandler.openUri(url) } }
    }

    PpScreen {
        Column(Modifier.fillMaxSize()) {
            PpTopBar(
                title = "Notifikasi",
                onBack = app.nav::back,
                actions = {
                    if (token != null && app.unreadNotifications > 0) {
                        PpIconButton(
                            icon = Lucide.ListChecks,
                            contentDescription = "Tandai semua dibaca",
                            onClick = ::onMarkAllRead,
                        )
                    }
                },
            )

            if (token == null) {
                PpEmptyState(
                    icon = Lucide.Bell,
                    title = "Masuk untuk melihat notifikasi",
                    subtitle = "Notifikasi sertifikat, jadwal sesi, nilai tugas, dan lamaran kamu tampil di sini setelah masuk.",
                    actionLabel = "Masuk",
                    onAction = { app.requireToken() },
                )
                return@PpScreen
            }

            Row(
                Modifier.fillMaxWidth().padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PpChipRow(Modifier.weight(1f)) {
                    PpChip("Semua", !unreadOnly, { unreadOnly = false })
                    val unreadLabel = if (app.unreadNotifications > 0) "Belum dibaca (${app.unreadNotifications})" else "Belum dibaca"
                    PpChip(unreadLabel, unreadOnly, { unreadOnly = true })
                }
            }

            if (app.unreadNotifications > 0 && !initialLoading && errorMessage == null) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "${app.unreadNotifications} belum dibaca",
                        style = Pp.type.xs,
                        color = Pp.colors.text2,
                    )
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .pressable(::onMarkAllRead, enabled = !markingAll, role = Role.Button, label = "Tandai semua dibaca")
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Lucide.Check, null, tint = Pp.colors.primary, modifier = Modifier.size(14.dp))
                        Text(
                            if (markingAll) "Menandai..." else "Tandai semua dibaca",
                            style = Pp.type.xsStrong,
                            color = Pp.colors.primary,
                        )
                    }
                }
            }

            PullToRefreshBox(
                isRefreshing = refreshing,
                onRefresh = { scope.launch { fetchPage(targetPage = 1, append = false, isRefresh = true) } },
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                when {
                    initialLoading -> {
                        LazyColumn(
                            Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(5) {
                                PpSkeleton(Modifier.fillMaxWidth().height(84.dp), shape = PpShapes.cardSmall)
                            }
                        }
                    }

                    errorMessage != null -> {
                        PpEmptyState(
                            icon = Lucide.CircleAlert,
                            title = "Gagal memuat notifikasi",
                            subtitle = errorMessage,
                            actionLabel = "Coba Lagi",
                            onAction = { scope.launch { fetchPage(targetPage = 1, append = false) } },
                        )
                    }

                    items.isEmpty() -> {
                        PpEmptyState(
                            icon = Lucide.Inbox,
                            title = if (unreadOnly) "Semua notifikasi sudah dibaca" else "Belum ada notifikasi",
                            subtitle = if (unreadOnly) {
                                "Tidak ada notifikasi baru yang belum kamu baca."
                            } else {
                                "Kabar soal sertifikat, jadwal sesi, nilai tugas, dan lamaran kamu akan muncul di sini."
                            },
                        )
                    }

                    else -> {
                        val nowMillis = remember(items, refreshing) { currentEpochMillis() }
                        LazyColumn(
                            Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            itemsIndexed(items, key = { _, item -> item.id }) { index, item ->
                                NotificationCard(
                                    item = item,
                                    nowMillis = nowMillis,
                                    modifier = Modifier.staggerIn(index.coerceAtMost(8)),
                                    onClick = { onItemClick(item) },
                                )
                            }
                            if (page < totalPage) {
                                item(key = "load-more") {
                                    PpButton(
                                        text = "Muat lebih banyak",
                                        onClick = {
                                            if (!loadingMore) {
                                                scope.launch { fetchPage(targetPage = page + 1, append = true) }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                        variant = PpButtonVariant.Secondary,
                                        loading = loadingMore,
                                    )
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
private fun NotificationCard(
    item: AppNotification,
    nowMillis: Long,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val c = Pp.colors
    val (icon, tone) = notificationVisual(item.type)
    val (badgeBg, badgeFg) = toneColors(tone)
    val cardBg = if (item.isRead) c.surface else c.primarySoft.copy(alpha = if (c.isDark) 0.25f else 0.55f)
    val borderColor = if (item.isRead) c.border else c.primary.copy(alpha = 0.28f)

    Row(
        modifier
            .fillMaxWidth()
            .clip(PpShapes.cardSmall)
            .background(cardBg)
            .border(1.dp, borderColor, PpShapes.cardSmall)
            .pressable(onClick, role = Role.Button, label = item.title)
            .padding(14.dp)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(badgeBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = badgeFg, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    item.title,
                    style = if (item.isRead) Pp.type.body else Pp.type.bodyStrong,
                    color = c.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (!item.isRead) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(c.primary))
                }
            }
            if (item.body.isNotBlank()) {
                Text(
                    item.body,
                    style = Pp.type.sm,
                    color = c.text2,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val timeText = formatRelative(item.createdAt, nowMillis)
            if (timeText.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(timeText, style = Pp.type.xs, color = c.text3)
            }
        }
    }
}

private fun notificationVisual(type: String): Pair<ImageVector, BadgeTone> = when (type) {
    "certificate_issued" -> Lucide.Award to BadgeTone.Green
    "order_paid" -> Lucide.BookOpen to BadgeTone.Blue
    "meeting_created", "meeting_updated", "meeting_cancelled" -> Lucide.CalendarClock to BadgeTone.Blue
    "meeting_reminder", "meeting_mentor_reminder" -> Lucide.Video to BadgeTone.Blue
    "submission_graded" -> Lucide.ClipboardList to BadgeTone.Green
    "class_announcement" -> Lucide.Megaphone to BadgeTone.Blue
    "class_tutor_assigned" -> Lucide.UserCheck to BadgeTone.Purple
    "application_submitted",
    "interview_scheduled",
    "application_accepted",
    "application_rejected",
    "merchant_new_applicant",
    -> Lucide.Briefcase to BadgeTone.Purple
    "password_changed" -> Lucide.ShieldCheck to BadgeTone.Amber
    else -> Lucide.Bell to BadgeTone.Blue
}
