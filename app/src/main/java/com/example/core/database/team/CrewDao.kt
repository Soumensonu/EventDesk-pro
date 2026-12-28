package com.example.core.database.team

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CrewDao {
    @Query("SELECT * FROM crew_members WHERE isDeleted = 0 AND isActive = 1 ORDER BY name ASC")
    fun observeActiveCrew(): Flow<List<CrewMemberEntity>>

    @Query("SELECT * FROM crew_members WHERE isDeleted = 0 ORDER BY isActive DESC, name ASC")
    fun observeAllCrew(): Flow<List<CrewMemberEntity>>

    @Query("SELECT * FROM crew_members WHERE id = :id LIMIT 1")
    suspend fun getCrewById(id: String): CrewMemberEntity?

    @Query("SELECT COUNT(*) FROM crew_members")
    suspend fun countCrewAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCrew(entity: CrewMemberEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCrewAll(entities: List<CrewMemberEntity>)

    @Query("UPDATE crew_members SET isDeleted = 1, isActive = 0, updatedAt = :now, updatedBy = :actor, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDeleteCrew(id: String, now: Long, actor: String)

    @Query("SELECT * FROM crew_assignments WHERE isDeleted = 0 ORDER BY shiftDate ASC, startTime ASC")
    fun observeAllAssignments(): Flow<List<CrewAssignmentEntity>>

    @Query("SELECT * FROM crew_assignments WHERE isDeleted = 0 AND eventId = :eventId ORDER BY shiftDate ASC, startTime ASC")
    fun observeAssignmentsByEvent(eventId: String): Flow<List<CrewAssignmentEntity>>

    @Query("SELECT * FROM crew_assignments WHERE isDeleted = 0 AND shiftDate = :shiftDate ORDER BY startTime ASC")
    fun observeAssignmentsByDate(shiftDate: String): Flow<List<CrewAssignmentEntity>>

    @Query("SELECT * FROM crew_assignments WHERE isDeleted = 0 AND crewMemberId = :crewMemberId AND shiftDate = :shiftDate")
    suspend fun getAssignmentsForCrewOnDate(crewMemberId: String, shiftDate: String): List<CrewAssignmentEntity>

    @Query("SELECT * FROM crew_assignments WHERE id = :id LIMIT 1")
    suspend fun getAssignmentById(id: String): CrewAssignmentEntity?

    @Query("SELECT COUNT(*) FROM crew_assignments")
    suspend fun countAssignmentsAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAssignment(entity: CrewAssignmentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAssignmentsAll(entities: List<CrewAssignmentEntity>)

    @Query("UPDATE crew_assignments SET isDeleted = 1, updatedAt = :now, updatedBy = :actor, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDeleteAssignment(id: String, now: Long, actor: String)

    @Query("UPDATE crew_assignments SET isDeleted = 1, updatedAt = :now, updatedBy = :actor, syncStatus = 'PENDING' WHERE crewMemberId = :crewMemberId AND isDeleted = 0")
    suspend fun softDeleteAssignmentsForCrew(crewMemberId: String, now: Long, actor: String)

    @Query("UPDATE crew_assignments SET status = :status, updatedAt = :now, updatedBy = :actor, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun updateAssignmentStatus(id: String, status: String, now: Long, actor: String)
}
