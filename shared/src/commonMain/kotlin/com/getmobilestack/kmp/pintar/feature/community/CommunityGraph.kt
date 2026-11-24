package com.getmobilestack.kmp.pintar.feature.community

import androidx.navigation.NavGraphBuilder
import com.getmobilestack.kmp.pintar.app.*

/** Routes owned by this feature. */
fun NavGraphBuilder.communityGraph() {
    screen<CommunityRoute> { PlaceholderScreen("Komunitas", showBack = false) }
    screen<GroupRoute> { PlaceholderScreen("Grup") }
    screen<ThreadRoute> { PlaceholderScreen("Diskusi") }
    screen<JobsRoute> { PlaceholderScreen("Bursa Karir") }
    screen<JobRoute> { PlaceholderScreen("Lowongan") }
    screen<ApplicationsRoute> { PlaceholderScreen("Lamaran Saya") }
}
