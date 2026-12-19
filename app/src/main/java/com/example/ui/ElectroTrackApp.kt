package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.ElectricBolt
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.model.TicketStatus
import com.example.data.model.UiState
import com.example.data.repository.ElectroTrackRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.screens.AddAssetSheet
import com.example.ui.screens.AssetDetailScreen
import com.example.ui.screens.AssetsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FactoryOnboardingScreen
import com.example.ui.screens.ReportFaultSheet
import com.example.ui.screens.TeamScreen
import com.example.ui.screens.TicketDetailScreen
import com.example.ui.screens.TicketsScreen
import com.example.ui.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class MainTab(
    val label: String,
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    DASHBOARD("डॅशबोर्ड", "इलेक्ट्रो ट्रॅक", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
    TICKETS("बिघाड", "बिघाड व दुरुस्ती", Icons.Filled.Build, Icons.Outlined.Build, "nav_tickets"),
    ASSETS("वस्तू", "वस्तू व इतिहास", Icons.Filled.ElectricBolt, Icons.Outlined.ElectricBolt, "nav_assets"),
    TEAM("टीम", "सहकारी व काम", Icons.Filled.Groups, Icons.Outlined.Groups, "nav_team"),
}

@Composable
fun ElectroTrackApp() {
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
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedWorkspace(
                currentUserId = user.uid,
                userDisplayName = user.displayName ?: user.email?.substringBefore("@") ?: "इलेक्ट्रिशन",
                userEmail = user.email,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedWorkspace(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String?,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MainViewModel(
                    repository = ElectroTrackRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = userDisplayName,
                    initialEmail = userEmail,
                )
            }
        },
    )

    val factoriesState by viewModel.factories.collectAsStateWithLifecycle()
    val activeFactory by viewModel.activeFactory.collectAsStateWithLifecycle()
    val assetsState by viewModel.assets.collectAsStateWithLifecycle()
    val ticketsState by viewModel.tickets.collectAsStateWithLifecycle()
    val historyState by viewModel.history.collectAsStateWithLifecycle()
    val statsList by viewModel.memberActivityStats.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val handleSignOut: () -> Unit = {
        signOutUser(context = context, scope = scope)
    }

    if (factoriesState is UiState.Loading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val allFactories = (factoriesState as? UiState.Success)?.data.orEmpty()
    val currentFactory = activeFactory

    if (currentFactory == null) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
        ) { padding ->
            Box(modifier = Modifier.padding(padding)) {
                FactoryOnboardingScreen(
                    defaultDisplayName = userDisplayName,
                    isBusy = isBusy,
                    onCreateFactory = { name, loc, display, desig ->
                        viewModel.createFactory(name, loc, display, desig)
                    },
                    onJoinFactory = { code, display, desig ->
                        viewModel.joinFactory(code, display, desig)
                    },
                    onSignOut = handleSignOut,
                )
            }
        }
        return
    }

    val assets = (assetsState as? UiState.Success)?.data.orEmpty()
    val tickets = (ticketsState as? UiState.Success)?.data.orEmpty()
    val history = (historyState as? UiState.Success)?.data.orEmpty()

    var currentTab by remember { mutableStateOf(MainTab.DASHBOARD) }
    var ticketFilter by remember { mutableStateOf<TicketStatus?>(null) }
    var openTicketId by remember { mutableStateOf<String?>(null) }
    var openAssetId by remember { mutableStateOf<String?>(null) }
    var showReportFaultSheet by remember { mutableStateOf(false) }
    var reportPreselectedAssetId by remember { mutableStateOf<String?>(null) }
    var showAddAssetSheet by remember { mutableStateOf(false) }

    if (showReportFaultSheet) {
        ReportFaultSheet(
            assets = assets,
            preselectedAssetId = reportPreselectedAssetId,
            isBusy = isBusy,
            onDismiss = {
                showReportFaultSheet = false
                reportPreselectedAssetId = null
            },
            onSubmitExisting = { asset, loc, desc, prio ->
                viewModel.reportFault(asset, loc, desc, prio) {
                    showReportFaultSheet = false
                    reportPreselectedAssetId = null
                }
            },
            onSubmitNewAsset = { code, name, cat, loc, desc, prio ->
                viewModel.quickAddAssetAndReportFault(code, name, cat, loc, desc, prio) {
                    showReportFaultSheet = false
                    reportPreselectedAssetId = null
                }
            },
        )
    }

    if (showAddAssetSheet) {
        AddAssetSheet(
            isBusy = isBusy,
            onDismiss = { showAddAssetSheet = false },
            onSubmit = { code, name, cat, loc, status, serial, specs ->
                viewModel.addAsset(code, name, cat, loc, status, serial, specs) {
                    showAddAssetSheet = false
                }
            },
        )
    }

    // Detail Sub-screens (with BackHandler inside each!)
    val selectedTicket = openTicketId?.let { id -> tickets.firstOrNull { it.id == id } }
    if (selectedTicket != null) {
        val tHistory = remember(history, selectedTicket.id) {
            history.filter { it.ticketId == selectedTicket.id }
        }
        TicketDetailScreen(
            ticket = selectedTicket,
            ticketHistory = tHistory,
            isBusy = isBusy,
            onBack = { openTicketId = null },
            onOpenAsset = { assetId ->
                openTicketId = null
                openAssetId = assetId
            },
            onSaveRepairDetails = { st, vendor, work, dispatch, eta, cost, notes ->
                viewModel.updateRepairDetails(
                    ticket = selectedTicket,
                    newStatus = st,
                    vendorOrDestination = vendor,
                    workRequired = work,
                    dispatchDate = dispatch,
                    expectedReturnDate = eta,
                    repairCostInr = cost,
                    repairNotes = notes,
                )
            },
            onReinstallComplete = { loc, toStore, close, note ->
                viewModel.reinstallFromTicket(
                    ticket = selectedTicket,
                    reinstalledLocation = loc,
                    sendToStore = toStore,
                    closeTicket = close,
                    finalNote = note,
                )
            },
        )
        return
    }

    val selectedAsset = openAssetId?.let { id -> assets.firstOrNull { it.id == id } }
    if (selectedAsset != null) {
        val aHistory = remember(history, selectedAsset.id) {
            history.filter { it.assetId == selectedAsset.id }
        }
        AssetDetailScreen(
            asset = selectedAsset,
            historyEvents = aHistory,
            isOwner = currentFactory.ownerId == currentUserId,
            isBusy = isBusy,
            onBack = { openAssetId = null },
            onReportFaultForAsset = {
                reportPreselectedAssetId = selectedAsset.id
                showReportFaultSheet = true
            },
            onMoveAsset = { loc, st, note ->
                viewModel.moveAsset(selectedAsset, loc, st, note)
            },
            onDeleteAsset = {
                viewModel.deleteAsset(selectedAsset.id) { openAssetId = null }
            },
        )
        return
    }

    // Main Adaptive 4-Tab Shell
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(text = currentTab.title) },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                if (currentTab == MainTab.DASHBOARD || currentTab == MainTab.TICKETS) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            reportPreselectedAssetId = null
                            showReportFaultSheet = true
                        },
                        icon = { Icon(Icons.Filled.Warning, contentDescription = null) },
                        text = { Text("बिघाड नोंदवा") },
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                        modifier = Modifier.testTag("fab_report_fault"),
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }
            },
        ) { padding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.safeDrawingPadding()) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (currentTab) {
                        MainTab.DASHBOARD -> DashboardScreen(
                            factory = currentFactory,
                            assets = assets,
                            tickets = tickets,
                            history = history,
                            onCopyCode = {
                                scope.launch {
                                    snackbarHostState.showSnackbar("जॉईन कोड कॉपी केला!")
                                }
                            },
                            onNavigateToTickets = { filter ->
                                ticketFilter = filter
                                currentTab = MainTab.TICKETS
                            },
                            onNavigateToAssets = { currentTab = MainTab.ASSETS },
                            onOpenTicket = { openTicketId = it },
                            onOpenAsset = { openAssetId = it },
                            onReportFaultClick = {
                                reportPreselectedAssetId = null
                                showReportFaultSheet = true
                            },
                        )

                        MainTab.TICKETS -> TicketsScreen(
                            tickets = tickets,
                            selectedFilter = ticketFilter,
                            onSelectFilter = { ticketFilter = it },
                            onOpenTicket = { openTicketId = it },
                            onReportFaultClick = {
                                reportPreselectedAssetId = null
                                showReportFaultSheet = true
                            },
                        )

                        MainTab.ASSETS -> AssetsScreen(
                            assets = assets,
                            onOpenAsset = { openAssetId = it },
                            onAddAssetClick = { showAddAssetSheet = true },
                        )

                        MainTab.TEAM -> TeamScreen(
                            factory = currentFactory,
                            allFactories = allFactories,
                            statsList = statsList,
                            history = history,
                            currentUserDisplayName = viewModel.currentUserDisplayName,
                            onCopyCode = {
                                scope.launch {
                                    snackbarHostState.showSnackbar("जॉईन कोड कॉपी केला!")
                                }
                            },
                            onSelectFactory = { viewModel.selectFactory(it) },
                            onCreateFactory = { name, loc, display, desig ->
                                viewModel.createFactory(name, loc, display, desig)
                            },
                            onJoinFactory = { code, display, desig ->
                                viewModel.joinFactory(code, display, desig)
                            },
                            onOpenAsset = { openAssetId = it },
                            onSignOut = handleSignOut,
                        )
                    }
                }
            }
        }
    }
}
