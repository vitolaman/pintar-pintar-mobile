package com.getmobilestack.kmp.pintar.feature.auth

import androidx.navigation.NavGraphBuilder
import com.getmobilestack.kmp.pintar.app.*

/** Routes owned by this feature. */
fun NavGraphBuilder.authGraph() {
    screen<LoginRoute> { PlaceholderScreen("Masuk") }
    screen<RegisterRoute> { PlaceholderScreen("Daftar") }
    screen<ForgotPasswordRoute> { PlaceholderScreen("Lupa Kata Sandi") }
    screen<OnboardingRoute> { PlaceholderScreen("Pilih Peran") }
}
