package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WorkHistory
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WorkHistory
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.configureAppCheck
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.FirestoreRepository
import com.example.ui.MainViewModel
import com.example.ui.UiState
import com.example.ui.screens.ApplicationsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ResultsScreen
import com.example.ui.screens.StartScreen
import com.example.ui.theme.WazifatiTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private const val ROUTE_START = "start"
private const val ROUTE_RESULTS = "results"
private const val ROUTE_APPLICATIONS = "applications"
private const val ROUTE_PROFILE = "profile"

private data class NavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NAV_TABS = listOf(
    NavTab(
        route = ROUTE_START,
        labelRes = R.string.nav_search,
        selectedIcon = Icons.Filled.Search,
        unselectedIcon = Icons.Outlined.Search,
        testTag = "nav_tab_search"
    ),
    NavTab(
        route = ROUTE_APPLICATIONS,
        labelRes = R.string.nav_applications,
        selectedIcon = Icons.Filled.WorkHistory,
        unselectedIcon = Icons.Outlined.WorkHistory,
        testTag = "nav_tab_applications"
    ),
    NavTab(
        route = ROUTE_PROFILE,
        labelRes = R.string.nav_profile,
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.Person,
        testTag = "nav_tab_profile"
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            WazifatiTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    AppContent()
                }
            }
        }
    }
}

@Composable
private fun AppContent() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        val uid = user.uid
        key(uid) {
            val viewModel: MainViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        MainViewModel(
                            repository = FirestoreRepository(db),
                            currentUserId = uid,
                            userDisplayName = user.displayName.orEmpty(),
                            userEmail = user.email.orEmpty()
                        )
                    }
                }
            )
            WazifatiApp(viewModel = viewModel)
        }
    }
}

@Composable
private fun WazifatiApp(viewModel: MainViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val searchConfig by viewModel.searchConfig.collectAsStateWithLifecycle()
    val doneTaskKeys by viewModel.doneTaskKeys.collectAsStateWithLifecycle()
    val applicationsState by viewModel.applicationsState.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val mutationError by viewModel.mutationError.collectAsStateWithLifecycle()
    val coverLetterAiState by viewModel.coverLetterAiState.collectAsStateWithLifecycle()
    val interviewPrepState by viewModel.interviewPrepState.collectAsStateWithLifecycle()
    val coachAdviceState by viewModel.coachAdviceState.collectAsStateWithLifecycle()
    val outreachAiStates by viewModel.outreachAiStates.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(mutationError) {
        val msg = mutationError
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMutationError()
        }
    }

    val applicationsCount = (applicationsState as? UiState.Success)?.data?.size ?: 0

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        NAV_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route ||
                                (tab.route == ROUTE_START && currentRoute == ROUTE_RESULTS)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                modifier = Modifier.testTag(tab.testTag),
                                icon = {
                                    TabIcon(
                                        tab = tab,
                                        selected = selected,
                                        applicationsCount = applicationsCount
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.secondary
                                )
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
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        NAV_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route ||
                                (tab.route == ROUTE_START && currentRoute == ROUTE_RESULTS)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                modifier = Modifier.testTag(tab.testTag),
                                icon = {
                                    TabIcon(
                                        tab = tab,
                                        selected = selected,
                                        applicationsCount = applicationsCount
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_START,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp)
                    ) {
                        composable(ROUTE_START) {
                            StartScreen(
                                state = searchConfig,
                                onToggleSource = viewModel::toggleSource,
                                onToggleAllSources = viewModel::toggleAllSources,
                                onToggleRole = viewModel::toggleRole,
                                onAddCustomRole = viewModel::addCustomRole,
                                onSelectCity = viewModel::selectCity,
                                onStartSearch = {
                                    viewModel.resetSessionDoneTasks()
                                    navController.navigate(ROUTE_RESULTS)
                                }
                            )
                        }

                        composable(ROUTE_RESULTS) {
                            ResultsScreen(
                                config = searchConfig,
                                userProfile = userProfile,
                                doneTaskKeys = doneTaskKeys,
                                onBackToStart = { navController.popBackStack() },
                                onGoToApplications = { navigateToTab(ROUTE_APPLICATIONS) },
                                onTaskOpened = viewModel::markTaskOpened
                            )
                        }

                        composable(ROUTE_APPLICATIONS) {
                            ApplicationsScreen(
                                applicationsState = applicationsState,
                                userProfile = userProfile,
                                outreachAiStates = outreachAiStates,
                                onGenerateOutreach = viewModel::generateOutreachMessage,
                                onAddManual = viewModel::addManualApplication,
                                onUpdateStatus = viewModel::updateApplicationStatus,
                                onUpdateContact = viewModel::updateApplicationContact,
                                onMarkContacted = viewModel::markContactedIfNeeded,
                                onDelete = viewModel::deleteApplication,
                                onStartSearching = { navigateToTab(ROUTE_START) }
                            )
                        }

                        composable(ROUTE_PROFILE) {
                            ProfileScreen(
                                userProfile = userProfile,
                                coverLetterAiState = coverLetterAiState,
                                interviewPrepState = interviewPrepState,
                                coachAdviceState = coachAdviceState,
                                onGenerateSmartLetter = viewModel::generateSmartCoverLetter,
                                onGenerateInterviewPrep = viewModel::generateInterviewPrep,
                                onAskCareerCoach = viewModel::askCareerCoach,
                                onSaveProfile = viewModel::saveUserProfile,
                                onSignOut = {
                                    signOut(
                                        credentialManager = credentialManager,
                                        scope = scope
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIcon(
    tab: NavTab,
    selected: Boolean,
    applicationsCount: Int
) {
    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
    if (tab.route == ROUTE_APPLICATIONS && applicationsCount > 0) {
        BadgedBox(
            badge = {
                Badge {
                    Text(applicationsCount.coerceAtMost(99).toString())
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = stringResource(tab.labelRes))
        }
    } else {
        Icon(imageVector = icon, contentDescription = stringResource(tab.labelRes))
    }
}
