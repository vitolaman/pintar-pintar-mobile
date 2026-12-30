package com.getmobilestack.kmp.pintar.designsystem

import androidx.compose.runtime.Composable

/** iOS has no system back action; overlays close by tapping outside them. */
@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) = Unit
