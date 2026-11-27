package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FinanceDao {

    // Transactions
    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun observeTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    suspend fun getAllTransactionsOnce(): List<TransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransaction(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransaction(id: String)

    @Query("UPDATE transactions SET syncStatus = :status WHERE id = :id")
    suspend fun updateTransactionSyncStatus(id: String, status: String)

    @Query("DELETE FROM transactions")
    suspend fun clearAllTransactions()

    // Budget Allocations
    @Query("SELECT * FROM budget_allocations ORDER BY id ASC")
    fun observeAllocations(): Flow<List<BudgetAllocationEntity>>

    @Query("SELECT COUNT(*) FROM budget_allocations")
    suspend fun getAllocationCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllocations(allocations: List<BudgetAllocationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllocation(allocation: BudgetAllocationEntity)

    @Query("UPDATE budget_allocations SET syncStatus = :status")
    suspend fun updateAllAllocationsSyncStatus(status: String)

    // Installments
    @Query("SELECT * FROM installments ORDER BY isPaidThisMonth ASC, dueDayOfMonth ASC")
    fun observeInstallments(): Flow<List<InstallmentEntity>>

    @Query("SELECT * FROM installments WHERE id = :id LIMIT 1")
    suspend fun getInstallmentById(id: String): InstallmentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInstallment(installment: InstallmentEntity)

    @Update
    suspend fun updateInstallment(installment: InstallmentEntity)

    @Query("DELETE FROM installments WHERE id = :id")
    suspend fun deleteInstallment(id: String)

    @Query("UPDATE installments SET syncStatus = :status WHERE id = :id")
    suspend fun updateInstallmentSyncStatus(id: String, status: String)

    @Query("DELETE FROM installments")
    suspend fun clearAllInstallments()

    // Installment Payments
    @Query("SELECT * FROM installment_payments ORDER BY paidTimestamp DESC")
    fun observeInstallmentPayments(): Flow<List<InstallmentPaymentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInstallmentPayment(payment: InstallmentPaymentEntity)

    @Query("UPDATE installment_payments SET syncStatus = :status WHERE id = :id")
    suspend fun updateInstallmentPaymentSyncStatus(id: String, status: String)

    @Query("DELETE FROM installment_payments")
    suspend fun clearAllInstallmentPayments()

    // Financial Target
    @Query("SELECT * FROM financial_targets WHERE id = 1 LIMIT 1")
    fun observeFinancialTarget(): Flow<FinancialTargetEntity?>

    @Query("SELECT * FROM financial_targets WHERE id = 1 LIMIT 1")
    suspend fun getFinancialTargetOnce(): FinancialTargetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFinancialTarget(target: FinancialTargetEntity)

    @Query("UPDATE financial_targets SET syncStatus = :status WHERE id = 1")
    suspend fun updateTargetSyncStatus(status: String)

    // Offline Sync Queue
    @Query("SELECT * FROM sync_queue ORDER BY createdAt ASC")
    fun observeSyncQueue(): Flow<List<SyncQueueEntity>>

    @Query("SELECT COUNT(*) FROM sync_queue")
    fun observePendingSyncCount(): Flow<Int>

    @Query("SELECT * FROM sync_queue ORDER BY createdAt ASC")
    suspend fun getPendingSyncQueueOnce(): List<SyncQueueEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueueSyncItem(item: SyncQueueEntity)

    @Query("DELETE FROM sync_queue WHERE id = :id")
    suspend fun removeSyncItem(id: Long)

    @Query("UPDATE sync_queue SET retryCount = retryCount + 1, lastError = :error WHERE id = :id")
    suspend fun markSyncItemFailed(id: Long, error: String)

    @Query("DELETE FROM sync_queue")
    suspend fun clearSyncQueue()
}
