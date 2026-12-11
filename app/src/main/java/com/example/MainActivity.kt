package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SportsEsports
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.auth.GoogleAuthHelper
import com.example.data.model.UiState
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.ThemePreferences
import com.example.data.remote.WhatsAppDispatcher
import com.example.data.repository.AdminRepository
import com.example.data.repository.PlayerRepository
import com.example.security.DeviceIntegrityChecker
import com.example.ui.components.EsportsThemeBackdrop
import com.example.ui.components.StartupNoticeDialog
import com.example.ui.components.SupportBottomSheet
import com.example.ui.screens.AdminConsoleScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeLobbyScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.MatchDetailAndJoinScreen
import com.example.ui.screens.MyMatchesScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.WaitingRoomScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.ClutchGridTheme
import com.example.ui.theme.LocalClutchGridColors
import com.example.ui.theme.resolveUseDarkNavBar
import com.example.ui.theme.resolveUseDarkStatusBar
import com.example.ui.viewmodel.ClutchGridViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

object Routes {
    const val HOME = "home_lobby"
    const val MY_MATCHES = "my_matches"
    const val WALLET = "wallet"
    const val LEADERBOARD = "leaderboard"
    const val PROFILE = "profile"
    const val PROFILE_SETTINGS = "profile_settings"
    const val MATCH_DETAIL = "match_detail/{tournamentId}"
    const val WAITING_ROOM = "waiting_room/{tournamentId}"
    const val ADMIN_CONSOLE = "admin_console"

    fun matchDetail(tournamentId: String) = "match_detail/$tournamentId"
    fun waitingRoom(tournamentId: String) = "waiting_room/$tournamentId"
}

private data class TopLevelTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TopLevelTabs = listOf(
    TopLevelTab(Routes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_tab_home"),
    TopLevelTab(Routes.MY_MATCHES, "Matches", Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports, "nav_tab_matches"),
    TopLevelTab(Routes.WALLET, "Wallet", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_tab_wallet"),
    TopLevelTab(Routes.LEADERBOARD, "Ranks", Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents, "nav_tab_leaderboard"),
    TopLevelTab(Routes.PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_tab_profile")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val themePreferences = ThemePreferences(applicationContext)
        setContent {
            val themeMode by themePreferences.themeModeFlow.collectAsStateWithLifecycle(
                initialValue = ThemeMode.FREE_FIRE
            )
            val dontShowStartupNotice by themePreferences.dontShowStartupNoticeFlow.collectAsStateWithLifecycle(
                initialValue = null
            )
            var dismissedNoticeThisSession by rememberSaveable { mutableStateOf(false) }
            val useDarkStatusBar = resolveUseDarkStatusBar(themeMode)
            val useDarkNavBar = resolveUseDarkNavBar(themeMode)
            val scope = rememberCoroutineScope()

            DisposableEffect(useDarkStatusBar, useDarkNavBar) {
                enableEdgeToEdge(
                    statusBarStyle = if (useDarkStatusBar) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (useDarkNavBar) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
                onDispose {}
            }

            val showStartupNotice = dontShowStartupNotice == false && !dismissedNoticeThisSession

            ClutchGridTheme(themeMode = themeMode) {
                EsportsThemeBackdrop {
                    ClutchGridRoot(
                        themeMode = themeMode,
                        onSelectThemeMode = { selected ->
                            scope.launch { themePreferences.setThemeMode(selected) }
                        },
                        showStartupNotice = showStartupNotice,
                        onConfirmStartupNotice = { dontShowAgain ->
                            dismissedNoticeThisSession = true
                            if (dontShowAgain) {
                                scope.launch {
                                    themePreferences.setDontShowStartupNotice(true)
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ClutchGridRoot(
    themeMode: ThemeMode,
    onSelectThemeMode: (ThemeMode) -> Unit,
    showStartupNotice: Boolean,
    onConfirmStartupNotice: (dontShowAgain: Boolean) -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        key(user.uid) {
            ClutchGridAuthenticatedShell(
                currentUserId = user.uid,
                userDisplayName = user.displayName ?: "ClutchPlayer",
                userEmail = user.email.orEmpty(),
                themeMode = themeMode,
                onSelectThemeMode = onSelectThemeMode,
                showStartupNotice = showStartupNotice,
                onConfirmStartupNotice = onConfirmStartupNotice
            )
        }
    }
}

@Composable
private fun ClutchGridAuthenticatedShell(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String,
    themeMode: ThemeMode,
    onSelectThemeMode: (ThemeMode) -> Unit,
    showStartupNotice: Boolean,
    onConfirmStartupNotice: (dontShowAgain: Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val ext = LocalClutchGridColors.current

    val viewModel: ClutchGridViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val initialIntegrity = DeviceIntegrityChecker.evaluate(app)
                ClutchGridViewModel(
                    playerRepo = PlayerRepository(db),
                    adminRepo = AdminRepository(db),
                    currentUserId = currentUserId,
                    userDisplayName = userDisplayName,
                    userEmail = userEmail,
                    initialIntegrity = initialIntegrity
                )
            }
        }
    )

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showTopLevelChrome = currentRoute in TopLevelTabs.map { it.route }

    val snackbarHostState = remember { SnackbarHostState() }
    var showSupportSheet by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val filteredTournamentsState by viewModel.filteredTournamentsState.collectAsStateWithLifecycle()
    val allTournamentsState by viewModel.tournamentsState.collectAsStateWithLifecycle()
    val joinedMatchesState by viewModel.joinedMatchesState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val busyAction by viewModel.busyAction.collectAsStateWithLifecycle()
    val currentTimeMillis by viewModel.currentTimeMillis.collectAsStateWithLifecycle()
    val activeRoomCredentialsState by viewModel.activeRoomCredentialsState.collectAsStateWithLifecycle()
    val selectedAdminTournamentId by viewModel.selectedAdminTournamentId.collectAsStateWithLifecycle()
    val adminEntriesState by viewModel.adminTournamentEntriesState.collectAsStateWithLifecycle()
    val adminWithdrawalsState by viewModel.adminWithdrawalsState.collectAsStateWithLifecycle()
    val adminWhatsAppConfig by viewModel.adminWhatsAppConfigState.collectAsStateWithLifecycle()
    val deviceIntegrity by viewModel.deviceIntegrity.collectAsStateWithLifecycle()
    val adminEmulatorTestMode by viewModel.adminEmulatorTestMode.collectAsStateWithLifecycle()
    val blacklistLockReason by viewModel.blacklistLockReason.collectAsStateWithLifecycle()
    val adminReportsState by viewModel.adminReportsState.collectAsStateWithLifecycle()
    val adminBlacklistState by viewModel.adminBlacklistState.collectAsStateWithLifecycle()
    val paymentConfig by viewModel.paymentConfigState.collectAsStateWithLifecycle()
    val myDepositRequestsState by viewModel.myDepositRequestsState.collectAsStateWithLifecycle()
    val adminDepositRequestsState by viewModel.adminDepositRequestsState.collectAsStateWithLifecycle()
    val adminVerificationRequestsState by viewModel.adminVerificationRequestsState.collectAsStateWithLifecycle()

    val loadedProfile = (userProfileState as? UiState.Success)?.data
    LaunchedEffect(loadedProfile?.whatsappNumber, loadedProfile?.lastUpiId, loadedProfile?.isBanned) {
        if (loadedProfile != null) {
            viewModel.refreshBlacklistLock(
                whatsappNumber = loadedProfile.whatsappNumber,
                upiId = loadedProfile.lastUpiId
            )
        }
    }

    val allTournaments = (allTournamentsState as? UiState.Success)?.data ?: emptyList()
    val joinedMatches = (joinedMatchesState as? UiState.Success)?.data ?: emptyList()

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
    ) {
        val useNavRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavRail && showTopLevelChrome) {
                NavigationRail(
                    containerColor = ext.chromeSurface,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    TopLevelTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopLevel(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = ext.accent,
                                selectedTextColor = ext.accent,
                                indicatorColor = ext.accentContainer,
                                unselectedIconColor = ext.onChromeMuted,
                                unselectedTextColor = ext.onChromeMuted
                            ),
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
                VerticalDivider(thickness = 1.dp, color = ext.chromeBorder)
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useNavRail && showTopLevelChrome) {
                        Surface(color = ext.chromeSurface) {
                            androidx.compose.foundation.layout.Column {
                                HorizontalDivider(thickness = 1.dp, color = ext.chromeBorder)
                                NavigationBar(
                                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                                    tonalElevation = 0.dp
                                ) {
                                    TopLevelTabs.forEach { tab ->
                                        val selected = currentRoute == tab.route
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigateTopLevel(tab.route) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = ext.accent,
                                                selectedTextColor = ext.accent,
                                                indicatorColor = ext.accentContainer,
                                                unselectedIconColor = ext.onChromeMuted,
                                                unselectedTextColor = ext.onChromeMuted
                                            ),
                                            modifier = Modifier.testTag(tab.testTag)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 720.dp)
                            .fillMaxHeight()
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = Routes.HOME
                        ) {
                            composable(Routes.HOME) {
                                HomeLobbyScreen(
                                    userProfileState = userProfileState,
                                    tournamentsState = filteredTournamentsState,
                                    joinedMatches = joinedMatches,
                                    filterState = filterState,
                                    blacklistLockReason = blacklistLockReason,
                                    onSelectGame = viewModel::selectGameFilter,
                                    onSelectMode = viewModel::selectModeFilter,
                                    onSelectFeeTier = viewModel::selectFeeTierFilter,
                                    onOpenWallet = { navigateTopLevel(Routes.WALLET) },
                                    onOpenSupport = { showSupportSheet = true },
                                    onOpenTournamentDetail = { tid ->
                                        navController.navigate(Routes.matchDetail(tid))
                                    },
                                    onOpenWaitingRoom = { tid ->
                                        navController.navigate(Routes.waitingRoom(tid))
                                    }
                                )
                            }

                            composable(Routes.MY_MATCHES) {
                                MyMatchesScreen(
                                    joinedMatchesState = joinedMatchesState,
                                    tournaments = allTournaments,
                                    currentTimeMillis = currentTimeMillis,
                                    onOpenWaitingRoom = { tid ->
                                        navController.navigate(Routes.waitingRoom(tid))
                                    },
                                    onOpenMatchDetail = { tid ->
                                        navController.navigate(Routes.matchDetail(tid))
                                    },
                                    onBrowseLobby = { navigateTopLevel(Routes.HOME) }
                                )
                            }

                            composable(Routes.WALLET) {
                                WalletScreen(
                                    userProfileState = userProfileState,
                                    transactionsState = transactionsState,
                                    myDepositRequestsState = myDepositRequestsState,
                                    paymentConfig = paymentConfig,
                                    blacklistLockReason = blacklistLockReason,
                                    busyAction = busyAction,
                                    onCreateDepositRequest = viewModel::createPendingDepositRequest,
                                    onSubmitDepositPaymentProof = viewModel::submitDepositPaymentProof,
                                    onRequestWithdrawal = viewModel::requestWithdrawal,
                                    onShowMessage = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                )
                            }

                            composable(Routes.LEADERBOARD) {
                                LeaderboardScreen(
                                    leaderboardState = leaderboardState,
                                    currentUserId = currentUserId
                                )
                            }

                            composable(Routes.PROFILE) {
                                ProfileScreen(
                                    userProfileState = userProfileState,
                                    isAdmin = isAdmin,
                                    blacklistLockReason = blacklistLockReason,
                                    onOpenProfileSettings = {
                                        navController.navigate(Routes.PROFILE_SETTINGS)
                                    },
                                    onOpenAdminConsole = {
                                        if (isAdmin) navController.navigate(Routes.ADMIN_CONSOLE)
                                    },
                                    onSignOut = {
                                        GoogleAuthHelper.signOut(credentialManager, scope)
                                    }
                                )
                            }

                            composable(Routes.PROFILE_SETTINGS) {
                                ProfileSettingsScreen(
                                    userProfileState = userProfileState,
                                    blacklistLockReason = blacklistLockReason,
                                    busyAction = busyAction,
                                    themeMode = themeMode,
                                    onBack = { navController.popBackStack() },
                                    onSelectThemeMode = onSelectThemeMode,
                                    onSaveProfile = viewModel::saveGamerProfile,
                                    onSubmitUidVerification = viewModel::submitUidVerification
                                )
                            }

                            composable(
                                route = Routes.MATCH_DETAIL,
                                arguments = listOf(navArgument("tournamentId") { type = NavType.StringType })
                            ) { entry ->
                                val tid = entry.arguments?.getString("tournamentId").orEmpty()
                                val tournament = allTournaments.firstOrNull { it.id == tid }
                                val profile = (userProfileState as? UiState.Success)?.data
                                val isJoined = joinedMatches.any { it.tournamentId == tid }
                                MatchDetailAndJoinScreen(
                                    tournament = tournament,
                                    userProfile = profile,
                                    currentUserId = currentUserId,
                                    isAlreadyJoined = isJoined,
                                    adminEmulatorTestMode = isAdmin && adminEmulatorTestMode,
                                    blacklistLockReason = blacklistLockReason,
                                    busyAction = busyAction,
                                    onBack = { navController.popBackStack() },
                                    onOpenWallet = { navigateTopLevel(Routes.WALLET) },
                                    onOpenProfile = {
                                        navController.navigate(Routes.PROFILE_SETTINGS)
                                    },
                                    onOpenWaitingRoom = { targetId ->
                                        navController.navigate(Routes.waitingRoom(targetId)) {
                                            popUpTo(Routes.matchDetail(targetId)) { inclusive = true }
                                        }
                                    },
                                    onSubmitPlayerReport = { tId, tTitle, suspect, violation, desc, url, waHandoff, onDone ->
                                        viewModel.submitPlayerReport(
                                            tournamentId = tId,
                                            tournamentTitle = tTitle,
                                            suspectUid = suspect,
                                            violationType = violation,
                                            description = desc,
                                            evidenceUrl = url,
                                            whatsappProofHandoff = waHandoff,
                                            onDone = onDone
                                        )
                                    },
                                    onConfirmPayAndJoin = { ign, uid, phone, optIn, onJoined, onErr ->
                                        viewModel.joinTournament(
                                            tournamentId = tid,
                                            ign = ign,
                                            gameUid = uid,
                                            whatsappNumber = phone,
                                            whatsappOptIn = optIn,
                                            onSuccess = { onJoined() },
                                            onError = onErr
                                        )
                                    }
                                )
                            }

                            composable(
                                route = Routes.WAITING_ROOM,
                                arguments = listOf(navArgument("tournamentId") { type = NavType.StringType })
                            ) { entry ->
                                val tid = entry.arguments?.getString("tournamentId").orEmpty()
                                LaunchedEffect(tid) { viewModel.watchWaitingRoom(tid) }
                                DisposableEffect(tid) {
                                    onDispose { viewModel.watchWaitingRoom(null) }
                                }
                                val tournament = allTournaments.firstOrNull { it.id == tid }
                                val joinedRec = joinedMatches.firstOrNull { it.tournamentId == tid }
                                WaitingRoomScreen(
                                    tournament = tournament,
                                    joinedRecord = joinedRec,
                                    roomCredentialsState = activeRoomCredentialsState,
                                    currentTimeMillis = currentTimeMillis,
                                    currentUserId = currentUserId,
                                    busyAction = busyAction,
                                    onBack = { navController.popBackStack() },
                                    onShowMessage = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                    onSubmitPlayerReport = { tId, tTitle, suspect, violation, desc, url, waHandoff, onDone ->
                                        viewModel.submitPlayerReport(
                                            tournamentId = tId,
                                            tournamentTitle = tTitle,
                                            suspectUid = suspect,
                                            violationType = violation,
                                            description = desc,
                                            evidenceUrl = url,
                                            whatsappProofHandoff = waHandoff,
                                            onDone = onDone
                                        )
                                    }
                                )
                            }

                            composable(Routes.ADMIN_CONSOLE) {
                                AdminConsoleScreen(
                                    isAdmin = isAdmin,
                                    tournaments = allTournaments,
                                    selectedAdminTournamentId = selectedAdminTournamentId,
                                    entriesState = adminEntriesState,
                                    depositsState = adminDepositRequestsState,
                                    verificationRequestsState = adminVerificationRequestsState,
                                    withdrawalsState = adminWithdrawalsState,
                                    reportsState = adminReportsState,
                                    blacklistState = adminBlacklistState,
                                    deviceIntegrity = deviceIntegrity,
                                    adminEmulatorTestMode = adminEmulatorTestMode,
                                    paymentConfig = paymentConfig,
                                    whatsAppConfig = adminWhatsAppConfig,
                                    busyAction = busyAction,
                                    onBack = { navController.popBackStack() },
                                    onSelectAdminTournament = viewModel::selectAdminTournament,
                                    onSaveTournament = viewModel::adminSaveTournament,
                                    onCancelTournament = viewModel::adminCancelTournament,
                                    onSaveWhatsAppConfig = viewModel::adminSaveWhatsAppConfig,
                                    onSavePaymentConfig = viewModel::adminSavePaymentConfig,
                                    onPublishRoomCredentials = viewModel::adminPublishRoomCredentials,
                                    onDeclareWinners = viewModel::adminDeclareWinners,
                                    onApproveDeposit = viewModel::adminApproveDeposit,
                                    onRejectDeposit = viewModel::adminRejectDeposit,
                                    onApproveUidVerification = { req, lv ->
                                        viewModel.adminApproveUidVerification(req, lv)
                                    },
                                    onRejectUidVerification = viewModel::adminRejectUidVerification,
                                    onProcessWithdrawal = viewModel::adminProcessWithdrawal,
                                    onToggleEmulatorTestMode = viewModel::setAdminEmulatorTestMode,
                                    onRefreshDeviceIntegrity = viewModel::updateDeviceIntegrityResult,
                                    onLookupOffender = viewModel::adminLookupOffender,
                                    onDismissReport = viewModel::adminDismissReport,
                                    onExecutePermanentBan = viewModel::adminExecutePermanentBan,
                                    onRevokeBan = viewModel::adminRevokeBan
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSupportSheet) {
        SupportBottomSheet(
            onDismiss = { showSupportSheet = false },
            onOpenWhatsAppSupport = {
                WhatsAppDispatcher.launchSupportWhatsApp(
                    context = context,
                    userId = currentUserId,
                    ign = loadedProfile?.ign.orEmpty(),
                    gameUid = loadedProfile?.gameUid.orEmpty()
                )
            }
        )
    }

    if (showStartupNotice) {
        StartupNoticeDialog(
            showDontShowAgainOption = true,
            requireExplicitGotIt = true,
            onConfirm = onConfirmStartupNotice
        )
    }
}
