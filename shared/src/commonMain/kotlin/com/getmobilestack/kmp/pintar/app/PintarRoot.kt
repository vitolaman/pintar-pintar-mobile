package com.getmobilestack.kmp.pintar.app

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.composables.icons.lucide.BookOpen
import com.composables.icons.lucide.Briefcase
import com.composables.icons.lucide.CircleAlert
import com.composables.icons.lucide.CircleCheck
import com.composables.icons.lucide.CircleUserRound
import com.composables.icons.lucide.House
import com.composables.icons.lucide.LayoutDashboard
import com.composables.icons.lucide.LayoutGrid
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Menu
import com.composables.icons.lucide.MessagesSquare
import com.composables.icons.lucide.Package
import com.composables.icons.lucide.ReceiptText
import com.composables.icons.lucide.Users
import com.composables.icons.lucide.Wallet
import com.getmobilestack.kmp.pintar.account.SessionStore
import com.getmobilestack.kmp.pintar.designsystem.LocalNavAnimatedScope
import com.getmobilestack.kmp.pintar.designsystem.LocalSharedScope
import com.getmobilestack.kmp.pintar.designsystem.NavItem
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpFloatingNavBar
import com.getmobilestack.kmp.pintar.designsystem.PpShapes
import com.getmobilestack.kmp.pintar.designsystem.PpTheme
import com.getmobilestack.kmp.pintar.feature.account.accountGraph
import com.getmobilestack.kmp.pintar.feature.auth.authGraph
import com.getmobilestack.kmp.pintar.feature.community.communityGraph
import com.getmobilestack.kmp.pintar.feature.discover.discoverGraph
import com.getmobilestack.kmp.pintar.feature.learning.learningGraph
import com.getmobilestack.kmp.pintar.feature.merchant.merchantGraph
import com.getmobilestack.kmp.pintar.feature.mentor.mentorGraph
import com.getmobilestack.kmp.pintar.ui.createApiClient
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.reflect.KClass

/** Everything a screen needs: repositories, session, navigation and snackbar messages. */
class AppScope(
    val graph: AppGraph,
    val session: SessionController,
    val nav: Navigator,
    private val snackbar: SnackbarHostState,
    private val scope: CoroutineScope,
) {
    /** Shows a short confirmation above the bottom bar. */
    fun message(text: String) = show(SnackbarMessage(text, isError = false))

    /** Shows a short problem notice above the bottom bar, with an alert icon instead of a check. */
    fun alert(text: String) = show(SnackbarMessage(text, isError = true))

    /** Shows the Indonesian sentence for a failed action ([userMessage]). */
    fun failure(error: Throwable, fallback: String = GENERIC_MESSAGE) = alert(userMessage(error, fallback))

    private fun show(visuals: SnackbarMessage) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(visuals)
        }
    }

    /** Bumped after blocking/unblocking a user so community and discussion screens re-fetch filtered feeds. */
    var moderationRevision by mutableIntStateOf(0)
        private set

    fun notifyModerationChanged() { moderationRevision += 1 }

    /** Token for calls that need sign-in; opens the login screen and returns null when signed out. */
    fun requireToken(): String? = session.token ?: run { nav.open(LoginRoute); null }
}

val LocalApp = staticCompositionLocalOf<AppScope> { error("PintarRoot is missing") }

private class SnackbarMessage(override val message: String, val isError: Boolean) : SnackbarVisuals {
    override val actionLabel: String? = null
    override val withDismissAction = false
    override val duration = SnackbarDuration.Short
}

class Navigator(val controller: NavHostController) {
    fun open(route: Any) = controller.navigate(route) { launchSingleTop = true }
    fun back() { if (!controller.popBackStack()) Unit }
    fun replace(route: Any) {
        controller.navigate(route) {
            controller.currentBackStackEntry?.destination?.route?.let { popUpTo(it) { inclusive = true } }
            launchSingleTop = true
        }
    }

    /** First tab of the workspace currently shown; tab switches pop back to it. */
    var root: Any = PortalRoute
        private set

    /** Bottom-bar switch: keeps each tab's back stack and state. */
    fun switchTab(route: Any) = controller.navigate(route) {
        popUpTo(root) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }

    /** Clears the stack and shows a workspace's first tab (after sign-in or a workspace switch). */
    fun resetTo(route: Any) {
        root = route
        controller.navigate(route) {
            popUpTo(0) { inclusive = true }
            launchSingleTop = true
        }
    }
}

private class Tab(val item: NavItem, val route: Any, val type: KClass<*>)

private val learnerTabs = listOf(
    Tab(NavItem("portal", Lucide.LayoutGrid, "Portal Saya"), PortalRoute, PortalRoute::class),
    Tab(NavItem("community", Lucide.Users, "Komunitas"), CommunityRoute, CommunityRoute::class),
    Tab(NavItem("career", Lucide.Briefcase, "Karir"), JobsRoute, JobsRoute::class),
    Tab(NavItem("account", Lucide.CircleUserRound, "Akun"), AccountRoute, AccountRoute::class),
)
private val merchantTabs = listOf(
    Tab(NavItem("m-dashboard", Lucide.LayoutDashboard, "Dashboard"), MerchantDashboardRoute, MerchantDashboardRoute::class),
    Tab(NavItem("m-sales", Lucide.ReceiptText, "Penjualan"), MerchantSalesRoute, MerchantSalesRoute::class),
    Tab(NavItem("m-products", Lucide.Package, "Produk"), MerchantProductsRoute, MerchantProductsRoute::class),
    Tab(NavItem("m-balance", Lucide.Wallet, "Saldo"), MerchantBalanceRoute, MerchantBalanceRoute::class),
    Tab(NavItem("m-more", Lucide.Menu, "Lainnya"), MerchantMoreRoute, MerchantMoreRoute::class),
)
private val mentorTabs = listOf(
    Tab(NavItem("t-home", Lucide.House, "Beranda"), MentorHomeRoute, MentorHomeRoute::class),
    Tab(NavItem("t-classes", Lucide.BookOpen, "Kelas"), MentorClassesRoute, MentorClassesRoute::class),
    Tab(NavItem("t-discussion", Lucide.MessagesSquare, "Diskusi"), MentorDiscussionRoute, MentorDiscussionRoute::class),
    Tab(NavItem("t-applications", Lucide.Briefcase, "Lamaran"), MentorApplicationsRoute, MentorApplicationsRoute::class),
    Tab(NavItem("t-account", Lucide.CircleUserRound, "Akun"), MentorAccountRoute, MentorAccountRoute::class),
)

private fun tabsFor(workspace: Workspace) = when (workspace) {
    Workspace.Learner -> learnerTabs
    Workspace.Merchant -> merchantTabs
    Workspace.Mentor -> mentorTabs
}

/** First screen of a workspace. */
fun rootOf(workspace: Workspace): Any = tabsFor(workspace).first().route

private val allTabTypes = (learnerTabs + merchantTabs + mentorTabs).map { it.type }
private fun NavDestination?.isTab() = this != null && allTabTypes.any { hasRoute(it) }

/* Design B motion: spring scale-in for pushes ("container transform" feel), fade-through between tabs. */
private val pushSpring = spring<Float>(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
private fun AnimatedContentTransitionScope<NavBackStackEntry>.tabSwitch() = initialState.destination.isTab() && targetState.destination.isTab()
private val enter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
    if (tabSwitch()) fadeIn(tween(220, delayMillis = 60)) else scaleIn(pushSpring, initialScale = 0.9f) + fadeIn(tween(220))
}
private val exit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
    if (tabSwitch()) fadeOut(tween(120)) else scaleOut(tween(300), targetScale = 0.96f) + fadeOut(tween(300), targetAlpha = 0.3f)
}
private val popEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
    scaleIn(tween(300), initialScale = 0.96f) + fadeIn(tween(250), initialAlpha = 0.3f)
}
private val popExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
    scaleOut(tween(260), targetScale = 0.9f) + fadeOut(tween(220))
}

/** Registers a screen and exposes its animated scope for shared-element covers. */
inline fun <reified T : Any> NavGraphBuilder.screen(noinline content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit) {
    composable<T> { entry ->
        CompositionLocalProvider(LocalNavAnimatedScope provides this) { content(entry) }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun PintarRoot(sessionStore: SessionStore, preferences: PreferenceStore) {
    val appScope = remember { CoroutineScope(SupervisorJob() + Dispatchers.Main) }
    val graph = remember { AppGraph(createApiClient()) }
    DisposableEffect(Unit) { onDispose { graph.client.close(); appScope.cancel() } }
    val session = remember {
        SessionController(sessionStore, preferences, graph.account, appScope).also { graph.client.reportRejectedTokens(it::onUnauthorized) }
    }
    val controller = rememberNavController()
    val navigator = remember(controller) { Navigator(controller) }
    val snackbar = remember { SnackbarHostState() }
    val uiScope = rememberCoroutineScope()
    val app = remember(navigator) { AppScope(graph, session, navigator, snackbar, uiScope) }
    val theme by session.theme.collectAsState()
    val workspace by session.workspace.collectAsState()
    val hazeState = remember { HazeState() }

    PpTheme(theme) {
        CompositionLocalProvider(LocalApp provides app) {
            Box(Modifier.fillMaxSize().background(Pp.colors.bg)) {
                SharedTransitionLayout(Modifier.fillMaxSize().haze(hazeState)) {
                    CompositionLocalProvider(LocalSharedScope provides this) {
                        NavHost(
                            navController = controller,
                            startDestination = PortalRoute,
                            enterTransition = enter,
                            exitTransition = exit,
                            popEnterTransition = popEnter,
                            popExitTransition = popExit,
                        ) {
                            discoverGraph()
                            authGraph()
                            learningGraph()
                            communityGraph()
                            accountGraph()
                            merchantGraph()
                            mentorGraph()
                        }
                    }
                }
                LaunchedEffect(workspace) { if (navigator.root != rootOf(workspace)) navigator.resetTo(rootOf(workspace)) }
                // Expired session: back to the learner area if needed, then sign-in on top of the current screen;
                // signing in pops back to it (and to the saved workspace).
                LaunchedEffect(session) {
                    session.expired.collect {
                        if (navigator.root != PortalRoute) navigator.resetTo(PortalRoute)
                        navigator.open(LoginRoute)
                        app.alert(SESSION_EXPIRED_MESSAGE)
                    }
                }
                val entry by controller.currentBackStackEntryAsState()
                val tabs = tabsFor(workspace)
                val current = tabs.firstOrNull { tab -> entry?.destination?.hasRoute(tab.type) == true }
                AnimatedVisibility(
                    visible = current != null,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    enter = slideInVertically(spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn(),
                    exit = slideOutVertically(tween(200)) { it } + fadeOut(tween(150)),
                ) {
                    PpFloatingNavBar(
                        items = tabs.map { it.item },
                        selectedKey = current?.item?.key ?: tabs.first().item.key,
                        onSelect = { selected -> tabs.first { it.item.key == selected.key }.let { navigator.switchTab(it.route) } },
                        hazeState = hazeState,
                    )
                }
                SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = if (current != null) 96.dp else 24.dp)) { data ->
                    Row(
                        Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(PpShapes.cardSmall).background(Color(0xFF0F172A)).padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val isError = (data.visuals as? SnackbarMessage)?.isError == true
                        Icon(if (isError) Lucide.CircleAlert else Lucide.CircleCheck, null, tint = if (isError) Color(0xFFF87171) else Color(0xFF4ADE80), modifier = Modifier.size(20.dp))
                        Text(data.visuals.message, style = Pp.type.sm, color = Color.White, modifier = Modifier.padding(start = 10.dp))
                    }
                }
                // Cold-start splash only: saved state keeps it from replaying after rotation or process restore.
                var splashDone by rememberSaveable { mutableStateOf(false) }
                AnimatedVisibility(!splashDone, enter = EnterTransition.None, exit = fadeOut(tween(320)) + scaleOut(tween(320), targetScale = 1.04f)) {
                    PintarSplash(onFinished = { splashDone = true })
                }
            }
        }
    }
}
