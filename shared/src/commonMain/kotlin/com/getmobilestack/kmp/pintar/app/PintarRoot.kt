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
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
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
import com.getmobilestack.kmp.pintar.account.SavedAccountStore
import com.getmobilestack.kmp.pintar.account.SessionStore
import com.getmobilestack.kmp.pintar.account.otherAccounts
import com.getmobilestack.kmp.pintar.designsystem.LocalNavAnimatedScope
import com.getmobilestack.kmp.pintar.designsystem.LocalSharedScope
import com.getmobilestack.kmp.pintar.designsystem.LocalSplashShown
import com.getmobilestack.kmp.pintar.designsystem.NavItem
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpFloatingNavBar
import com.getmobilestack.kmp.pintar.designsystem.PpShapes
import com.getmobilestack.kmp.pintar.designsystem.PpTheme
import com.getmobilestack.kmp.pintar.feature.account.ProfileDestination
import com.getmobilestack.kmp.pintar.feature.account.ProfileMenuOverlay
import com.getmobilestack.kmp.pintar.feature.account.accountGraph
import com.getmobilestack.kmp.pintar.feature.account.destinationOf
import com.getmobilestack.kmp.pintar.feature.account.profileMenuAvailable
import com.getmobilestack.kmp.pintar.feature.account.profileMenuEntries
import com.getmobilestack.kmp.pintar.feature.auth.authGraph
import com.getmobilestack.kmp.pintar.feature.community.communityGraph
import com.getmobilestack.kmp.pintar.feature.discover.discoverGraph
import com.getmobilestack.kmp.pintar.feature.learning.learningGraph
import com.getmobilestack.kmp.pintar.feature.merchant.merchantGraph
import com.getmobilestack.kmp.pintar.feature.mentor.mentorGraph
import com.getmobilestack.kmp.pintar.notifications.PushTokenController
import com.getmobilestack.kmp.pintar.ui.createApiClient
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.cancellation.CancellationException
import kotlin.reflect.KClass

/** Everything a screen needs: repositories, session, navigation and snackbar messages. */
class AppScope(
    val graph: AppGraph,
    val session: SessionController,
    val nav: Navigator,
    private val snackbar: SnackbarHostState,
    private val scope: CoroutineScope,
    private val pushTokens: PushTokenController,
) {
    private var signingOut = false

    /** Shows a short confirmation above the bottom bar. */
    fun message(text: String) = show(SnackbarMessage(text, isError = false))

    /** Shows a short problem notice above the bottom bar, with an alert icon instead of a check. */
    fun alert(text: String) = show(SnackbarMessage(text, isError = true))

    /** Shows the Indonesian sentence for a failed action ([userMessage]). */
    fun failure(error: Throwable, fallback: String = GENERIC_MESSAGE) {
        // Leaving a screen cancels its running action. That is not a failure, and the request may have succeeded.
        if (error is CancellationException) return
        alert(userMessage(error, fallback))
    }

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

    /** Unread companion notification count shown on the bell icon across all workspaces. */
    var unreadNotifications by mutableIntStateOf(0)
        private set

    fun updateUnreadNotifications(count: Int) {
        unreadNotifications = count.coerceAtLeast(0)
    }

    fun decrementUnreadNotifications() {
        if (unreadNotifications > 0) unreadNotifications -= 1
    }

    fun refreshUnreadNotifications() {
        val currentToken = session.token ?: run {
            unreadNotifications = 0
            return
        }
        scope.launch {
            runCatching { graph.notifications.unreadCount(currentToken) }
                .onSuccess { count ->
                    if (session.token == currentToken) unreadNotifications = count.coerceAtLeast(0)
                }
        }
    }

    fun markNotificationRead(notificationId: String?) {
        val id = notificationId?.trim()?.takeIf(String::isNotEmpty) ?: return
        val currentToken = session.token ?: return
        scope.launch {
            runCatching { graph.notifications.markRead(currentToken, id) }
                .onSuccess { refreshUnreadNotifications() }
        }
    }

    /** Pending deep-link target waiting for sign-in or profile load to finish. */
    var pendingDeepLink by mutableStateOf<DeepLinkTarget.InApp?>(null)
        private set

    private var pendingNotificationId: String? = null

    /**
     * Routes an incoming App Link, Universal Link, notification tap, or in-app inbox item.
     * Transactional/excluded URLs are always handed off to the external browser.
     */
    fun handleExternalLink(
        rawTarget: String,
        notificationId: String? = null,
        openUrlFallback: ((String) -> Unit)? = null,
    ) {
        val cleanNotificationId = notificationId?.trim()?.takeIf(String::isNotEmpty)
        if (cleanNotificationId != null) {
            if (session.isSignedIn) {
                decrementUnreadNotifications()
                markNotificationRead(cleanNotificationId)
            } else {
                pendingNotificationId = cleanNotificationId
            }
        }

        when (val target = DeepLinkMapper.resolve(rawTarget)) {
            DeepLinkTarget.Ignored -> Unit
            is DeepLinkTarget.OpenInBrowser -> {
                if (!PlatformPush.openExternalBrowser(target.url)) {
                    openUrlFallback?.invoke(target.url)
                }
            }
            is DeepLinkTarget.InApp -> {
                if (target.requiresAuth && !session.isSignedIn) {
                    pendingDeepLink = target
                    nav.open(LoginRoute)
                    message("Masuk untuk membuka halaman ini")
                } else {
                    navigateToTarget(target)
                }
            }
        }
    }

    internal fun consumePendingDeepLinkIfReady(currentDestination: NavDestination?) {
        if (!session.isSignedIn) return
        if (currentDestination?.hasRoute(LoginRoute::class) == true ||
            currentDestination?.hasRoute(RegisterRoute::class) == true ||
            currentDestination?.hasRoute(OnboardingRoute::class) == true
        ) {
            return
        }
        pendingNotificationId?.let { id ->
            pendingNotificationId = null
            markNotificationRead(id)
        }
        val target = pendingDeepLink ?: return
        if (navigateToTarget(target)) {
            pendingDeepLink = null
        }
    }

    private fun navigateToTarget(target: DeepLinkTarget.InApp): Boolean {
        if (target.workspace != Workspace.Learner) {
            val profile = session.profile.value
            if (profile == null) {
                pendingDeepLink = target
                return false
            }
            if (!session.switchWorkspace(target.workspace)) {
                session.switchWorkspace(Workspace.Learner)
                if (nav.root != PortalRoute) nav.resetTo(PortalRoute)
                alert("Akun kamu belum memiliki akses ke ruang kerja tersebut.")
                return true
            }
            val root = rootOf(target.workspace)
            if (nav.root != root) {
                nav.resetTo(root)
                if (target.route != root) {
                    if (target.isRootTab) nav.switchTab(target.route) else nav.open(target.route)
                }
            } else {
                if (target.isRootTab) nav.switchTab(target.route) else nav.open(target.route)
            }
            return true
        }

        // Also when already in the learner area: on a cold start the saved Merchant or Mentor mode is restored once the
        // profile loads, which would replace the page this link just opened.
        session.switchWorkspace(Workspace.Learner)
        if (nav.root != PortalRoute) {
            nav.resetTo(PortalRoute)
            if (target.route != PortalRoute) {
                if (target.isRootTab) nav.switchTab(target.route) else nav.open(target.route)
            }
        } else {
            if (target.isRootTab) nav.switchTab(target.route) else nav.open(target.route)
        }
        return true
    }

    /** Registers the current push token; a failed attempt is retried on the next foreground. */
    suspend fun syncPushToken() {
        if (signingOut) return
        val authToken = session.token ?: return
        val pushToken = AppExternalBridge.pushTokens.value ?: return
        runCatching { pushTokens.sync(authToken, pushToken) }
    }

    /** Unregisters the active push token BEFORE clearing the local JWT, then resets to the learner portal. */
    fun signOut(showNotice: Boolean = true) {
        if (signingOut) return
        signingOut = true
        switching?.cancel()
        val authToken = session.token
        scope.launch {
            try {
                withTimeoutOrNull(2_500L) {
                    pushTokens.unregisterBeforeSignOut(authToken, AppExternalBridge.pushTokens.value)
                }
            } finally {
                val erased = try {
                    session.signOut()
                    true
                } catch (_: IllegalStateException) {
                    false
                }
                scope.launch { runCatching { GoogleSignIn.forgetAccount() } }
                unreadNotifications = 0
                pendingDeepLink = null
                pendingNotificationId = null
                nav.resetTo(PortalRoute)
                nav.forgetTabs()
                signingOut = false
                when {
                    !erased -> alert("Data masuk belum terhapus dari HP ini. Buka ulang aplikasi, lalu keluar sekali lagi.")
                    showNotice -> message("Kamu sudah keluar")
                }
            }
        }
    }

    /** The saved account being checked for a switch, shown with a spinner in the menu. */
    var switchingAccountId by mutableStateOf<String?>(null)
        private set
    private var switching: Job? = null

    /**
     * Switches to a saved account ("Ganti akun"). The device's push registration follows the new token through
     * [syncPushToken]; the backend reassigns the device token to the account that registers it last.
     */
    fun switchAccount(id: String) {
        if (switchingAccountId != null || signingOut) return
        switchingAccountId = id
        switching = scope.launch {
            try {
                when (val result = session.switchTo(id)) {
                    is AccountSwitch.Switched -> {
                        unreadNotifications = 0
                        pendingDeepLink = null
                        pendingNotificationId = null
                        nav.resetTo(PortalRoute)
                        nav.forgetTabs()
                        message("Sekarang masuk sebagai ${result.name}")
                    }
                    AccountSwitch.Expired -> {
                        alert("Sesi akun ini sudah berakhir. Masuk lagi.")
                        nav.open(LoginRoute)
                    }
                    AccountSwitch.Failed -> alert("Gagal mengganti akun. Coba lagi.")
                    AccountSwitch.Superseded -> Unit
                }
            } finally {
                switchingAccountId = null
            }
        }
    }

    /**
     * "Tambah akun": sign-in over the current account, which stays saved. It starts from a fresh portal, so the new
     * account never lands on the previous one's screen, search or revealed balance.
     */
    fun addAccount() {
        session.switchWorkspace(Workspace.Learner)
        nav.resetTo(PortalRoute)
        nav.forgetTabs()
        nav.open(LoginRoute)
    }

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

    /** Drops the state each tab saved (search, filters, a revealed balance), so the next account starts clean. */
    fun forgetTabs() {
        (learnerTabs + merchantTabs + mentorTabs).forEach { controller.clearBackStack(it.route) }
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
    Tab(NavItem("account", Lucide.Menu, "Menu"), AccountRoute, AccountRoute::class),
)
private val merchantTabs = listOf(
    Tab(NavItem("m-dashboard", Lucide.LayoutDashboard, "Dashboard"), MerchantDashboardRoute, MerchantDashboardRoute::class),
    Tab(NavItem("m-sales", Lucide.ReceiptText, "Penjualan"), MerchantSalesRoute, MerchantSalesRoute::class),
    Tab(NavItem("m-products", Lucide.Package, "Produk"), MerchantProductsRoute, MerchantProductsRoute::class),
    Tab(NavItem("m-balance", Lucide.Wallet, "Saldo"), MerchantBalanceRoute, MerchantBalanceRoute::class),
    // The last tab of every mode opens the account menu, so it shows the same menu icon everywhere (Rexi,
    // 2026-12-17); its Lainnya page is "Menu Merchant" in that menu.
    Tab(NavItem("m-more", Lucide.Menu, "Menu"), MerchantMoreRoute, MerchantMoreRoute::class),
)
private val mentorTabs = listOf(
    Tab(NavItem("t-home", Lucide.House, "Beranda"), MentorHomeRoute, MentorHomeRoute::class),
    Tab(NavItem("t-classes", Lucide.BookOpen, "Kelas"), MentorClassesRoute, MentorClassesRoute::class),
    Tab(NavItem("t-discussion", Lucide.MessagesSquare, "Diskusi"), MentorDiscussionRoute, MentorDiscussionRoute::class),
    Tab(NavItem("t-applications", Lucide.Briefcase, "Lamaran"), MentorApplicationsRoute, MentorApplicationsRoute::class),
    Tab(NavItem("t-account", Lucide.Menu, "Menu"), MentorAccountRoute, MentorAccountRoute::class),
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
fun PintarRoot(sessionStore: SessionStore, savedAccounts: SavedAccountStore, preferences: PreferenceStore) {
    val appScope = remember { CoroutineScope(SupervisorJob() + Dispatchers.Main) }
    val graph = remember { AppGraph(createApiClient()) }
    DisposableEffect(Unit) { onDispose { graph.client.close(); appScope.cancel() } }
    val session = remember {
        SessionController(sessionStore, savedAccounts, preferences, graph.account, appScope).also { graph.client.reportRejectedTokens(it::onUnauthorized) }
    }
    val pushTokenController = remember {
        PushTokenController(
            repository = graph.notifications,
            preferences = preferences,
            platform = PlatformPush.platform,
            appId = PlatformPush.appId,
        )
    }
    val controller = rememberNavController()
    val navigator = remember(controller) { Navigator(controller) }
    val snackbar = remember { SnackbarHostState() }
    val app = remember(navigator) { AppScope(graph, session, navigator, snackbar, appScope, pushTokenController) }
    val uriHandler = LocalUriHandler.current
    val theme by session.theme.collectAsState()
    val workspace by session.workspace.collectAsState()
    val currentSession by session.session.collectAsState()
    val currentProfile by session.profile.collectAsState()
    val devicePushToken by AppExternalBridge.pushTokens.collectAsState()
    val hazeState = remember { HazeState() }

    PpTheme(theme) {
        // Cold-start splash only: saved state keeps it from replaying after rotation or process restore.
        var splashDone by rememberSaveable { mutableStateOf(false) }
        CompositionLocalProvider(LocalApp provides app, LocalSplashShown provides !splashDone) {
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
                        app.updateUnreadNotifications(0)
                        pushTokenController.clearLocalSyncState()
                        if (navigator.root != PortalRoute) navigator.resetTo(PortalRoute)
                        navigator.open(LoginRoute)
                        app.alert(SESSION_EXPIRED_MESSAGE)
                    }
                }
                LaunchedEffect(app) {
                    AppExternalBridge.navigationEvents.collect { event ->
                        app.handleExternalLink(event.rawTarget, event.notificationId) { url ->
                            runCatching { uriHandler.openUri(url) }
                        }
                    }
                }
                LaunchedEffect(currentSession?.token) {
                    val token = currentSession?.token
                    if (token == null) {
                        app.updateUnreadNotifications(0)
                        pushTokenController.clearLocalSyncState()
                    } else {
                        app.refreshUnreadNotifications()
                        PlatformPush.requestNotificationPermissionIfNeeded()
                        PlatformPush.refreshToken()
                    }
                }
                LaunchedEffect(currentSession?.token, devicePushToken) {
                    app.syncPushToken()
                }
                LaunchedEffect(app) {
                    AppExternalBridge.refreshSignals.collect {
                        if (session.isSignedIn) {
                            if (session.profile.value == null) session.refreshProfile()
                            app.refreshUnreadNotifications()
                            PlatformPush.refreshToken()
                            // An unchanged token emits nothing, so a registration that failed earlier is retried here.
                            launch { app.syncPushToken() }
                        }
                    }
                }
                val entry by controller.currentBackStackEntryAsState()
                LaunchedEffect(currentSession?.token, currentProfile, app.pendingDeepLink, entry?.destination) {
                    app.consumePendingDeepLinkIfReady(entry?.destination)
                }
                val tabs = tabsFor(workspace)
                val current = tabs.firstOrNull { tab -> entry?.destination?.hasRoute(tab.type) == true }
                var profileMenuOpen by remember { mutableStateOf(false) }
                val signedIn = currentSession != null
                val profileMenu = remember(signedIn, currentProfile, workspace) {
                    profileMenuEntries(currentProfile.takeIf { signedIn }, workspace)
                }
                val menuAvailable = profileMenuAvailable(profileMenu)
                val showProfileMenu = profileMenuOpen && current != null && menuAvailable
                val savedAccounts by session.accounts.collectAsState()
                LaunchedEffect(showProfileMenu) { if (!showProfileMenu) profileMenuOpen = false }
                // A switch or another sign-in changes the account; the menu closes on it.
                LaunchedEffect(currentSession?.token) { profileMenuOpen = false }
                ProfileMenuOverlay(
                    visible = showProfileMenu,
                    profile = currentProfile,
                    entries = profileMenu,
                    workspace = workspace,
                    otherAccounts = otherAccounts(savedAccounts, currentSession?.user?.id),
                    switchingAccountId = app.switchingAccountId,
                    onChoose = { choice ->
                        profileMenuOpen = false
                        when (val destination = destinationOf(choice, workspace)) {
                            is ProfileDestination.Tab -> navigator.switchTab(destination.route)
                            is ProfileDestination.Page -> navigator.open(destination.route)
                            is ProfileDestination.Mode -> {
                                val target = destination.workspace
                                if (session.switchWorkspace(target)) {
                                    navigator.resetTo(rootOf(target))
                                    destination.tab?.takeIf { it != rootOf(target) }?.let(navigator::switchTab)
                                } else {
                                    // The role disappeared after the profile loaded; stay in the current mode.
                                    app.alert("Akun kamu belum memiliki akses ke ruang kerja tersebut.")
                                }
                            }
                            ProfileDestination.SignOut -> app.signOut()
                        }
                    },
                    onSwitchAccount = app::switchAccount,
                    onAddAccount = {
                        profileMenuOpen = false
                        app.addAccount()
                    },
                    onDismiss = { profileMenuOpen = false },
                )
                AnimatedVisibility(
                    visible = current != null,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    enter = slideInVertically(spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn(),
                    exit = slideOutVertically(tween(200)) { it } + fadeOut(tween(150)),
                ) {
                    PpFloatingNavBar(
                        items = tabs.map { it.item },
                        selectedKey = current?.item?.key ?: tabs.first().item.key,
                        onSelect = { selected ->
                            val tab = tabs.first { it.item.key == selected.key }
                            if (tab == tabs.last() && menuAvailable) {
                                profileMenuOpen = !profileMenuOpen
                            } else {
                                profileMenuOpen = false
                                navigator.switchTab(tab.route)
                            }
                        },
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
                AnimatedVisibility(!splashDone, enter = EnterTransition.None, exit = fadeOut(tween(320)) + scaleOut(tween(320), targetScale = 1.04f)) {
                    PintarSplash(onFinished = { splashDone = true })
                }
            }
        }
    }
}
