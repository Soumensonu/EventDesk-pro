package com.example.core.database.events

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ScheduleDao {
    // Sub-Events
    @Query("SELECT * FROM sub_events WHERE isDeleted = 0 ORDER BY eventDate ASC, sortOrder ASC, startTime ASC")
    fun observeAllSubEvents(): Flow<List<SubEventEntity>>

    @Query("SELECT * FROM sub_events WHERE isDeleted = 0 AND parentEventId = :eventId ORDER BY eventDate ASC, sortOrder ASC, startTime ASC")
    fun observeSubEventsForEvent(eventId: String): Flow<List<SubEventEntity>>

    @Query("SELECT * FROM sub_events WHERE id = :id LIMIT 1")
    suspend fun getSubEventById(id: String): SubEventEntity?

    @Query("SELECT COUNT(*) FROM sub_events")
    suspend fun countSubEventsAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubEvent(subEvent: SubEventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubEvents(subEvents: List<SubEventEntity>)

    @Query("UPDATE sub_events SET isDeleted = 1, updatedAt = :updatedAt, updatedBy = :updatedBy, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDeleteSubEvent(id: String, updatedAt: Long, updatedBy: String)

    // Timeline Cues
    @Query("SELECT * FROM timeline_cues WHERE isDeleted = 0 ORDER BY sortOrder ASC, startTimeMinutes ASC")
    fun observeAllCues(): Flow<List<TimelineCueEntity>>

    @Query("SELECT * FROM timeline_cues WHERE isDeleted = 0 AND eventId = :eventId ORDER BY startTimeMinutes ASC, sortOrder ASC")
    fun observeCuesForEvent(eventId: String): Flow<List<TimelineCueEntity>>

    @Query("SELECT * FROM timeline_cues WHERE isDeleted = 0 AND eventId = :eventId ORDER BY startTimeMinutes ASC, sortOrder ASC")
    suspend fun getCuesForEvent(eventId: String): List<TimelineCueEntity>

    @Query("SELECT * FROM timeline_cues WHERE id = :id LIMIT 1")
    suspend fun getCueById(id: String): TimelineCueEntity?

    @Query("SELECT COUNT(*) FROM timeline_cues")
    suspend fun countCuesAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCue(cue: TimelineCueEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCues(cues: List<TimelineCueEntity>)

    @Query("UPDATE timeline_cues SET isDeleted = 1, updatedAt = :updatedAt, updatedBy = :updatedBy, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun softDeleteCue(id: String, updatedAt: Long, updatedBy: String)

    @Query("UPDATE timeline_cues SET status = :status, updatedAt = :updatedAt, updatedBy = :updatedBy, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun updateCueStatus(id: String, status: String, updatedAt: Long, updatedBy: String)
}
