package com.getmobilestack.kmp.pintar.feature.account

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.ChevronUp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.MessageSquare
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.Send
import com.getmobilestack.kmp.pintar.app.LoadContent
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.LoginRoute
import com.getmobilestack.kmp.pintar.app.rememberLoad
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.designsystem.PpCard
import com.getmobilestack.kmp.pintar.designsystem.PpChip
import com.getmobilestack.kmp.pintar.designsystem.PpChipRow
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState
import com.getmobilestack.kmp.pintar.designsystem.PpHero
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpSearchBar
import com.getmobilestack.kmp.pintar.designsystem.PpSheet
import com.getmobilestack.kmp.pintar.designsystem.PpSkeleton
import com.getmobilestack.kmp.pintar.designsystem.PpText
import com.getmobilestack.kmp.pintar.designsystem.PpTextField
import com.getmobilestack.kmp.pintar.designsystem.pressable
import com.getmobilestack.kmp.pintar.designsystem.staggerIn
import com.getmobilestack.kmp.pintar.help.FaqCategory

@Composable
fun HelpScreen() {
    val app = LocalApp.current
    val faqs = rememberLoad { app.graph.help.faqs() }
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableIntStateOf(-1) }
    var feedback by remember { mutableStateOf(false) }

    PpScreen(lightStatusIcons = true) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
            item(key = "hero") {
                PpHero {
                    HeroBar("Pusat Bantuan", onBack = app.nav::back)
                    Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        PpText("Ada yang bisa kami bantu?", Pp.type.h1, Color.White, heading = true)
                        Text("Cari jawaban dari pertanyaan yang sering diajukan.", style = Pp.type.sm, color = Color.White.copy(alpha = 0.85f))
                        PpSearchBar("Cari pertanyaan…", value = query, onValueChange = { query = it.take(80) })
                    }
                }
            }
            item(key = "faqs") {
                LoadContent(faqs, loading = {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { repeat(5) { PpSkeleton(Modifier.fillMaxWidth().height(58.dp)) } }
                }) { categories ->
                    FaqList(categories, query, category, { category = it })
                }
            }
            item(key = "contact") {
                PpCard(Modifier.padding(16.dp).fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Lucide.MessageSquare, null, tint = Pp.colors.primary, modifier = Modifier.size(22.dp))
                            PpText("Belum menemukan jawaban?", Pp.type.h3, heading = true)
                        }
                        Text("Kirim kritik, saran, atau pujian ke tim Pintar Pintar.", style = Pp.type.sm, color = Pp.colors.text2)
                        PpButton("Kirim Masukan", { if (app.session.isSignedIn) feedback = true else app.nav.open(LoginRoute) }, Modifier.fillMaxWidth(), icon = Lucide.Send)
                    }
                }
            }
        }
    }
    if (feedback) FeedbackSheet { feedback = false }
}

@Composable
private fun FaqList(categories: List<FaqCategory>, query: String, selected: Int, onSelect: (Int) -> Unit) {
    val terms = query.trim().lowercase()
    val visible = categories.mapIndexedNotNull { index, cat ->
        if (selected >= 0 && selected != index) return@mapIndexedNotNull null
        val faqs = cat.faqs.filter { terms.isEmpty() || it.question.lowercase().contains(terms) || it.answer.lowercase().contains(terms) }
        if (faqs.isEmpty()) null else cat.copy(faqs = faqs)
    }
    Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (categories.size > 1) {
            PpChipRow {
                PpChip("Semua", selected < 0, { onSelect(-1) })
                categories.forEachIndexed { i, cat -> PpChip(cat.name, selected == i, { onSelect(i) }) }
            }
        }
        if (visible.isEmpty()) {
            PpEmptyState(Lucide.Search, "Tidak ada hasil", subtitle = if (terms.isEmpty()) "Belum ada pertanyaan umum." else "Coba kata kunci lain.")
        }
        visible.forEachIndexed { ci, cat ->
            Column(Modifier.padding(horizontal = 16.dp).staggerIn(ci), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GroupLabel(cat.name)
                cat.faqs.forEach { faq -> FaqItem(faq.question, faq.answer) }
            }
        }
    }
}

@Composable
private fun FaqItem(question: String, answer: String) {
    var open by rememberSaveable(question) { mutableStateOf(false) }
    PpCard(Modifier.fillMaxWidth().animateContentSize(), padding = PaddingValues(0.dp)) {
        Column {
            Row(
                Modifier.fillMaxWidth().pressable({ open = !open }, label = if (open) "Tutup jawaban" else "Buka jawaban").padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(question, style = Pp.type.bodyStrong, color = Pp.colors.text, modifier = Modifier.weight(1f))
                Icon(if (open) Lucide.ChevronUp else Lucide.ChevronDown, null, tint = Pp.colors.text3)
            }
            if (open) Text(answer, style = Pp.type.sm, color = Pp.colors.text2, modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp))
        }
    }
}

@Composable
private fun FeedbackSheet(onDismiss: () -> Unit) {
    val app = LocalApp.current
    var type by remember { mutableStateOf("saran") }
    var message by remember { mutableStateOf("") }
    val submit = rememberSubmit()
    PpSheet(onDismiss = onDismiss, title = "Kirim Masukan") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("kritik" to "Kritik", "saran" to "Saran", "pujian" to "Pujian").forEach { (value, label) -> PpChip(label, type == value, { type = value }) }
        }
        StatusBanner(submit.error)
        PpTextField(message, { message = it.take(2000) }, label = "Pesan", placeholder = "Tulis masukan kamu", singleLine = false, minLines = 4, hint = "${message.length}/2000", enabled = !submit.busy)
        PpButton("Kirim", {
            val token = app.requireToken() ?: return@PpButton
            submit.launch {
                app.graph.help.sendFeedback(token, type, message.trim())
                app.message("Terima kasih, masukan kamu terkirim")
                onDismiss()
            }
        }, Modifier.fillMaxWidth(), icon = Lucide.Send, enabled = message.isNotBlank(), loading = submit.busy)
    }
}
