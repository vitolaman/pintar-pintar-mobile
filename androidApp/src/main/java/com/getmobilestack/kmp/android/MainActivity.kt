package com.getmobilestack.kmp.android

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.getmobilestack.kmp.pintar.account.AccountSession
import com.getmobilestack.kmp.pintar.account.SavedAccount
import com.getmobilestack.kmp.pintar.account.SavedAccountStore
import com.getmobilestack.kmp.pintar.account.SecureSavedAccountStore
import com.getmobilestack.kmp.pintar.account.SecureSessionStore
import com.getmobilestack.kmp.pintar.account.SessionStore
import com.getmobilestack.kmp.pintar.app.AndroidPushHooks
import com.getmobilestack.kmp.pintar.app.AppExternalBridge
import com.getmobilestack.kmp.pintar.app.GoogleSignIn
import com.getmobilestack.kmp.pintar.app.PintarRoot
import com.getmobilestack.kmp.pintar.app.PreferenceStore
import com.liftric.kvault.KVault

class MainActivity : ComponentActivity() {
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) PushRuntime.refreshToken(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // The launch theme only paints the splash gradient until Compose draws its own splash.
        setTheme(R.style.AppTheme)
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // One encrypted store holds the session and the accounts saved for "Ganti akun".
        val vault by lazy { KVault(applicationContext, "pintar_secure_session") }
        val sessionStore = object : SessionStore {
            private val delegate by lazy { SecureSessionStore(vault) }
            override fun load() = delegate.load()
            override fun save(session: AccountSession) = delegate.save(session)
            override fun clear() = delegate.clear()
        }
        val savedAccounts = object : SavedAccountStore {
            private val delegate by lazy { SecureSavedAccountStore(vault) }
            override fun load() = delegate.load()
            override fun save(accounts: List<SavedAccount>) = delegate.save(accounts)
            override fun clear() = delegate.clear()
        }
        // Non-secret UI preferences only (theme, workspace); the session token stays in the encrypted store.
        val prefs = applicationContext.getSharedPreferences("pintar_preferences", Context.MODE_PRIVATE)
        val preferences = object : PreferenceStore {
            override fun get(key: String): String? = prefs.getString(key, null)
            override fun set(key: String, value: String?) {
                prefs.edit().apply { if (value == null) remove(key) else putString(key, value) }.apply()
            }
        }

        AndroidPushHooks.permissionRequester = {
            requestNotificationPermissionIfNeeded(prefs)
        }

        GoogleAccountChooser.create(this)?.let { chooser ->
            GoogleSignIn.chooseAccount = chooser::chooseAccount
            GoogleSignIn.forgetAccount = chooser::forgetAccount
        }

        if (savedInstanceState == null) {
            handleExternalIntent(intent)
        }

        setContent { PintarRoot(sessionStore, savedAccounts, preferences) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleExternalIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        AppExternalBridge.notifyAppForegrounded()
    }

    override fun onDestroy() {
        AndroidPushHooks.permissionRequester = {}
        GoogleSignIn.chooseAccount = null
        GoogleSignIn.forgetAccount = {}
        super.onDestroy()
    }

    private fun handleExternalIntent(incoming: Intent?) {
        if (incoming == null) return
        val deepLinkPath = incoming.getStringExtra(PushRuntime.EXTRA_DEEP_LINK_PATH)
        if (!deepLinkPath.isNullOrBlank()) {
            AppExternalBridge.emitNotification(
                type = incoming.getStringExtra(PushRuntime.EXTRA_TYPE),
                deepLinkPath = deepLinkPath,
                refType = incoming.getStringExtra(PushRuntime.EXTRA_REF_TYPE),
                refId = incoming.getStringExtra(PushRuntime.EXTRA_REF_ID),
                notificationId = incoming.getStringExtra(PushRuntime.EXTRA_NOTIFICATION_ID),
            )
            PushRuntime.TAP_EXTRAS.forEach(incoming::removeExtra)
            return
        }
        if (incoming.action == Intent.ACTION_VIEW) {
            val url = incoming.dataString?.trim()
            if (!url.isNullOrEmpty()) {
                AppExternalBridge.emitNavigation(url)
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded(prefs: android.content.SharedPreferences) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        // Only ask for OS push permission once Firebase config is bundled so dev builds without it stay quiet.
        if (!PushRuntime.isFirebaseReady(applicationContext)) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
        if (prefs.getBoolean(KEY_PUSH_PERMISSION_ASKED, false)) return
        prefs.edit().putBoolean(KEY_PUSH_PERMISSION_ASKED, true).apply()
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    private companion object {
        const val KEY_PUSH_PERMISSION_ASKED = "push_permission_asked"
    }
}
