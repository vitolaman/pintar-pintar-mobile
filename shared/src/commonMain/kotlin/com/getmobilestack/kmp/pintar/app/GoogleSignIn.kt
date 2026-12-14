package com.getmobilestack.kmp.pintar.app

/**
 * The Google account a person chose. [idToken] is a Firebase ID token: it stays in memory, is never logged, and this
 * is not a data class so that printing it cannot reveal the token.
 */
class GoogleAccount(val idToken: String, val email: String)

/** Google sign-in cannot work on this device or build, for example without Google Play services. */
class GoogleSignInUnavailableException(cause: Throwable? = null) : Exception("Google sign-in is not available", cause)

/** Filled by `androidApp` so `shared` stays independent of Firebase; iOS leaves it empty. */
object GoogleSignIn {
    /** Opens Google's account chooser and returns null when the person closes it. Null: hide the Google buttons. */
    var chooseAccount: (suspend () -> GoogleAccount?)? = null

    /** Makes the device forget the last chosen account after sign-out. */
    var forgetAccount: suspend () -> Unit = {}
}
