package com.getmobilestack.kmp.pintar.designsystem

import androidx.compose.runtime.Composable

/**
 * Sets the status bar icon colour while the calling screen is shown: light icons over the blue hero,
 * dark icons on light surfaces. Screens without a hero use [PpScreen], which applies the theme default.
 */
@Composable
expect fun SystemBarsEffect(lightIcons: Boolean)
