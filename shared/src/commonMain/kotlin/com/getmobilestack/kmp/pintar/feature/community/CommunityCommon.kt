package com.getmobilestack.kmp.pintar.feature.community

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Heart
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.MessageCircle
import com.composables.icons.lucide.Package
import com.composables.icons.lucide.Paperclip
import com.composables.icons.lucide.Users
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.community.CommunityGroup
import com.getmobilestack.kmp.pintar.community.CommunityThread
import com.getmobilestack.kmp.pintar.designsystem.BadgeTone
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpAvatar
import com.getmobilestack.kmp.pintar.designsystem.PpBadge
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.designsystem.PpButtonVariant
import com.getmobilestack.kmp.pintar.designsystem.PpCard
import com.getmobilestack.kmp.pintar.designsystem.PpRemoteImage
import com.getmobilestack.kmp.pintar.designsystem.PpShapes
import com.getmobilestack.kmp.pintar.designsystem.formatRelative
import com.getmobilestack.kmp.pintar.app.currentEpochMillis
import com.getmobilestack.kmp.pintar.designsystem.ppShadow
import com.getmobilestack.kmp.pintar.designsystem.pressable
import com.getmobilestack.kmp.pintar.designsystem.toneColors
import com.getmobilestack.kmp.pintar.learning.safeLearningUrl
import kotlinx.coroutines.launch

internal fun accessLabel(access: String) = if (access == "public") "Publik" else "Persetujuan"

/** Label of the membership action for the signed-in user. */
internal fun membershipAction(group: CommunityGroup): String = when (group.membership) {
    "owner" -> "Pemilik"
    "member" -> "Tergabung"
    "pending" -> "Menunggu"
    else -> if (group.access == "public") "Gabung" else "Minta Bergabung"
}

/** Group card of design B: blue banner, floating icon tile, name, description, members and access. */
@Composable
internal fun GroupCard(group: CommunityGroup, modifier: Modifier = Modifier, onModerate: (() -> Unit)? = null, onOpen: () -> Unit) {
    val c = Pp.colors
    Column(modifier.fillMaxWidth().ppShadow(PpShapes.card, c).clip(PpShapes.card).background(c.surface).pressable(onOpen, label = "Buka grup ${group.name}")) {
        Box(Modifier.fillMaxWidth().height(76.dp).background(c.hero)) {
            group.imageUrl?.let { PpRemoteImage(it, null, Modifier.fillMaxSize()) }
        }
        Box(Modifier.padding(start = 16.dp).offset(y = (-28).dp).size(56.dp).ppShadow(RoundedCornerShape(18.dp), c, 10.dp).clip(RoundedCornerShape(18.dp)).background(c.surface), contentAlignment = Alignment.Center) {
            Icon(Lucide.Users, null, tint = c.primary, modifier = Modifier.size(24.dp))
        }
        Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp).offset(y = (-16).dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(group.name, style = Pp.type.title, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                onModerate?.let { ModerationMenuButton(it, contentDescription = "Opsi grup ${group.name}") }
            }
            group.description?.takeIf { it.isNotBlank() }?.let { Text(it, style = Pp.type.sm, color = c.text2, maxLines = 2, overflow = TextOverflow.Ellipsis) }
            Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${group.memberCount} anggota", style = Pp.type.sm, color = c.text2)
                PpBadge(accessLabel(group.access), if (group.access == "public") BadgeTone.Green else BadgeTone.Amber)
                Box(Modifier.weight(1f))
                PpBadge(membershipAction(group), if (group.membership in setOf("member", "owner")) BadgeTone.Blue else BadgeTone.Neutral)
            }
        }
    }
}

/** A post in a group feed or thread page. Likes update optimistically. */
@Composable
internal fun ThreadCard(
    thread: CommunityThread,
    modifier: Modifier = Modifier,
    showGroup: Boolean = false,
    expanded: Boolean = false,
    onOpen: (() -> Unit)? = null,
    onDeleted: (() -> Unit)? = null,
    onModerate: (() -> Unit)? = null,
) {
    val app = LocalApp.current
    val uri = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val c = Pp.colors
    var liked by remember(thread.id, thread.liked) { mutableStateOf(thread.liked) }
    var likes by remember(thread.id, thread.likes) { mutableStateOf(thread.likes) }
    var deleting by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val mine = app.session.session.value?.user?.id == thread.author.id
    PpCard(modifier.fillMaxWidth(), onClick = onOpen, onClickLabel = "Buka diskusi", padding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PpAvatar(thread.author.name, size = 40.dp, imageUrl = thread.author.avatarUrl)
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(thread.author.name, style = Pp.type.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        thread.author.badge?.takeIf { it != "Siswa" }?.let { PpBadge(it, if (it == "Merchant") BadgeTone.Blue else BadgeTone.Purple) }
                    }
                    Text(
                        (if (showGroup) thread.group?.name?.let { "$it · " } ?: "" else "") + formatRelative(thread.createdAt, remember { currentEpochMillis() }),
                        style = Pp.type.xs, color = c.text2, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!mine && onModerate != null) {
                    ModerationMenuButton(onModerate, contentDescription = "Opsi diskusi ${thread.author.name}")
                }
            }
            if (thread.content.isNotBlank()) Text(thread.content, style = Pp.type.body, color = c.text, maxLines = if (expanded) Int.MAX_VALUE else 6, overflow = TextOverflow.Ellipsis)
            thread.item?.let { item ->
                Row(
                    Modifier.fillMaxWidth().clip(PpShapes.input).background(c.surface2).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val (bg, fg) = toneColors(BadgeTone.Blue)
                    Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(bg), contentAlignment = Alignment.Center) { Icon(Lucide.Package, null, tint = fg, modifier = Modifier.size(18.dp)) }
                    Text(item.title, style = Pp.type.smStrong, color = c.text, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            thread.attachment?.let { file ->
                Row(
                    Modifier.fillMaxWidth().clip(PpShapes.input).background(c.surface2)
                        .pressable({ safeLearningUrl(file.downloadUrl)?.let(uri::openUri) ?: app.alert("Lampiran tidak tersedia.") }, label = "Buka lampiran ${file.name}").padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Lucide.Paperclip, null, tint = c.primary, modifier = Modifier.size(18.dp))
                    Text(file.name, style = Pp.type.smStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    Modifier.clip(RoundedCornerShape(10.dp)).pressable({
                        val token = app.requireToken() ?: return@pressable
                        val target = !liked
                        liked = target; likes += if (target) 1 else -1
                        scope.launch {
                            runCatching { app.graph.community.like(token, thread.id, target) }
                                .onFailure { liked = !target; likes += if (target) -1 else 1; app.failure(it) }
                        }
                    }, label = if (liked) "Batal suka" else "Suka").padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Lucide.Heart, null, tint = if (liked) Color(0xFFFF4D6D) else c.text2, modifier = Modifier.size(19.dp))
                    Text("$likes", style = Pp.type.smStrong, color = c.text2)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Lucide.MessageCircle, null, tint = c.text2, modifier = Modifier.size(19.dp))
                    Text("${thread.replyCount} balasan", style = Pp.type.smStrong, color = c.text2)
                }
                Box(Modifier.weight(1f))
                if (mine && onDeleted != null) {
                    PpButton(if (confirmDelete) "Ya, hapus" else "Hapus", {
                        if (!confirmDelete) { confirmDelete = true; return@PpButton }
                        val token = app.session.token ?: return@PpButton
                        deleting = true
                        scope.launch {
                            runCatching { app.graph.community.deleteThread(token, thread.id) }
                                .onSuccess { app.message("Diskusi dihapus"); onDeleted() }
                                .onFailure { app.failure(it) }
                            deleting = false
                        }
                    }, variant = if (confirmDelete) PpButtonVariant.Danger else PpButtonVariant.Ghost, small = true, loading = deleting)
                }
            }
        }
    }
}
