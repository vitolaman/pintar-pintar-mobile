package com.getmobilestack.kmp.pintar.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf

/**
 * Sets the status bar icon colour while the calling screen is shown: light icons over the blue hero,
 * dark icons on light surfaces. Screens without a hero use [PpScreen], which applies the theme default.
 */
@Composable
expect fun SystemBarsEffect(lightIcons: Boolean)

/**
 * Whether the cold-start splash covers the app. The splash sets light icons over the page below it, so [PpScreen] reads
 * this to set the page's own colour again once the splash ends.
 */
val LocalSplashShown = compositionLocalOf { false }
