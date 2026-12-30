package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.MainTab
import com.example.ui.DlsLockViewModel
import com.example.ui.components.AccessibilityDisclosureDialog
import com.example.ui.lock.LockOverlayScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.SecurityScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.DlsLockTheme
import com.example.ui.theme.DlsNavyBackground
import com.example.ui.theme.DlsNavyBorder
import com.example.ui.theme.DlsNavySurface
import com.example.ui.theme.DlsNeonGreen
import com.example.ui.theme.DlsNeonGreenContainer
import com.example.ui.theme.DlsRed
import com.example.ui.theme.DlsTextPrimary
import com.example.ui.theme.DlsTextSecondary
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(DlsNavySurface.toArgb())
        )
        setContent {
            DlsLockTheme {
                DlsLockApp()
            }
        }
    }
}

private data class NavDestination(
    val tab: MainTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val Destinations = listOf(
    NavDestination(
        tab = MainTab.DASHBOARD,
        labelRes = R.string.nav_dashboard,
        selectedIcon = Icons.Rounded.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_dashboard_tab"
    ),
    NavDestination(
        tab = MainTab.SECURITY,
        labelRes = R.string.nav_security,
        selectedIcon = Icons.Rounded.Security,
        unselectedIcon = Icons.Outlined.Security,
        testTag = "nav_security_tab"
    ),
    NavDestination(
        tab = MainTab.SETTINGS,
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings_tab"
    )
)

@Composable
private fun DlsLockApp(
    viewModel: DlsLockViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var gateAttempts by remember { mutableIntStateOf(0) }
    var gateError by remember { mutableStateOf<String?>(null) }

    // Refresh OS AccessibilityService status whenever returning from system Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.refreshServiceStatus()
                Lifecycle.Event.ON_STOP -> viewModel.lockSelfGateIfNeeded()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = msg,
                duration = androidx.compose.material3.SnackbarDuration.Short,
                withDismissAction = true
            )
        }
    }

    // Back press from secondary tabs returns to Dashboard
    BackHandler(enabled = uiState.selectedTab != MainTab.DASHBOARD) {
        viewModel.selectTab(MainTab.DASHBOARD)
    }

    // Optional in-app launch password gate when user enables "Lock DLS Lock on open"
    if (uiState.preferences.isLoaded &&
        uiState.preferences.protectSelfOnOpen &&
        !uiState.isSelfGateUnlocked
    ) {
        LockOverlayScreen(
            appLabel = stringResource(R.string.brand_lock),
            packageName = context.packageName,
            appIcon = null,
            isUsingDefaultPassword = uiState.preferences.isUsingDefaultPassword,
            isPreview = false,
            failedAttempts = gateAttempts,
            errorMessage = gateError,
            secondaryLabel = "Close",
            onUnlockSubmit = { candidate ->
                scope.launch {
                    if (viewModel.verifyPassword(candidate)) {
                        gateAttempts = 0
                        gateError = null
                        viewModel.unlockSelfGate()
                    } else {
                        gateAttempts += 1
                        gateError = context.getString(R.string.lock_wrong_password)
                    }
                }
            },
            onSecondaryAction = {
                (context as? ComponentActivity)?.finish()
            }
        )
        return
    }

    if (uiState.showDisclosureDialog) {
        AccessibilityDisclosureDialog(
            onAccept = { viewModel.acceptDisclosureAndOpenSettings(context) },
            onDismiss = { viewModel.dismissDisclosureDialog() }
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(DlsNavyBackground)
    ) {
        val useRail = maxWidth >= 840.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = DlsNavyBackground,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    androidx.compose.foundation.layout.Column {
                        HorizontalDivider(color = DlsNavyBorder, thickness = 1.dp)
                        NavigationBar(
                            containerColor = DlsNavySurface,
                            windowInsets = WindowInsets.navigationBars,
                            tonalElevation = 0.dp
                        ) {
                            Destinations.forEach { dest ->
                                val selected = uiState.selectedTab == dest.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(dest.labelRes),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = DlsNeonGreen,
                                        selectedTextColor = DlsNeonGreen,
                                        indicatorColor = DlsNeonGreenContainer,
                                        unselectedIconColor = DlsTextSecondary,
                                        unselectedTextColor = DlsTextSecondary
                                    ),
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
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
                        containerColor = DlsNavySurface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        Destinations.forEach { dest ->
                            val selected = uiState.selectedTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = DlsNeonGreen,
                                    selectedTextColor = DlsNeonGreen,
                                    indicatorColor = DlsNeonGreenContainer,
                                    unselectedIconColor = DlsTextSecondary,
                                    unselectedTextColor = DlsTextSecondary
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp)
                    ) {
                        Crossfade(
                            targetState = uiState.selectedTab,
                            label = "tab_crossfade"
                        ) { tab ->
                            when (tab) {
                                MainTab.DASHBOARD -> DashboardScreen(
                                    uiState = uiState,
                                    onSearchChange = viewModel::updateSearchQuery,
                                    onFilterChange = viewModel::selectFilter,
                                    onToggleAppLock = viewModel::toggleAppLock,
                                    onToggleMasterProtection = viewModel::setMasterProtectionEnabled,
                                    onOpenAccessibilitySettings = { viewModel.openAccessibilitySettings(context) },
                                    onGoToSecurity = { viewModel.selectTab(MainTab.SECURITY) },
                                    onOpenApp = { pkg -> viewModel.launchTargetApp(context, pkg) },
                                    onRefreshApps = viewModel::refreshInstalledApps,
                                    onLockAllVisible = viewModel::lockAllVisible,
                                    onUnlockAllVisible = viewModel::unlockAllVisible
                                )

                                MainTab.SECURITY -> SecurityScreen(
                                    uiState = uiState,
                                    onChangePassword = viewModel::changePassword,
                                    onToggleRelockOnExit = viewModel::setRelockOnExit,
                                    onToggleRelockOnScreenOff = viewModel::setRelockOnScreenOff,
                                    onToggleVibrateOnError = viewModel::setVibrateOnError,
                                    onToggleProtectSelf = viewModel::setProtectSelfOnOpen,
                                    onClearActivityLog = viewModel::clearSecurityLog,
                                    onNotify = viewModel::showMessage
                                )

                                MainTab.SETTINGS -> SettingsScreen(
                                    uiState = uiState,
                                    onOpenAccessibilitySettings = { viewModel.openAccessibilitySettings(context) },
                                    onShowDisclosure = viewModel::showPermissionDisclosure,
                                    onPreviewLockScreen = { viewModel.launchLockPreview(context) },
                                    onToggleShowSystemApps = viewModel::setShowSystemApps,
                                    onVerifyPassword = viewModel::verifyPassword,
                                    onResetPreferences = viewModel::resetAllPreferences
                                )
                            }
                        }

                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = DlsNavySurface,
                                contentColor = DlsTextPrimary,
                                actionColor = DlsNeonGreen,
                                dismissActionContentColor = DlsTextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
