package com.kukisoluciones.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface KukiDao {
    @Query("SELECT * FROM clients WHERE deletedAt IS NULL ORDER BY fullName COLLATE NOCASE")
    fun observeClients(): Flow<List<ClientEntity>>
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertClient(client: ClientEntity): Long
    @Update suspend fun updateClient(client: ClientEntity)
    @Query("SELECT * FROM loans ORDER BY createdAt DESC")
    fun observeLoans(): Flow<List<LoanEntity>>
    @Query("SELECT * FROM loans WHERE status = 'ACTIVE' ORDER BY createdAt DESC")
    fun observeActiveLoans(): Flow<List<LoanEntity>>
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertLoan(loan: LoanEntity): Long
    @Update suspend fun updateLoan(loan: LoanEntity)
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPayment(payment: PaymentEntity): Long
    @Query("SELECT * FROM payments WHERE loanId = :loanId ORDER BY receivedAt DESC")
    fun observePayments(loanId: Long): Flow<List<PaymentEntity>>
    @Query("SELECT * FROM payments ORDER BY receivedAt DESC")
    fun observeAllPayments(): Flow<List<PaymentEntity>>
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertFine(fine: FineEntity): Long
    @Query("SELECT * FROM fines WHERE waivedAt IS NULL ORDER BY occurredAt DESC")
    fun observePendingFines(): Flow<List<FineEntity>>
    @Update suspend fun updateFine(fine: FineEntity)
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAudit(audit: AuditEntity): Long
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCashCut(cut: CashCutEntity): Long
    @Query("SELECT * FROM cash_cuts ORDER BY closedAt DESC")
    fun observeCashCuts(): Flow<List<CashCutEntity>>
    @Query("SELECT * FROM clients WHERE id = :id LIMIT 1")
    suspend fun getClient(id: Long): ClientEntity?
    @Query("SELECT * FROM loans WHERE id = :id LIMIT 1")
    suspend fun getLoan(id: Long): LoanEntity?
    @Query("SELECT COALESCE(SUM(installmentCount), 0) FROM payments WHERE loanId = :loanId")
    suspend fun paidInstallments(loanId: Long): Int
    @Query("SELECT * FROM loans WHERE clientId = :clientId AND status = 'ACTIVE' LIMIT 1")
    suspend fun activeLoan(clientId: Long): LoanEntity?
}

@Database(entities = [ClientEntity::class, LoanEntity::class, PaymentEntity::class, FineEntity::class, AuditEntity::class, CashCutEntity::class], version = 1, exportSchema = false)
abstract class KukiDatabase : RoomDatabase() {
    abstract fun dao(): KukiDao
    companion object {
        @Volatile private var INSTANCE: KukiDatabase? = null
        fun get(context: Context): KukiDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(context.applicationContext, KukiDatabase::class.java, "kuki_soluciones.db").build().also { INSTANCE = it }
        }
    }
}
