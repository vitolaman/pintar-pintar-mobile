package com.getmobilestack.kmp

import androidx.compose.runtime.remember
import androidx.compose.ui.window.ComposeUIViewController
import com.getmobilestack.kmp.pintar.account.AccountSession
import com.getmobilestack.kmp.pintar.account.SavedAccount
import com.getmobilestack.kmp.pintar.account.SavedAccountStore
import com.getmobilestack.kmp.pintar.account.SecureSavedAccountStore
import com.getmobilestack.kmp.pintar.account.SecureSessionStore
import com.getmobilestack.kmp.pintar.account.SessionStore
import com.getmobilestack.kmp.pintar.app.AppExternalBridge
import com.getmobilestack.kmp.pintar.app.PintarRoot
import com.getmobilestack.kmp.pintar.app.PreferenceStore
import com.liftric.kvault.KVault
import platform.Foundation.NSUserDefaults

fun handleIncomingUrl(url: String) {
    AppExternalBridge.emitNavigation(url)
}

fun handleNotificationTap(
    notificationType: String?,
    deepLinkPath: String,
    refType: String?,
    refId: String?,
    notificationId: String?,
) {
    AppExternalBridge.emitNotification(notificationType, deepLinkPath, refType, refId, notificationId)
}

fun onPushTokenUpdated(token: String?) {
    AppExternalBridge.updatePushToken(token)
}

fun onAppForegrounded() {
    AppExternalBridge.notifyAppForegrounded()
}

fun onPushReceived() {
    AppExternalBridge.notifyPushReceived()
}

fun createRootViewController() =
    ComposeUIViewController {
        // One Keychain service holds the session and the accounts saved for "Ganti akun".
        val vault = remember {
            lazy { KVault(serviceName = "id.pintarpintar.session", accessibility = KVault.Accessible.WhenUnlockedThisDeviceOnly) }
        }
        val store = remember {
            object : SessionStore {
                private val delegate by lazy { SecureSessionStore(vault.value) }
                override fun load() = delegate.load()
                override fun save(session: AccountSession) = delegate.save(session)
                override fun clear() = delegate.clear()
            }
        }
        val savedAccounts = remember {
            object : SavedAccountStore {
                private val delegate by lazy { SecureSavedAccountStore(vault.value) }
                override fun load() = delegate.load()
                override fun save(accounts: List<SavedAccount>) = delegate.save(accounts)
                override fun clear() = delegate.clear()
            }
        }
        val preferences = remember {
            object : PreferenceStore {
                private val defaults = NSUserDefaults.standardUserDefaults
                override fun get(key: String): String? = defaults.stringForKey("pintar.$key")
                override fun set(key: String, value: String?) {
                    if (value == null) defaults.removeObjectForKey("pintar.$key") else defaults.setObject(value, "pintar.$key")
                }
            }
        }
        PintarRoot(store, savedAccounts, preferences)
    }
