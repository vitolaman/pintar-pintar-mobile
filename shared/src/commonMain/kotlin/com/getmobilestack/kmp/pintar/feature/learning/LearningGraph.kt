package com.getmobilestack.kmp.pintar.feature.learning

import androidx.navigation.NavGraphBuilder
import androidx.navigation.toRoute
import com.getmobilestack.kmp.pintar.app.AssignmentsRoute
import com.getmobilestack.kmp.pintar.app.LearnRoute
import com.getmobilestack.kmp.pintar.app.MeetingRoute
import com.getmobilestack.kmp.pintar.app.OwnedProductRoute
import com.getmobilestack.kmp.pintar.app.PortalRoute
import com.getmobilestack.kmp.pintar.app.QuizRoute
import com.getmobilestack.kmp.pintar.app.screen

/** Routes owned by the learning feature. */
fun NavGraphBuilder.learningGraph() {
    screen<PortalRoute> { PortalScreen() }
    screen<LearnRoute> { entry ->
        val route = entry.toRoute<LearnRoute>()
        if (route.kind == "digital") OwnedProductScreen(route.id) else LearnScreen(route.id, route.kind)
    }
    screen<OwnedProductRoute> { entry -> OwnedProductScreen(entry.toRoute<OwnedProductRoute>().id) }
    screen<AssignmentsRoute> { entry -> entry.toRoute<AssignmentsRoute>().let { AssignmentsScreen(it.classId, it.title) } }
    screen<AssignmentDetailRoute> { entry -> entry.toRoute<AssignmentDetailRoute>().let { AssignmentDetailScreen(it.classId, it.assignmentId) } }
    screen<QuizRoute> { entry -> entry.toRoute<QuizRoute>().let { QuizScreen(it.classId, it.assignmentId) } }
    screen<MeetingRoute> { entry -> MeetingScreen(entry.toRoute<MeetingRoute>().meetingId) }
}
