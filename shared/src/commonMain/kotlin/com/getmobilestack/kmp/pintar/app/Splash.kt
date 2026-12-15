package com.getmobilestack.kmp.pintar.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.getmobilestack.kmp.pintar.designsystem.LightPpColors
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.SystemBarsEffect
import com.getmobilestack.kmp.pintar.designsystem.ppShadow
import com.getmobilestack.kmp.resources.Res
import com.getmobilestack.kmp.resources.logo_pintar
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource

/** Logo pop, tagline rise and a short hold before the app shows (prototype B `splash`). */
private const val SPLASH_HOLD_MS = 1_350L

/**
 * Design B splash, drawn over the app on a cold start: the logo tile scales 0.6→1 with a spring and fades in, the
 * tagline rises 12dp 150 ms later. It continues the launch window's gradient, so there is no colour jump, and it
 * always uses the light hero colours like the launch window. Touches are consumed until [onFinished].
 */
@Composable
fun PintarSplash(onFinished: () -> Unit) {
    val logo = remember { Animatable(0f) }
    val tagline = remember { Animatable(0f) }
    SystemBarsEffect(lightIcons = true)
    LaunchedEffect(Unit) {
        launch { logo.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow)) }
        launch {
            delay(150)
            tagline.animateTo(1f, tween(420))
        }
        delay(SPLASH_HOLD_MS)
        onFinished()
    }
    Box(
        Modifier.fillMaxSize()
            .background(Brush.linearGradient(LightPpColors.heroStops))
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } }
            .semantics { contentDescription = "Pintar Pintar" },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            val tile = RoundedCornerShape(32.dp)
            Box(
                Modifier
                    .graphicsLayer {
                        val p = logo.value
                        scaleX = 0.6f + 0.4f * p
                        scaleY = 0.6f + 0.4f * p
                        alpha = p.coerceIn(0f, 1f)
                    }
                    .size(120.dp)
                    .ppShadow(tile, LightPpColors, elevation = 24.dp)
                    .clip(tile)
                    .background(Color.White),
                contentAlignment = Alignment.Center,
            ) {
                Image(painterResource(Res.drawable.logo_pintar), null, Modifier.width(96.dp))
            }
            Column(
                Modifier.graphicsLayer {
                    alpha = tagline.value
                    translationY = (1f - tagline.value) * 12.dp.toPx()
                },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("Belajar, Berkarya,", style = Pp.type.h2, color = Color.White, textAlign = TextAlign.Center)
                Text("dan Dapatkan Penghasilan", style = Pp.type.h2, color = Color(0xFFBFDBFE), textAlign = TextAlign.Center)
            }
        }
    }
}
