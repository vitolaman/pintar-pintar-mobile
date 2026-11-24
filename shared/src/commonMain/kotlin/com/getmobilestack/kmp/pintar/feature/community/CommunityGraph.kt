package com.getmobilestack.kmp.pintar.feature.community

import androidx.navigation.NavGraphBuilder
import androidx.navigation.toRoute
import com.getmobilestack.kmp.pintar.app.ApplicationsRoute
import com.getmobilestack.kmp.pintar.app.CommunityRoute
import com.getmobilestack.kmp.pintar.app.GroupRoute
import com.getmobilestack.kmp.pintar.app.JobRoute
import com.getmobilestack.kmp.pintar.app.JobsRoute
import com.getmobilestack.kmp.pintar.app.ThreadRoute
import com.getmobilestack.kmp.pintar.app.screen

/** Routes owned by the community and career feature. */
fun NavGraphBuilder.communityGraph() {
    screen<CommunityRoute> { CommunityScreen() }
    screen<GroupRoute> { entry -> GroupScreen(entry.toRoute<GroupRoute>().id) }
    screen<ThreadRoute> { entry -> ThreadScreen(entry.toRoute<ThreadRoute>().id) }
    screen<JobsRoute> { JobsScreen() }
    screen<JobRoute> { entry -> JobScreen(entry.toRoute<JobRoute>().id) }
    screen<ApplicationsRoute> { ApplicationsScreen() }
}
