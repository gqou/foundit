package com.leprompt.foundit.ui.navigation

import com.leprompt.foundit.ui.screens.notifications.NotificationsScreen
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBar
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import com.leprompt.foundit.data.model.ReportType
import com.leprompt.foundit.ui.AppViewModelProvider
import com.leprompt.foundit.ui.screens.activity.MyActivityScreen
import com.leprompt.foundit.ui.screens.auth.AuthViewModel
import com.leprompt.foundit.ui.screens.auth.LoginScreen
import com.leprompt.foundit.ui.screens.auth.SessionState
import com.leprompt.foundit.ui.screens.chat.ChatScreen
import com.leprompt.foundit.ui.screens.claim.ClaimScreen
import com.leprompt.foundit.ui.screens.create.CreateReportScreen
import com.leprompt.foundit.ui.screens.detail.ReportDetailScreen
import com.leprompt.foundit.ui.screens.feed.FeedScreen
import com.leprompt.foundit.ui.screens.handover.HandoverScreen
import com.leprompt.foundit.ui.screens.moderation.ModerationScreen
import com.leprompt.foundit.ui.screens.profile.ProfileScreen
import com.leprompt.foundit.ui.theme.FoundIt
import com.leprompt.foundit.work.NotificationHelper
import androidx.navigation.NavDeepLinkRequest
import androidx.core.util.Consumer
import androidx.compose.runtime.DisposableEffect
import androidx.activity.compose.LocalActivity
import androidx.activity.ComponentActivity
import android.content.Intent

private data class Tab(val screen: Screen, val label: String, val icon: ImageVector, val selectedIcon: ImageVector)

private val TABS = listOf(
    Tab(Screen.Feed, "Temukan", Icons.Outlined.Explore, Icons.Rounded.Explore),
    Tab(Screen.Activity, "Aktivitas", Icons.Outlined.Inbox, Icons.Rounded.Inbox),
    Tab(Screen.Profile, "Profil", Icons.Outlined.Person, Icons.Rounded.Person),
)

private const val MOTION_MS = 300
private val easing = FastOutSlowInEasing

private val push: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
    if (initialState.isTab() && targetState.isTab()) fadeIn(tween(180))
    else slideInHorizontally(tween(MOTION_MS, easing = easing)) { it / 8 } + fadeIn(tween(MOTION_MS))
}
private val pushExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
    if (initialState.isTab() && targetState.isTab()) fadeOut(tween(180))
    else slideOutHorizontally(tween(MOTION_MS, easing = easing)) { -it / 8 } + fadeOut(tween(MOTION_MS / 2))
}
private val popEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
    slideInHorizontally(tween(MOTION_MS, easing = easing)) { -it / 8 } + fadeIn(tween(MOTION_MS))
}
private val popExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
    slideOutHorizontally(tween(MOTION_MS, easing = easing)) { it / 8 } + fadeOut(tween(MOTION_MS / 2))
}

private fun NavBackStackEntry.isTab() = TABS.any { it.screen.route == destination.route }

@Composable
fun FoundItApp(authViewModel: AuthViewModel) {
    val session by authViewModel.session.collectAsStateWithLifecycle()
    if (session == SessionState.LOADING) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        return
    }
    val navController = rememberNavController()
    val startRoute = remember { if (session == SessionState.LOGGED_IN) Screen.Feed.route else Screen.Login.route }

    LaunchedEffect(session) {
        val current = navController.currentBackStackEntry?.destination?.route
        when {
            session == SessionState.LOGGED_OUT && current != Screen.Login.route ->
                navController.navigate(Screen.Login.route) { popUpTo(0) { inclusive = true } }
            session == SessionState.LOGGED_IN && current == Screen.Login.route ->
                navController.navigate(Screen.Feed.route) { popUpTo(0) { inclusive = true } }
        }
    }

    if (session == SessionState.LOGGED_IN) {
        NotificationPermissionRequest()
        OpenIncomingLinks(navController)
    }

    val backStack by navController.currentBackStackEntryAsState()
    val showTabs = backStack?.isTab() == true
    val showActivity by authViewModel.showActivity.collectAsStateWithLifecycle()

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val bottomPadding = PaddingValues(bottom = if (showTabs) 80.dp else 0.dp)
        FoundItNavHost(navController, startRoute, authViewModel, bottomPadding)
        if (showTabs) {
            TabBar(
                tabs = if (showActivity) TABS else TABS.filterNot { it.screen == Screen.Activity },
                currentRoute = backStack?.destination?.route,
                onSelect = { screen -> navController.navigateToTab(screen) },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

/** Notifikasi yang diketuk saat aplikasi masih terbuka datang lewat onNewIntent, bukan lewat NavHost. */
@Composable
private fun OpenIncomingLinks(navController: NavHostController) {
    val activity = LocalActivity.current as? ComponentActivity ?: return
    DisposableEffect(activity, navController) {
        val listener = Consumer<Intent> { intent ->
            val request = intent.data?.let { NavDeepLinkRequest.Builder.fromUri(it).build() }
            if (request != null && navController.graph.hasDeepLink(request)) navController.navigate(request)
        }
        activity.addOnNewIntentListener(listener)
        onDispose { activity.removeOnNewIntentListener(listener) }
    }
}

private fun NavHostController.navigateToTab(screen: Screen) = navigate(screen.route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

@Composable
private fun FoundItNavHost(
    navController: NavHostController,
    startRoute: String,
    authViewModel: AuthViewModel,
    tabPadding: PaddingValues,
) {
    val factory = AppViewModelProvider.Factory
    val back: () -> Unit = { navController.popBackStack() }
    val openReport: (Long) -> Unit = { navController.navigate(Screen.ReportDetail.createRoute(it)) }
    val openChat: (Long) -> Unit = { navController.navigate(Screen.Chat.createRoute(it)) }
    val openHandover: (Long) -> Unit = { navController.navigate(Screen.Handover.createRoute(it)) }

    NavHost(
        navController = navController,
        startDestination = startRoute,
        enterTransition = push,
        exitTransition = pushExit,
        popEnterTransition = popEnter,
        popExitTransition = popExit,
    ) {
        composable(Screen.Login.route) {
            LoginScreen(authViewModel)
        }
        composable(Screen.Feed.route) {
            FeedScreen(
                viewModel = viewModel(factory = factory),
                contentPadding = tabPadding,
                onOpenReport = openReport,
                onOpenNotifications = { navController.navigate(Screen.Notifications.route) },
                onCreate = { type -> navController.navigate(Screen.CreateReport.createRoute(type)) },
            )
        }
        composable(Screen.Activity.route) {
            MyActivityScreen(
                viewModel = viewModel(factory = factory),
                contentPadding = tabPadding,
                onOpenReport = openReport,
                onChat = openChat,
                onHandover = openHandover,
            )
        }
        composable(Screen.Profile.route) {
            ProfileScreen(
                viewModel = viewModel(factory = factory),
                contentPadding = tabPadding,
                onOpenModeration = { navController.navigate(Screen.Moderation.route) },
            )
        }
        composable(
            Screen.CreateReport.route,
            arguments = listOf(
                navArgument(Screen.CreateReport.ARG_TYPE) {
                    type = NavType.StringType
                    defaultValue = ReportType.LOST.name
                },
                navArgument(Screen.CreateReport.ARG_LOST_ID) {
                    type = NavType.LongType
                    defaultValue = -1L
                },
                navArgument(Screen.CreateReport.ARG_EDIT_ID) {
                    type = NavType.LongType
                    defaultValue = -1L
                },
            ),
        ) { entry ->
            val isEditing = (entry.arguments?.getLong(Screen.CreateReport.ARG_EDIT_ID) ?: -1L) > 0
            CreateReportScreen(
                viewModel = viewModel(factory = factory),
                onClose = back,
                onSaved = { id ->
                    if (isEditing) back()
                    else navController.navigate(Screen.ReportDetail.createRoute(id)) {
                        popUpTo(Screen.CreateReport.route) { inclusive = true }
                    }
                },
            )
        }
        composable(
            Screen.ReportDetail.route,
            arguments = listOf(navArgument(Screen.ReportDetail.ARG_ID) { type = NavType.LongType }),
            deepLinks = listOf(navDeepLink { uriPattern = "${NotificationHelper.DEEP_LINK_BASE}/report/{${Screen.ReportDetail.ARG_ID}}" }),
        ) {
            ReportDetailScreen(
                viewModel = viewModel(factory = factory),
                onBack = back,
                onClaim = { navController.navigate(Screen.Claim.createRoute(it)) },
                onFound = { navController.navigate(Screen.CreateReport.answerRoute(it)) },
                onEdit = { navController.navigate(Screen.CreateReport.editRoute(it)) },
                onOpenReport = openReport,
                onChat = openChat,
                onHandover = openHandover,
            )
        }
        composable(
            Screen.Claim.route,
            arguments = listOf(navArgument(Screen.Claim.ARG_ID) { type = NavType.LongType }),
        ) {
            ClaimScreen(viewModel = viewModel(factory = factory), onBack = back, onDone = back)
        }
        composable(
            Screen.Chat.route,
            arguments = listOf(navArgument(Screen.Chat.ARG_ID) { type = NavType.LongType }),
            deepLinks = listOf(navDeepLink { uriPattern = "${NotificationHelper.DEEP_LINK_BASE}/chat/{${Screen.Chat.ARG_ID}}" }),
        ) {
            ChatScreen(viewModel = viewModel(factory = factory), onBack = back, onHandover = openHandover)
        }
        composable(
            Screen.Handover.route,
            arguments = listOf(navArgument(Screen.Handover.ARG_ID) { type = NavType.LongType }),
            deepLinks = listOf(navDeepLink { uriPattern = "${NotificationHelper.DEEP_LINK_BASE}/handover/{${Screen.Handover.ARG_ID}}" }),
        ) {
            HandoverScreen(viewModel = viewModel(factory = factory), onBack = back)
        }
        composable(Screen.Notifications.route) {
            NotificationsScreen(viewModel = viewModel(factory = factory), onBack = back, onOpenReport = openReport, onHandover = openHandover, onChat = openChat)
        }
        composable(Screen.Moderation.route) {
            ModerationScreen(viewModel = viewModel(factory = factory), onBack = back, onOpenReport = openReport)
        }
    }
}

@Composable
private fun TabBar(tabs: List<Tab>, currentRoute: String?, onSelect: (Screen) -> Unit, modifier: Modifier = Modifier) {
    NavigationBar(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp,
    ) {
        tabs.forEach { tab ->
            val selected = currentRoute == tab.screen.route
            NavigationBarItem(
                selected = selected,
                onClick = { onSelect(tab.screen) },
                icon = { Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = null) },
                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onSurface,
                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                    indicatorColor = FoundIt.colors.fill,
                    unselectedIconColor = FoundIt.colors.secondaryLabel,
                    unselectedTextColor = FoundIt.colors.secondaryLabel,
                ),
            )
        }
    }
}

@Composable
private fun NotificationPermissionRequest() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }
}

