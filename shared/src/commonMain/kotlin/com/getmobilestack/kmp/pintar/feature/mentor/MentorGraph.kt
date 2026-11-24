package com.getmobilestack.kmp.pintar.feature.mentor

import androidx.navigation.NavGraphBuilder
import com.getmobilestack.kmp.pintar.app.*

/** Routes owned by this feature. */
fun NavGraphBuilder.mentorGraph() {
    screen<MentorHomeRoute> { PlaceholderScreen("Beranda Mentor", showBack = false) }
    screen<MentorClassesRoute> { PlaceholderScreen("Kelas", showBack = false) }
    screen<MentorDiscussionRoute> { PlaceholderScreen("Diskusi", showBack = false) }
    screen<MentorApplicationsRoute> { PlaceholderScreen("Lamaran", showBack = false) }
    screen<MentorAccountRoute> { PlaceholderScreen("Akun Mentor", showBack = false) }
    screen<MentorProfileRoute> { PlaceholderScreen("Profil Mentor") }
}
