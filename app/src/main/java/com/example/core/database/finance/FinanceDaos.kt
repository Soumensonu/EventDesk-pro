package com.example.core.database.finance

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ClientQuotationDao {
    @Query("SELECT * FROM client_quotations WHERE isDeleted = 0 ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ClientQuotationEntity>>

    @Query("SELECT * FROM client_quotations WHERE eventId = :eventId AND isDeleted = 0 LIMIT 1")
    suspend fun getForEvent(eventId: String): ClientQuotationEntity?

    @Query("SELECT COUNT(*) FROM client_quotations")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ClientQuotationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<ClientQuotationEntity>)
}

@Dao
interface PaymentSlabDao {
    @Query("SELECT * FROM payment_slabs WHERE isDeleted = 0 ORDER BY dueDate ASC, slabTitle ASC")
    fun observeAll(): Flow<List<PaymentSlabEntity>>

    @Query("SELECT * FROM payment_slabs WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): PaymentSlabEntity?

    @Query("SELECT COUNT(*) FROM payment_slabs")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PaymentSlabEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<PaymentSlabEntity>)

    @Query("UPDATE payment_slabs SET isDeleted = 1, syncStatus = 'PENDING', updatedAt = :now WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)
}

@Dao
interface LedgerEntryDao {
    @Query("SELECT * FROM ledger_entries WHERE isDeleted = 0 ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<LedgerEntryEntity>>

    @Query("SELECT * FROM ledger_entries WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): LedgerEntryEntity?

    @Query("SELECT * FROM ledger_entries WHERE referenceNote = :refNote AND eventId = :eventId AND isDeleted = 0 LIMIT 1")
    suspend fun findByReferenceNote(eventId: String, refNote: String): LedgerEntryEntity?

    @Query("SELECT COUNT(*) FROM ledger_entries")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: LedgerEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<LedgerEntryEntity>)

    @Query("UPDATE ledger_entries SET approvalStatus = :status, updatedAt = :now, updatedBy = :actor, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun updateApprovalStatus(id: String, status: String, now: Long, actor: String)
}

@Dao
interface PettyCashWalletDao {
    @Query("SELECT * FROM petty_cash_wallets WHERE isDeleted = 0 ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<PettyCashWalletEntity>>

    @Query("SELECT COUNT(*) FROM petty_cash_wallets")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PettyCashWalletEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<PettyCashWalletEntity>)
}

@Dao
interface StaffAttendanceDao {
    @Query("SELECT * FROM staff_attendance WHERE isDeleted = 0 ORDER BY shiftDate DESC, staffName ASC")
    fun observeAll(): Flow<List<StaffAttendanceEntity>>

    @Query("SELECT * FROM staff_attendance WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): StaffAttendanceEntity?

    @Query("SELECT COUNT(*) FROM staff_attendance")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: StaffAttendanceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<StaffAttendanceEntity>)

    @Query("UPDATE staff_attendance SET isDeleted = 1, syncStatus = 'PENDING', updatedAt = :now WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)
}
