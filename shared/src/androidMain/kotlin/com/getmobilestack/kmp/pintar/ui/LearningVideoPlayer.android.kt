@file:OptIn(UnstableApi::class)

package com.getmobilestack.kmp.pintar.ui

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.getmobilestack.kmp.pintar.designsystem.PlatformBackHandler
import com.getmobilestack.kmp.pintar.learning.PlayerLink
import com.getmobilestack.kmp.pintar.learning.VideoPlayback
import com.getmobilestack.kmp.pintar.learning.youTubePlayerLink

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun setSystemBarsVisible(window: Window?, visible: Boolean) {
    val target = window ?: return
    val controller = WindowCompat.getInsetsController(target, target.decorView)
    if (visible) {
        controller.show(WindowInsetsCompat.Type.systemBars())
    } else {
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}

private fun PlayerView.configureLearningControls() {
    useController = true
    setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
    setShowNextButton(false)
    setShowPreviousButton(false)
    keepScreenOn = true
    setBackgroundColor(Color.BLACK)
}

@Composable
actual fun LearningVideoPlayer(playback: VideoPlayback, modifier: Modifier, onEnded: () -> Unit) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val ended = rememberUpdatedState(onEnded)
    val links = rememberUpdatedState(LocalUriHandler.current)

    when (playback) {
        is VideoPlayback.File -> {
            // Keep one ExoPlayer and one PlayerView across URL switches so AndroidView never holds a released view.
            val exoPlayer = remember(context) {
                ExoPlayer.Builder(context)
                    .setSeekBackIncrementMs(10_000L)
                    .setSeekForwardIncrementMs(10_000L)
                    .build()
            }

            val inlineView = remember(exoPlayer) {
                PlayerView(context).apply {
                    configureLearningControls()
                    player = exoPlayer
                }
            }

            val errorBox = remember(exoPlayer) {
                LinearLayout(context).apply {
                    val box = this
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setBackgroundColor(Color.argb(220, 0, 0, 0))
                    val pad = (16 * context.resources.displayMetrics.density).toInt()
                    setPadding(pad, pad, pad, pad)
                    visibility = View.GONE
                    addView(
                        TextView(context).apply {
                            setTextColor(Color.WHITE)
                            gravity = Gravity.CENTER
                            text = "Video belum dapat diputar."
                        },
                    )
                    addView(
                        Button(context).apply {
                            text = "Coba Lagi"
                            setOnClickListener {
                                box.visibility = View.GONE
                                exoPlayer.prepare()
                                exoPlayer.play()
                            }
                        },
                    )
                }
            }

            var fullscreenDialog: Dialog? = remember(exoPlayer) { null }

            fun exitFullscreen() {
                fullscreenDialog?.dismiss()
            }

            fun enterFullscreen() {
                if (fullscreenDialog?.isShowing == true) return
                val fullView = PlayerView(context).apply {
                    configureLearningControls()
                }
                val dialog = Dialog(context, android.R.style.Theme_Black_NoTitleBar_Fullscreen).apply {
                    setContentView(
                        fullView,
                        ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
                    )
                    window?.let { dialogWindow ->
                        WindowCompat.setDecorFitsSystemWindows(dialogWindow, false)
                        setSystemBarsVisible(dialogWindow, false)
                    }
                    setOnDismissListener {
                        fullView.player = null
                        inlineView.player = exoPlayer
                        setSystemBarsVisible(activity?.window, true)
                        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                        fullscreenDialog = null
                    }
                }
                inlineView.player = null
                fullView.player = exoPlayer
                fullView.setFullscreenButtonClickListener { dialog.dismiss() }
                fullscreenDialog = dialog
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                dialog.show()
            }

            val container = remember(inlineView, errorBox) {
                inlineView.setFullscreenButtonClickListener { enterFullscreen() }
                exoPlayer.addListener(
                    object : Player.Listener {
                        override fun onPlaybackStateChanged(playbackState: Int) {
                            if (playbackState == Player.STATE_READY) errorBox.visibility = View.GONE
                            if (playbackState == Player.STATE_ENDED) ended.value()
                        }

                        override fun onPlayerError(error: PlaybackException) {
                            errorBox.visibility = View.VISIBLE
                        }
                    },
                )
                FrameLayout(context).apply {
                    setBackgroundColor(Color.BLACK)
                    addView(
                        inlineView,
                        FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
                    )
                    addView(
                        errorBox,
                        FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
                    )
                }
            }

            LaunchedEffect(playback.url) {
                errorBox.visibility = View.GONE
                exoPlayer.setMediaItem(MediaItem.fromUri(playback.url))
                exoPlayer.playWhenReady = false
                exoPlayer.prepare()
                inlineView.showController()
            }

            DisposableEffect(exoPlayer, lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_PAUSE) exoPlayer.pause()
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    exitFullscreen()
                    inlineView.player = null
                    setSystemBarsVisible(activity?.window, true)
                    activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    exoPlayer.release()
                }
            }

            AndroidView(factory = { container }, modifier = modifier)
        }

        is VideoPlayback.YouTube -> {
            // Shown in the activity's own window. A dialog's window becomes visible only a moment later, and YouTube
            // pauses the video while its page counts as hidden.
            var fullscreenHost by remember(context) { mutableStateOf<View?>(null) }
            var customViewCallback: WebChromeClient.CustomViewCallback? = remember(context) { null }

            fun hideCustomView() {
                val host = fullscreenHost ?: return
                fullscreenHost = null
                (host.parent as? ViewGroup)?.removeView(host)
                (host as ViewGroup).removeAllViews()
                val callback = customViewCallback
                customViewCallback = null
                callback?.onCustomViewHidden()
                setSystemBarsVisible(activity?.window, true)
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }

            PlatformBackHandler(enabled = fullscreenHost != null) { hideCustomView() }

            val web = remember(context) {
                WebView(context).apply {
                    // Without these a WebView wraps its content and gives the page no height: the video plays unseen.
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    setBackgroundColor(Color.BLACK)
                    keepScreenOn = true
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.mediaPlaybackRequiresUserGesture = true
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                            if (request?.isForMainFrame != true) return false
                            val url = request.url.toString()
                            val link = youTubePlayerLink(url)
                            if (link == PlayerLink.OpenOutside) links.value.openUri(url)
                            return link != PlayerLink.Stay
                        }
                    }
                    webChromeClient = object : WebChromeClient() {
                        override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                            val window = activity?.window
                            if (view == null || window == null || fullscreenHost != null) {
                                callback?.onCustomViewHidden()
                                return
                            }
                            customViewCallback = callback
                            val fill = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                            val host = FrameLayout(context).apply {
                                setBackgroundColor(Color.BLACK)
                                keepScreenOn = true
                                isClickable = true // touches must not reach the page underneath
                                addView(view, fill)
                            }
                            (window.decorView as ViewGroup).addView(host, fill)
                            fullscreenHost = host
                            setSystemBarsVisible(window, false)
                            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        }

                        override fun onHideCustomView() {
                            hideCustomView()
                        }
                    }
                }
            }

            LaunchedEffect(playback.id) {
                web.loadUrl(
                    "https://www.youtube.com/embed/${playback.id}?playsinline=1&fs=1&rel=0",
                    mapOf("Referer" to "https://pintarpintar.id/"),
                )
            }

            DisposableEffect(web, lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_PAUSE) web.onPause()
                    else if (event == Lifecycle.Event.ON_RESUME) web.onResume()
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    hideCustomView()
                    setSystemBarsVisible(activity?.window, true)
                    activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    (web.parent as? ViewGroup)?.removeView(web)
                    web.stopLoading()
                    web.destroy()
                }
            }

            AndroidView(factory = { web }, modifier = modifier)
        }

        is VideoPlayback.External -> Unit
    }
}
