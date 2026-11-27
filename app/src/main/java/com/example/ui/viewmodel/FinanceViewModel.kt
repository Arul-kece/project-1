package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.AppPreferences
import com.example.data.local.BudgetAllocationEntity
import com.example.data.local.FinancialTargetEntity
import com.example.data.local.InstallmentEntity
import com.example.data.local.InstallmentPaymentEntity
import com.example.data.local.SheetsSyncMode
import com.example.data.local.SyncQueueEntity
import com.example.data.local.ThemeMode
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.data.repository.FinanceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class AppTab(val label: String) {
    BERANDA("Beranda"),
    AUTO_SPLIT("Auto-Split"),
    MUTASI("Mutasi"),
    CICILAN("Cicilan")
}

enum class MutationFilter(val label: String) {
    ALL("Semua"),
    INCOME("Pemasukan"),
    EXPENSE("Pengeluaran"),
    AUTO_SPLIT("Auto-Split")
}

data class MonthlyTrendPoint(
    val monthLabel: String,
    val income: Long,
    val expense: Long,
    val isCurrentMonth: Boolean
)

data class TransactionDateGroup(
    val headerLabel: String,
    val dateSubtitle: String,
    val netAmount: Long,
    val items: List<TransactionEntity>
)

data class FinanceUiState(
    val preferences: AppPreferences = AppPreferences(),
    val isOnline: Boolean = true,
    val isSyncing: Boolean = false,
    val pendingSyncCount: Int = 0,
    val syncQueue: List<SyncQueueEntity> = emptyList(),
    val currentMonthLabel: String = "",
    // Dashboard metrics (all start at 0)
    val monthlyIncome: Long = 0L,
    val monthlyExpense: Long = 0L,
    val monthlySurplus: Long = 0L,
    val incomeGrowthPercent: Int = 0,
    val budgetUsedPercent: Int = 0,
    val allocations: List<BudgetAllocationEntity> = AppDatabase.defaultZeroAllocations(),
    val totalAllocationPercent: Int = 0,
    val allocationBaseAmount: Long = 0L,
    val sixMonthTrend: List<MonthlyTrendPoint> = emptyList(),
    val financialTarget: FinancialTargetEntity = AppDatabase.defaultZeroTarget(),
    val targetProgressPercent: Int = 0,
    // Mutasi screen
    val searchQuery: String = "",
    val selectedMutationFilter: MutationFilter = MutationFilter.ALL,
    val selectedAccountFilter: String = "Semua",
    val availableAccounts: List<String> = listOf("Semua", "BCA", "Mandiri", "Jago"),
    val groupedTransactions: List<TransactionDateGroup> = emptyList(),
    val totalTransactionCount: Int = 0,
    // Cicilan screen
    val installments: List<InstallmentEntity> = emptyList(),
    val installmentPayments: List<InstallmentPaymentEntity> = emptyList(),
    val totalMonthlyInstallmentDue: Long = 0L,
    val totalMonthlyInstallmentPaid: Long = 0L,
    val totalRemainingPrincipal: Long = 0L,
    val paidInstallmentCount: Int = 0,
    val installmentProgressPercent: Int = 0,
    val nextDueInstallment: InstallmentEntity? = null,
    // One-shot feedback
    val snackbarMessage: String? = null
)

private data class FilterState(
    val searchQuery: String = "",
    val mutationFilter: MutationFilter = MutationFilter.ALL,
    val accountFilter: String = "Semua"
)

class FinanceViewModel(private val repository: FinanceRepository) : ViewModel() {

    private val filterState = MutableStateFlow(FilterState())
    private val _snackbarMessage = MutableStateFlow<String?>(null)

    private val coreDataFlow = combine(
        repository.preferences,
        repository.transactions,
        repository.allocations,
        repository.installments,
        repository.installmentPayments
    ) { prefs, txs, allocs, insts, pays ->
        CoreDataBundle(prefs, txs, allocs, insts, pays)
    }

    private val syncAndMetaFlow = combine(
        repository.financialTarget,
        repository.isOnline,
        repository.isSyncing,
        repository.syncQueue,
        filterState
    ) { target, online, syncing, queue, filters ->
        SyncMetaBundle(target, online, syncing, queue, filters)
    }

    val uiState: StateFlow<FinanceUiState> = combine(
        coreDataFlow,
        syncAndMetaFlow,
        _snackbarMessage
    ) { core, meta, snackbar ->
        buildUiState(core, meta, snackbar)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FinanceUiState(currentMonthLabel = currentMonthYearLabel())
    )

    private fun buildUiState(
        core: CoreDataBundle,
        meta: SyncMetaBundle,
        snackbar: String?
    ): FinanceUiState {
        val nowCal = Calendar.getInstance()
        val currentYear = nowCal.get(Calendar.YEAR)
        val currentMonth = nowCal.get(Calendar.MONTH)

        val currentMonthTxs = core.transactions.filter { tx ->
            val c = Calendar.getInstance().apply { timeInMillis = tx.timestamp }
            c.get(Calendar.YEAR) == currentYear && c.get(Calendar.MONTH) == currentMonth
        }

        val monthlyIncome = currentMonthTxs
            .filter { it.type == TransactionType.INCOME.name }
            .sumOf { it.amount }

        val monthlyExpense = currentMonthTxs
            .filter { it.type == TransactionType.EXPENSE.name }
            .sumOf { it.amount }

        val monthlySurplus = monthlyIncome - monthlyExpense

        // Previous month income for growth %
        val prevCal = Calendar.getInstance().apply { add(Calendar.MONTH, -1) }
        val prevYear = prevCal.get(Calendar.YEAR)
        val prevMonth = prevCal.get(Calendar.MONTH)
        val prevMonthIncome = core.transactions.filter { tx ->
            val c = Calendar.getInstance().apply { timeInMillis = tx.timestamp }
            c.get(Calendar.YEAR) == prevYear && c.get(Calendar.MONTH) == prevMonth &&
                tx.type == TransactionType.INCOME.name
        }.sumOf { it.amount }

        val incomeGrowthPercent = when {
            monthlyIncome == 0L -> 0
            prevMonthIncome == 0L -> 100
            else -> (((monthlyIncome - prevMonthIncome) * 100L) / prevMonthIncome).toInt()
        }

        val budgetUsedPercent = if (monthlyIncome > 0L) {
            ((monthlyExpense * 100L) / monthlyIncome).toInt().coerceIn(0, 100)
        } else 0

        val allocations = core.allocations.ifEmpty { AppDatabase.defaultZeroAllocations() }
        val totalAllocPct = allocations.sumOf { it.percentage }
        val allocationBase = if (core.preferences.detectedSalaryBalance > 0L) {
            core.preferences.detectedSalaryBalance
        } else {
            monthlyIncome
        }

        // Build 6-month trend dynamically
        val sixMonthTrend = buildSixMonthTrend(core.transactions)

        // Target
        val target = core.targetOrDefault(meta.target)
        val targetProgressPct = if (target.targetAmount > 0L) {
            ((target.collectedAmount * 100L) / target.targetAmount).toInt().coerceIn(0, 100)
        } else 0

        // Mutasi filtering
        val dynamicAccounts = (listOf("Semua", "BCA", "Mandiri", "Jago") +
            core.transactions.map { it.account }.filter { it.isNotBlank() })
            .distinct()

        val filteredTxs = core.transactions.filter { tx ->
            val matchesQuery = meta.filters.searchQuery.isBlank() ||
                tx.title.contains(meta.filters.searchQuery, ignoreCase = true) ||
                tx.category.contains(meta.filters.searchQuery, ignoreCase = true) ||
                tx.paymentMethod.contains(meta.filters.searchQuery, ignoreCase = true)

            val matchesType = when (meta.filters.mutationFilter) {
                MutationFilter.ALL -> true
                MutationFilter.INCOME -> tx.type == TransactionType.INCOME.name
                MutationFilter.EXPENSE -> tx.type == TransactionType.EXPENSE.name
                MutationFilter.AUTO_SPLIT -> tx.type == TransactionType.AUTO_SPLIT.name
            }

            val matchesAccount = meta.filters.accountFilter == "Semua" ||
                tx.account.equals(meta.filters.accountFilter, ignoreCase = true)

            matchesQuery && matchesType && matchesAccount
        }

        val grouped = groupTransactionsByDate(filteredTxs)

        // Cicilan calculations
        val totalMonthlyDue = core.installments.sumOf { it.monthlyAmount }
        val totalMonthlyPaid = core.installments.filter { it.isPaidThisMonth }.sumOf { it.monthlyAmount }
        val paidCount = core.installments.count { it.isPaidThisMonth }
        val installmentPct = if (totalMonthlyDue > 0L) {
            ((totalMonthlyPaid * 100L) / totalMonthlyDue).toInt().coerceIn(0, 100)
        } else 0
        val remainingPrincipal = core.installments.sumOf { inst ->
            val remMonths = (inst.totalTenor - inst.paidTenor).coerceAtLeast(0)
            inst.monthlyAmount * remMonths
        }
        val nextDue = core.installments.firstOrNull { !it.isPaidThisMonth }

        return FinanceUiState(
            preferences = core.preferences,
            isOnline = meta.isOnline,
            isSyncing = meta.isSyncing,
            pendingSyncCount = meta.syncQueue.size,
            syncQueue = meta.syncQueue,
            currentMonthLabel = currentMonthYearLabel(),
            monthlyIncome = monthlyIncome,
            monthlyExpense = monthlyExpense,
            monthlySurplus = monthlySurplus,
            incomeGrowthPercent = incomeGrowthPercent,
            budgetUsedPercent = budgetUsedPercent,
            allocations = allocations,
            totalAllocationPercent = totalAllocPct,
            allocationBaseAmount = allocationBase,
            sixMonthTrend = sixMonthTrend,
            financialTarget = target,
            targetProgressPercent = targetProgressPct,
            searchQuery = meta.filters.searchQuery,
            selectedMutationFilter = meta.filters.mutationFilter,
            selectedAccountFilter = meta.filters.accountFilter,
            availableAccounts = dynamicAccounts,
            groupedTransactions = grouped,
            totalTransactionCount = core.transactions.size,
            installments = core.installments,
            installmentPayments = core.installmentPayments,
            totalMonthlyInstallmentDue = totalMonthlyDue,
            totalMonthlyInstallmentPaid = totalMonthlyPaid,
            totalRemainingPrincipal = remainingPrincipal,
            paidInstallmentCount = paidCount,
            installmentProgressPercent = installmentPct,
            nextDueInstallment = nextDue,
            snackbarMessage = snackbar
        )
    }

    private fun buildSixMonthTrend(transactions: List<TransactionEntity>): List<MonthlyTrendPoint> {
        val monthShortNames = arrayOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
        val now = Calendar.getInstance()
        val points = mutableListOf<MonthlyTrendPoint>()
        for (offset in -5..0) {
            val c = (now.clone() as Calendar).apply { add(Calendar.MONTH, offset) }
            val y = c.get(Calendar.YEAR)
            val m = c.get(Calendar.MONTH)
            val monthTxs = transactions.filter { tx ->
                val tc = Calendar.getInstance().apply { timeInMillis = tx.timestamp }
                tc.get(Calendar.YEAR) == y && tc.get(Calendar.MONTH) == m
            }
            val inc = monthTxs.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }
            val exp = monthTxs.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }
            points.add(
                MonthlyTrendPoint(
                    monthLabel = monthShortNames[m],
                    income = inc,
                    expense = exp,
                    isCurrentMonth = offset == 0
                )
            )
        }
        return points
    }

    private fun groupTransactionsByDate(transactions: List<TransactionEntity>): List<TransactionDateGroup> {
        if (transactions.isEmpty()) return emptyList()
        val localeId = Locale("in", "ID")
        val dayKeyFormat = SimpleDateFormat("yyyyMMdd", Locale.US)
        val prettyDateFormat = SimpleDateFormat("dd MMM yyyy", localeId)

        val todayKey = dayKeyFormat.format(Date())
        val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        val yesterdayKey = dayKeyFormat.format(yesterdayCal.time)

        return transactions
            .groupBy { dayKeyFormat.format(Date(it.timestamp)) }
            .entries
            .sortedByDescending { it.key }
            .map { (dayKey, items) ->
                val sampleDate = Date(items.first().timestamp)
                val formattedDate = prettyDateFormat.format(sampleDate)
                val header = when (dayKey) {
                    todayKey -> "HARI INI"
                    yesterdayKey -> "KEMARIN"
                    else -> formattedDate.uppercase(localeId)
                }
                val subtitle = if (dayKey == todayKey || dayKey == yesterdayKey) formattedDate else ""
                val net = items.sumOf { tx ->
                    if (tx.type == TransactionType.INCOME.name) tx.amount else -tx.amount
                }
                TransactionDateGroup(header, subtitle, net, items)
            }
    }

    private fun currentMonthYearLabel(): String {
        val monthFullNames = arrayOf(
            "Januari", "Februari", "Maret", "April", "Mei", "Juni",
            "Juli", "Agustus", "September", "Oktober", "November", "Desember"
        )
        val cal = Calendar.getInstance()
        return "${monthFullNames[cal.get(Calendar.MONTH)]} ${cal.get(Calendar.YEAR)}"
    }

    // -------------------------------------------------------------------------
    // User Actions
    // -------------------------------------------------------------------------
    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun setSearchQuery(query: String) {
        filterState.value = filterState.value.copy(searchQuery = query)
    }

    fun setMutationFilter(filter: MutationFilter) {
        filterState.value = filterState.value.copy(mutationFilter = filter)
    }

    fun setAccountFilter(account: String) {
        filterState.value = filterState.value.copy(accountFilter = account)
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun toggleDarkModeQuick(currentlyDark: Boolean) {
        viewModelScope.launch {
            repository.setThemeMode(if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK)
        }
    }

    fun setAutoSplitEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoSplitEnabled(enabled) }
    }

    fun setPaydayDay(day: Int) {
        viewModelScope.launch {
            repository.setPaydayDay(day)
            _snackbarMessage.value = "Jadwal Auto-Split diatur tiap tanggal $day"
        }
    }

    fun updateSourceAccount(bankLabel: String, holder: String, balance: Long) {
        viewModelScope.launch {
            repository.updateSourceAccount(bankLabel, holder, balance)
            _snackbarMessage.value = "Sumber alokasi diperbarui"
        }
    }

    fun addTransaction(
        title: String,
        category: String,
        type: TransactionType,
        amount: Long,
        account: String,
        paymentMethod: String,
        note: String = ""
    ) {
        viewModelScope.launch {
            repository.addTransaction(title, category, type, amount, account, paymentMethod, note)
            val offlineNote = if (!uiState.value.isOnline) " (tersimpan offline, akan sync otomatis)" else ""
            _snackbarMessage.value = "Transaksi dicatat$offlineNote"
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            repository.deleteTransaction(tx)
            _snackbarMessage.value = "Transaksi dihapus"
        }
    }

    fun saveAllocations(updated: List<BudgetAllocationEntity>) {
        viewModelScope.launch {
            repository.saveAllocations(updated, uiState.value.allocationBaseAmount)
            _snackbarMessage.value = "Pengaturan pembagian pos disimpan"
        }
    }

    fun applyMindful50201515Preset() {
        viewModelScope.launch {
            val current = uiState.value.allocations
            val percentages = listOf(50, 20, 15, 15)
            val updated = current.mapIndexed { idx, item ->
                item.copy(percentage = percentages.getOrElse(idx) { 0 })
            }
            repository.saveAllocations(updated, uiState.value.allocationBaseAmount)
            _snackbarMessage.value = "Preset 50/20/15/15 diterapkan"
        }
    }

    fun zeroAllocations() {
        viewModelScope.launch {
            val updated = uiState.value.allocations.map { it.copy(percentage = 0) }
            repository.saveAllocations(updated, uiState.value.allocationBaseAmount)
            _snackbarMessage.value = "Semua persentase alokasi dinolkan ke 0%"
        }
    }

    fun executeAutoSplitNow() {
        viewModelScope.launch {
            val state = uiState.value
            if (state.allocationBaseAmount <= 0L) {
                _snackbarMessage.value = "Masukkan saldo gajian / pemasukan terlebih dahulu"
                return@launch
            }
            if (state.totalAllocationPercent <= 0) {
                _snackbarMessage.value = "Atur persentase alokasi (mis. 50/20/15/15) terlebih dahulu"
                return@launch
            }
            repository.executeAutoSplitNow(state.allocationBaseAmount, state.allocations)
            _snackbarMessage.value = "Auto-Split berhasil dieksekusi & dicatat di Mutasi"
        }
    }

    fun updateFinancialTarget(
        name: String,
        collectedAmount: Long,
        targetAmount: Long,
        estimatedCompletion: String
    ) {
        viewModelScope.launch {
            repository.updateFinancialTarget(name, collectedAmount, targetAmount, estimatedCompletion)
            _snackbarMessage.value = "Target keuangan diperbarui"
        }
    }

    fun addInstallment(
        name: String,
        institution: String,
        monthlyAmount: Long,
        totalTenor: Int,
        paidTenor: Int,
        dueDayOfMonth: Int,
        iconKey: String
    ) {
        viewModelScope.launch {
            repository.addInstallment(name, institution, monthlyAmount, totalTenor, paidTenor, dueDayOfMonth, iconKey)
            _snackbarMessage.value = "Cicilan baru ditambahkan"
        }
    }

    fun payInstallment(installmentId: String) {
        viewModelScope.launch {
            repository.payInstallment(installmentId)
            _snackbarMessage.value = "Cicilan bulan ini ditandai LUNAS & tercatat di Mutasi"
        }
    }

    fun deleteInstallment(id: String) {
        viewModelScope.launch {
            repository.deleteInstallment(id)
            _snackbarMessage.value = "Cicilan dihapus"
        }
    }

    fun resetAllToZero() {
        viewModelScope.launch {
            repository.resetAllToZero()
            _snackbarMessage.value = "Semua angka berhasil dinolkan ke Rp 0"
        }
    }

    fun saveAndTestSheetsConfig(
        mode: SheetsSyncMode,
        appsScriptUrl: String,
        spreadsheetId: String,
        oauthAccessToken: String,
        realtimeEnabled: Boolean,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            val saveRes = repository.updateSheetsConfig(
                mode = mode,
                appsScriptUrl = appsScriptUrl,
                spreadsheetId = spreadsheetId,
                oauthAccessToken = oauthAccessToken,
                realtimeEnabled = realtimeEnabled
            )
            if (saveRes.isFailure) {
                val msg = saveRes.exceptionOrNull()?.message ?: "Konfigurasi tidak valid"
                onResult(false, msg)
                return@launch
            }
            val testRes = repository.testGoogleSheetsConnection()
            if (testRes.isSuccess) {
                val syncResult = repository.syncPendingQueue()
                val msg = if (syncResult.syncedCount > 0) {
                    "${testRes.getOrThrow()} (${syncResult.syncedCount} antrean disinkronkan)"
                } else {
                    testRes.getOrThrow()
                }
                onResult(true, msg)
            } else {
                onResult(false, testRes.exceptionOrNull()?.message ?: "Gagal menghubungkan ke Google Sheets")
            }
        }
    }

    fun createBackupSpreadsheet(
        oauthAccessToken: String,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            val prefs = uiState.value.preferences
            repository.updateSheetsConfig(
                mode = SheetsSyncMode.SHEETS_API_V4,
                appsScriptUrl = prefs.appsScriptUrl,
                spreadsheetId = prefs.spreadsheetId,
                oauthAccessToken = oauthAccessToken,
                realtimeEnabled = prefs.realtimeBackupEnabled
            )
            val res = repository.createFormattedGoogleSpreadsheet()
            if (res.isSuccess) {
                onResult(true, "Spreadsheet dibuat! ID: ${res.getOrThrow()}")
            } else {
                onResult(false, res.exceptionOrNull()?.message ?: "Gagal membuat Spreadsheet")
            }
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            val res = repository.syncPendingQueue()
            _snackbarMessage.value = res.message
        }
    }

    fun exportCsv(onReady: (Uri) -> Unit) {
        viewModelScope.launch {
            val res = repository.exportTransactionsCsv()
            if (res.isSuccess) {
                onReady(res.getOrThrow())
            } else {
                _snackbarMessage.value = "Gagal membuat file CSV: ${res.exceptionOrNull()?.message}"
            }
        }
    }

    private data class CoreDataBundle(
        val preferences: AppPreferences,
        val transactions: List<TransactionEntity>,
        val allocations: List<BudgetAllocationEntity>,
        val installments: List<InstallmentEntity>,
        val installmentPayments: List<InstallmentPaymentEntity>
    ) {
        fun targetOrDefault(target: FinancialTargetEntity?): FinancialTargetEntity =
            target ?: AppDatabase.defaultZeroTarget()
    }

    private data class SyncMetaBundle(
        val target: FinancialTargetEntity?,
        val isOnline: Boolean,
        val isSyncing: Boolean,
        val syncQueue: List<SyncQueueEntity>,
        val filters: FilterState
    )

    class Factory(private val repository: FinanceRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FinanceViewModel(repository) as T
        }
    }
}
