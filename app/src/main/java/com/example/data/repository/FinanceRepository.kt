package com.example.data.repository

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.AppDatabase
import com.example.data.local.AppPreferences
import com.example.data.local.BudgetAllocationEntity
import com.example.data.local.FinanceDao
import com.example.data.local.FinancialTargetEntity
import com.example.data.local.InstallmentEntity
import com.example.data.local.InstallmentPaymentEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.SheetsSyncMode
import com.example.data.local.SyncQueueEntity
import com.example.data.local.SyncStatus
import com.example.data.local.ThemeMode
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.data.remote.CreateSpreadsheetRequest
import com.example.data.remote.GoogleSheetsService
import com.example.data.remote.NetworkMonitor
import com.example.data.remote.SheetDefinition
import com.example.data.remote.SheetProperties
import com.example.data.remote.SheetsUrlValidator
import com.example.data.remote.SheetsValueRange
import com.example.data.remote.SpreadsheetProperties
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class SyncRunResult(
    val success: Boolean,
    val syncedCount: Int,
    val remainingCount: Int,
    val message: String
)

class FinanceRepository(
    private val context: Context,
    private val dao: FinanceDao,
    private val preferencesManager: PreferencesManager,
    private val networkMonitor: NetworkMonitor,
    private val sheetsService: GoogleSheetsService
) {
    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncMutex = Mutex()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
    val preferences: Flow<AppPreferences> = preferencesManager.preferencesFlow
    val transactions: Flow<List<TransactionEntity>> = dao.observeTransactions()
    val allocations: Flow<List<BudgetAllocationEntity>> = dao.observeAllocations()
    val installments: Flow<List<InstallmentEntity>> = dao.observeInstallments()
    val installmentPayments: Flow<List<InstallmentPaymentEntity>> = dao.observeInstallmentPayments()
    val financialTarget: Flow<FinancialTargetEntity?> = dao.observeFinancialTarget()
    val syncQueue: Flow<List<SyncQueueEntity>> = dao.observeSyncQueue()
    val pendingSyncCount: Flow<Int> = dao.observePendingSyncCount()

    init {
        repoScope.launch {
            ensureZeroInitialized()
        }
        // Automatically flush offline sync queue whenever connectivity returns
        repoScope.launch {
            networkMonitor.isOnline.collect { online ->
                if (online) {
                    val prefs = preferencesManager.preferencesFlow.first()
                    if (prefs.isSheetsConfigured && prefs.realtimeBackupEnabled) {
                        val pending = dao.getPendingSyncQueueOnce()
                        if (pending.isNotEmpty()) {
                            syncPendingQueue()
                        }
                    }
                }
            }
        }
    }

    private suspend fun ensureZeroInitialized() {
        if (dao.getAllocationCount() == 0) {
            dao.upsertAllocations(AppDatabase.defaultZeroAllocations())
        }
        if (dao.getFinancialTargetOnce() == null) {
            dao.upsertFinancialTarget(AppDatabase.defaultZeroTarget())
        }
    }

    // -------------------------------------------------------------------------
    // Theme & Preferences
    // -------------------------------------------------------------------------
    suspend fun setThemeMode(mode: ThemeMode) = preferencesManager.setThemeMode(mode)

    suspend fun setAutoSplitEnabled(enabled: Boolean) = preferencesManager.setAutoSplitEnabled(enabled)

    suspend fun setPaydayDay(day: Int) = preferencesManager.setPaydayDay(day)

    suspend fun updateSourceAccount(bankLabel: String, holder: String, balance: Long) {
        preferencesManager.updateSourceAccount(bankLabel, holder, balance)
    }

    suspend fun updateSheetsConfig(
        mode: SheetsSyncMode,
        appsScriptUrl: String,
        spreadsheetId: String,
        oauthAccessToken: String,
        realtimeEnabled: Boolean
    ): Result<Unit> {
        if (mode == SheetsSyncMode.APPS_SCRIPT && appsScriptUrl.isNotBlank()) {
            val validation = SheetsUrlValidator.validateAppsScriptUrl(appsScriptUrl)
            if (validation.isFailure) {
                return Result.failure(validation.exceptionOrNull() ?: IllegalArgumentException("URL tidak valid"))
            }
        } else if (mode == SheetsSyncMode.SHEETS_API_V4 && spreadsheetId.isNotBlank()) {
            val validation = SheetsUrlValidator.validateSpreadsheetId(spreadsheetId)
            if (validation.isFailure) {
                return Result.failure(validation.exceptionOrNull() ?: IllegalArgumentException("Spreadsheet ID tidak valid"))
            }
        }
        preferencesManager.updateSheetsConfig(
            mode = mode,
            appsScriptUrl = appsScriptUrl,
            spreadsheetId = spreadsheetId,
            oauthAccessToken = oauthAccessToken,
            realtimeEnabled = realtimeEnabled
        )
        return Result.success(Unit)
    }

    // -------------------------------------------------------------------------
    // Transactions (Offline-First + Real-Time Sync)
    // -------------------------------------------------------------------------
    suspend fun addTransaction(
        title: String,
        category: String,
        type: TransactionType,
        amount: Long,
        account: String,
        paymentMethod: String,
        note: String = ""
    ) {
        val cleanAmount = amount.coerceAtLeast(0L)
        val entity = TransactionEntity(
            id = UUID.randomUUID().toString(),
            title = title.trim().ifBlank { "Transaksi" },
            category = category.trim().ifBlank { "Umum" },
            type = type.name,
            amount = cleanAmount,
            account = account.trim().ifBlank { "BCA" },
            paymentMethod = paymentMethod.trim().ifBlank { "Transfer" },
            note = note.trim(),
            timestamp = System.currentTimeMillis(),
            syncStatus = SyncStatus.PENDING.name
        )
        dao.upsertTransaction(entity)

        if (type == TransactionType.INCOME) {
            val currentPrefs = preferencesManager.preferencesFlow.first()
            preferencesManager.setDetectedSalaryBalance(currentPrefs.detectedSalaryBalance + cleanAmount)
        }

        val payload = JSONObject().apply {
            put("entityType", "TRANSACTION")
            put("entityId", entity.id)
            put("action", "UPSERT")
            put("timestampIso", formatIso(entity.timestamp))
            put("type", entity.type)
            put("title", entity.title)
            put("category", entity.category)
            put("amount", entity.amount)
            put("account", entity.account)
            put("paymentMethod", entity.paymentMethod)
            put("note", entity.note)
        }

        dao.enqueueSyncItem(
            SyncQueueEntity(
                entityType = "TRANSACTION",
                entityId = entity.id,
                action = "UPSERT",
                payloadJson = payload.toString()
            )
        )
        triggerRealtimeSyncIfPossible()
    }

    suspend fun deleteTransaction(transaction: TransactionEntity) {
        dao.deleteTransaction(transaction.id)
        val payload = JSONObject().apply {
            put("entityType", "TRANSACTION")
            put("entityId", transaction.id)
            put("action", "DELETE")
            put("timestampIso", formatIso(System.currentTimeMillis()))
            put("type", transaction.type)
            put("title", transaction.title)
            put("category", transaction.category)
            put("amount", transaction.amount)
            put("account", transaction.account)
            put("paymentMethod", transaction.paymentMethod)
        }
        dao.enqueueSyncItem(
            SyncQueueEntity(
                entityType = "TRANSACTION",
                entityId = transaction.id,
                action = "DELETE",
                payloadJson = payload.toString()
            )
        )
        triggerRealtimeSyncIfPossible()
    }

    // -------------------------------------------------------------------------
    // Budget Allocations & Auto-Split
    // -------------------------------------------------------------------------
    suspend fun saveAllocations(
        updated: List<BudgetAllocationEntity>,
        baseAmount: Long
    ) {
        val pendingList = updated.map { it.copy(syncStatus = SyncStatus.PENDING.name) }
        dao.upsertAllocations(pendingList)

        val arr = JSONArray()
        pendingList.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("percentage", item.percentage)
                    put("targetAccount", item.targetAccount)
                    put("amount", (baseAmount * item.percentage) / 100L)
                }
            )
        }
        val payload = JSONObject().apply {
            put("entityType", "AUTO_SPLIT")
            put("entityId", "allocations")
            put("action", "UPSERT")
            put("timestampIso", formatIso(System.currentTimeMillis()))
            put("allocations", arr)
        }
        dao.enqueueSyncItem(
            SyncQueueEntity(
                entityType = "AUTO_SPLIT",
                entityId = "allocations",
                action = "UPSERT",
                payloadJson = payload.toString()
            )
        )
        triggerRealtimeSyncIfPossible()
    }

    suspend fun executeAutoSplitNow(baseAmount: Long, allocations: List<BudgetAllocationEntity>) {
        if (baseAmount <= 0L) return
        val activeAllocations = allocations.filter { it.percentage > 0 }
        for (bucket in activeAllocations) {
            val splitAmount = (baseAmount * bucket.percentage) / 100L
            if (splitAmount > 0L) {
                addTransaction(
                    title = "Auto-Split: ${bucket.name}",
                    category = "Auto-Split (${bucket.percentage}%)",
                    type = TransactionType.AUTO_SPLIT,
                    amount = splitAmount,
                    account = bucket.targetAccount.substringBefore(" "),
                    paymentMethod = "Auto-Split",
                    note = "Alokasi otomatis ke ${bucket.targetAccount}"
                )
            }
        }
    }

    // -------------------------------------------------------------------------
    // Financial Target
    // -------------------------------------------------------------------------
    suspend fun updateFinancialTarget(
        name: String,
        collectedAmount: Long,
        targetAmount: Long,
        estimatedCompletion: String
    ) {
        val entity = FinancialTargetEntity(
            id = 1,
            name = name.trim().ifBlank { "Target Keuangan" },
            collectedAmount = collectedAmount.coerceAtLeast(0L),
            targetAmount = targetAmount.coerceAtLeast(0L),
            estimatedCompletion = estimatedCompletion.trim().ifBlank { "On Track" },
            syncStatus = SyncStatus.PENDING.name
        )
        dao.upsertFinancialTarget(entity)

        val payload = JSONObject().apply {
            put("entityType", "TARGET")
            put("entityId", "target_1")
            put("action", "UPSERT")
            put("timestampIso", formatIso(System.currentTimeMillis()))
            put("name", entity.name)
            put("collectedAmount", entity.collectedAmount)
            put("targetAmount", entity.targetAmount)
            put("estimatedCompletion", entity.estimatedCompletion)
        }
        dao.enqueueSyncItem(
            SyncQueueEntity(
                entityType = "TARGET",
                entityId = "target_1",
                action = "UPSERT",
                payloadJson = payload.toString()
            )
        )
        triggerRealtimeSyncIfPossible()
    }

    // -------------------------------------------------------------------------
    // Installments (Cicilan)
    // -------------------------------------------------------------------------
    suspend fun addInstallment(
        name: String,
        institution: String,
        monthlyAmount: Long,
        totalTenor: Int,
        paidTenor: Int,
        dueDayOfMonth: Int,
        iconKey: String
    ) {
        val cleanTotal = totalTenor.coerceAtLeast(1)
        val cleanPaid = paidTenor.coerceIn(0, cleanTotal)
        val refCode = "#CIC-${UUID.randomUUID().toString().take(6).uppercase()}"
        val entity = InstallmentEntity(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifBlank { "Cicilan Baru" },
            institution = institution.trim().ifBlank { "Bank / Leasing" },
            monthlyAmount = monthlyAmount.coerceAtLeast(0L),
            totalTenor = cleanTotal,
            paidTenor = cleanPaid,
            dueDayOfMonth = dueDayOfMonth.coerceIn(1, 31),
            isPaidThisMonth = cleanPaid >= cleanTotal,
            lastPaidTimestamp = null,
            referenceCode = refCode,
            iconKey = iconKey,
            syncStatus = SyncStatus.PENDING.name
        )
        dao.upsertInstallment(entity)

        val payload = JSONObject().apply {
            put("entityType", "INSTALLMENT")
            put("entityId", entity.id)
            put("action", "UPSERT")
            put("timestampIso", formatIso(System.currentTimeMillis()))
            put("name", entity.name)
            put("institution", entity.institution)
            put("amount", entity.monthlyAmount)
            put("paidTenor", entity.paidTenor)
            put("totalTenor", entity.totalTenor)
            put("status", if (entity.isPaidThisMonth) "LUNAS" else "MENUNGGU")
            put("referenceCode", entity.referenceCode)
        }
        dao.enqueueSyncItem(
            SyncQueueEntity(
                entityType = "INSTALLMENT",
                entityId = entity.id,
                action = "UPSERT",
                payloadJson = payload.toString()
            )
        )
        triggerRealtimeSyncIfPossible()
    }

    suspend fun payInstallment(installmentId: String) {
        val item = dao.getInstallmentById(installmentId) ?: return
        if (item.isPaidThisMonth) return

        val now = System.currentTimeMillis()
        val updatedTenor = (item.paidTenor + 1).coerceAtMost(item.totalTenor)
        val updated = item.copy(
            paidTenor = updatedTenor,
            isPaidThisMonth = true,
            lastPaidTimestamp = now,
            syncStatus = SyncStatus.PENDING.name
        )
        dao.updateInstallment(updated)

        val paymentRef = "PAY-${UUID.randomUUID().toString().take(8).uppercase()}"
        val payment = InstallmentPaymentEntity(
            id = UUID.randomUUID().toString(),
            installmentId = item.id,
            installmentName = item.name,
            amount = item.monthlyAmount,
            paidTimestamp = now,
            referenceCode = paymentRef,
            syncStatus = SyncStatus.PENDING.name
        )
        dao.upsertInstallmentPayment(payment)

        // Also record as an Expense transaction so Beranda & Mutasi stay completely in sync!
        addTransaction(
            title = "Bayar Cicilan: ${item.name}",
            category = "Cicilan",
            type = TransactionType.EXPENSE,
            amount = item.monthlyAmount,
            account = item.institution.substringBefore(" "),
            paymentMethod = "Autodebet / Bayar",
            note = "Tenor $updatedTenor/${item.totalTenor} • Ref $paymentRef"
        )

        val payload = JSONObject().apply {
            put("entityType", "INSTALLMENT_PAYMENT")
            put("entityId", payment.id)
            put("action", "PAID")
            put("timestampIso", formatIso(now))
            put("name", item.name)
            put("institution", item.institution)
            put("amount", item.monthlyAmount)
            put("paidTenor", updatedTenor)
            put("totalTenor", item.totalTenor)
            put("status", "LUNAS BULAN INI")
            put("referenceCode", paymentRef)
        }
        dao.enqueueSyncItem(
            SyncQueueEntity(
                entityType = "INSTALLMENT_PAYMENT",
                entityId = payment.id,
                action = "PAID",
                payloadJson = payload.toString()
            )
        )
        triggerRealtimeSyncIfPossible()
    }

    suspend fun deleteInstallment(id: String) {
        dao.deleteInstallment(id)
    }

    // -------------------------------------------------------------------------
    // Reset All Numbers to Zero ("Nolkan semua angka")
    // -------------------------------------------------------------------------
    suspend fun resetAllToZero() {
        dao.clearAllTransactions()
        dao.clearAllInstallments()
        dao.clearAllInstallmentPayments()
        dao.upsertAllocations(AppDatabase.defaultZeroAllocations())
        dao.upsertFinancialTarget(AppDatabase.defaultZeroTarget())
        preferencesManager.setDetectedSalaryBalance(0L)

        val payload = JSONObject().apply {
            put("entityType", "RESET_ALL")
            put("entityId", "reset_${System.currentTimeMillis()}")
            put("action", "RESET")
            put("timestampIso", formatIso(System.currentTimeMillis()))
        }
        dao.enqueueSyncItem(
            SyncQueueEntity(
                entityType = "RESET_ALL",
                entityId = "reset",
                action = "RESET",
                payloadJson = payload.toString()
            )
        )
        triggerRealtimeSyncIfPossible()
    }

    // -------------------------------------------------------------------------
    // Real-Time & Offline Queue Sync Engine to Google Sheets
    // -------------------------------------------------------------------------
    private fun triggerRealtimeSyncIfPossible() {
        repoScope.launch {
            val prefs = preferencesManager.preferencesFlow.first()
            if (prefs.realtimeBackupEnabled && prefs.isSheetsConfigured && networkMonitor.checkCurrentConnectivity()) {
                syncPendingQueue()
            }
        }
    }

    suspend fun testGoogleSheetsConnection(): Result<String> = withContext(Dispatchers.IO) {
        if (!networkMonitor.checkCurrentConnectivity()) {
            return@withContext Result.failure(IllegalStateException("Perangkat sedang offline. Data tetap tersimpan lokal dan akan sinkron saat online."))
        }
        val prefs = preferencesManager.preferencesFlow.first()
        when (prefs.syncMode) {
            SheetsSyncMode.APPS_SCRIPT -> {
                val urlResult = SheetsUrlValidator.validateAppsScriptUrl(prefs.appsScriptUrl)
                if (urlResult.isFailure) return@withContext Result.failure(urlResult.exceptionOrNull()!!)
                val pingJson = JSONObject().apply {
                    put("entityType", "PING")
                    put("timestampIso", formatIso(System.currentTimeMillis()))
                }.toString()
                try {
                    val body = pingJson.toRequestBody("application/json; charset=utf-8".toMediaType())
                    val response = sheetsService.postToAppsScript(urlResult.getOrThrow(), body)
                    if (response.isSuccessful) {
                        val now = System.currentTimeMillis()
                        preferencesManager.updateLastSync(now, "Terhubung ke Google Sheets (Real-Time)")
                        Result.success("Berhasil terhubung ke Google Sheets!")
                    } else {
                        Result.failure(IllegalStateException("Google Apps Script mengembalikan HTTP ${response.code()}. Pastikan akses deployment diatur ke 'Anyone'."))
                    }
                } catch (e: Exception) {
                    Result.failure(IllegalStateException("Gagal menghubungi Google Sheets: ${e.localizedMessage ?: "Kesalahan jaringan"}"))
                }
            }
            SheetsSyncMode.SHEETS_API_V4 -> {
                val idResult = SheetsUrlValidator.validateSpreadsheetId(prefs.spreadsheetId)
                if (idResult.isFailure) return@withContext Result.failure(idResult.exceptionOrNull()!!)
                if (prefs.oauthAccessToken.isBlank()) {
                    return@withContext Result.failure(IllegalArgumentException("Access Token OAuth belum diisi."))
                }
                try {
                    val row = SheetsValueRange(
                        values = listOf(listOf(formatIso(System.currentTimeMillis()), "PING", "Koneksi Arus Kas berhasil"))
                    )
                    val response = sheetsService.appendValues(
                        bearerToken = "Bearer ${prefs.oauthAccessToken}",
                        spreadsheetId = idResult.getOrThrow(),
                        range = "Transaksi!A1",
                        body = row
                    )
                    if (response.isSuccessful) {
                        preferencesManager.updateLastSync(System.currentTimeMillis(), "Terhubung via Google Sheets API v4")
                        Result.success("Berhasil terhubung ke Google Sheets API v4!")
                    } else {
                        Result.failure(IllegalStateException("Sheets API HTTP ${response.code()}. Periksa Spreadsheet ID, nama tab 'Transaksi', dan token OAuth."))
                    }
                } catch (e: Exception) {
                    Result.failure(IllegalStateException("Gagal menghubungi Sheets API: ${e.localizedMessage ?: "Kesalahan jaringan"}"))
                }
            }
        }
    }

    suspend fun createFormattedGoogleSpreadsheet(): Result<String> = withContext(Dispatchers.IO) {
        if (!networkMonitor.checkCurrentConnectivity()) {
            return@withContext Result.failure(IllegalStateException("Tidak ada koneksi internet."))
        }
        val prefs = preferencesManager.preferencesFlow.first()
        if (prefs.oauthAccessToken.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Isi Access Token OAuth terlebih dahulu."))
        }
        try {
            val request = CreateSpreadsheetRequest(
                properties = SpreadsheetProperties(title = "Arus Kas - Backup Keuangan Real-Time"),
                sheets = listOf(
                    SheetDefinition(SheetProperties("Transaksi")),
                    SheetDefinition(SheetProperties("AutoSplit")),
                    SheetDefinition(SheetProperties("Cicilan")),
                    SheetDefinition(SheetProperties("TargetKeuangan"))
                )
            )
            val response = sheetsService.createSpreadsheet(
                bearerToken = "Bearer ${prefs.oauthAccessToken}",
                body = request
            )
            if (response.isSuccessful && response.body() != null) {
                val newId = response.body()!!.spreadsheetId
                preferencesManager.updateSpreadsheetId(newId)
                preferencesManager.updateLastSync(System.currentTimeMillis(), "Spreadsheet baru berhasil dibuat")
                Result.success(newId)
            } else {
                Result.failure(IllegalStateException("Gagal membuat Spreadsheet (HTTP ${response.code()})."))
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Kesalahan jaringan: ${e.localizedMessage}"))
        }
    }

    suspend fun syncPendingQueue(): SyncRunResult = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            val pendingItems = dao.getPendingSyncQueueOnce()
            if (pendingItems.isEmpty()) {
                val now = System.currentTimeMillis()
                val prefs = preferencesManager.preferencesFlow.first()
                if (prefs.isSheetsConfigured) {
                    preferencesManager.updateLastSync(now, "Semua data sudah tersinkron")
                }
                return@withLock SyncRunResult(true, 0, 0, "Semua data sudah tersinkronisasi.")
            }

            if (!networkMonitor.checkCurrentConnectivity()) {
                return@withLock SyncRunResult(
                    success = false,
                    syncedCount = 0,
                    remainingCount = pendingItems.size,
                    message = "Offline — ${pendingItems.size} data aman tersimpan di perangkat & akan otomatis ter-backup saat online."
                )
            }

            val prefs = preferencesManager.preferencesFlow.first()
            if (!prefs.isSheetsConfigured) {
                return@withLock SyncRunResult(
                    success = false,
                    syncedCount = 0,
                    remainingCount = pendingItems.size,
                    message = "Hubungkan Google Sheets di Pengaturan Backup untuk menyinkronkan ${pendingItems.size} data."
                )
            }

            _isSyncing.value = true
            var synced = 0
            var lastFailureMsg: String? = null
            try {
                for (item in pendingItems) {
                    val pushResult = pushSingleQueueItem(prefs, item)
                    if (pushResult.isSuccess) {
                        dao.removeSyncItem(item.id)
                        markEntitySynced(item.entityType, item.entityId, SyncStatus.SYNCED)
                        synced++
                    } else {
                        val err = pushResult.exceptionOrNull()?.message ?: "Gagal kirim"
                        lastFailureMsg = err
                        dao.markSyncItemFailed(item.id, err)
                        markEntitySynced(item.entityType, item.entityId, SyncStatus.FAILED)
                        // Stop on network/auth failure so FIFO order is preserved
                        break
                    }
                }
                val remaining = dao.getPendingSyncQueueOnce().size
                val now = System.currentTimeMillis()
                val summary = if (remaining == 0) {
                    "Backup real-time selesai ($synced data tersinkron)"
                } else {
                    "Tersinkron $synced data • $remaining masih antre (${lastFailureMsg ?: "Coba lagi"})"
                }
                preferencesManager.updateLastSync(if (synced > 0) now else 0L, summary)
                SyncRunResult(
                    success = remaining == 0,
                    syncedCount = synced,
                    remainingCount = remaining,
                    message = summary
                )
            } finally {
                _isSyncing.value = false
            }
        }
    }

    private suspend fun pushSingleQueueItem(prefs: AppPreferences, item: SyncQueueEntity): Result<Unit> {
        return when (prefs.syncMode) {
            SheetsSyncMode.APPS_SCRIPT -> {
                val urlResult = SheetsUrlValidator.validateAppsScriptUrl(prefs.appsScriptUrl)
                if (urlResult.isFailure) return Result.failure(urlResult.exceptionOrNull()!!)
                try {
                    val body = item.payloadJson.toRequestBody("application/json; charset=utf-8".toMediaType())
                    val response = sheetsService.postToAppsScript(urlResult.getOrThrow(), body)
                    if (response.isSuccessful) Result.success(Unit)
                    else Result.failure(IllegalStateException("HTTP ${response.code()}"))
                } catch (e: Exception) {
                    Result.failure(e)
                }
            }
            SheetsSyncMode.SHEETS_API_V4 -> {
                val idResult = SheetsUrlValidator.validateSpreadsheetId(prefs.spreadsheetId)
                if (idResult.isFailure) return Result.failure(idResult.exceptionOrNull()!!)
                if (prefs.oauthAccessToken.isBlank()) {
                    return Result.failure(IllegalArgumentException("Token OAuth kosong"))
                }
                try {
                    val (range, rows) = buildSheetsApiRows(item)
                    val response = sheetsService.appendValues(
                        bearerToken = "Bearer ${prefs.oauthAccessToken}",
                        spreadsheetId = idResult.getOrThrow(),
                        range = range,
                        body = SheetsValueRange(values = rows)
                    )
                    if (response.isSuccessful) Result.success(Unit)
                    else Result.failure(IllegalStateException("HTTP ${response.code()}"))
                } catch (e: Exception) {
                    Result.failure(e)
                }
            }
        }
    }

    private fun buildSheetsApiRows(item: SyncQueueEntity): Pair<String, List<List<String>>> {
        val json = runCatching { JSONObject(item.payloadJson) }.getOrDefault(JSONObject())
        return when (item.entityType) {
            "TRANSACTION" -> "Transaksi!A1" to listOf(
                listOf(
                    json.optString("entityId"),
                    json.optString("timestampIso"),
                    json.optString("type"),
                    json.optString("title"),
                    json.optString("category"),
                    json.optLong("amount").toString(),
                    json.optString("account"),
                    json.optString("paymentMethod"),
                    json.optString("action")
                )
            )
            "AUTO_SPLIT" -> {
                val arr = json.optJSONArray("allocations") ?: JSONArray()
                val rows = mutableListOf<List<String>>()
                val ts = json.optString("timestampIso")
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    rows.add(
                        listOf(
                            ts,
                            obj.optString("name"),
                            obj.optInt("percentage").toString(),
                            obj.optString("targetAccount"),
                            obj.optLong("amount").toString()
                        )
                    )
                }
                "AutoSplit!A1" to rows.ifEmpty { listOf(listOf(ts, "Auto-Split", "0", "-", "0")) }
            }
            "INSTALLMENT", "INSTALLMENT_PAYMENT" -> "Cicilan!A1" to listOf(
                listOf(
                    json.optString("entityId"),
                    json.optString("timestampIso"),
                    json.optString("name"),
                    json.optString("institution"),
                    json.optLong("amount").toString(),
                    json.optInt("paidTenor").toString(),
                    json.optInt("totalTenor").toString(),
                    json.optString("status"),
                    json.optString("referenceCode")
                )
            )
            "TARGET" -> "TargetKeuangan!A1" to listOf(
                listOf(
                    json.optString("timestampIso"),
                    json.optString("name"),
                    json.optLong("collectedAmount").toString(),
                    json.optLong("targetAmount").toString(),
                    json.optString("estimatedCompletion")
                )
            )
            else -> "Transaksi!A1" to listOf(
                listOf(item.entityId, json.optString("timestampIso"), item.entityType, item.action)
            )
        }
    }

    private suspend fun markEntitySynced(entityType: String, entityId: String, status: SyncStatus) {
        when (entityType) {
            "TRANSACTION" -> dao.updateTransactionSyncStatus(entityId, status.name)
            "AUTO_SPLIT" -> dao.updateAllAllocationsSyncStatus(status.name)
            "INSTALLMENT" -> dao.updateInstallmentSyncStatus(entityId, status.name)
            "INSTALLMENT_PAYMENT" -> dao.updateInstallmentPaymentSyncStatus(entityId, status.name)
            "TARGET" -> dao.updateTargetSyncStatus(status.name)
        }
    }

    // -------------------------------------------------------------------------
    // Zero-Permission CSV Export via FileProvider
    // -------------------------------------------------------------------------
    suspend fun exportTransactionsCsv(): Result<Uri> = withContext(Dispatchers.IO) {
        try {
            val allTx = dao.getAllTransactionsOnce()
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val dateStamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            val csvFile = File(exportDir, "ArusKas_Mutasi_$dateStamp.csv")

            val sb = StringBuilder()
            sb.appendLine("Tanggal,Tipe,Keterangan,Kategori,Rekening,Metode,Nominal (Rp),Status Sinkron")
            val df = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
            for (tx in allTx) {
                val safeTitle = escapeCsv(tx.title)
                val safeCat = escapeCsv(tx.category)
                val safeAcc = escapeCsv(tx.account)
                val safeMethod = escapeCsv(tx.paymentMethod)
                val signedAmount = if (tx.type == TransactionType.INCOME.name) tx.amount else -tx.amount
                sb.appendLine("${df.format(Date(tx.timestamp))},${tx.type},$safeTitle,$safeCat,$safeAcc,$safeMethod,$signedAmount,${tx.syncStatus}")
            }
            csvFile.writeText(sb.toString())

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                csvFile
            )
            Result.success(uri)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun escapeCsv(value: String): String {
        // Prevent CSV formula injection (=, +, -, @) and properly quote RFC-4180 values
        val sanitized = if (value.startsWith("=") || value.startsWith("+") || value.startsWith("-") || value.startsWith("@")) {
            "'$value"
        } else value
        return "\"${sanitized.replace("\"", "\"\"")}\""
    }

    private fun formatIso(timestamp: Long): String {
        return SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(timestamp))
    }
}
