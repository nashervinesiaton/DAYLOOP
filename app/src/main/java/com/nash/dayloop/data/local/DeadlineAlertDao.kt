package com.nash.dayloop.data.local

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query

@Dao
interface DeadlineAlertDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(alert: DeadlineAlertEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(alerts: List<DeadlineAlertEntity>)

    @Query("SELECT * FROM deadline_alerts WHERE taskId = :taskId ORDER BY scheduledAtEpochMillis")
    suspend fun getForTask(taskId: String): List<DeadlineAlertEntity>

    @Query("SELECT * FROM deadline_alerts WHERE isActive = 1 AND isFired = 0")
    suspend fun getPending(): List<DeadlineAlertEntity>

    @Query("SELECT * FROM deadline_alerts WHERE id = :alertId LIMIT 1")
    suspend fun getById(alertId: String): DeadlineAlertEntity?

    @Query("UPDATE deadline_alerts SET isActive = 0 WHERE taskId = :taskId AND isActive = 1")
    suspend fun deactivateForTask(taskId: String)

    @Query("UPDATE deadline_alerts SET isActive = 0, isFired = 1 WHERE id = :alertId AND isActive = 1 AND isFired = 0")
    suspend fun markFired(alertId: String): Int

    @Query("DELETE FROM deadline_alerts WHERE taskId = :taskId")
    suspend fun deleteForTask(taskId: String)
}
