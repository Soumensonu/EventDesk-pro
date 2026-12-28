package com.example.core.database.crm

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class LeadStageCount(
    val stage: String,
    val count: Int
)

@Dao
interface LeadDao {
    @Query("SELECT * FROM leads WHERE isDeleted = 0 ORDER BY updatedAt DESC")
    fun observeAllLeads(): Flow<List<LeadEntity>>

    @Query("SELECT stage, COUNT(*) AS count FROM leads WHERE isDeleted = 0 GROUP BY stage")
    fun observeStageCounts(): Flow<List<LeadStageCount>>

    @Query(
        """
        SELECT * FROM leads
        WHERE isDeleted = 0
          AND followUpDate IS NOT NULL
          AND followUpDate != ''
          AND followUpDate <= :todayIso
          AND stage NOT IN ('Confirmed', 'Lost')
        ORDER BY followUpDate ASC
        """
    )
    fun observeOverdueFollowUps(todayIso: String): Flow<List<LeadEntity>>

    @Query("SELECT * FROM leads WHERE id = :id LIMIT 1")
    suspend fun getLeadById(id: String): LeadEntity?

    @Query("SELECT COUNT(*) FROM leads")
    suspend fun countLeadsAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLead(entity: LeadEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLeadsAll(entities: List<LeadEntity>)

    @Query("UPDATE leads SET isDeleted = 1, updatedAt = :now, updatedBy = :actor, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDeleteLead(id: String, now: Long, actor: String)

    @Query("SELECT * FROM quote_packages WHERE isDeleted = 0 ORDER BY leadId ASC, tierName ASC")
    fun observeAllPackages(): Flow<List<QuotePackageEntity>>

    @Query("SELECT * FROM quote_packages WHERE isDeleted = 0 AND leadId = :leadId")
    fun observePackagesForLead(leadId: String): Flow<List<QuotePackageEntity>>

    @Query("SELECT * FROM quote_packages WHERE isDeleted = 0 AND leadId = :leadId")
    suspend fun getPackagesForLead(leadId: String): List<QuotePackageEntity>

    @Query("SELECT COUNT(*) FROM quote_packages")
    suspend fun countPackagesAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPackage(entity: QuotePackageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPackagesAll(entities: List<QuotePackageEntity>)

    @Query("UPDATE quote_packages SET isDeleted = 1, updatedAt = :now, updatedBy = :actor, syncStatus = 'PENDING' WHERE leadId = :leadId AND isDeleted = 0")
    suspend fun softDeletePackagesForLead(leadId: String, now: Long, actor: String)
}
