package com.example.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.MadaWindowSize
import com.example.ui.components.MadaWordmark
import com.example.ui.screens.*
import com.example.ui.theme.MadaSocialTheme

object MadaRoutes {
    const val FEED = "feed"
    const val FRIENDS = "friends"
    const val MESSENGER = "messenger"
    const val CREATORS = "creators"
    const val PROFILE = "profile"
}

private enum class BottomNavDest(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    FEED(MadaRoutes.FEED, "Accueil", Icons.Filled.Home, Icons.Outlined.Home),
    FRIENDS(MadaRoutes.FRIENDS, "Amis", Icons.Filled.People, Icons.Outlined.PeopleOutline),
    MESSENGER(MadaRoutes.MESSENGER, "Messenger", Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    CREATORS(MadaRoutes.CREATORS, "Créateurs", Icons.Filled.Stars, Icons.Outlined.Stars),
    PROFILE(MadaRoutes.PROFILE, "Profil", Icons.Filled.Person, Icons.Outlined.PersonOutline)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MadaSocialApp(viewModel: MadaSocialViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val isDarkTheme = uiState.darkThemeOverride ?: systemDark

    MadaSocialTheme(darkTheme = isDarkTheme) {
        if (uiState.currentUser == null) {
            AuthScreen(
                uiState = uiState,
                isDarkTheme = isDarkTheme,
                onToggleTheme = { viewModel.toggleDarkTheme(isDarkTheme) },
                onSignIn = viewModel::signIn,
                onSignUp = viewModel::signUp,
                onRecoverPassword = viewModel::recoverPassword,
                onSwitchSession = viewModel::switchSession,
                onClearMessages = viewModel::clearAuthMessages
            )
        } else {
            val navController = rememberNavController()
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = navBackStackEntry?.destination?.route ?: MadaRoutes.FEED
            var viewedProfileUserId by remember { mutableStateOf<String?>(null) }
            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(uiState.toastMessage) {
                uiState.toastMessage?.let { msg ->
                    snackbarHostState.showSnackbar(msg)
                    viewModel.clearToast()
                }
            }

            fun navigateToTab(route: String) {
                if (route != MadaRoutes.PROFILE) {
                    viewedProfileUserId = null
                }
                navController.navigate(route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val windowSize = when {
                    maxWidth < 600.dp -> MadaWindowSize.COMPACT
                    maxWidth < 840.dp -> MadaWindowSize.MEDIUM
                    else -> MadaWindowSize.EXPANDED
                }

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            title = { MadaWordmark() },
                            actions = {
                                IconButton(
                                    onClick = { viewModel.toggleDarkTheme(isDarkTheme) },
                                    modifier = Modifier.testTag("topbar_theme_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                        contentDescription = "Basculer mode sombre ou clair"
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        )
                    },
                    bottomBar = {
                        if (windowSize == MadaWindowSize.COMPACT) {
                            NavigationBar(
                                windowInsets = WindowInsets.navigationBars,
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                BottomNavDest.entries.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    val badgeCount = when (dest) {
                                        BottomNavDest.FRIENDS -> uiState.incomingRequests.size
                                        BottomNavDest.MESSENGER -> uiState.conversations.sumOf { it.unreadCount }
                                        else -> 0
                                    }
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(dest.route) },
                                        icon = {
                                            BadgedBox(
                                                badge = {
                                                    if (badgeCount > 0) {
                                                        Badge { Text("$badgeCount") }
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = dest.label
                                                )
                                            }
                                        },
                                        label = { Text(dest.label, maxLines = 1) },
                                        modifier = Modifier.testTag("nav_${dest.route}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (windowSize != MadaWindowSize.COMPACT) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                Spacer(modifier = Modifier.height(12.dp))
                                BottomNavDest.entries.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateToTab(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = { Text(dest.label) },
                                        modifier = Modifier.testTag("rail_${dest.route}")
                                    )
                                }
                            }
                            VerticalDivider()
                        }

                        NavHost(
                            navController = navController,
                            startDestination = MadaRoutes.FEED,
                            modifier = Modifier.weight(1f)
                        ) {
                            composable(MadaRoutes.FEED) {
                                FeedScreen(
                                    uiState = uiState,
                                    windowSize = windowSize,
                                    viewModel = viewModel,
                                    onNavigateToProfile = { userId ->
                                        viewedProfileUserId = userId
                                        navigateToTab(MadaRoutes.PROFILE)
                                    },
                                    onNavigateToCreators = {
                                        navigateToTab(MadaRoutes.CREATORS)
                                    }
                                )
                            }
                            composable(MadaRoutes.FRIENDS) {
                                FriendsScreen(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    onOpenUserProfile = { userId ->
                                        viewedProfileUserId = userId
                                        navigateToTab(MadaRoutes.PROFILE)
                                    },
                                    onOpenChatWithUser = { user ->
                                        viewModel.startChatWith(user) {
                                            navigateToTab(MadaRoutes.MESSENGER)
                                        }
                                    }
                                )
                            }
                            composable(MadaRoutes.MESSENGER) {
                                MessengerScreen(
                                    uiState = uiState,
                                    windowSize = windowSize,
                                    viewModel = viewModel
                                )
                            }
                            composable(MadaRoutes.CREATORS) {
                                MonetizationScreen(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    onOpenUserProfile = { userId ->
                                        viewedProfileUserId = userId
                                        navigateToTab(MadaRoutes.PROFILE)
                                    }
                                )
                            }
                            composable(MadaRoutes.PROFILE) {
                                ProfileScreen(
                                    uiState = uiState,
                                    viewedUserId = viewedProfileUserId,
                                    isDarkTheme = isDarkTheme,
                                    viewModel = viewModel,
                                    onClearViewedUser = { viewedProfileUserId = null },
                                    onOpenChatWithUser = { user ->
                                        viewModel.startChatWith(user) {
                                            navigateToTab(MadaRoutes.MESSENGER)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
