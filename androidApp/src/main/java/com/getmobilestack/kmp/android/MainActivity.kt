package com.getmobilestack.kmp.android

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.getmobilestack.kmp.pintar.account.AccountSession
import com.getmobilestack.kmp.pintar.account.SecureSessionStore
import com.getmobilestack.kmp.pintar.account.SessionStore
import com.getmobilestack.kmp.pintar.app.PintarRoot
import com.getmobilestack.kmp.pintar.app.PreferenceStore
import com.liftric.kvault.KVault

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // The launch theme only paints the splash gradient until Compose draws its own splash.
        setTheme(R.style.AppTheme)
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val sessionStore = object : SessionStore {
            private val delegate by lazy { SecureSessionStore(KVault(applicationContext, "pintar_secure_session")) }
            override fun load() = delegate.load()
            override fun save(session: AccountSession) = delegate.save(session)
            override fun clear() = delegate.clear()
        }
        // Non-secret UI preferences only (theme, workspace); the session token stays in the encrypted store.
        val prefs = applicationContext.getSharedPreferences("pintar_preferences", Context.MODE_PRIVATE)
        val preferences = object : PreferenceStore {
            override fun get(key: String): String? = prefs.getString(key, null)
            override fun set(key: String, value: String?) { prefs.edit().apply { if (value == null) remove(key) else putString(key, value) }.apply() }
        }
        setContent { PintarRoot(sessionStore, preferences) }
    }
}
