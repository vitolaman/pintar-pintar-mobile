package com.getmobilestack.kmp.pintar.feature.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.CircleAlert
import com.composables.icons.lucide.KeyRound
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Mail
import com.composables.icons.lucide.MailCheck
import com.composables.icons.lucide.User
import com.getmobilestack.kmp.pintar.app.ForgotPasswordRoute
import com.getmobilestack.kmp.pintar.app.GoogleSignIn
import com.getmobilestack.kmp.pintar.app.PortalRoute
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.LoginRoute
import com.getmobilestack.kmp.pintar.app.OnboardingRoute
import com.getmobilestack.kmp.pintar.app.RegisterRoute
import com.getmobilestack.kmp.pintar.app.WebConfig
import com.getmobilestack.kmp.pintar.app.passwordResetRequestErrorMessage
import com.getmobilestack.kmp.pintar.app.signInErrorMessage
import com.getmobilestack.kmp.pintar.app.signUpErrorMessage
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.designsystem.PpButtonVariant
import com.getmobilestack.kmp.pintar.designsystem.PpCard
import com.getmobilestack.kmp.pintar.designsystem.PpHero
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpText
import com.getmobilestack.kmp.pintar.designsystem.PpTextField
import com.getmobilestack.kmp.pintar.designsystem.PpTopBar
import com.getmobilestack.kmp.pintar.designsystem.pressable
import com.getmobilestack.kmp.pintar.designsystem.staggerIn
import com.getmobilestack.kmp.pintar.designsystem.toneColors
import com.getmobilestack.kmp.resources.Res
import com.getmobilestack.kmp.resources.hero_learning
import com.getmobilestack.kmp.resources.logo_pintar
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource

private val emailPattern = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

/** Hero header of the auth screens: photo under the blue gradient, white logo tile, title. */
@Composable
private fun AuthHero(title: String, subtitle: String, showBack: Boolean) {
    val app = LocalApp.current
    PpHero(
        bottomRadius = 32.dp,
        image = { Image(painterResource(Res.drawable.hero_learning), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) },
    ) {
        PpTopBar(onBack = if (showBack) app.nav::back else null, onHero = true)
        Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 64.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.clip(RoundedCornerShape(12.dp)).background(Color.White).padding(horizontal = 8.dp, vertical = 4.dp)) {
                Image(painterResource(Res.drawable.logo_pintar), "Pintar Pintar", Modifier.height(30.dp))
            }
            PpText(title, Pp.type.h1, Color.White, heading = true)
            Text(subtitle, style = Pp.type.sm, color = Color.White.copy(alpha = 0.85f))
        }
    }
}

/** Scrollable auth layout: hero plus a card lifted over its rounded bottom edge. */
@Composable
private fun AuthLayout(title: String, subtitle: String, showBack: Boolean = true, footer: @Composable () -> Unit = {}, card: @Composable () -> Unit) {
    PpScreen {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding()) {
            AuthHero(title, subtitle, showBack)
            PpCard(Modifier.padding(horizontal = 16.dp).offset(y = (-40).dp).fillMaxWidth().staggerIn(1), padding = androidx.compose.foundation.layout.PaddingValues(20.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) { card() }
            }
            Box(Modifier.fillMaxWidth().offset(y = (-24).dp).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) { footer() }
        }
    }
}

@Composable
internal fun FormError(message: String?) {
    if (message == null) return
    val (bg, fg) = toneColors(com.getmobilestack.kmp.pintar.designsystem.BadgeTone.Red)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(bg).padding(12.dp).semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Lucide.CircleAlert, null, tint = fg, modifier = Modifier.size(18.dp))
        Text(message, style = Pp.type.sm, color = fg)
    }
}

@Composable
private fun LinkText(prefix: String, link: String, onClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(prefix, style = Pp.type.sm, color = Pp.colors.text2)
        Text(link, style = Pp.type.smStrong, color = Pp.colors.primary, modifier = Modifier.pressable(onClick, role = Role.Button, label = link).padding(6.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LegalLinksNotice(prefix: String) {
    val uri = LocalUriHandler.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(prefix, style = Pp.type.xs, color = Pp.colors.text2)
        Text("Syarat & Ketentuan", style = Pp.type.xsStrong, color = Pp.colors.primary, modifier = Modifier.pressable({ uri.openUri(WebConfig.url("syarat")) }, role = Role.Button, label = "Baca Syarat dan Ketentuan"))
        Text("dan", style = Pp.type.xs, color = Pp.colors.text2)
        Text("Kebijakan Privasi", style = Pp.type.xsStrong, color = Pp.colors.primary, modifier = Modifier.pressable({ uri.openUri(WebConfig.url("privasi")) }, role = Role.Button, label = "Baca Kebijakan Privasi"))
        Text("Pintar Pintar.", style = Pp.type.xs, color = Pp.colors.text2)
    }
}

/* ---------------- Login ---------------- */

@Composable
fun LoginScreen() {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }
    val google = rememberGoogleSignIn { error = it }

    fun submit() {
        if (busy || google.busy) return
        emailError = if (!emailPattern.matches(email.trim())) "Masukkan email yang valid." else null
        if (emailError != null || password.isEmpty()) { if (password.isEmpty()) error = "Masukkan kata sandi."; return }
        busy = true; error = null
        scope.launch {
            runCatching { app.session.signIn(email, password) }
                .onSuccess {
                    app.message("Berhasil masuk")
                    if (!app.nav.controller.popBackStack()) app.nav.resetTo(PortalRoute)
                }
                .onFailure { e -> error = signInErrorMessage(e) }
            busy = false
        }
    }

    AuthLayout(
        "Selamat datang kembali",
        "Masuk untuk lanjut belajar dan berkarya.",
        footer = { LinkText("Belum punya akun?", "Daftar") { app.nav.replace(RegisterRoute) } },
    ) {
        FormError(error)
        PpTextField(
            email, { email = it.take(254); emailError = null }, label = "Email", placeholder = "nama@email.com", leadingIcon = Lucide.Mail,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focus.moveFocus(FocusDirection.Down) }), error = emailError,
        )
        PpTextField(
            password, { password = it.take(128) }, label = "Kata Sandi", placeholder = "Kata sandi", leadingIcon = Lucide.Lock, password = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focus.clearFocus(); submit() }),
        )
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            Text("Lupa kata sandi?", style = Pp.type.smStrong, color = Pp.colors.primary, modifier = Modifier.pressable({ app.nav.open(ForgotPasswordRoute) }, label = "Lupa kata sandi").padding(4.dp))
        }
        PpButton("Masuk", ::submit, Modifier.fillMaxWidth(), loading = busy, enabled = !google.busy)
        if (GoogleSignIn.chooseAccount != null) GoogleSignInButton("Masuk dengan Google", google, enabled = !busy)
        LegalLinksNotice("Dengan masuk, kamu menyetujui")
    }
    GoogleLinkSheet(google)
}

/* ---------------- Register ---------------- */

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RegisterScreen() {
    val app = LocalApp.current
    val uri = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var agreed by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var fieldErrors by remember { mutableStateOf(mapOf<String, String>()) }
    val google = rememberGoogleSignIn { error = it }

    fun submit() {
        if (busy || google.busy) return
        fieldErrors = buildMap {
            if (name.trim().length < 2) put("name", "Masukkan nama lengkap.")
            if (!emailPattern.matches(email.trim())) put("email", "Masukkan email yang valid.")
            if (password.length < 8) put("password", "Minimal 8 karakter.")
            if (!agreed) put("terms", "Setujui Syarat & Ketentuan serta Kebijakan Privasi untuk mendaftar.")
        }
        if (fieldErrors.isNotEmpty()) return
        busy = true; error = null
        scope.launch {
            runCatching { app.session.signUp(name, email, password) }
                .onSuccess { app.message("Akun berhasil dibuat"); app.nav.replace(OnboardingRoute) }
                .onFailure { e -> error = signUpErrorMessage(e) }
            busy = false
        }
    }

    AuthLayout(
        "Buat akun baru",
        "Mulai belajar, berkarya, dan berkembang bersama Pintar Pintar.",
        footer = { LinkText("Sudah punya akun?", "Masuk") { app.nav.replace(LoginRoute) } },
    ) {
        FormError(error)
        PpTextField(name, { name = it.take(100); fieldErrors = fieldErrors - "name" }, label = "Nama Lengkap", placeholder = "Nama sesuai identitas", leadingIcon = Lucide.User,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next), keyboardActions = KeyboardActions(onNext = { focus.moveFocus(FocusDirection.Down) }), error = fieldErrors["name"])
        PpTextField(email, { email = it.take(254); fieldErrors = fieldErrors - "email" }, label = "Email", placeholder = "nama@email.com", leadingIcon = Lucide.Mail,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next), keyboardActions = KeyboardActions(onNext = { focus.moveFocus(FocusDirection.Down) }), error = fieldErrors["email"])
        PpTextField(password, { password = it.take(128); fieldErrors = fieldErrors - "password" }, label = "Kata Sandi", placeholder = "Minimal 8 karakter", leadingIcon = Lucide.Lock, password = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { focus.clearFocus(); submit() }), error = fieldErrors["password"])
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val c = Pp.colors
                val invalid = fieldErrors.containsKey("terms")
                Box(
                    Modifier
                        .padding(top = 2.dp)
                        .size(22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (agreed) c.primary else c.surface)
                        .border(2.dp, if (agreed) c.primary else if (invalid) c.danger else c.border, RoundedCornerShape(6.dp))
                        .pressable({ agreed = !agreed; fieldErrors = fieldErrors - "terms" }, role = Role.Checkbox, label = "Setujui Syarat dan Ketentuan serta Kebijakan Privasi")
                        .semantics { toggleableState = ToggleableState(agreed) },
                    contentAlignment = Alignment.Center,
                ) { if (agreed) Icon(Lucide.Check, null, tint = Color.White, modifier = Modifier.size(14.dp)) }
                FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Saya menyetujui", style = Pp.type.xs, color = Pp.colors.text2)
                    Text("Syarat & Ketentuan", style = Pp.type.xsStrong, color = Pp.colors.primary, modifier = Modifier.pressable({ uri.openUri(WebConfig.url("syarat")) }, role = Role.Button, label = "Baca Syarat dan Ketentuan"))
                    Text("dan", style = Pp.type.xs, color = Pp.colors.text2)
                    Text("Kebijakan Privasi", style = Pp.type.xsStrong, color = Pp.colors.primary, modifier = Modifier.pressable({ uri.openUri(WebConfig.url("privasi")) }, role = Role.Button, label = "Baca Kebijakan Privasi"))
                    Text("Pintar Pintar.", style = Pp.type.xs, color = Pp.colors.text2)
                }
            }
            fieldErrors["terms"]?.let {
                Text(it, style = Pp.type.xs, color = Pp.colors.danger, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
        }
        PpButton("Daftar", ::submit, Modifier.fillMaxWidth(), loading = busy, enabled = !google.busy)
        if (GoogleSignIn.chooseAccount != null) {
            GoogleSignInButton("Daftar dengan Google", google, enabled = !busy)
            // Continuing with Google is the consent, as on the web; the checkbox above is for the form only.
            LegalLinksNotice("Dengan mendaftar lewat Google, kamu menyetujui")
        }
    }
    GoogleLinkSheet(google)
}

/* ---------------- Forgot password ---------------- */

@Composable
fun ForgotPasswordScreen() {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    var email by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var sent by rememberSaveable { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AuthLayout("Reset kata sandi", "Kami kirim tautan untuk membuat kata sandi baru ke email kamu.") {
        AnimatedContent(sent, label = "forgot") { done ->
            if (done) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val (bg, fg) = toneColors(com.getmobilestack.kmp.pintar.designsystem.BadgeTone.Green)
                    Box(Modifier.size(72.dp).clip(RoundedCornerShape(24.dp)).background(bg), contentAlignment = Alignment.Center) { Icon(Lucide.MailCheck, null, tint = fg, modifier = Modifier.size(32.dp)) }
                    PpText("Cek email kamu", Pp.type.h3, heading = true)
                    Text("Jika ${email.trim()} terdaftar, tautan reset sudah dikirim. Buka tautan itu untuk membuat kata sandi baru.", style = Pp.type.sm, color = Pp.colors.text2, textAlign = TextAlign.Center)
                    PpButton(if (app.session.isSignedIn) "Kembali" else "Kembali ke Masuk", { app.nav.back() }, Modifier.fillMaxWidth(), variant = PpButtonVariant.Soft)
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    FormError(error)
                    PpTextField(email, { email = it.take(254); error = null }, label = "Email", placeholder = "nama@email.com", leadingIcon = Lucide.Mail, keyboardType = KeyboardType.Email)
                    PpButton("Kirim Tautan Reset", {
                        if (!emailPattern.matches(email.trim())) { error = "Masukkan email yang valid."; return@PpButton }
                        busy = true
                        scope.launch {
                            runCatching { app.graph.account.requestPasswordReset(email.trim()) }
                                .onSuccess { sent = true }
                                .onFailure { error = passwordResetRequestErrorMessage(it) }
                            busy = false
                        }
                    }, Modifier.fillMaxWidth(), loading = busy, icon = Lucide.KeyRound)
                }
            }
        }
    }
}
