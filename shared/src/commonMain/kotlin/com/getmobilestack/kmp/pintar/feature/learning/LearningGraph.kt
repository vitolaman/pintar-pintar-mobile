package com.getmobilestack.kmp.pintar.feature.learning

import androidx.navigation.NavGraphBuilder
import com.getmobilestack.kmp.pintar.app.*

/** Routes owned by this feature. */
fun NavGraphBuilder.learningGraph() {
    screen<PortalRoute> { PlaceholderScreen("Portal Saya", showBack = false) }
    screen<LearnRoute> { PlaceholderScreen("Belajar") }
    screen<OwnedProductRoute> { PlaceholderScreen("Produk Saya") }
    screen<AssignmentsRoute> { PlaceholderScreen("Tugas") }
    screen<QuizRoute> { PlaceholderScreen("Quiz") }
    screen<MeetingRoute> { PlaceholderScreen("Sesi Live") }
}
