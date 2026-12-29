package com.nash.dayloop.data

import com.nash.dayloop.data.local.DeadlineAlertDao
import com.nash.dayloop.data.local.DeadlineAlertEntity

class DeadlineAlertRepository(private val alertDao: DeadlineAlertDao) {
    suspend fun getForTask(taskId: String): List<DeadlineAlertEntity> =
        alertDao.getForTask(taskId)

    suspend fun getPending(): List<DeadlineAlertEntity> =
        alertDao.getPending()

    suspend fun getById(alertId: String): DeadlineAlertEntity? =
        alertDao.getById(alertId)

    suspend fun replaceForTask(taskId: String, alerts: List<DeadlineAlertEntity>) {
        alertDao.deleteForTask(taskId)
        alertDao.insertAll(alerts)
    }

    suspend fun deactivateForTask(taskId: String) =
        alertDao.deactivateForTask(taskId)

    suspend fun markFired(alertId: String): Boolean =
        alertDao.markFired(alertId) > 0
}
