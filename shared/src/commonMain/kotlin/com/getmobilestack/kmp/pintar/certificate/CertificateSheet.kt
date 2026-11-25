package com.getmobilestack.kmp.pintar.certificate

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.getmobilestack.kmp.pintar.learning.CertificateTemplate
import com.getmobilestack.kmp.resources.Res
import com.getmobilestack.kmp.resources.logo_pintar
import org.jetbrains.compose.resources.painterResource

/** Saves a captured certificate as PDF (the system print dialog's "Save as PDF"), or null where unsupported. */
@Composable
expect fun rememberCertificatePrinter(): ((image: ImageBitmap, documentName: String) -> Unit)?

private val MONTHS = listOf("Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli", "Agustus", "September", "Oktober", "November", "Desember")

/** A backend `YYYY-MM-DD` date as "12 Oktober 2026", without shifting the day; other text is returned as is. */
fun certificateDate(value: String?): String {
    if (value.isNullOrBlank()) return ""
    val match = Regex("""^(\d{4})-(\d{2})-(\d{2})""").find(value) ?: return value
    val (year, month, day) = match.destructured
    val name = MONTHS.getOrNull(month.toInt() - 1) ?: return value
    return "${day.toInt()} $name $year"
}

// The sheet is laid out at a fixed A4-landscape size and scaled to the available width, so the preview and the
// saved PDF look the same on every phone and font setting.
private val SHEET_WIDTH = 640.dp
private val SHEET_HEIGHT = 452.dp
private val INK = Color(0xFF23395D)
private val GOLD = Color(0xFFD6C28D)
private val MUTED = Color(0xFF475569)

/**
 * The template certificate as the web draws it (`certificate-sheet.tsx`): Pintar Pintar logo, number and date,
 * learner, class, organiser, optional score, mentor signature, organiser logo and a QR code to [verificationUrl].
 * [layer] records the unscaled sheet so it can be saved at full resolution.
 */
@Composable
fun CertificateSheet(template: CertificateTemplate, learnerFallback: String, verificationUrl: String?, layer: GraphicsLayer?, modifier: Modifier = Modifier) {
    val learner = template.learnerName?.takeIf { it.isNotBlank() } ?: learnerFallback
    val merchant = template.merchantName?.takeIf { it.isNotBlank() } ?: "Penyelenggara"
    BoxWithConstraints(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFF1E7CC)).padding(6.dp)
            .semantics(mergeDescendants = true) { contentDescription = "Sertifikat $learner untuk kelas ${template.className}" },
    ) {
        val scale = maxWidth / SHEET_WIDTH
        Box(Modifier.fillMaxWidth().aspectRatio(SHEET_WIDTH / SHEET_HEIGHT), contentAlignment = Alignment.Center) {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1f)) {
                Box(
                    Modifier.requiredSize(SHEET_WIDTH, SHEET_HEIGHT)
                        .graphicsLayer { scaleX = scale; scaleY = scale }
                        .then(if (layer != null) Modifier.drawWithContent { layer.record { this@drawWithContent.drawContent() }; drawLayer(layer) } else Modifier),
                ) {
                    SheetContent(template, learner, merchant, verificationUrl)
                }
            }
        }
    }
}

@Composable
private fun SheetContent(template: CertificateTemplate, learner: String, merchant: String, verificationUrl: String?) {
    Column(
        Modifier.requiredSize(SHEET_WIDTH, SHEET_HEIGHT).clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFFDF7))
            .border(1.dp, Color(0xFFB99A58), RoundedCornerShape(12.dp)).padding(horizontal = 24.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(Modifier.fillMaxWidth()) {
            Image(painterResource(Res.drawable.logo_pintar), "Pintar Pintar", Modifier.size(104.dp, 40.dp).align(Alignment.TopStart), contentScale = ContentScale.Fit)
            Column(Modifier.align(Alignment.TopCenter).padding(top = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                SheetText("CERTIFICATE OF ACHIEVEMENT", 22.sp, MUTED, FontWeight.Medium, letterSpacing = 0.16.em)
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    template.certificateNumber?.let { SheetText("No. $it", 14.sp, INK, FontWeight.Bold, family = FontFamily.Monospace) }
                    Box(Modifier.size(1.dp, 16.dp).background(GOLD))
                    SheetText(certificateDate(template.issueDate), 11.sp, Color(0xFF64748B))
                }
            }
        }
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            SheetText("Dengan bangga diberikan kepada", 13.sp, MUTED)
            SheetText(learner, 28.sp, INK, FontWeight.SemiBold, family = FontFamily.Serif, modifier = Modifier.padding(top = 4.dp))
            Box(Modifier.padding(vertical = 8.dp).size(220.dp, 1.dp).background(GOLD))
            SheetText("Atas keberhasilan menyelesaikan kelas", 13.sp, MUTED)
            SheetText(template.className, 19.sp, Color(0xFF1E293B), FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
            SheetText("Diselenggarakan oleh $merchant", 11.sp, MUTED, modifier = Modifier.padding(top = 6.dp))
            if (template.showScore) {
                SheetText("Nilai akhir: ${template.finalScore?.let(::scoreText) ?: "—"}", 11.sp, Color(0xFF334155), FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
            }
        }
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            val signature = template.signatureUrl
            if (signature != null) AsyncImage(signature, "Tanda tangan digital", Modifier.size(260.dp, 52.dp), contentScale = ContentScale.Fit)
            else Spacer(Modifier.height(52.dp))
            Box(Modifier.size(240.dp, 1.dp).background(Color(0xFF64748B)))
            SheetText(template.mentorName?.takeIf { it.isNotBlank() } ?: merchant, 12.sp, Color(0xFF1E293B), FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
            SheetText("Mentor", 10.sp, MUTED)
        }
        Row(
            Modifier.fillMaxWidth().drawWithContent { drawLine(GOLD, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx()); drawContent() }.padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(38.dp).clip(CircleShape).background(Color.White).border(1.dp, Color(0xFFD7C28D), CircleShape), contentAlignment = Alignment.Center) {
                val logo = template.merchantLogoUrl
                if (logo != null) AsyncImage(logo, merchant, Modifier.size(38.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                else SheetText(merchant.take(1).uppercase(), 12.sp, Color(0xFF9B7B35), FontWeight.Bold)
            }
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                SheetText(merchant, 11.sp, Color(0xFF1E293B), FontWeight.SemiBold, align = TextAlign.Start)
                SheetText("Penyelenggara", 8.sp, Color(0xFF64748B), align = TextAlign.Start)
            }
            if (verificationUrl != null) {
                val code = remember(verificationUrl) { runCatching { QrCode.encode(verificationUrl) }.getOrNull() }
                if (code != null) QrImage(code, Modifier.size(44.dp))
            }
            SheetText("Pindai untuk melihat sertifikat", 8.sp, MUTED, align = TextAlign.End, modifier = Modifier.width(92.dp).padding(start = 8.dp))
        }
    }
}

@Composable
private fun QrImage(code: QrCode, modifier: Modifier) {
    Canvas(modifier.background(Color.White).padding(2.dp).semantics { contentDescription = "QR untuk membuka profil dan sertifikat siswa" }) {
        val cell = size.width / code.size
        for (y in 0 until code.size) for (x in 0 until code.size) {
            if (code.isDark(x, y)) drawRect(Color.Black, Offset(x * cell, y * cell), Size(cell + 0.5f, cell + 0.5f))
        }
    }
}

@Composable
private fun SheetText(
    text: String,
    size: TextUnit,
    color: Color,
    weight: FontWeight = FontWeight.Normal,
    modifier: Modifier = Modifier,
    family: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    align: TextAlign = TextAlign.Center,
) {
    Text(text, modifier, style = TextStyle(fontSize = size, color = color, fontWeight = weight, fontFamily = family, letterSpacing = letterSpacing, textAlign = align, lineHeight = size * 1.25f), maxLines = 2)
}

private fun scoreText(value: Double): String {
    val tenths = kotlin.math.round(value * 10).toLong()
    return if (tenths % 10 == 0L) (tenths / 10).toString() else "${tenths / 10},${kotlin.math.abs(tenths % 10)}"
}
