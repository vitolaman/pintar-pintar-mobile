package com.getmobilestack.kmp.pintar.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.random.Random

/** Confetti burst for registration celebration (design B). Plays once. */
@Composable
fun PpConfetti(modifier: Modifier = Modifier) {
    val progress = remember { Animatable(0f) }
    val pieces = remember {
        val colors = listOf(Color(0xFF3B82F6), Color(0xFF22C55E), Color(0xFFF59E0B), Color(0xFFEF4444), Color(0xFF8B5CF6), Color(0xFF06B6D4))
        List(70) { i -> Triple(Random.nextFloat(), Random.nextFloat() * 0.35f, colors[i % colors.size]) to (Random.nextFloat() * 540f) }
    }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(2200, easing = LinearEasing)) }
    if (progress.value >= 1f) return
    Canvas(modifier.fillMaxSize().graphicsLayer { alpha = 1f - progress.value * 0.6f }) {
        pieces.forEach { (spec, spin) ->
            val (x, delay, color) = spec
            val t = ((progress.value - delay) / (1f - delay)).coerceIn(0f, 1f)
            if (t <= 0f) return@forEach
            val y = -20f + t * (size.height + 40f)
            drawContext.transform.rotate(spin * t, Offset(x * size.width, y))
            drawRect(color, Offset(x * size.width, y), Size(9.dp.toPx(), 14.dp.toPx()))
            drawContext.transform.rotate(-spin * t, Offset(x * size.width, y))
        }
    }
}
