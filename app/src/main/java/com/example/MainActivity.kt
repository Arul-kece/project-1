package com.example

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.ThemeMode
import com.example.data.local.TransactionType
import com.example.ui.components.AddInstallmentDialog
import com.example.ui.components.AddTransactionDialog
import com.example.ui.components.ArusKasBottomBar
import com.example.ui.components.ArusKasNavigationRail
import com.example.ui.components.ArusKasTopBar
import com.example.ui.components.EditTargetDialog
import com.example.ui.screens.AutoSplitScreen
import com.example.ui.screens.CicilanScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.MutasiScreen
import com.example.ui.screens.SyncSettingsScreen
import com.example.ui.theme.ArusKasTheme
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.FinanceViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as ArusKasApp
        val factory = FinanceViewModel.Factory(app.container.financeRepository)

        setContent {
            val viewModel: FinanceViewModel = viewModel(factory = factory)
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            val systemDark = isSystemInDarkTheme()
            val isDarkTheme = when (state.preferences.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            // Dynamically adapt system status/nav bar icon contrast for Light vs Dark mode
            DisposableEffect(isDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDarkTheme) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDarkTheme) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    }
                )
                onDispose {}
            }

            ArusKasTheme(darkTheme = isDarkTheme) {
                ArusKasRootApp(
                    viewModel = viewModel,
                    isDarkTheme = isDarkTheme
                )
            }
        }
    }
}

@Composable
private fun ArusKasRootApp(
    viewModel: FinanceViewModel,
    isDarkTheme: Boolean
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val ext = LocalExtendedColors.current

    var selectedTab by rememberSaveable { mutableStateOf(AppTab.BERANDA) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var addTxDialogType by remember { mutableStateOf<TransactionType?>(null) }
    var showAddInstallmentDialog by remember { mutableStateOf(false) }
    var showEditTargetDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    val screenTitle = when (selectedTab) {
        AppTab.BERANDA -> stringResource(R.string.header_dashboard)
        AppTab.AUTO_SPLIT -> stringResource(R.string.header_auto_split)
        AppTab.MUTASI -> stringResource(R.string.header_mutasi)
        AppTab.CICILAN -> stringResource(R.string.header_cicilan)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(ext.canvasTop, ext.canvasMid, ext.canvasBottom)
                )
            )
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useNavigationRail) {
                    ArusKasNavigationRail(
                        selectedTab = selectedTab,
                        onSelectTab = { selectedTab = it }
                    )
                }

                Scaffold(
                    containerColor = Color.Transparent,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        ArusKasTopBar(
                            title = screenTitle,
                            subtitleChip = if (selectedTab == AppTab.BERANDA) state.currentMonthLabel else null,
                            isOnline = state.isOnline,
                            isSyncing = state.isSyncing,
                            isSheetsConfigured = state.preferences.isSheetsConfigured,
                            pendingSyncCount = state.pendingSyncCount,
                            isDarkTheme = isDarkTheme,
                            onToggleTheme = { viewModel.toggleDarkModeQuick(isDarkTheme) },
                            onOpenSyncSettings = { showSettings = true }
                        )
                    },
                    bottomBar = {
                        if (!useNavigationRail) {
                            ArusKasBottomBar(
                                selectedTab = selectedTab,
                                onSelectTab = { selectedTab = it }
                            )
                        }
                    },
                    floatingActionButton = {
                        if (selectedTab == AppTab.MUTASI || selectedTab == AppTab.CICILAN) {
                            FloatingActionButton(
                                onClick = {
                                    if (selectedTab == AppTab.CICILAN) {
                                        showAddInstallmentDialog = true
                                    } else {
                                        addTxDialogType = TransactionType.EXPENSE
                                    }
                                },
                                shape = CircleShape,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = Color.White,
                                modifier = Modifier.testTag("main_fab_add")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = if (selectedTab == AppTab.CICILAN) {
                                        stringResource(R.string.cd_add_installment)
                                    } else {
                                        stringResource(R.string.cd_add_transaction)
                                    }
                                )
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
                        Crossfade(
                            targetState = selectedTab,
                            label = "tab_crossfade",
                            modifier = Modifier.widthIn(max = 720.dp)
                        ) { tab ->
                            when (tab) {
                                AppTab.BERANDA -> DashboardScreen(
                                    state = state,
                                    onQuickAddTransaction = { type -> addTxDialogType = type },
                                    onOpenAutoSplit = { selectedTab = AppTab.AUTO_SPLIT },
                                    onEditTarget = { showEditTargetDialog = true }
                                )
                                AppTab.AUTO_SPLIT -> AutoSplitScreen(
                                    state = state,
                                    onToggleAutoSplit = viewModel::setAutoSplitEnabled,
                                    onUpdateSourceAccount = viewModel::updateSourceAccount,
                                    onSaveAllocations = viewModel::saveAllocations,
                                    onApplyPreset = viewModel::applyMindful50201515Preset,
                                    onZeroAllocations = viewModel::zeroAllocations,
                                    onExecuteSplitNow = viewModel::executeAutoSplitNow
                                )
                                AppTab.MUTASI -> MutasiScreen(
                                    state = state,
                                    onSearchChange = viewModel::setSearchQuery,
                                    onFilterChange = viewModel::setMutationFilter,
                                    onAccountFilterChange = viewModel::setAccountFilter,
                                    onAddTransaction = { addTxDialogType = TransactionType.EXPENSE },
                                    onDeleteTransaction = viewModel::deleteTransaction,
                                    onExportCsv = {
                                        viewModel.exportCsv { uri ->
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/csv"
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                putExtra(Intent.EXTRA_SUBJECT, "Laporan Mutasi Arus Kas")
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(
                                                Intent.createChooser(shareIntent, "Bagikan Laporan Mutasi CSV")
                                            )
                                        }
                                    }
                                )
                                AppTab.CICILAN -> CicilanScreen(
                                    state = state,
                                    onAddInstallment = { showAddInstallmentDialog = true },
                                    onPayInstallment = viewModel::payInstallment,
                                    onDeleteInstallment = viewModel::deleteInstallment
                                )
                            }
                        }
                    }
                }
            }
        }

        // Full-screen Settings / Backup / Offline Sync / Dark Mode overlay
        AnimatedVisibility(
            visible = showSettings,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            SyncSettingsScreen(
                state = state,
                onClose = { showSettings = false },
                onThemeModeChange = viewModel::setThemeMode,
                onSaveAndTestSheets = viewModel::saveAndTestSheetsConfig,
                onCreateSpreadsheet = viewModel::createBackupSpreadsheet,
                onSyncNow = viewModel::syncNow,
                onResetAllToZero = viewModel::resetAllToZero,
                onShowMessage = viewModel::showMessage
            )
        }
    }

    // Action Dialogs
    addTxDialogType?.let { initialType ->
        AddTransactionDialog(
            initialType = initialType,
            onDismiss = { addTxDialogType = null },
            onConfirm = { title, category, type, amount, account, method ->
                viewModel.addTransaction(title, category, type, amount, account, method)
                addTxDialogType = null
            }
        )
    }

    if (showAddInstallmentDialog) {
        AddInstallmentDialog(
            onDismiss = { showAddInstallmentDialog = false },
            onConfirm = { name, inst, amt, total, paid, due, iconKey ->
                viewModel.addInstallment(name, inst, amt, total, paid, due, iconKey)
                showAddInstallmentDialog = false
            }
        )
    }

    if (showEditTargetDialog) {
        EditTargetDialog(
            target = state.financialTarget,
            onDismiss = { showEditTargetDialog = false },
            onConfirm = { name, collected, goal, est ->
                viewModel.updateFinancialTarget(name, collected, goal, est)
                showEditTargetDialog = false
            }
        )
    }
}
