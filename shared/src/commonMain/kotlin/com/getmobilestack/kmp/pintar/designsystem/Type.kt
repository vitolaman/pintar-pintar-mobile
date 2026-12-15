package com.getmobilestack.kmp.pintar.designsystem

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.getmobilestack.kmp.resources.Res
import com.getmobilestack.kmp.resources.inter_bold
import com.getmobilestack.kmp.resources.inter_extrabold
import com.getmobilestack.kmp.resources.inter_medium
import com.getmobilestack.kmp.resources.inter_regular
import com.getmobilestack.kmp.resources.inter_semibold
import org.jetbrains.compose.resources.Font

/** Type scale of design B (Inter, tight negative tracking on headings, 800 weight titles). */
@Immutable
data class PpTypography(
    val display: TextStyle,
    val h1: TextStyle,
    val h2: TextStyle,
    val h3: TextStyle,
    val title: TextStyle,
    val body: TextStyle,
    val bodyStrong: TextStyle,
    val sm: TextStyle,
    val smStrong: TextStyle,
    val xs: TextStyle,
    val xsStrong: TextStyle,
    val button: TextStyle,
    val price: TextStyle,
    val material: Typography,
)

val LocalPpTypography = staticCompositionLocalOf<PpTypography> { error("PpTheme is missing") }

@Composable
fun rememberPpTypography(): PpTypography {
    val inter = FontFamily(
        Font(Res.font.inter_regular, FontWeight.Normal),
        Font(Res.font.inter_medium, FontWeight.Medium),
        Font(Res.font.inter_semibold, FontWeight.SemiBold),
        Font(Res.font.inter_bold, FontWeight.Bold),
        Font(Res.font.inter_extrabold, FontWeight.ExtraBold),
    )
    fun style(size: Int, weight: FontWeight, line: Int, tracking: Double = 0.0) =
        TextStyle(fontFamily = inter, fontSize = size.sp, fontWeight = weight, lineHeight = line.sp, letterSpacing = tracking.em)
    val body = style(15, FontWeight.Normal, 22)
    return PpTypography(
        display = style(30, FontWeight.ExtraBold, 36, -0.025),
        h1 = style(26, FontWeight.ExtraBold, 32, -0.025),
        h2 = style(21, FontWeight.ExtraBold, 27, -0.02),
        h3 = style(17, FontWeight.Bold, 23, -0.01),
        title = style(16, FontWeight.ExtraBold, 21, -0.01),
        body = body,
        bodyStrong = style(15, FontWeight.SemiBold, 22),
        sm = style(13, FontWeight.Normal, 18),
        smStrong = style(13, FontWeight.SemiBold, 18),
        xs = style(11, FontWeight.Medium, 15),
        xsStrong = style(11, FontWeight.Bold, 15),
        button = style(15, FontWeight.Bold, 20),
        price = style(17, FontWeight.ExtraBold, 22, -0.01),
        material = Typography(
            displaySmall = style(30, FontWeight.ExtraBold, 36, -0.025),
            headlineMedium = style(26, FontWeight.ExtraBold, 32, -0.025),
            headlineSmall = style(21, FontWeight.ExtraBold, 27, -0.02),
            titleLarge = style(17, FontWeight.Bold, 23, -0.01),
            titleMedium = style(15, FontWeight.SemiBold, 22),
            titleSmall = style(13, FontWeight.SemiBold, 18),
            bodyLarge = body,
            bodyMedium = style(14, FontWeight.Normal, 20),
            bodySmall = style(12, FontWeight.Normal, 16),
            labelLarge = style(14, FontWeight.SemiBold, 18),
            labelMedium = style(12, FontWeight.SemiBold, 16),
            labelSmall = style(11, FontWeight.Medium, 15),
        ),
    )
}
