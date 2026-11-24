package com.getmobilestack.kmp.pintar.feature.mentor

import androidx.navigation.NavGraphBuilder
import androidx.navigation.toRoute
import com.getmobilestack.kmp.pintar.app.MentorAccountRoute
import com.getmobilestack.kmp.pintar.app.MentorApplicationsRoute
import com.getmobilestack.kmp.pintar.app.MentorClassesRoute
import com.getmobilestack.kmp.pintar.app.MentorDiscussionRoute
import com.getmobilestack.kmp.pintar.app.MentorHomeRoute
import com.getmobilestack.kmp.pintar.app.MentorProfileRoute
import com.getmobilestack.kmp.pintar.app.screen

/** Routes owned by the mentor workspace. */
fun NavGraphBuilder.mentorGraph() {
    screen<MentorHomeRoute> { MentorHomeScreen() }
    screen<MentorClassesRoute> { MentorClassesScreen() }
    screen<MentorDiscussionRoute> { MentorDiscussionScreen() }
    screen<MentorApplicationsRoute> { MentorApplicationsScreen() }
    screen<MentorAccountRoute> { MentorAccountScreen() }
    screen<MentorProfileRoute> { MentorProfileScreen() }
    screen<MentorClassDiscussionRoute> { entry -> MentorClassDiscussionScreen(entry.toRoute()) }
}
