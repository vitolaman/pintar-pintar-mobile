package com.getmobilestack.kmp.pintar.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import platform.UIKit.UIApplication
import platform.UIKit.UIStatusBarStyleDarkContent
import platform.UIKit.UIStatusBarStyleLightContent
import platform.UIKit.setStatusBarStyle

/**
 * Sets the style for the whole app, which needs `UIViewControllerBasedStatusBarAppearance` off in Info.plist: the
 * SwiftUI controller that hosts Compose does not ask it for a style.
 */
@Composable
actual fun SystemBarsEffect(lightIcons: Boolean) {
    LaunchedEffect(lightIcons) {
        UIApplication.sharedApplication.setStatusBarStyle(
            if (lightIcons) UIStatusBarStyleLightContent else UIStatusBarStyleDarkContent,
            animated = true,
        )
    }
}
