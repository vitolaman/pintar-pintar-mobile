package com.getmobilestack.kmp.pintar.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertTrue

/** WCAG 2.2 AA (4.5:1) for body and secondary text on every surface of design B, in both themes. */
class ColorContrastTest {
    private fun luminance(color: Color): Double {
        val argb = color.toArgb()
        fun channel(value: Int): Double {
            val v = value / 255.0
            return if (v <= 0.04045) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel((argb shr 16) and 255) + 0.7152 * channel((argb shr 8) and 255) + 0.0722 * channel(argb and 255)
    }

    private fun contrast(foreground: Color, background: Color): Double {
        val a = luminance(foreground)
        val b = luminance(background)
        return (maxOf(a, b) + 0.05) / (minOf(a, b) + 0.05)
    }

    @Test fun `text and secondary text meet AA on all surfaces`() {
        for (colors in listOf(LightPpColors, DarkPpColors)) {
            for (surface in listOf(colors.bg, colors.surface, colors.surface2)) {
                assertTrue(contrast(colors.text, surface) >= 4.5, "text on $surface (dark=${colors.isDark})")
                assertTrue(contrast(colors.text2, surface) >= 4.5, "text2 on $surface (dark=${colors.isDark})")
            }
        }
    }

    @Test fun `white text meets AA on the hero gradient`() {
        for (colors in listOf(LightPpColors, DarkPpColors)) {
            colors.heroStops.drop(1).forEach { stop -> assertTrue(contrast(Color.White, stop) >= 4.5, "white on $stop") }
        }
    }
}
