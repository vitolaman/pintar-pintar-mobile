package com.getmobilestack.kmp.pintar.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.Lucide
import com.getmobilestack.kmp.pintar.account.AccountApiException
import com.getmobilestack.kmp.pintar.account.GOOGLE_TOKEN_REJECTED
import com.getmobilestack.kmp.pintar.account.PASSWORD_ACCOUNT_EXISTS
import com.getmobilestack.kmp.pintar.app.AppScope
import com.getmobilestack.kmp.pintar.app.ForgotPasswordRoute
import com.getmobilestack.kmp.pintar.app.GOOGLE_SESSION_ENDED_MESSAGE
import com.getmobilestack.kmp.pintar.app.GoogleAccount
import com.getmobilestack.kmp.pintar.app.GoogleSignIn
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.OnboardingRoute
import com.getmobilestack.kmp.pintar.app.PortalRoute
import com.getmobilestack.kmp.pintar.app.googleLinkErrorMessage
import com.getmobilestack.kmp.pintar.app.googleSignInErrorMessage
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.designsystem.PpButtonVariant
import com.getmobilestack.kmp.pintar.designsystem.PpSheet
import com.getmobilestack.kmp.pintar.designsystem.PpTextField
import com.getmobilestack.kmp.pintar.designsystem.pressable
import com.getmobilestack.kmp.resources.Res
import com.getmobilestack.kmp.resources.ic_google
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.vectorResource

/** Google sign-in of the sign-in and sign-up screens, including the one-time link to a password account. */
@Stable
class GoogleSignInState(
    private val scope: CoroutineScope,
    private val app: AppScope,
    private val showError: (String?) -> Unit,
) {
    var busy by mutableStateOf(false)
        private set

    /** The chosen account whose password is needed once; the link sheet is open while it is set. */
    var pendingLink by mutableStateOf<GoogleAccount?>(null)
        private set
    var linkError by mutableStateOf<String?>(null)
        private set

    fun start() {
        val chooseAccount = GoogleSignIn.chooseAccount ?: return
        if (busy) return
        busy = true
        showError(null)
        scope.launch {
            var account: GoogleAccount? = null
            try {
                account = chooseAccount()
                if (account != null) leave(app.session.signInWithGoogle(account.idToken))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                if (account != null && (error as? AccountApiException)?.code == PASSWORD_ACCOUNT_EXISTS) {
                    linkError = null
                    pendingLink = account
                } else {
                    showError(googleSignInErrorMessage(error))
                }
            } finally {
                busy = false
            }
        }
    }

    fun link(password: String) {
        val account = pendingLink ?: return
        if (busy) return
        busy = true
        linkError = null
        scope.launch {
            try {
                val needsOnboarding = app.session.linkGoogle(account.idToken, password)
                pendingLink = null
                leave(needsOnboarding)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                if ((error as? AccountApiException)?.code == GOOGLE_TOKEN_REJECTED) {
                    pendingLink = null
                    showError(GOOGLE_SESSION_ENDED_MESSAGE)
                } else {
                    linkError = googleLinkErrorMessage(error)
                }
            } finally {
                busy = false
            }
        }
    }

    fun cancelLink() {
        if (busy) return
        pendingLink = null
        linkError = null
    }

    private fun leave(needsOnboarding: Boolean) {
        app.message("Berhasil masuk")
        when {
            needsOnboarding -> app.nav.replace(OnboardingRoute)
            !app.nav.controller.popBackStack() -> app.nav.resetTo(PortalRoute)
        }
    }
}

@Composable
fun rememberGoogleSignIn(showError: (String?) -> Unit): GoogleSignInState {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    val currentShowError by rememberUpdatedState(showError)
    return remember(app, scope) { GoogleSignInState(scope, app) { currentShowError(it) } }
}

/** "atau" divider and the Google button. Call only where [GoogleSignIn.chooseAccount] is available. */
@Composable
fun GoogleSignInButton(label: String, state: GoogleSignInState, enabled: Boolean) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.weight(1f).height(1.dp).background(Pp.colors.border))
        Text("atau", style = Pp.type.xs, color = Pp.colors.text2)
        Box(Modifier.weight(1f).height(1.dp).background(Pp.colors.border))
    }
    PpButton(
        label, state::start, Modifier.fillMaxWidth(), variant = PpButtonVariant.Secondary,
        icon = vectorResource(Res.drawable.ic_google), iconTint = Color.Unspecified,
        enabled = enabled, loading = state.busy && state.pendingLink == null,
    )
}

/** Asks once for the password of the account that already uses the Google email. */
@Composable
fun GoogleLinkSheet(state: GoogleSignInState) {
    val account = state.pendingLink ?: return
    val app = LocalApp.current
    var password by remember(account) { mutableStateOf("") }
    fun submit() { if (password.isNotEmpty()) state.link(password) }

    PpSheet(onDismiss = state::cancelLink, title = "Hubungkan akun Google") {
        Text(
            "Akun dengan email ${account.email} sudah terdaftar. Masukkan kata sandi kamu sekali untuk menghubungkan Google.",
            style = Pp.type.sm, color = Pp.colors.text2,
        )
        FormError(state.linkError)
        PpTextField(
            password, { password = it.take(128) }, label = "Kata Sandi", placeholder = "Kata sandi", leadingIcon = Lucide.Lock, password = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }), enabled = !state.busy,
        )
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            Text(
                "Lupa kata sandi?", style = Pp.type.smStrong, color = Pp.colors.primary,
                modifier = Modifier.pressable({ state.cancelLink(); app.nav.open(ForgotPasswordRoute) }, label = "Lupa kata sandi").padding(4.dp),
            )
        }
        PpButton("Hubungkan dan Masuk", ::submit, Modifier.fillMaxWidth(), enabled = password.isNotEmpty(), loading = state.busy)
        PpButton("Batal", state::cancelLink, Modifier.fillMaxWidth(), variant = PpButtonVariant.Secondary, enabled = !state.busy)
    }
}
