package com.example.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.EntryType
import com.example.data.HisabCalculator
import com.example.data.HisabEntry
import com.example.data.HisabRepository
import com.example.data.signOutUser
import com.google.firebase.firestore.FirebaseFirestore

private enum class HisabTab(
    val routeId: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    DAILY("daily_hisab", R.string.tab_today, Icons.Filled.Book, Icons.Outlined.Book),
    UDHAAR("udhaar_khata", R.string.tab_udhaar, Icons.Filled.PendingActions, Icons.Outlined.PendingActions),
    REPORTS("reports", R.string.tab_reports, Icons.Filled.BarChart, Icons.Outlined.BarChart),
    CENTER("center_profile", R.string.tab_center, Icons.Filled.Storefront, Icons.Outlined.Storefront),
}

@Composable
fun MainHisabScreen(
    currentUserId: String,
    userEmail: String?,
    userDisplayName: String?,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: HisabViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                HisabViewModel(HisabRepository(db), currentUserId)
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by remember { mutableStateOf(HisabTab.DAILY) }

    // Modal sheet & dialog states
    var showEntrySheet by remember { mutableStateOf(false) }
    var initialSheetType by remember { mutableStateOf(EntryType.SERVICE_INCOME) }
    var editingEntry by remember { mutableStateOf<HisabEntry?>(null) }
    var settlingEntry by remember { mutableStateOf<HisabEntry?>(null) }
    var showTallyDialog by remember { mutableStateOf(false) }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    // Return to Daily Hisab tab when pressing system back from secondary tabs
    BackHandler(enabled = currentTab != HisabTab.DAILY) {
        currentTab = HisabTab.DAILY
    }

    val pendingCount = (uiState as? UiState.Success)?.data?.allPendingUdhaar?.size ?: 0

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        tonalElevation = 3.dp,
                    ) {
                        HisabTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        pendingCount = pendingCount,
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                    )
                                },
                                modifier = Modifier.testTag("nav_tab_${tab.routeId}"),
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (currentTab == HisabTab.DAILY || currentTab == HisabTab.UDHAAR) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            editingEntry = null
                            initialSheetType = EntryType.SERVICE_INCOME
                            showEntrySheet = true
                        },
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                        icon = {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = stringResource(R.string.cd_add_entry),
                            )
                        },
                        text = {
                            Text(
                                text = stringResource(R.string.add_entry),
                                fontWeight = FontWeight.Bold,
                            )
                        },
                        modifier = Modifier.testTag("add_entry_fab"),
                    )
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        HisabTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        pendingCount = pendingCount,
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                modifier = Modifier.testTag("rail_tab_${tab.routeId}"),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (val state = uiState) {
                        is UiState.Loading -> {
                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = "Hisab load ho raha hai…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        is UiState.Error -> {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = MaterialTheme.shapes.large,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(24.dp),
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Text(
                                        text = "Sync Error",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                    Button(
                                        onClick = { viewModel.retryLoad() },
                                        modifier = Modifier.testTag("retry_load_button"),
                                    ) {
                                        Text(stringResource(R.string.action_retry))
                                    }
                                }
                            }
                        }

                        is UiState.Success -> {
                            val data = state.data
                            when (currentTab) {
                                HisabTab.DAILY -> DailyHisabTab(
                                    data = data,
                                    onShiftDate = { viewModel.shiftDate(it) },
                                    onSelectDate = { viewModel.selectDate(it) },
                                    onGoToday = { viewModel.goToToday() },
                                    onFilterChange = { viewModel.setFilter(it) },
                                    onSearchChange = { viewModel.setSearchQuery(it) },
                                    onQuickAdd = { type ->
                                        editingEntry = null
                                        initialSheetType = type
                                        showEntrySheet = true
                                    },
                                    onEditEntry = { entry ->
                                        editingEntry = entry
                                        initialSheetType = entry.type
                                        showEntrySheet = true
                                    },
                                    onSettleEntry = { entry ->
                                        settlingEntry = entry
                                    },
                                    onOpenClosingTally = {
                                        showTallyDialog = true
                                    },
                                    onShareReport = {
                                        val reportText = HisabCalculator.buildShareableDailyReport(
                                            centerName = data.profile?.centerName ?: "CSC Center",
                                            summary = data.daySummary,
                                            dayEntries = data.dayEntries,
                                        )
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "CSC Daily Hisab - ${data.selectedDateKey}")
                                            putExtra(Intent.EXTRA_TEXT, reportText)
                                        }
                                        context.startActivity(
                                            Intent.createChooser(shareIntent, context.getString(R.string.action_share_summary))
                                        )
                                    },
                                )

                                HisabTab.UDHAAR -> UdhaarTab(
                                    pendingEntries = data.allPendingUdhaar,
                                    totalPendingAmount = data.totalPendingUdhaarAmount,
                                    onSettleEntry = { settlingEntry = it },
                                    onEditEntry = { entry ->
                                        editingEntry = entry
                                        initialSheetType = entry.type
                                        showEntrySheet = true
                                    },
                                )

                                HisabTab.REPORTS -> ReportsTab(data = data)

                                HisabTab.CENTER -> CenterProfileTab(
                                    profile = data.profile,
                                    userEmail = userEmail,
                                    userDisplayName = userDisplayName,
                                    totalEntriesCount = data.totalEntriesCount,
                                    isSaving = isSaving,
                                    onSaveProfile = { centerName, opName, cscId ->
                                        viewModel.saveProfile(centerName, opName, cscId)
                                    },
                                    onSignOut = {
                                        signOutUser(
                                            credentialManager = credentialManager,
                                            scope = scope,
                                        )
                                    },
                                )
                            }

                            if (showEntrySheet) {
                                EntryEditorSheet(
                                    dateKey = data.selectedDateKey,
                                    initialType = initialSheetType,
                                    existingEntry = editingEntry,
                                    isSaving = isSaving,
                                    onDismiss = {
                                        showEntrySheet = false
                                        editingEntry = null
                                    },
                                    onSave = { dateKey, type, category, amount, portalCost, received, mode, custName, custPhone, refNo, notes ->
                                        val edit = editingEntry
                                        if (edit == null) {
                                            viewModel.addEntry(
                                                dateKey = dateKey,
                                                entryType = type,
                                                serviceCategory = category,
                                                amount = amount,
                                                portalCost = portalCost,
                                                receivedAmount = received,
                                                paymentMode = mode,
                                                customerName = custName,
                                                customerPhone = custPhone,
                                                referenceNo = refNo,
                                                notes = notes,
                                                onSuccess = {
                                                    showEntrySheet = false
                                                    editingEntry = null
                                                },
                                            )
                                        } else {
                                            viewModel.updateEntry(
                                                entryId = edit.id,
                                                dateKey = dateKey,
                                                entryType = type,
                                                serviceCategory = category,
                                                amount = amount,
                                                portalCost = portalCost,
                                                receivedAmount = received,
                                                paymentMode = mode,
                                                customerName = custName,
                                                customerPhone = custPhone,
                                                referenceNo = refNo,
                                                notes = notes,
                                                onSuccess = {
                                                    showEntrySheet = false
                                                    editingEntry = null
                                                },
                                            )
                                        }
                                    },
                                    onDelete = editingEntry?.let { entryToDelete ->
                                        {
                                            viewModel.deleteEntry(entryToDelete.id) {
                                                showEntrySheet = false
                                                editingEntry = null
                                            }
                                        }
                                    },
                                )
                            }

                            if (showTallyDialog) {
                                OpeningClosingTallyDialog(
                                    summary = data.daySummary,
                                    isSaving = isSaving,
                                    onDismiss = { showTallyDialog = false },
                                    onSave = { openCash, openWallet, closed, note ->
                                        viewModel.saveDailyClosing(
                                            dateKey = data.selectedDateKey,
                                            openingCash = openCash,
                                            openingWallet = openWallet,
                                            closed = closed,
                                            closingNote = note,
                                            onSuccess = { showTallyDialog = false },
                                        )
                                    },
                                )
                            }

                            settlingEntry?.let { targetEntry ->
                                SettleBakiDialog(
                                    entry = targetEntry,
                                    isSaving = isSaving,
                                    onDismiss = { settlingEntry = null },
                                    onConfirm = { mode, note ->
                                        viewModel.settleEntryBaki(
                                            entry = targetEntry,
                                            paymentMode = mode,
                                            note = note,
                                            onSuccess = { settlingEntry = null },
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIconWithBadge(
    tab: HisabTab,
    selected: Boolean,
    pendingCount: Int,
) {
    val iconVector = if (selected) tab.selectedIcon else tab.unselectedIcon
    if (tab == HisabTab.UDHAAR && pendingCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                ) {
                    Text(if (pendingCount > 99) "99+" else pendingCount.toString())
                }
            }
        ) {
            Icon(
                imageVector = iconVector,
                contentDescription = stringResource(tab.labelRes),
                modifier = Modifier.size(22.dp),
            )
        }
    } else {
        Icon(
            imageVector = iconVector,
            contentDescription = stringResource(tab.labelRes),
            modifier = Modifier.size(22.dp),
        )
    }
}
