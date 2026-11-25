package com.getmobilestack.kmp.pintar.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Award
import com.composables.icons.lucide.Lucide
import com.getmobilestack.kmp.pintar.account.OwnCertificate
import com.getmobilestack.kmp.pintar.app.LoadContent
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.rememberLoad
import com.getmobilestack.kmp.pintar.app.userMessage
import com.getmobilestack.kmp.pintar.certificate.TemplateCertificate
import com.getmobilestack.kmp.pintar.designsystem.BadgeTone
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.designsystem.PpButtonVariant
import com.getmobilestack.kmp.pintar.designsystem.PpCard
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState
import com.getmobilestack.kmp.pintar.designsystem.PpListRow
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpSheet
import com.getmobilestack.kmp.pintar.designsystem.PpSkeleton
import com.getmobilestack.kmp.pintar.designsystem.PpTopBar
import com.getmobilestack.kmp.pintar.designsystem.formatDate
import com.getmobilestack.kmp.pintar.designsystem.staggerIn
import com.getmobilestack.kmp.pintar.learning.CertificateTemplate
import com.getmobilestack.kmp.pintar.learning.safeLearningUrl
import kotlinx.coroutines.launch

/** How the learner opens an issued certificate, following the backend's `delivery` (web: certificate-delivery.ts). */
sealed interface CertificateOpening {
    data class Web(val url: String) : CertificateOpening
    /** The profile list has no template data; the class view supplies it with a fresh signature link. */
    data class Template(val classId: String) : CertificateOpening
    data class Missing(val message: String) : CertificateOpening
}

fun certificateOpening(certificate: OwnCertificate): CertificateOpening = when (certificate.delivery) {
    "link" -> safeLearningUrl(certificate.certificateUrl)?.let(CertificateOpening::Web)
        ?: CertificateOpening.Missing("Sertifikat sudah diterbitkan, tetapi tautan dari penyelenggara belum tersedia.")
    "template" -> CertificateOpening.Template(certificate.classId)
    else -> safeLearningUrl(certificate.fileUrl)?.let(CertificateOpening::Web)
        ?: CertificateOpening.Missing("Sertifikat sudah diterbitkan, tetapi file unduhannya belum tersedia.")
}

/** The signed-in learner's issued certificates (`GET /api/v1/profile/certificates`). */
@Composable
fun CertificatesScreen() {
    val app = LocalApp.current
    val uri = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val token = app.session.token
    val loaded = rememberLoad(token) { token?.let { app.graph.profiles.certificates(it) } ?: emptyList() }
    var opening by remember { mutableStateOf<String?>(null) }
    var shown by remember { mutableStateOf<CertificateTemplate?>(null) }

    fun open(certificate: OwnCertificate) {
        if (opening != null) return
        when (val action = certificateOpening(certificate)) {
            is CertificateOpening.Web -> uri.openUri(action.url)
            is CertificateOpening.Missing -> app.message(action.message)
            is CertificateOpening.Template -> {
                val signedIn = app.requireToken() ?: return
                opening = certificate.id
                scope.launch {
                    runCatching { app.graph.learning.getClass(signedIn, action.classId).certificate }
                        .onSuccess { status ->
                            val template = status?.template
                            if (status?.status == "issued" && template != null) shown = template.copy(certificateNumber = template.certificateNumber ?: status.certificateNumber)
                            else app.message("Sertifikat ini belum diterbitkan.")
                        }
                        .onFailure { app.message(userMessage(it)) }
                    opening = null
                }
            }
        }
    }

    PpScreen {
        Column {
            PpTopBar("Sertifikat Saya", onBack = app.nav::back)
            LoadContent(loaded, loading = {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { repeat(4) { PpSkeleton(Modifier.fillMaxWidth().height(72.dp)) } }
            }) { certificates ->
                if (certificates.isEmpty()) {
                    PpEmptyState(Lucide.Award, "Belum ada sertifikat", Modifier.padding(top = 48.dp), subtitle = "Sertifikat muncul di sini setelah penyelenggara menerbitkannya.")
                } else {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        itemsIndexed(certificates, key = { _, it -> it.id }) { i, certificate ->
                            PpCard(Modifier.fillMaxWidth().staggerIn(i), padding = PaddingValues(vertical = 4.dp)) {
                                Column {
                                    PpListRow(
                                        certificate.classTitle,
                                        subtitle = listOfNotNull(certificate.issuer, certificate.number ?: "Nomor belum tersedia", certificate.issuedOn?.let { formatDate(it) }).joinToString(" · "),
                                        icon = Lucide.Award,
                                        tone = BadgeTone.Green,
                                        showChevron = false,
                                    )
                                    PpButton(
                                        if (opening == certificate.id) "Memuat..." else "Buka Sertifikat",
                                        { open(certificate) },
                                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                                        variant = PpButtonVariant.Soft,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    shown?.let { template ->
        PpSheet(onDismiss = { shown = null }, title = "Sertifikat Kamu") {
            TemplateCertificate(template)
        }
    }
}
