package com.getmobilestack.kmp.pintar.certificate

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

/** iOS has no PDF export yet (owner decision 2026-11-24: Android first); the save button is hidden. */
@Composable
actual fun rememberCertificatePrinter(): ((image: ImageBitmap, documentName: String) -> Unit)? = null
