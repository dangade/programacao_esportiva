package br.com.esportesnatv.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface SportEventDao {
    @Query("SELECT * FROM events WHERE dateIso = :dateIso ORDER BY startEpochMillis ASC")
    fun observeEventsForDate(dateIso: String): Flow<List<SportEventEntity>>

    @Query("SELECT * FROM events WHERE dateIso = :dateIso ORDER BY startEpochMillis ASC")
    suspend fun getEventsForDate(dateIso: String): List<SportEventEntity>

    @Query("SELECT * FROM events WHERE dateIso IN (:dates) ORDER BY startEpochMillis ASC")
    fun observeEventsForDates(dates: List<String>): Flow<List<SportEventEntity>>

    @Query("SELECT * FROM events WHERE id = :eventId LIMIT 1")
    suspend fun getEventById(eventId: String): SportEventEntity?

    @Query("SELECT MAX(updatedAtMillis) FROM events WHERE dateIso = :dateIso")
    suspend fun getLastUpdatedMillis(dateIso: String): Long?

    @Query("DELETE FROM events WHERE dateIso = :dateIso")
    suspend fun deleteEventsForDate(dateIso: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(events: List<SportEventEntity>)

    @Transaction
    suspend fun replaceEventsForDate(dateIso: String, events: List<SportEventEntity>) {
        deleteEventsForDate(dateIso)
        if (events.isNotEmpty()) {
            insertAll(events)
        }
    }
}

@Dao
interface ScheduledAlertDao {
    @Query("SELECT * FROM scheduled_alerts ORDER BY startEpochMillis ASC")
    fun observeAllAlerts(): Flow<List<ScheduledAlertEntity>>

    @Query("SELECT * FROM scheduled_alerts WHERE isFired = 0 AND triggerEpochMillis > :nowMillis ORDER BY triggerEpochMillis ASC")
    suspend fun getPendingFutureAlerts(nowMillis: Long): List<ScheduledAlertEntity>

    @Query("SELECT * FROM scheduled_alerts WHERE eventId = :eventId LIMIT 1")
    suspend fun getAlertByEventId(eventId: String): ScheduledAlertEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(alert: ScheduledAlertEntity)

    @Query("DELETE FROM scheduled_alerts WHERE eventId = :eventId")
    suspend fun deleteByEventId(eventId: String)

    @Query("UPDATE scheduled_alerts SET isFired = 1 WHERE eventId = :eventId")
    suspend fun markFired(eventId: String)

    @Query("DELETE FROM scheduled_alerts WHERE startEpochMillis < :cutoffMillis")
    suspend fun deleteOldAlerts(cutoffMillis: Long)
}

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites ORDER BY displayName ASC")
    fun observeAll(): Flow<List<FavoriteItemEntity>>

    @Query("SELECT * FROM favorites")
    suspend fun getAll(): List<FavoriteItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: FavoriteItemEntity)

    @Query("DELETE FROM favorites WHERE key = :key")
    suspend fun deleteByKey(key: String)
}

@Dao
interface PinnedGroupDao {
    @Query("SELECT * FROM pinned_groups ORDER BY createdAtMillis ASC")
    fun observeAll(): Flow<List<PinnedGroupEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: PinnedGroupEntity)

    @Query("DELETE FROM pinned_groups WHERE groupKey = :groupKey")
    suspend fun delete(groupKey: String)
}
