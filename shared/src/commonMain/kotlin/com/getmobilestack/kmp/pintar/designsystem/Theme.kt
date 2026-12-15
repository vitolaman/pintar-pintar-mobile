package com.getmobilestack.kmp.pintar.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Design B "Semangat" colour tokens; values match `research/prototypes/styles.css` (.phone[data-dir='b']). */
@Immutable
data class PpColors(
    val isDark: Boolean,
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val text: Color,
    val text2: Color,
    val text3: Color,
    val border: Color,
    val primary: Color,
    val primaryStrong: Color,
    val onPrimary: Color,
    val primarySoft: Color,
    val success: Color,
    val successSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val purple: Color,
    val purpleSoft: Color,
    val star: Color,
    val navBg: Color,
    val navLine: Color,
    val shadow: Color,
    val heroStops: List<Color>,
) {
    /** The blue hero gradient used by headers, banners and the primary button (140deg in the prototype). */
    val hero: Brush get() = Brush.linearGradient(heroStops)
    val primaryGradient: Brush get() = Brush.horizontalGradient(listOf(primary, primaryStrong.takeUnless { isDark } ?: heroStops[0]))
}

val LightPpColors = PpColors(
    isDark = false,
    bg = Color(0xFFF1F5FF), surface = Color.White, surface2 = Color(0xFFE8EEFC),
    text = Color(0xFF0A1228), text2 = Color(0xFF5B6785), text3 = Color(0xFF94A0BB), border = Color(0xFFE3E9F7),
    primary = Color(0xFF397EF3), primaryStrong = Color(0xFF1D4ED8), onPrimary = Color.White, primarySoft = Color(0xFFE3EDFF),
    success = Color(0xFF12A150), successSoft = Color(0xFFD9F7E6), danger = Color(0xFFE11D48), dangerSoft = Color(0xFFFFE1E8),
    warning = Color(0xFFC2410C), warningSoft = Color(0xFFFFEDD5), purple = Color(0xFF7C3AED), purpleSoft = Color(0xFFEFE7FF),
    star = Color(0xFFFBBF24), navBg = Color(0xC7FFFFFF), navLine = Color(0x99FFFFFF), shadow = Color(0x591D4ED8),
    heroStops = listOf(Color(0xFF3B82F6), Color(0xFF2563EB), Color(0xFF1E3A8A)),
)

val DarkPpColors = PpColors(
    isDark = true,
    bg = Color(0xFF050B1A), surface = Color(0xFF0E1730), surface2 = Color(0xFF15213F),
    text = Color(0xFFEEF3FF), text2 = Color(0xFF9AA8C9), text3 = Color(0xFF61709A), border = Color(0xFF1C2A4C),
    primary = Color(0xFF528EF5), primaryStrong = Color(0xFF93C5FD), onPrimary = Color(0xFF06102A), primarySoft = Color(0x333B82F6),
    success = Color(0xFF34D399), successSoft = Color(0x2E10B981), danger = Color(0xFFFB7185), dangerSoft = Color(0x2EF43F5E),
    warning = Color(0xFFFDBA74), warningSoft = Color(0x2EF97316), purple = Color(0xFFC4B5FD), purpleSoft = Color(0x388B5CF6),
    star = Color(0xFFFBBF24), navBg = Color(0xB80E1730), navLine = Color(0x14FFFFFF), shadow = Color(0xCC000000),
    heroStops = listOf(Color(0xFF1D4ED8), Color(0xFF1E3A8A), Color(0xFF0B1638)),
)

/** Corner radii of design B: cards 22, buttons 16, inputs 14, chips fully rounded. */
object PpShapes {
    val card = RoundedCornerShape(22.dp)
    val cardSmall = RoundedCornerShape(16.dp)
    val button = RoundedCornerShape(16.dp)
    val input = RoundedCornerShape(14.dp)
    val chip = RoundedCornerShape(50)
    val sheet = RoundedCornerShape(28.dp)
    val thumb = RoundedCornerShape(14.dp)
}

enum class ThemeMode { System, Light, Dark }

val LocalPpColors = staticCompositionLocalOf { LightPpColors }

object Pp {
    val colors: PpColors
        @Composable @ReadOnlyComposable get() = LocalPpColors.current
    val type: PpTypography
        @Composable @ReadOnlyComposable get() = LocalPpTypography.current
}

@Composable
fun PpTheme(mode: ThemeMode = ThemeMode.System, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    val colors = if (dark) DarkPpColors else LightPpColors
    val typography = rememberPpTypography()
    val scheme = if (dark) {
        darkColorScheme(
            primary = colors.primary, onPrimary = colors.onPrimary, primaryContainer = colors.primarySoft, onPrimaryContainer = colors.text,
            background = colors.bg, onBackground = colors.text, surface = colors.surface, onSurface = colors.text,
            surfaceVariant = colors.surface2, onSurfaceVariant = colors.text2, outline = colors.border, outlineVariant = colors.border,
            error = colors.danger, surfaceContainer = colors.surface, surfaceContainerLow = colors.surface, surfaceContainerHigh = colors.surface2,
        )
    } else {
        lightColorScheme(
            primary = colors.primary, onPrimary = colors.onPrimary, primaryContainer = colors.primarySoft, onPrimaryContainer = colors.text,
            background = colors.bg, onBackground = colors.text, surface = colors.surface, onSurface = colors.text,
            surfaceVariant = colors.surface2, onSurfaceVariant = colors.text2, outline = colors.border, outlineVariant = colors.border,
            error = colors.danger, surfaceContainer = colors.surface, surfaceContainerLow = colors.surface, surfaceContainerHigh = colors.surface2,
        )
    }
    CompositionLocalProvider(LocalPpColors provides colors, LocalPpTypography provides typography) {
        MaterialTheme(
            colorScheme = scheme,
            typography = typography.material,
            shapes = Shapes(small = PpShapes.input, medium = PpShapes.cardSmall, large = PpShapes.card, extraLarge = PpShapes.sheet),
            content = content,
        )
    }
}
