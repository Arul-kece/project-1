package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

enum class SyncStatus {
    SYNCED,
    PENDING,
    FAILED
}

enum class TransactionType {
    INCOME,
    EXPENSE,
    AUTO_SPLIT
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class SheetsSyncMode {
    APPS_SCRIPT,
    SHEETS_API_V4
}

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val category: String,
    val type: String, // TransactionType.name
    val amount: Long,
    val account: String,
    val paymentMethod: String,
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING.name
)

@Entity(tableName = "budget_allocations")
data class BudgetAllocationEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val shortLabel: String,
    val targetAccount: String,
    val statusBadge: String,
    val iconKey: String,
    val percentage: Int = 0, // Starts at 0% per user request to start from zero
    val colorIndex: Int = 0,
    val syncStatus: String = SyncStatus.SYNCED.name
)

@Entity(tableName = "installments")
data class InstallmentEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val institution: String,
    val monthlyAmount: Long,
    val totalTenor: Int,
    val paidTenor: Int = 0,
    val dueDayOfMonth: Int = 5,
    val isPaidThisMonth: Boolean = false,
    val lastPaidTimestamp: Long? = null,
    val referenceCode: String = "",
    val iconKey: String = "home",
    val syncStatus: String = SyncStatus.PENDING.name
)

@Entity(tableName = "installment_payments")
data class InstallmentPaymentEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val installmentId: String,
    val installmentName: String,
    val amount: Long,
    val paidTimestamp: Long = System.currentTimeMillis(),
    val referenceCode: String,
    val syncStatus: String = SyncStatus.PENDING.name
)

@Entity(tableName = "financial_targets")
data class FinancialTargetEntity(
    @PrimaryKey val id: Int = 1,
    val name: String = "Dana Darurat & Rumah Impian",
    val collectedAmount: Long = 0L,
    val targetAmount: Long = 0L,
    val estimatedCompletion: String = "Belum diatur",
    val syncStatus: String = SyncStatus.SYNCED.name
)

@Entity(tableName = "sync_queue")
data class SyncQueueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entityType: String, // TRANSACTION, AUTO_SPLIT, INSTALLMENT, INSTALLMENT_PAYMENT, TARGET, RESET_ALL
    val entityId: String,
    val action: String, // UPSERT, DELETE
    val payloadJson: String,
    val createdAt: Long = System.currentTimeMillis(),
    val retryCount: Int = 0,
    val lastError: String? = null
)
