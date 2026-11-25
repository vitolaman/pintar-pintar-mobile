package com.getmobilestack.kmp.pintar.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.shopping.PaymentReturn

/** Until the iOS build resumes, the payment page opens in Safari and the buyer comes back to check the status. */
@Composable
actual fun PaymentWebView(
    url: String,
    webBaseUrl: String,
    modifier: Modifier,
    onLoadingChange: (Boolean) -> Unit,
    onReturn: (PaymentReturn) -> Unit,
    onClose: () -> Unit,
) {
    val uri = LocalUriHandler.current
    LaunchedEffect(url) {
        onLoadingChange(false)
        uri.openUri(url)
    }
    Column(modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Selesaikan pembayaran di Safari, lalu kembali ke aplikasi ini.", style = Pp.type.body, color = Pp.colors.text)
        PpButton("Saya Sudah Selesai", { onReturn(PaymentReturn.Unknown) }, Modifier.fillMaxWidth())
        PpButton("Buka Lagi Halaman Pembayaran", { uri.openUri(url) }, Modifier.fillMaxWidth(), variant = com.getmobilestack.kmp.pintar.designsystem.PpButtonVariant.Secondary)
    }
}
