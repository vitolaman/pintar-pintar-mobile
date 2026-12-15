package com.getmobilestack.kmp.pintar.certificate

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.Lucide
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.WebConfig
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.learning.CertificateTemplate
import io.ktor.http.encodeURLPathPart
import kotlinx.coroutines.launch

/** The signed-in learner's profile on the web, which the certificate's QR code opens. */
fun learnerProfileUrl(userId: String): String = WebConfig.url("profile/${userId.encodeURLPathPart()}")

/** A template certificate drawn in the app, with "Unduh PDF" where the platform can save it. */
@Composable
fun TemplateCertificate(template: CertificateTemplate, modifier: Modifier = Modifier) {
    val app = LocalApp.current
    val profile by app.session.profile.collectAsState()
    val layer = rememberGraphicsLayer()
    val printer = rememberCertificatePrinter()
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CertificateSheet(template, profile?.name ?: "Peserta", profile?.id?.let(::learnerProfileUrl), layer)
        if (printer != null) {
            PpButton(if (saving) "Menyiapkan..." else "Unduh PDF", {
                if (saving) return@PpButton
                saving = true
                scope.launch {
                    try {
                        printer(layer.toImageBitmap(), "Sertifikat ${template.className}")
                    } catch (cancel: kotlinx.coroutines.CancellationException) {
                        throw cancel
                    } catch (error: Exception) {
                        app.message("Sertifikat belum dapat disimpan. Coba lagi.")
                    } finally {
                        saving = false
                    }
                }
            }, Modifier.fillMaxWidth(), icon = Lucide.Download)
            Text("Pilih \"Simpan sebagai PDF\" di jendela cetak untuk menyimpan sertifikat.", style = Pp.type.xs, color = Pp.colors.text2)
        }
    }
}
