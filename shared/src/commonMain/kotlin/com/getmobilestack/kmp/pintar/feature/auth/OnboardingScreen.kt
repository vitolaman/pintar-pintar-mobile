package com.getmobilestack.kmp.pintar.feature.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.PenLine
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.X
import com.getmobilestack.kmp.pintar.account.onboardingPayload
import com.getmobilestack.kmp.pintar.app.PortalRoute
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.userMessage
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.designsystem.PpButtonVariant
import com.getmobilestack.kmp.pintar.designsystem.PpChip
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpShapes
import com.getmobilestack.kmp.pintar.designsystem.PpStickyBar
import com.getmobilestack.kmp.pintar.designsystem.PpText
import com.getmobilestack.kmp.pintar.designsystem.PpTextField
import com.getmobilestack.kmp.pintar.designsystem.PpTopBar
import com.getmobilestack.kmp.pintar.designsystem.clearStickyBarWhileTyping
import com.getmobilestack.kmp.pintar.designsystem.ppShadow
import com.getmobilestack.kmp.pintar.designsystem.pressable
import com.getmobilestack.kmp.pintar.designsystem.rememberListScrolled
import com.getmobilestack.kmp.pintar.designsystem.staggerIn
import com.getmobilestack.kmp.pintar.designsystem.toneColors
import com.getmobilestack.kmp.resources.Res
import com.getmobilestack.kmp.resources.role_brand_business
import com.getmobilestack.kmp.resources.role_content_creator
import com.getmobilestack.kmp.resources.role_homemaker
import com.getmobilestack.kmp.resources.role_professional
import com.getmobilestack.kmp.resources.role_student
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

private data class RoleOption(val value: String, val title: String, val text: String, val image: DrawableResource?)

/** Roles and copy as in the web onboarding modal; values follow `onboardingRoles`. */
private val roleOptions = listOf(
    RoleOption("mahasiswa", "Mahasiswa", "Bangun portofolio, kembangkan skill, dapatkan penghasilan dari karya.", Res.drawable.role_student),
    RoleOption("content_creator", "Content Creator", "Optimasi workflow dan kembangkan audiens.", Res.drawable.role_content_creator),
    RoleOption("professional", "Professional", "Monetisasi keahlian, karya, dan file yang kamu miliki.", Res.drawable.role_professional),
    RoleOption("ibu_rumah_tangga", "Ibu Rumah Tangga", "Kelola waktu, hasilkan produk digital dari rumah.", Res.drawable.role_homemaker),
    RoleOption("brand_bisnis", "Brand & Bisnis", "Perluas jangkauan dan temukan audiens baru.", Res.drawable.role_brand_business),
    RoleOption("custom", "Lainnya", "Tulis peranmu sendiri, misalnya Konsultan Teknik.", null),
)

private val skillSuggestions = listOf(
    "Fotografi", "Developer", "Desain Grafis", "Arsitektur", "Videografi", "Desain UI/UX", "Penulisan & Konten",
    "Pemasaran Digital", "Bisnis & Kewirausahaan", "Analisis Data", "Teknik & Rekayasa", "Manajemen Proyek",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen() {
    val app = LocalApp.current
    val profile by app.session.profile.collectAsState()
    val scope = rememberCoroutineScope()
    val current = profile?.onboarding
    var role by remember(current) { mutableStateOf(current?.role) }
    var customRole by remember(current) { mutableStateOf(current?.customRole.orEmpty()) }
    var skills by remember(current) { mutableStateOf(current?.skills.orEmpty()) }
    var newSkill by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun toggle(skill: String) {
        error = null
        skills = if (skills.any { it.equals(skill, true) }) skills.filterNot { it.equals(skill, true) }
        else if (skills.size >= 20) { error = "Maksimal 20 keahlian."; skills } else skills + skill
    }
    fun finish() {
        val token = app.requireToken() ?: return
        val payload = runCatching { onboardingPayload(role, customRole, skills) }.getOrElse { error = it.message; return }
        busy = true; error = null
        scope.launch {
            runCatching { app.graph.account.updateOnboarding(token, payload) }
                .onSuccess { app.session.refreshProfile(); app.message("Profil kamu tersimpan"); app.nav.resetTo(PortalRoute) }
                .onFailure { error = userMessage(it) }
            busy = false
        }
    }

    val listState = rememberLazyListState()
    PpScreen(statusBarScrim = rememberListScrolled(listState)) {
        LazyColumn(Modifier.clearStickyBarWhileTyping(), state = listState, contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 130.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                PpTopBar(actions = { PpButton("Lewati", { app.nav.resetTo(PortalRoute) }, variant = PpButtonVariant.Ghost, small = true) })
                Column(Modifier.padding(bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PpText("Kamu siapa?", Pp.type.h1, heading = true)
                    Text("Pilih peran yang paling sesuai agar pengalaman belajarmu di Pintar Pintar makin relevan.", style = Pp.type.sm, color = Pp.colors.text2)
                }
            }
            roleOptions.forEachIndexed { index, option ->
                item(key = "role-${option.value}") {
                    RoleCard(option, role == option.value, Modifier.staggerIn(index)) { role = option.value; error = null }
                }
            }
            item(key = "custom") {
                AnimatedVisibility(role == "custom", enter = expandVertically() + fadeIn()) {
                    PpTextField(customRole, { customRole = it.take(60) }, label = "Peran kamu", placeholder = "Contoh: Konsultan Teknik, Freelance Engineer", leadingIcon = Lucide.PenLine)
                }
            }
            item(key = "skills") {
                Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PpText("Keahlian kamu", Pp.type.h3, heading = true)
                    Text("Pilih atau tambahkan, maksimal 20.", style = Pp.type.sm, color = Pp.colors.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        skillSuggestions.forEach { s -> PpChip(s, skills.any { it.equals(s, true) }, { toggle(s) }) }
                        skills.filterNot { s -> skillSuggestions.any { it.equals(s, true) } }.forEach { s -> PpChip(s, true, { toggle(s) }, icon = Lucide.X) }
                    }
                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        fun add() { val s = newSkill.trim(); if (s.isNotEmpty() && skills.none { it.equals(s, true) }) toggle(s); newSkill = "" }
                        PpTextField(
                            newSkill, { newSkill = it.take(50) }, Modifier.weight(1f), placeholder = "Tambah keahlian lain",
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { add() }),
                        )
                        PpButton(null, { add() }, icon = Lucide.Plus, variant = PpButtonVariant.Soft, contentDescription = "Tambah keahlian", enabled = newSkill.isNotBlank())
                    }
                }
            }
            error?.let { message -> item(key = "error") { Text(message, style = Pp.type.sm, color = Pp.colors.danger) } }
        }
        PpStickyBar {
            PpButton("Simpan & Lanjutkan", ::finish, Modifier.weight(1f), loading = busy, enabled = role != null)
        }
    }
}

@Composable
private fun RoleCard(option: RoleOption, selected: Boolean, modifier: Modifier, onSelect: () -> Unit) {
    val c = Pp.colors
    val border by animateColorAsState(if (selected) c.primary else Color.Transparent, label = "roleBorder")
    Row(
        modifier
            .fillMaxWidth()
            .ppShadow(PpShapes.card, c)
            .clip(PpShapes.card)
            .background(c.surface)
            .border(2.dp, border, PpShapes.card)
            .pressable(onSelect, role = Role.RadioButton, label = option.title)
            .semantics { this.selected = selected }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (option.image != null) {
            Image(painterResource(option.image), null, Modifier.size(72.dp).clip(RoundedCornerShape(18.dp)), contentScale = ContentScale.Crop)
        } else {
            val (bg, fg) = toneColors(com.getmobilestack.kmp.pintar.designsystem.BadgeTone.Blue)
            Box(Modifier.size(72.dp).clip(RoundedCornerShape(18.dp)).background(bg), contentAlignment = Alignment.Center) { Icon(Lucide.PenLine, null, tint = fg, modifier = Modifier.size(28.dp)) }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(option.title, style = Pp.type.bodyStrong, color = c.text)
            Text(option.text, style = Pp.type.sm, color = c.text2, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Box(
            Modifier.size(26.dp).clip(CircleShape).background(if (selected) c.primary else Color.Transparent).border(2.dp, if (selected) c.primary else c.border, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            val checkScale by androidx.compose.animation.core.animateFloatAsState(if (selected) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium), label = "check")
            Icon(Lucide.Check, null, tint = Color.White, modifier = Modifier.size(16.dp).graphicsLayer { scaleX = checkScale; scaleY = checkScale })
        }
    }
}
