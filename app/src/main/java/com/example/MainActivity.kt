package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.navigation.NavRoutes
import com.example.ui.screens.AddExpenseScreen
import com.example.ui.screens.AppLockScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SummaryScreen
import com.example.ui.theme.PocketLedgerTheme
import com.example.ui.viewmodel.AddExpenseEvent
import com.example.ui.viewmodel.AddExpenseViewModel
import com.example.ui.viewmodel.AppViewModelFactory
import com.example.ui.viewmodel.HomeViewModel
import com.example.ui.viewmodel.SettingsViewModel
import com.example.ui.viewmodel.SummaryViewModel
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PocketLedgerRoot()
        }
    }
}

private data class TopLevelDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topLevelDestinations = listOf(
    TopLevelDestination(
        route = NavRoutes.HOME,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home"
    ),
    TopLevelDestination(
        route = NavRoutes.SUMMARY,
        labelRes = R.string.nav_summary,
        selectedIcon = Icons.Rounded.PieChart,
        unselectedIcon = Icons.Outlined.PieChart,
        testTag = "nav_summary"
    ),
    TopLevelDestination(
        route = NavRoutes.SETTINGS,
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings"
    )
)

@Composable
private fun PocketLedgerRoot() {
    val context = LocalContext.current
    val app = context.applicationContext as PocketLedgerApp

    val settingsViewModel: SettingsViewModel = viewModel(
        factory = AppViewModelFactory(app)
    )
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()

    // Track whether the initial DataStore value has loaded to decide launch lock state cleanly
    var hasResolvedInitialLock by rememberSaveable { mutableStateOf(false) }
    var isUnlocked by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        if (!hasResolvedInitialLock) {
            val initial = app.settingsRepository.getSettingsOnce()
            isUnlocked = !initial.biometricLockEnabled
            hasResolvedInitialLock = true
        }
    }

    PocketLedgerTheme(themeMode = settings.themeMode) {
        if (!hasResolvedInitialLock) {
            Box(modifier = Modifier.fillMaxSize())
        } else if (!isUnlocked && settings.biometricLockEnabled) {
            AppLockScreen(
                allowDeviceCredentialFallback = settings.allowDeviceCredentialFallback,
                hasFallbackPin = settings.hasFallbackPin,
                onVerifyPin = { pin -> settingsViewModel.verifyFallbackPin(pin) },
                onUnlocked = { isUnlocked = true }
            )
        } else {
            PocketLedgerMainShell(
                app = app,
                settingsViewModel = settingsViewModel
            )
        }
    }
}

@Composable
private fun PocketLedgerMainShell(
    app: PocketLedgerApp,
    settingsViewModel: SettingsViewModel
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val homeViewModel: HomeViewModel = viewModel(factory = AppViewModelFactory(app))
    val summaryViewModel: SummaryViewModel = viewModel(factory = AppViewModelFactory(app))

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showTopLevelNav = currentRoute in topLevelDestinations.map { it.route }

    var budgetExceededDialog by remember { mutableStateOf<Pair<String, String>?>(null) }

    val savedMsg = stringResource(R.string.add_saved_snackbar)
    val updatedMsg = stringResource(R.string.add_updated_snackbar)
    val deletedMsg = stringResource(R.string.add_deleted_snackbar)

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun handleSavedEvent(event: AddExpenseEvent.Saved) {
        navController.popBackStack()
        scope.launch {
            snackbarHostState.showSnackbar(if (event.isUpdate) updatedMsg else savedMsg)
        }
        if (event.budgetExceeded) {
            budgetExceededDialog = event.monthTotalFormatted to event.budgetLimitFormatted
        }
    }

    fun handleDeletedEvent() {
        navController.popBackStack()
        scope.launch {
            snackbarHostState.showSnackbar(deletedMsg)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showTopLevelNav && !useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        topLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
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
                if (showTopLevelNav && useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        topLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = NavRoutes.HOME,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    composable(NavRoutes.HOME) {
                        HomeScreen(
                            viewModel = homeViewModel,
                            onAddExpenseClick = {
                                navController.navigate(NavRoutes.ADD_EXPENSE)
                            },
                            onEditExpenseClick = { id ->
                                navController.navigate(NavRoutes.editExpenseRoute(id))
                            }
                        )
                    }

                    composable(NavRoutes.SUMMARY) {
                        SummaryScreen(
                            viewModel = summaryViewModel,
                            onShowMessage = { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        )
                    }

                    composable(NavRoutes.SETTINGS) {
                        SettingsScreen(
                            viewModel = settingsViewModel,
                            onShowMessage = { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        )
                    }

                    composable(NavRoutes.ADD_EXPENSE) {
                        val addVm: AddExpenseViewModel = viewModel(
                            factory = AppViewModelFactory(app, editingExpenseId = null)
                        )
                        AddExpenseScreen(
                            viewModel = addVm,
                            onNavigateBack = { navController.popBackStack() },
                            onExpenseSaved = ::handleSavedEvent,
                            onExpenseDeleted = ::handleDeletedEvent
                        )
                    }

                    composable(
                        route = NavRoutes.EDIT_EXPENSE,
                        arguments = listOf(navArgument("expenseId") { type = NavType.LongType })
                    ) { backStackEntry ->
                        val expenseId = backStackEntry.arguments?.getLong("expenseId")
                        val editVm: AddExpenseViewModel = viewModel(
                            factory = AppViewModelFactory(app, editingExpenseId = expenseId)
                        )
                        AddExpenseScreen(
                            viewModel = editVm,
                            onNavigateBack = { navController.popBackStack() },
                            onExpenseSaved = ::handleSavedEvent,
                            onExpenseDeleted = ::handleDeletedEvent
                        )
                    }
                }
            }
        }
    }

    budgetExceededDialog?.let { (spent, limit) ->
        AlertDialog(
            onDismissRequest = { budgetExceededDialog = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text(stringResource(R.string.home_budget_crossed_title)) },
            text = {
                Text(stringResource(R.string.home_budget_crossed_desc, spent, limit))
            },
            confirmButton = {
                TextButton(
                    onClick = { budgetExceededDialog = null },
                    modifier = Modifier.testTag("dismiss_budget_alert_button")
                ) {
                    Text(stringResource(R.string.action_ok))
                }
            }
        )
    }
}
