package com.getmobilestack.kmp.pintar.ui

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.getmobilestack.kmp.pintar.shopping.PaymentReturn
import com.getmobilestack.kmp.pintar.shopping.parsePaymentReturn

@SuppressLint("SetJavaScriptEnabled")
@Composable
actual fun PaymentWebView(
    url: String,
    webBaseUrl: String,
    modifier: Modifier,
    onLoadingChange: (Boolean) -> Unit,
    onReturn: (PaymentReturn) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val returned = rememberUpdatedState(onReturn)
    val loading = rememberUpdatedState(onLoadingChange)
    val webView = remember(url) {
        WebView(context).apply {
            // Duitku's page and the bank/e-wallet pages it opens need JavaScript and DOM storage; nothing local is exposed.
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.setSupportMultipleWindows(false)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            var done = false
            fun finish(target: PaymentReturn): Boolean {
                if (!done) { done = true; returned.value(target) }
                return true
            }
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    if (!request.isForMainFrame) return false
                    val target = request.url.toString()
                    parsePaymentReturn(target, webBaseUrl)?.let { return finish(it) }
                    val scheme = request.url.scheme?.lowercase()
                    if (scheme == "http" || scheme == "https") return false
                    openExternally(view.context, target, view)
                    return true
                }

                override fun onPageStarted(view: WebView, pageUrl: String?, favicon: Bitmap?) {
                    // Server redirects to the return page can skip shouldOverrideUrlLoading on some WebView versions.
                    val target = pageUrl?.let { parsePaymentReturn(it, webBaseUrl) }
                    if (target != null) { view.stopLoading(); finish(target); return }
                    loading.value(true)
                }

                override fun onPageFinished(view: WebView, pageUrl: String?) { loading.value(false) }
            }
            webChromeClient = WebChromeClient()
            loadUrl(url)
        }
    }
    BackHandler {
        if (webView.canGoBack()) webView.goBack() else onClose()
    }
    DisposableEffect(webView) {
        onDispose {
            webView.stopLoading()
            webView.destroy()
        }
    }
    AndroidView(factory = { webView }, modifier = modifier)
}

/**
 * Hands e-wallet and bank app links (`intent:`, `gojek:`, `shopeeid:`...) to the installed app. An `intent:` link
 * is limited to browsable activities, and its `browser_fallback_url` loads in the page when no app handles it.
 */
private fun openExternally(context: Context, target: String, view: WebView) {
    try {
        val intent = if (target.startsWith("intent:", ignoreCase = true)) {
            Intent.parseUri(target, Intent.URI_INTENT_SCHEME).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                component = null
                selector = null
            }
        } else {
            Intent(Intent.ACTION_VIEW, Uri.parse(target)).addCategory(Intent.CATEGORY_BROWSABLE)
        }
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (missing: ActivityNotFoundException) {
            val fallback = intent.getStringExtra("browser_fallback_url")
            if (fallback != null && (fallback.startsWith("https://") || fallback.startsWith("http://"))) view.loadUrl(fallback)
            else Toast.makeText(context, "Aplikasi pembayaran tidak ditemukan. Pilih metode pembayaran lain.", Toast.LENGTH_LONG).show()
        }
    } catch (invalid: java.net.URISyntaxException) {
        Toast.makeText(context, "Tautan pembayaran tidak valid. Pilih metode pembayaran lain.", Toast.LENGTH_LONG).show()
    }
}
