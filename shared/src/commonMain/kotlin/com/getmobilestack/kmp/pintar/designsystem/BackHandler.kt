package com.getmobilestack.kmp.pintar.designsystem

import androidx.compose.runtime.Composable

/** Runs [onBack] for the system back action while [enabled]; platforms without one ignore it. */
@Composable
expect fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit)
