package com.getmobilestack.kmp.pintar.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.getmobilestack.kmp.pintar.shopping.PaymentReturn

/**
 * Shows the Duitku payment page for [url]. Calls [onReturn] once when the page sends the buyer to the backend's
 * return URL (recognised with `parsePaymentReturn` against [webBaseUrl]) and [onClose] when the buyer leaves with
 * system back. Never receives auth tokens.
 */
@Composable
expect fun PaymentWebView(
    url: String,
    webBaseUrl: String,
    modifier: Modifier = Modifier,
    onLoadingChange: (Boolean) -> Unit,
    onReturn: (PaymentReturn) -> Unit,
    onClose: () -> Unit,
)
