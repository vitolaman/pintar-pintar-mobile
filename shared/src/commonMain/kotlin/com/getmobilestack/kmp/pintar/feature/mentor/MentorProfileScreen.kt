package com.getmobilestack.kmp.pintar.feature.mentor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Link
import com.composables.icons.lucide.Linkedin
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Phone
import com.getmobilestack.kmp.pintar.app.LoadContent
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.rememberLoad
import com.getmobilestack.kmp.pintar.dashboard.MentorProfile
import com.getmobilestack.kmp.pintar.dashboard.MentorProfileUpdate
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpSkeleton
import com.getmobilestack.kmp.pintar.designsystem.PpTextField
import com.getmobilestack.kmp.pintar.designsystem.PpTopBar
import com.getmobilestack.kmp.pintar.feature.account.FormScreen
import com.getmobilestack.kmp.pintar.feature.account.GroupLabel
import com.getmobilestack.kmp.pintar.feature.account.StatusBanner
import com.getmobilestack.kmp.pintar.feature.account.rememberSubmit
import com.getmobilestack.kmp.pintar.learning.safeLearningUrl
import com.getmobilestack.kmp.pintar.text.TextLimits

@Composable
fun MentorProfileScreen() {
    val app = LocalApp.current
    val loaded = rememberLoad(app.session.token) { app.requireToken()?.let { app.graph.dashboard.mentorProfile(it) } ?: error("Belum masuk") }
    LoadContent(loaded, loading = {
        PpScreen {
            Column {
                PpTopBar("Profil Mentor", onBack = app.nav::back)
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { repeat(6) { PpSkeleton(Modifier.fillMaxWidth().height(52.dp)) } }
            }
        }
    }) { profile -> MentorProfileForm(profile) { loaded.update { _ -> it } } }
}

@Composable
private fun MentorProfileForm(profile: MentorProfile, onSaved: (MentorProfile) -> Unit) {
    val app = LocalApp.current
    var phone by rememberSaveable { mutableStateOf(profile.phone.orEmpty()) }
    var headline by rememberSaveable { mutableStateOf(profile.headline.orEmpty()) }
    var bio by rememberSaveable { mutableStateOf(profile.bio.orEmpty()) }
    var skills by rememberSaveable { mutableStateOf(profile.skills.joinToString(", ")) }
    var experience by rememberSaveable { mutableStateOf(profile.experienceYears?.toString().orEmpty()) }
    var education by rememberSaveable { mutableStateOf(profile.education.orEmpty()) }
    var portfolio by rememberSaveable { mutableStateOf(profile.portfolioUrl.orEmpty()) }
    var linkedin by rememberSaveable { mutableStateOf(profile.linkedinUrl.orEmpty()) }
    val submit = rememberSubmit()

    val entries = skills.split(',').map(String::trim).filter(String::isNotEmpty).distinctBy { it.lowercase() }
    val years = experience.toIntOrNull()
    val linkedinError = if (linkedin.isNotBlank() && safeLearningUrl(linkedin.trim()) == null) "Masukkan URL lengkap yang diawali https://" else null
    val portfolioError = if (portfolio.isNotBlank() && safeLearningUrl(portfolio.trim()) == null) "Masukkan URL lengkap yang diawali https://" else null
    val skillsError = if (entries.size > 20 || entries.any { it.length > 60 } || entries.joinToString(", ").length > 160) "Maksimal 20 keahlian, total 160 karakter." else null
    val valid = phone.length >= 8 && entries.isNotEmpty() && skillsError == null && years != null && years in 0..80 &&
        education.isNotBlank() && linkedin.isNotBlank() && linkedinError == null && portfolioError == null

    FormScreen("Profil Mentor", "Simpan Profil", busy = submit.busy, primaryEnabled = valid, onPrimary = {
        val token = app.requireToken() ?: return@FormScreen
        submit.launch {
            val saved = app.graph.dashboard.updateMentorProfile(
                token,
                MentorProfileUpdate(
                    phone.trim(), headline.trim().ifBlank { null }, bio.trim().ifBlank { null }, entries, years ?: 0,
                    education.trim(), portfolio.trim().ifBlank { null }, linkedin.trim(),
                ),
            )
            onSaved(saved)
            app.message("Profil mentor disimpan")
            app.nav.back()
        }
    }) {
        if (!profile.registrationComplete) IncompleteRegistrationCard()
        StatusBanner(submit.error)
        GroupLabel("Profil Publik")
        PpTextField(headline, { headline = it.take(160) }, label = "Headline", placeholder = "Contoh: Praktisi AutoCAD dan BIM")
        PpTextField(bio, { bio = it.take(TextLimits.PROFILE_TEXT) }, label = "Bio", placeholder = "Ceritakan pengalaman mengajar kamu", singleLine = false, minLines = 4, hint = "${bio.length}/${TextLimits.PROFILE_TEXT}")
        PpTextField(skills, { skills = it.take(400) }, label = "Keahlian", placeholder = "AutoCAD, Revit, SAP2000", hint = "Pisahkan dengan koma.", error = skillsError)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PpTextField(experience, { experience = it.filter(Char::isDigit).take(2) }, Modifier.weight(1f), label = "Pengalaman (tahun)", placeholder = "0", keyboardType = KeyboardType.Number)
            PpTextField(education, { education = it.take(255) }, Modifier.weight(1.4f), label = "Pendidikan", placeholder = "Pendidikan terakhir")
        }
        GroupLabel("Kontak & Tautan")
        PpTextField(phone, { phone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(32) }, label = "No. HP", placeholder = "08xx", leadingIcon = Lucide.Phone, keyboardType = KeyboardType.Phone)
        PpTextField(linkedin, { linkedin = it.take(2048) }, label = "LinkedIn", placeholder = "https://linkedin.com/in/…", leadingIcon = Lucide.Linkedin, keyboardType = KeyboardType.Uri, error = linkedinError)
        PpTextField(portfolio, { portfolio = it.take(2048) }, label = "Portofolio (opsional)", placeholder = "https://…", leadingIcon = Lucide.Link, keyboardType = KeyboardType.Uri, error = portfolioError)
        androidx.compose.material3.Text("Dokumen CV dan sertifikat dikelola saat pendaftaran mentor.", style = Pp.type.xs, color = Pp.colors.text2)
    }
}
