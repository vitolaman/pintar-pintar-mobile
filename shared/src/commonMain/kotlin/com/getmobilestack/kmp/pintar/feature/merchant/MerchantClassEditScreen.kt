package com.getmobilestack.kmp.pintar.feature.merchant

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Tag
import com.getmobilestack.kmp.pintar.app.Load
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.MerchantClassEditRoute
import com.getmobilestack.kmp.pintar.app.MerchantClassRoute
import com.getmobilestack.kmp.pintar.app.rememberLoad
import com.getmobilestack.kmp.pintar.dashboard.ClassDraft
import com.getmobilestack.kmp.pintar.dashboard.SkillCategories
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.designsystem.PpCard
import com.getmobilestack.kmp.pintar.designsystem.PpChip
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpSkeleton
import com.getmobilestack.kmp.pintar.designsystem.PpStickyBar
import com.getmobilestack.kmp.pintar.designsystem.PpTabs
import com.getmobilestack.kmp.pintar.designsystem.PpText
import com.getmobilestack.kmp.pintar.designsystem.PpTextField
import com.getmobilestack.kmp.pintar.designsystem.PpTopBar
import com.getmobilestack.kmp.pintar.designsystem.clearStickyBarWhileTyping
import com.getmobilestack.kmp.pintar.designsystem.formatRupiah
import com.getmobilestack.kmp.pintar.text.TextLimits
import kotlinx.coroutines.launch

private val classTypes = listOf("kelas" to "Kelas Video", "bootcamp" to "Live Bootcamp")
private val classStatuses = listOf("draft" to "Draft", "published" to "Terbit", "archived" to "Arsip")

/** Create (blank id) or edit a class: the fields the backend accepts from the mobile draft. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MerchantClassEditScreen(route: MerchantClassEditRoute) {
    val app = LocalApp.current
    val repos = rememberMerchantRepos()
    val scope = rememberCoroutineScope()
    val creating = route.id.isBlank()
    val existing = rememberLoad(route.id) { if (creating) null else repos.catalog.classDetail(app.session.token ?: error("signed out"), route.id) }

    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf("kelas") }
    var status by rememberSaveable { mutableStateOf("draft") }
    var skill by rememberSaveable { mutableStateOf<String?>(null) }
    var price by rememberSaveable { mutableStateOf("") }
    var discount by rememberSaveable { mutableStateOf("") }
    var filled by rememberSaveable { mutableStateOf(creating) }
    var attempted by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    LaunchedEffect(existing.state) {
        val cls = (existing.state as? Load.Ready)?.value ?: return@LaunchedEffect
        if (filled) return@LaunchedEffect
        title = cls.title
        description = cls.description.orEmpty()
        type = cls.type
        status = cls.status
        skill = cls.skillCategory
        price = cls.originalPrice?.toLong()?.takeIf { it > 0 }?.toString().orEmpty()
        discount = cls.discountPrice?.toLong()?.takeIf { it > 0 }?.toString().orEmpty()
        filled = true
    }

    val original = price.toLongOrNull() ?: 0L
    val discountValue = discount.toLongOrNull()
    val titleError = when { title.isBlank() -> "Judul wajib diisi."; title.length > 255 -> "Maksimal 255 karakter."; else -> null }
    val skillError = if (creating && skill == null) "Pilih kategori skill." else null
    val discountError = if (discountValue != null && discountValue > original) "Harga diskon tidak boleh melebihi harga normal." else null
    val valid = titleError == null && skillError == null && discountError == null && description.length <= TextLimits.LONG_CONTENT

    PpScreen {
        Column {
            PpTopBar(if (creating) "Buat Kelas" else "Ubah Kelas", onBack = app.nav::back)
            if (!creating && existing.state is Load.Failed) {
                PpEmptyState(Lucide.Tag, "Kelas tidak dapat dimuat", subtitle = (existing.state as Load.Failed).message, actionLabel = "Coba Lagi", onAction = existing.retry)
                return@Column
            }
            if (!filled) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { repeat(4) { PpSkeleton(Modifier.fillMaxWidth().height(64.dp), RoundedCornerShape(14.dp)) } }
                return@Column
            }
            Column(
                Modifier.clearStickyBarWhileTyping().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                PpTextField(title, { title = it.take(255) }, label = "Judul kelas", placeholder = "Contoh: AutoCAD 2D untuk Pemula", error = if (attempted) titleError else null)
                PpTextField(description, { description = it.take(TextLimits.LONG_CONTENT) }, label = "Deskripsi", placeholder = "Apa yang dipelajari dan untuk siapa kelas ini", singleLine = false, minLines = 4)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tipe kelas", style = Pp.type.smStrong, color = Pp.colors.text)
                    PpTabs(classTypes.map { it.second }, classTypes.indexOfFirst { it.first == type }.coerceAtLeast(0), { type = classTypes[it].first })
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Kategori skill" + if (creating) " *" else "", style = Pp.type.smStrong, color = Pp.colors.text)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SkillCategories.forEach { option -> PpChip(option, skill == option, { skill = option }) }
                    }
                    if (attempted && skillError != null) Text(skillError, style = Pp.type.xs, color = Pp.colors.danger)
                }
                PpCard(Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        PpText("Harga", Pp.type.h3, heading = true)
                        PpTextField(price, { price = it.filter(Char::isDigit).take(10) }, label = "Harga normal (Rp)", placeholder = "0 untuk gratis", keyboardType = KeyboardType.Number, hint = if (original > 0) formatRupiah(original.toDouble()) else "Gratis")
                        PpTextField(discount, { discount = it.filter(Char::isDigit).take(10) }, label = "Harga diskon (opsional)", placeholder = "Kosongkan jika tanpa diskon", keyboardType = KeyboardType.Number, error = discountError, hint = discountValue?.let { formatRupiah(it.toDouble()) })
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Status", style = Pp.type.smStrong, color = Pp.colors.text)
                    PpTabs(classStatuses.map { it.second }, classStatuses.indexOfFirst { it.first == status }.coerceAtLeast(0), { status = classStatuses[it].first })
                    Text("Arsip berarti tidak tampil di daftar, tetapi tetap bisa dibuka lewat link.", style = Pp.type.xs, color = Pp.colors.text2)
                }
                Text("Cover, jadwal, dan pengaturan lanjutan dapat diubah di website.", style = Pp.type.xs, color = Pp.colors.text2)
            }
        }
        if (filled) {
            PpStickyBar {
                PpButton(
                    if (creating) "Buat Kelas" else "Simpan Perubahan",
                    onClick = {
                        attempted = true
                        if (!valid) return@PpButton
                        val token = app.requireToken() ?: return@PpButton
                        val draft = ClassDraft(
                            title = title.trim(),
                            description = description.trim().ifBlank { null },
                            type = type,
                            status = status,
                            originalPrice = original.toDouble(),
                            discountPrice = discountValue?.takeIf { it > 0 }?.toDouble(),
                            skillCategory = skill,
                        )
                        saving = true
                        scope.launch {
                            runCatching {
                                if (creating) app.graph.merchantManagement.createClass(token, draft) else app.graph.merchantManagement.updateClass(token, route.id, draft)
                            }.onSuccess { saved ->
                                app.message(if (creating) "Kelas dibuat" else "Perubahan disimpan")
                                if (creating) app.nav.replace(MerchantClassRoute(saved.id)) else app.nav.back()
                            }.onFailure { app.failure(it) }
                            saving = false
                        }
                    },
                    modifier = Modifier.weight(1f),
                    loading = saving,
                )
            }
        }
    }
}
