package com.getmobilestack.kmp.pintar.feature.account

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Award
import com.composables.icons.lucide.CircleCheck
import com.composables.icons.lucide.FileText
import com.composables.icons.lucide.Link
import com.composables.icons.lucide.Linkedin
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.MapPin
import com.composables.icons.lucide.Phone
import com.composables.icons.lucide.Store
import com.getmobilestack.kmp.pintar.app.AccountRoute
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.WebConfig
import com.getmobilestack.kmp.pintar.app.Workspace
import com.getmobilestack.kmp.pintar.app.rootOf
import com.getmobilestack.kmp.pintar.dashboard.MentorRegistration
import com.getmobilestack.kmp.pintar.dashboard.MerchantRegistration
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.designsystem.PpButtonVariant
import com.getmobilestack.kmp.pintar.designsystem.PpChip
import com.getmobilestack.kmp.pintar.designsystem.PpConfetti
import com.getmobilestack.kmp.pintar.designsystem.PpProgress
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpText
import com.getmobilestack.kmp.pintar.designsystem.PpTextField
import com.getmobilestack.kmp.pintar.designsystem.PpTopBar
import com.getmobilestack.kmp.pintar.jobs.cvFileError
import com.getmobilestack.kmp.pintar.jobs.mentorCertificateFileError
import com.getmobilestack.kmp.pintar.learning.safeLearningUrl
import com.getmobilestack.kmp.pintar.text.TextLimits
import io.github.vinceglb.filekit.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.core.PickerType
import io.github.vinceglb.filekit.core.PlatformFile

private val businessTypes = listOf(
    Triple("individual", "Individu", "Kreator atau praktisi perorangan"),
    Triple("institution", "Lembaga", "Kampus, sekolah, atau lembaga kursus"),
    Triple("company", "Perusahaan", "Badan usaha atau brand"),
)
private val fields = listOf("Teknik & Arsitektur", "Pemrograman & IT", "Desain & Kreatif", "Bisnis & Manajemen")
private val productTypes = listOf("kelas" to "Kelas Video", "bootcamp" to "Live Bootcamp", "digital" to "Produk Digital")

/** Header of a multi-step form: "Langkah n dari m" with a progress bar. */
@Composable
private fun StepHeader(step: Int, total: Int, title: String) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Langkah $step dari $total", style = Pp.type.xsStrong, color = Pp.colors.primary)
        PpText(title, Pp.type.h2, heading = true)
        PpProgress(step / total.toFloat(), height = 6.dp)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MerchantRegisterScreen() {
    val app = LocalApp.current
    val uri = LocalUriHandler.current
    var step by rememberSaveable { mutableIntStateOf(1) }
    var name by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var city by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var business by rememberSaveable { mutableStateOf("individual") }
    var field by rememberSaveable { mutableStateOf<String?>(null) }
    var types by rememberSaveable { mutableStateOf(listOf<String>()) }
    var agreed by rememberSaveable { mutableStateOf(false) }
    var done by rememberSaveable { mutableStateOf(false) }
    val submit = rememberSubmit()

    if (done) {
        RegistrationSuccess(
            title = "Toko kamu sudah terdaftar",
            body = "Mulai tambahkan kelas, bootcamp, atau produk digital dari Mode Merchant.",
            workspace = Workspace.Merchant,
            openLabel = "Buka Mode Merchant",
        )
        return
    }
    val stepOneValid = name.isNotBlank() && description.isNotBlank() && city.isNotBlank() && phone.length >= 8
    val stepTwoValid = types.isNotEmpty() && agreed

    FormScreen(
        title = "Daftar Merchant",
        primaryLabel = if (step == 1) "Lanjut" else "Daftar Merchant",
        busy = submit.busy,
        primaryEnabled = if (step == 1) stepOneValid else stepTwoValid,
        onBack = { if (step == 2) step = 1 else app.nav.back() },
        onPrimary = {
            if (step == 1) { step = 2; return@FormScreen }
            val token = app.requireToken() ?: return@FormScreen
            submit.launch {
                app.graph.merchantManagement.register(
                    token,
                    MerchantRegistration(name.trim(), description.trim(), true, business, field, city.trim(), phone.trim(), types),
                )
                app.session.refreshProfile()
                done = true
            }
        },
    ) {
        AnimatedContent(step, transitionSpec = {
            val forward = targetState > initialState
            (slideInHorizontally { if (forward) it / 6 else -it / 6 } + fadeIn()) togetherWith (slideOutHorizontally { if (forward) -it / 6 else it / 6 } + fadeOut())
        }, label = "merchantStep") { current ->
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (current == 1) {
                    StepHeader(1, 2, "Informasi Toko")
                    Text("Data ini tampil di halaman toko publik kamu.", style = Pp.type.sm, color = Pp.colors.text2)
                    PpTextField(name, { name = it.take(160) }, label = "Nama Toko", placeholder = "Contoh: Studio Sipil Nusantara", leadingIcon = Lucide.Store)
                    PpTextField(description, { description = it.take(TextLimits.SHORT_FORM_TEXT) }, label = "Deskripsi Toko", placeholder = "Ceritakan apa yang kamu ajarkan atau jual", singleLine = false, minLines = 4, hint = "${description.length}/${TextLimits.SHORT_FORM_TEXT}")
                    PpTextField(city, { city = it.take(120) }, label = "Kota Operasional", placeholder = "Contoh: Surabaya", leadingIcon = Lucide.MapPin)
                    PpTextField(phone, { phone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(32) }, label = "WhatsApp Bisnis", placeholder = "08xx", leadingIcon = Lucide.Phone, keyboardType = KeyboardType.Phone, hint = "Ditampilkan sebagai kontak toko.")
                } else {
                    StepHeader(2, 2, "Informasi Bisnis")
                    StatusBanner(submit.error)
                    GroupLabel("Jenis Merchant")
                    businessTypes.forEach { (value, label, hint) -> ChoiceCard(label, business == value, { business = value }, Modifier.fillMaxWidth(), hint) }
                    GroupLabel("Bidang Utama")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        fields.forEach { value -> PpChip(value, field == value, { field = if (field == value) null else value }) }
                        PpChip("Lainnya", field == null, { field = null })
                    }
                    GroupLabel("Produk yang Dijual")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        productTypes.forEach { (value, label) -> PpChip(label, value in types, { types = if (value in types) types - value else types + value }) }
                    }
                    CheckRow("Saya menyetujui Syarat & Ketentuan serta Kebijakan Privasi Pintar Pintar", agreed, { agreed = it }, enabled = !submit.busy)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PpButton("Syarat & Ketentuan", { uri.openUri(WebConfig.url("syarat")) }, variant = PpButtonVariant.Ghost, small = true)
                        PpButton("Kebijakan Privasi", { uri.openUri(WebConfig.url("privasi")) }, variant = PpButtonVariant.Ghost, small = true)
                    }
                }
            }
        }
    }
}

@Composable
fun MentorRegisterScreen() {
    val app = LocalApp.current
    var phone by rememberSaveable { mutableStateOf("") }
    var headline by rememberSaveable { mutableStateOf("") }
    var bio by rememberSaveable { mutableStateOf("") }
    var skills by rememberSaveable { mutableStateOf("") }
    var experience by rememberSaveable { mutableStateOf("") }
    var education by rememberSaveable { mutableStateOf("") }
    var portfolio by rememberSaveable { mutableStateOf("") }
    var linkedin by rememberSaveable { mutableStateOf("") }
    var cv by remember { mutableStateOf<PlatformFile?>(null) }
    var certificate by remember { mutableStateOf<PlatformFile?>(null) }
    var cvAsset by remember { mutableStateOf<String?>(null) }
    var certificateAsset by remember { mutableStateOf<String?>(null) }
    var done by rememberSaveable { mutableStateOf(false) }
    val submit = rememberSubmit()
    val cvPicker = rememberFilePickerLauncher(type = PickerType.File(extensions = listOf("pdf", "doc", "docx"))) { file ->
        if (file != null) {
            val issue = cvFileError(file.name, file.getSize() ?: 1L)
            if (issue == null) { cv = file; cvAsset = null }
            submit.error = issue
        }
    }
    val certificatePicker = rememberFilePickerLauncher(type = PickerType.File(extensions = listOf("pdf", "png", "jpg", "jpeg"))) { file ->
        if (file != null) {
            val issue = mentorCertificateFileError(file.name, file.getSize() ?: 1L)
            if (issue == null) { certificate = file; certificateAsset = null }
            submit.error = issue
        }
    }

    if (done) {
        RegistrationSuccess(
            title = "Pendaftaran mentor terkirim",
            body = "Profil mentor kamu tersimpan. Kamu bisa melamar lowongan mengajar di Bursa Karir.",
            workspace = Workspace.Mentor,
            openLabel = "Buka Mode Mentor",
        )
        return
    }
    val entries = skills.split(',').map(String::trim).filter(String::isNotEmpty).distinctBy { it.lowercase() }
    val years = experience.toIntOrNull()
    val linkedinError = if (linkedin.isNotBlank() && safeLearningUrl(linkedin.trim()) == null) "Masukkan URL lengkap, contoh https://linkedin.com/in/nama" else null
    val portfolioError = if (portfolio.isNotBlank() && safeLearningUrl(portfolio.trim()) == null) "Masukkan URL lengkap yang diawali https://" else null
    val skillsError = if (entries.size > 20 || entries.any { it.length > 60 } || entries.joinToString(", ").length > 160) "Maksimal 20 keahlian, total 160 karakter." else null
    val valid = phone.length >= 8 && entries.isNotEmpty() && skillsError == null && years != null && years in 0..80 && education.isNotBlank() &&
        linkedin.isNotBlank() && linkedinError == null && portfolioError == null && cv != null && certificate != null

    FormScreen("Daftar Mentor", "Kirim Pendaftaran", busy = submit.busy, primaryEnabled = valid, onPrimary = {
        val token = app.requireToken() ?: return@FormScreen
        val cvFile = cv ?: return@FormScreen
        val certificateFile = certificate ?: return@FormScreen
        submit.launch {
            val cvId = cvAsset ?: run {
                val bytes = cvFile.readBytes()
                require(cvFileError(cvFile.name, bytes.size.toLong()) == null) { "CV tidak valid atau lebih dari 10 MB." }
                app.graph.jobApplications.uploadCv(token, cvFile.name, bytes).also { cvAsset = it }
            }
            val certificateId = certificateAsset ?: run {
                val bytes = certificateFile.readBytes()
                require(mentorCertificateFileError(certificateFile.name, bytes.size.toLong()) == null) { "Sertifikat tidak valid atau lebih dari 10 MB." }
                app.graph.jobApplications.uploadMentorCertificate(token, certificateFile.name, bytes).also { certificateAsset = it }
            }
            app.graph.dashboard.registerMentor(
                token,
                MentorRegistration(
                    phone.trim(), headline.trim().ifBlank { null }, bio.trim().ifBlank { null }, entries.joinToString(", "), years ?: 0,
                    education.trim(), portfolio.trim().ifBlank { null }, linkedin.trim(), cvId, certificateId,
                ),
            )
            app.session.refreshProfile()
            done = true
        }
    }) {
        Text("Lengkapi profil profesional kamu. CV dan Sertifikat Keahlian wajib diunggah.", style = Pp.type.sm, color = Pp.colors.text2)
        StatusBanner(submit.error)
        GroupLabel("Profil")
        PpTextField(phone, { phone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(32) }, label = "WhatsApp", placeholder = "08xx", leadingIcon = Lucide.Phone, keyboardType = KeyboardType.Phone)
        PpTextField(headline, { headline = it.take(160) }, label = "Headline (opsional)", placeholder = "Contoh: Praktisi AutoCAD dan BIM")
        PpTextField(bio, { bio = it.take(TextLimits.PROFILE_TEXT) }, label = "Bio (opsional)", placeholder = "Ceritakan pengalaman mengajar kamu", singleLine = false, minLines = 3)
        PpTextField(skills, { skills = it.take(200) }, label = "Keahlian", placeholder = "AutoCAD, Revit, SAP2000", hint = "Pisahkan dengan koma.", error = skillsError)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PpTextField(experience, { experience = it.filter(Char::isDigit).take(2) }, Modifier.weight(1f), label = "Pengalaman (tahun)", placeholder = "0", keyboardType = KeyboardType.Number)
            PpTextField(education, { education = it.take(255) }, Modifier.weight(1.4f), label = "Pendidikan", placeholder = "S1 Teknik Sipil")
        }
        PpTextField(linkedin, { linkedin = it.take(2048) }, label = "URL LinkedIn", placeholder = "https://linkedin.com/in/…", leadingIcon = Lucide.Linkedin, keyboardType = KeyboardType.Uri, error = linkedinError)
        PpTextField(portfolio, { portfolio = it.take(2048) }, label = "URL Portofolio (opsional)", placeholder = "https://…", leadingIcon = Lucide.Link, keyboardType = KeyboardType.Uri, error = portfolioError)
        GroupLabel("Dokumen")
        FilePickRow("CV", "PDF, DOC atau DOCX, maksimal 10 MB", cv?.name, { cvPicker.launch() }, { cv = null; cvAsset = null }, enabled = !submit.busy, icon = Lucide.FileText)
        FilePickRow("Sertifikat Keahlian", "PDF, PNG atau JPG, maksimal 10 MB", certificate?.name, { certificatePicker.launch() }, { certificate = null; certificateAsset = null }, enabled = !submit.busy, icon = Lucide.Award)
    }
}

/** Celebration after a workspace registration, with a switch once the refreshed profile allows it. */
@Composable
private fun RegistrationSuccess(title: String, body: String, workspace: Workspace, openLabel: String) {
    val app = LocalApp.current
    val profile by app.session.profile.collectAsState()
    val allowed = when (workspace) {
        Workspace.Merchant -> profile?.isMerchant == true
        Workspace.Mentor -> profile?.isMentor == true
        Workspace.Learner -> true
    }
    PpScreen {
        Column(Modifier.fillMaxSize()) {
            PpTopBar(onBack = { app.nav.resetTo(AccountRoute) })
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(Modifier.size(104.dp).clip(RoundedCornerShape(50)).background(Pp.colors.successSoft), contentAlignment = Alignment.Center) {
                    Icon(Lucide.CircleCheck, null, tint = Pp.colors.success, modifier = Modifier.size(52.dp))
                }
                PpText(title, Pp.type.h1, heading = true)
                Text(body, style = Pp.type.body, color = Pp.colors.text2, textAlign = TextAlign.Center)
                Box(Modifier.height(8.dp))
                PpButton(openLabel, {
                    if (app.session.switchWorkspace(workspace)) app.nav.resetTo(rootOf(workspace))
                }, Modifier.fillMaxWidth(), enabled = allowed)
                if (!allowed) Text("Menyiapkan akses…", style = Pp.type.xs, color = Pp.colors.text2)
                PpButton("Kembali ke Akun", { app.nav.resetTo(AccountRoute) }, Modifier.fillMaxWidth(), variant = PpButtonVariant.Ghost)
            }
        }
        PpConfetti()
    }
}
