package com.getmobilestack.kmp.pintar.feature.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Camera
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Mail
import com.composables.icons.lucide.Phone
import com.composables.icons.lucide.UserRound
import com.getmobilestack.kmp.pintar.account.ProfileUpdate
import com.getmobilestack.kmp.pintar.account.avatarFileError
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpAvatar
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.designsystem.PpButtonVariant
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpTextField
import com.getmobilestack.kmp.pintar.designsystem.PpTopBar
import com.getmobilestack.kmp.pintar.text.TextLimits
import io.github.vinceglb.filekit.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.core.PickerType
import io.github.vinceglb.filekit.core.PlatformFile

@Composable
fun ProfileEditScreen() {
    val app = LocalApp.current
    val profile by app.session.profile.collectAsState()
    val current = profile
    if (current == null) {
        PpScreen { Column { PpTopBar("Edit Profil", onBack = app.nav::back); PpEmptyState(Lucide.UserRound, "Profil belum termuat", subtitle = "Pastikan kamu sudah masuk lalu coba lagi.", actionLabel = "Coba Lagi", onAction = { if (app.requireToken() != null) app.session.refreshProfile() }) } }
        return
    }
    var name by rememberSaveable { mutableStateOf(current.name) }
    var phone by rememberSaveable { mutableStateOf(current.phone.orEmpty()) }
    var headline by rememberSaveable { mutableStateOf(current.headline.orEmpty()) }
    var bio by rememberSaveable { mutableStateOf(current.bio.orEmpty()) }
    var avatarFile by remember { mutableStateOf<PlatformFile?>(null) }
    var removeAvatar by remember { mutableStateOf(false) }
    var uploadedAvatar by remember { mutableStateOf<String?>(null) }
    val submit = rememberSubmit()
    val picker = rememberFilePickerLauncher(type = PickerType.File(extensions = listOf("png", "jpg", "jpeg", "webp"))) { selected ->
        if (selected != null) {
            val problem = avatarFileError(selected.name, selected.getSize() ?: 1L)
            if (problem == null) { avatarFile = selected; removeAvatar = false; uploadedAvatar = null }
            submit.error = problem
        }
    }
    val nameError = if (name.isBlank()) "Nama tidak boleh kosong." else null

    FormScreen("Edit Profil", "Simpan Perubahan", busy = submit.busy, primaryEnabled = nameError == null, onPrimary = {
        val token = app.requireToken() ?: return@FormScreen
        submit.launch {
            val selected = avatarFile
            val avatar = when {
                removeAvatar -> null
                selected != null -> uploadedAvatar ?: run {
                    val bytes = selected.readBytes()
                    require(avatarFileError(selected.name, bytes.size.toLong()) == null) { "Gambar tidak valid atau lebih dari 2 MB." }
                    app.graph.avatarUploader.upload(token, selected.name, bytes).also { uploadedAvatar = it }
                }
                else -> current.avatarAssetId
            }
            // ProfileUpdate clears any field sent as null, so every current value is sent back.
            val updated = app.graph.account.updateProfile(
                token,
                ProfileUpdate(name.trim(), phone.trim().ifBlank { null }, headline.trim().ifBlank { null }, bio.trim().ifBlank { null }, avatar),
            )
            app.session.updateProfile(updated)
            app.message("Profil disimpan")
            app.nav.back()
        }
    }) {
        Column(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box {
                PpAvatar(name.ifBlank { current.name }, size = 96.dp, imageUrl = if (removeAvatar || avatarFile != null) null else current.avatarUrl)
                Box(Modifier.align(Alignment.BottomEnd).size(32.dp).clip(CircleShape).background(Pp.colors.primary), contentAlignment = Alignment.Center) {
                    Icon(Lucide.Camera, null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
            avatarFile?.let { Text("Foto baru: ${it.name}", style = Pp.type.sm, color = Pp.colors.success) }
            if (removeAvatar) Text("Foto akan dihapus saat disimpan.", style = Pp.type.sm, color = Pp.colors.text2)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PpButton("Ganti Foto", { picker.launch() }, variant = PpButtonVariant.Soft, icon = Lucide.Camera, small = true, enabled = !submit.busy)
                if (current.avatarAssetId != null || avatarFile != null) {
                    PpButton("Hapus Foto", { avatarFile = null; uploadedAvatar = null; removeAvatar = true }, variant = PpButtonVariant.Ghost, small = true, enabled = !submit.busy)
                }
            }
            Text("PNG, JPG atau WEBP, maksimal 2 MB.", style = Pp.type.xs, color = Pp.colors.text2)
        }
        StatusBanner(submit.error)
        PpTextField(name, { name = it.take(120) }, label = "Nama Lengkap", leadingIcon = Lucide.UserRound, error = nameError, enabled = !submit.busy)
        PpTextField(current.email, {}, label = "Email", leadingIcon = Lucide.Mail, enabled = false, hint = "Email akun tidak bisa diubah.", trailing = { Icon(Lucide.Lock, null, tint = Pp.colors.text3, modifier = Modifier.size(16.dp)) })
        PpTextField(phone, { phone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(32) }, label = "Nomor Telepon", placeholder = "08xx", leadingIcon = Lucide.Phone, keyboardType = KeyboardType.Phone, enabled = !submit.busy)
        PpTextField(headline, { headline = it.take(160) }, label = "Headline", placeholder = "Contoh: Mahasiswa Teknik Sipil", enabled = !submit.busy)
        PpTextField(bio, { bio = it.take(TextLimits.PROFILE_TEXT) }, label = "Bio", placeholder = "Ceritakan sedikit tentang kamu", singleLine = false, minLines = 4, enabled = !submit.busy, hint = "${bio.length}/${TextLimits.PROFILE_TEXT}")
    }
}
