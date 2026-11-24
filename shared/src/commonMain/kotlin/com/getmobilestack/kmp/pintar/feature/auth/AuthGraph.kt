package com.getmobilestack.kmp.pintar.feature.auth

import androidx.navigation.NavGraphBuilder
import com.getmobilestack.kmp.pintar.app.ForgotPasswordRoute
import com.getmobilestack.kmp.pintar.app.LoginRoute
import com.getmobilestack.kmp.pintar.app.OnboardingRoute
import com.getmobilestack.kmp.pintar.app.RegisterRoute
import com.getmobilestack.kmp.pintar.app.screen

/** Routes owned by the auth feature: sign-in, sign-up, password reset and onboarding. */
fun NavGraphBuilder.authGraph() {
    screen<LoginRoute> { LoginScreen() }
    screen<RegisterRoute> { RegisterScreen() }
    screen<ForgotPasswordRoute> { ForgotPasswordScreen() }
    screen<OnboardingRoute> { OnboardingScreen() }
}
