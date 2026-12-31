package com.getmobilestack.kmp.android

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.getmobilestack.kmp.pintar.app.AppExternalBridge
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging

/**
 * Guarded Android runtime helpers for FCM token lookup, notification channels, and
 * loop-free external browser handoff. Safe when `google-services.json` is not bundled yet.
 */
object PushRuntime {
    const val CHANNEL_ID = "pintar_alerts"
    private const val BANNERLESS_CHANNEL_ID = "pintar_updates"
    const val EXTRA_DEEP_LINK_PATH = "deep_link_path"
    const val EXTRA_NOTIFICATION_ID = "notification_id"
    const val EXTRA_TYPE = "type"
    const val EXTRA_REF_TYPE = "ref_type"
    const val EXTRA_REF_ID = "ref_id"

    /** The push data fields a tap needs. Firebase adds them to the intent itself when the app is in the background. */
    val TAP_EXTRAS = listOf(EXTRA_TYPE, EXTRA_DEEP_LINK_PATH, EXTRA_REF_TYPE, EXTRA_REF_ID, EXTRA_NOTIFICATION_ID)

    fun isFirebaseReady(context: Context): Boolean =
        runCatching { FirebaseApp.getApps(context.applicationContext).isNotEmpty() }.getOrDefault(false)

    fun refreshToken(context: Context) {
        if (!isFirebaseReady(context)) return
        runCatching {
            FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                AppExternalBridge.updatePushToken(token)
            }
        }
    }

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        // Android never lets an app raise an existing channel's importance, so the earlier channel is replaced.
        manager.deleteNotificationChannel(BANNERLESS_CHANNEL_ID)
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Notifikasi Pintar Pintar",
            // High importance is what shows the banner at the top of the screen.
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            enableVibration(true)
            description = "Pemberitahuan sertifikat, jadwal sesi, nilai tugas, dan lamaran."
        }
        manager.createNotificationChannel(channel)
    }

    /**
     * Opens [url] in an external browser, explicitly skipping this package so excluded
     * transactional URLs (e.g. `/kelas/{id}/beli`) never loop back into our App Link activity.
     */
    fun openExternalBrowser(context: Context, url: String): Boolean {
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        val probe = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
        }
        val pm = context.packageManager
        val candidates = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(probe, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(probe, PackageManager.MATCH_DEFAULT_ONLY)
        }

        val browserPackage = candidates
            .mapNotNull { it.activityInfo?.packageName }
            .firstOrNull { it != context.packageName }

        if (browserPackage != null) {
            val targeted = Intent(Intent.ACTION_VIEW, uri).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                setPackage(browserPackage)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(targeted) }.isSuccess) return true
        }

        val selector = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_BROWSER).apply {
            data = uri
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(selector) }.isSuccess
    }
}
