package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.ui.model.BottomTab
import com.example.ui.model.SubScreen
import com.example.ui.screens.AddTransactionScreen
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.BillsScreen
import com.example.ui.screens.BudgetsScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.FamilyScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SavingsScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.theme.HomeMoneyTheme
import com.example.ui.viewmodel.FinanceViewModel
import com.example.util.Formatters

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as HomeMoneyApp
        setContent {
            val vm: FinanceViewModel = viewModel(factory = FinanceViewModel.Factory(app))
            val state by vm.uiState.collectAsStateWithLifecycle()

            HomeMoneyTheme(themeMode = state.preferences.themeMode) {
                HomeMoneyRoot(viewModel = vm)
            }
        }
    }
}

@Composable
private fun HomeMoneyRoot(viewModel: FinanceViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var currentTab by remember { mutableStateOf(BottomTab.HOME) }
    var activeSubScreen by remember { mutableStateOf<SubScreen?>(null) }
    var showAddEntry by remember { mutableStateOf(false) }
    var addEntryInitialType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }

    // Pending export payloads for SAF launchers
    var pendingPdfExport by remember { mutableStateOf<Triple<List<TransactionEntity>, String, String>?>(null) }
    var pendingCsvExport by remember { mutableStateOf<Pair<List<TransactionEntity>, String>?>(null) }

    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val payload = pendingPdfExport
        if (uri != null && payload != null) {
            viewModel.exportPdf(uri, payload.first, payload.second, payload.third)
        }
        pendingPdfExport = null
    }

    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val payload = pendingCsvExport
        if (uri != null && payload != null) {
            viewModel.exportCsv(uri, payload.first, payload.second)
        }
        pendingCsvExport = null
    }

    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.backupToJson(uri)
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.restoreFromJson(uri)
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val openAdd: (String) -> Unit = { type ->
        editingTransaction = null
        addEntryInitialType = type
        showAddEntry = true
    }

    val openEdit: (TransactionEntity) -> Unit = { tx ->
        editingTransaction = tx
        addEntryInitialType = tx.type
        showAddEntry = true
    }

    val launchPdfExport: (List<TransactionEntity>, String, String) -> Unit = { txs, title, period ->
        pendingPdfExport = Triple(txs, title, period)
        val stamp = Formatters.formatDate(System.currentTimeMillis()).replace("/", "-")
        pdfLauncher.launch("HomeMoney_Report_$stamp.pdf")
    }

    val launchCsvExport: (List<TransactionEntity>, String) -> Unit = { txs, title ->
        pendingCsvExport = txs to title
        val stamp = Formatters.formatDate(System.currentTimeMillis()).replace("/", "-")
        csvLauncher.launch("HomeMoney_Transactions_$stamp.csv")
    }

    val launchBackup: () -> Unit = {
        val stamp = Formatters.formatDate(System.currentTimeMillis()).replace("/", "-")
        backupLauncher.launch("HomeMoney_Backup_$stamp.json")
    }

    val launchRestore: () -> Unit = {
        restoreLauncher.launch(arrayOf("application/json", "*/*"))
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpandedWidth = maxWidth >= 840.dp
        val showChrome = activeSubScreen == null && !showAddEntry

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showChrome && !isExpandedWidth) {
                    HomeMoneyBottomBar(
                        currentTab = currentTab,
                        onSelectTab = { tab ->
                            if (tab == BottomTab.ADD) openAdd(TransactionType.EXPENSE)
                            else currentTab = tab
                        }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showChrome && isExpandedWidth) {
                    HomeMoneyNavRail(
                        currentTab = currentTab,
                        onSelectTab = { tab ->
                            if (tab == BottomTab.ADD) openAdd(TransactionType.EXPENSE)
                            else currentTab = tab
                        }
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when {
                        activeSubScreen != null -> {
                            when (activeSubScreen) {
                                SubScreen.Budgets -> BudgetsScreen(
                                    state = state,
                                    onShiftMonth = viewModel::shiftMonth,
                                    onSaveBudget = viewModel::saveBudget,
                                    onDeleteBudget = viewModel::deleteBudget,
                                    onBack = { activeSubScreen = null }
                                )
                                SubScreen.Bills -> BillsScreen(
                                    state = state,
                                    onSaveBill = viewModel::saveBill,
                                    onDeleteBill = viewModel::deleteBill,
                                    onMarkPaid = viewModel::markBillPaid,
                                    onMarkUnpaid = viewModel::markBillUnpaid,
                                    onBack = { activeSubScreen = null }
                                )
                                SubScreen.Family -> FamilyScreen(
                                    state = state,
                                    onShiftMonth = viewModel::shiftMonth,
                                    onSaveMember = viewModel::saveFamilyMember,
                                    onDeleteMember = viewModel::deleteFamilyMember,
                                    onBack = { activeSubScreen = null }
                                )
                                SubScreen.Savings -> SavingsScreen(
                                    state = state,
                                    onSaveGoal = viewModel::saveSavingsGoal,
                                    onDeleteGoal = viewModel::deleteSavingsGoal,
                                    onRecordEntry = viewModel::recordSavingsEntry,
                                    onBack = { activeSubScreen = null }
                                )
                                SubScreen.Categories -> CategoriesScreen(
                                    state = state,
                                    onAddCategory = { name, type, icon, color ->
                                        viewModel.addCustomCategory(name, type, icon, color)
                                    },
                                    onDeleteCategory = viewModel::deleteCustomCategory,
                                    onBack = { activeSubScreen = null }
                                )
                                SubScreen.Alerts -> AlertsScreen(
                                    state = state,
                                    onToggleBudgetAlerts = viewModel::setBudgetAlertsEnabled,
                                    onToggleBillReminders = viewModel::setBillRemindersEnabled,
                                    onToggleDailySummary = viewModel::setDailySummaryEnabled,
                                    onSendSummaryNow = viewModel::sendSmartSummaryNotification,
                                    onBack = { activeSubScreen = null }
                                )
                                null -> Unit
                            }
                        }

                        showAddEntry -> {
                            AddTransactionScreen(
                                initialType = addEntryInitialType,
                                editingTransaction = editingTransaction,
                                categories = state.categories,
                                familyMembers = state.familyMembers,
                                onSave = { tx ->
                                    viewModel.saveTransaction(tx) {
                                        showAddEntry = false
                                        editingTransaction = null
                                    }
                                },
                                onCancel = {
                                    showAddEntry = false
                                    editingTransaction = null
                                },
                                onOpenCategories = { activeSubScreen = SubScreen.Categories },
                                onOpenFamily = { activeSubScreen = SubScreen.Family }
                            )
                        }

                        else -> {
                            when (currentTab) {
                                BottomTab.HOME -> HomeScreen(
                                    state = state,
                                    onShiftMonth = viewModel::shiftMonth,
                                    onOpenAdd = openAdd,
                                    onEditTransaction = openEdit,
                                    onViewAllExpenses = { currentTab = BottomTab.EXPENSES },
                                    onOpenSubScreen = { activeSubScreen = it }
                                )
                                BottomTab.EXPENSES -> TransactionsScreen(
                                    state = state,
                                    onShiftMonth = viewModel::shiftMonth,
                                    onAddClick = openAdd,
                                    onEditTransaction = openEdit,
                                    onDeleteTransaction = viewModel::deleteTransaction,
                                    onExportPdf = launchPdfExport,
                                    onExportCsv = launchCsvExport
                                )
                                BottomTab.REPORTS -> ReportsScreen(
                                    state = state,
                                    onSelectPeriod = viewModel::setReportPeriod,
                                    onShiftMonth = viewModel::shiftMonth,
                                    onExportPdf = launchPdfExport,
                                    onExportCsv = launchCsvExport
                                )
                                BottomTab.PROFILE -> ProfileScreen(
                                    state = state,
                                    onOpenSubScreen = { activeSubScreen = it },
                                    onSetThemeMode = viewModel::setThemeMode,
                                    onSetFamilyName = viewModel::setFamilyName,
                                    onBackupClick = launchBackup,
                                    onRestoreClick = launchRestore,
                                    onClearAllData = viewModel::clearAllData
                                )
                                BottomTab.ADD -> Unit
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeMoneyBottomBar(
    currentTab: BottomTab,
    onSelectTab: (BottomTab) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                BottomNavItem(
                    label = "Home",
                    selected = currentTab == BottomTab.HOME,
                    selectedIcon = Icons.Rounded.Home,
                    unselectedIcon = Icons.Outlined.Home,
                    onClick = { onSelectTab(BottomTab.HOME) },
                    testTag = "nav_home",
                    modifier = Modifier.weight(1f)
                )
                BottomNavItem(
                    label = "Expenses",
                    selected = currentTab == BottomTab.EXPENSES,
                    selectedIcon = Icons.Rounded.ReceiptLong,
                    unselectedIcon = Icons.Outlined.ReceiptLong,
                    onClick = { onSelectTab(BottomTab.EXPENSES) },
                    testTag = "nav_expenses",
                    modifier = Modifier.weight(1f)
                )
                // Prominent Center Add (+) Action
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    FloatingActionButton(
                        onClick = { onSelectTab(BottomTab.ADD) },
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .size(50.dp)
                            .testTag("nav_add")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add expense or income",
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                BottomNavItem(
                    label = "Reports",
                    selected = currentTab == BottomTab.REPORTS,
                    selectedIcon = Icons.Rounded.BarChart,
                    unselectedIcon = Icons.Outlined.BarChart,
                    onClick = { onSelectTab(BottomTab.REPORTS) },
                    testTag = "nav_reports",
                    modifier = Modifier.weight(1f)
                )
                BottomNavItem(
                    label = "Profile",
                    selected = currentTab == BottomTab.PROFILE,
                    selectedIcon = Icons.Rounded.Person,
                    unselectedIcon = Icons.Outlined.Person,
                    onClick = { onSelectTab(BottomTab.PROFILE) },
                    testTag = "nav_profile",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    selected: Boolean,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(56.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(100.dp))
                .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                .padding(horizontal = 14.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (selected) selectedIcon else unselectedIcon,
                contentDescription = label,
                tint = if (selected) activeColor else inactiveColor,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) activeColor else inactiveColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HomeMoneyNavRail(
    currentTab: BottomTab,
    onSelectTab: (BottomTab) -> Unit
) {
    NavigationRail(
        header = {
            FloatingActionButton(
                onClick = { onSelectTab(BottomTab.ADD) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.padding(top = 8.dp).testTag("rail_add")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add entry")
            }
        }
    ) {
        Spacer(Modifier.height(12.dp))
        val items = listOf(
            Triple(BottomTab.HOME, Icons.Rounded.Home, Icons.Outlined.Home),
            Triple(BottomTab.EXPENSES, Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
            Triple(BottomTab.REPORTS, Icons.Rounded.BarChart, Icons.Outlined.BarChart),
            Triple(BottomTab.PROFILE, Icons.Rounded.Person, Icons.Outlined.Person)
        )
        items.forEach { (tab, selIcon, unselIcon) ->
            val selected = currentTab == tab
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = if (selected) selIcon else unselIcon,
                        contentDescription = tab.label
                    )
                },
                label = { Text(tab.label) }
            )
        }
    }
}
