package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TransactionEntity::class,
        BudgetAllocationEntity::class,
        InstallmentEntity::class,
        InstallmentPaymentEntity::class,
        FinancialTargetEntity::class,
        SyncQueueEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun financeDao(): FinanceDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "arus_kas.db"
                ).build().also { INSTANCE = it }
            }
        }

        fun defaultZeroAllocations(): List<BudgetAllocationEntity> = listOf(
            BudgetAllocationEntity(
                id = 1,
                name = "Kebutuhan Pokok (Living)",
                shortLabel = "Hidup",
                targetAccount = "Mandiri Utama (Tabungan)",
                statusBadge = "Otomatis",
                iconKey = "home",
                percentage = 0,
                colorIndex = 0,
                syncStatus = SyncStatus.SYNCED.name
            ),
            BudgetAllocationEntity(
                id = 2,
                name = "Tabungan & Darurat (Saving)",
                shortLabel = "Nabung",
                targetAccount = "Bank Jago Kantong Darurat",
                statusBadge = "Terkunci",
                iconKey = "savings",
                percentage = 0,
                colorIndex = 1,
                syncStatus = SyncStatus.SYNCED.name
            ),
            BudgetAllocationEntity(
                id = 3,
                name = "Investasi & Masa Depan",
                shortLabel = "Invest",
                targetAccount = "Bibit RDN (SBN & Reksadana)",
                statusBadge = "Auto-Debit",
                iconKey = "trending_up",
                percentage = 0,
                colorIndex = 2,
                syncStatus = SyncStatus.SYNCED.name
            ),
            BudgetAllocationEntity(
                id = 4,
                name = "Hiburan & Gaya Hidup (Play)",
                shortLabel = "Jajan",
                targetAccount = "Jenius Card (m-Card)",
                statusBadge = "Siap Pakai",
                iconKey = "sports_esports",
                percentage = 0,
                colorIndex = 3,
                syncStatus = SyncStatus.SYNCED.name
            )
        )

        fun defaultZeroTarget(): FinancialTargetEntity = FinancialTargetEntity(
            id = 1,
            name = "Dana Darurat & Rumah Impian",
            collectedAmount = 0L,
            targetAmount = 0L,
            estimatedCompletion = "Atur target untuk estimasi",
            syncStatus = SyncStatus.SYNCED.name
        )
    }
}
