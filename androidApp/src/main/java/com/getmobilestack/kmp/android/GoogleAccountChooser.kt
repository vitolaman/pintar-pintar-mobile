package com.getmobilestack.kmp.android

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.getmobilestack.kmp.pintar.app.GoogleAccount
import com.getmobilestack.kmp.pintar.app.GoogleSignInUnavailableException
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Google's account chooser, and the exchange of its answer for the Firebase ID token the backend accepts. */
class GoogleAccountChooser private constructor(private val activity: Activity, private val webClientId: String) {
    private val credentialManager = CredentialManager.create(activity)

    /** Returns null when the person closes the chooser. */
    suspend fun chooseAccount(): GoogleAccount? {
        val request = GetCredentialRequest(listOf(GetSignInWithGoogleOption.Builder(webClientId).build()))
        val credential = try {
            credentialManager.getCredential(activity, request).credential
        } catch (_: GetCredentialCancellationException) {
            return null
        } catch (error: NoCredentialException) {
            throw GoogleSignInUnavailableException(error)
        } catch (error: GetCredentialProviderConfigurationException) {
            throw GoogleSignInUnavailableException(error)
        } catch (error: GetCredentialUnsupportedException) {
            throw GoogleSignInUnavailableException(error)
        }
        return firebaseAccount(GoogleIdTokenCredential.createFrom(credential.data).idToken)
    }

    suspend fun forgetAccount() = credentialManager.clearCredentialState(ClearCredentialStateRequest())

    /** Firebase is needed only for its ID token, so its session ends here whatever the outcome. */
    private suspend fun firebaseAccount(googleIdToken: String): GoogleAccount {
        val auth = FirebaseAuth.getInstance()
        try {
            val user = auth.signInWithCredential(GoogleAuthProvider.getCredential(googleIdToken, null)).await().user
            val idToken = user?.getIdToken(false)?.await()?.token ?: throw GoogleSignInUnavailableException()
            return GoogleAccount(idToken, user.email.orEmpty())
        } catch (error: FirebaseNetworkException) {
            throw IOException(error)
        } finally {
            auth.signOut()
        }
    }

    companion object {
        /** Null when this build has no Firebase configuration. */
        fun create(activity: Activity): GoogleAccountChooser? {
            if (!PushRuntime.isFirebaseReady(activity)) return null
            return webClientId(activity)?.let { GoogleAccountChooser(activity, it) }
        }

        // The resource is generated from google-services.json, so R cannot name it in builds without that file.
        @SuppressLint("DiscouragedApi")
        private fun webClientId(context: Context): String? =
            context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
                .takeIf { it != 0 }
                ?.let(context::getString)
    }
}

private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { continuation.resume(it) }
    addOnFailureListener { continuation.resumeWithException(it) }
}
