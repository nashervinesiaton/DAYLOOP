package com.nash.dayloop.data.local

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey

@Entity(
    tableName = "deadline_alerts",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["taskId"]),
        Index(value = ["isActive", "scheduledAtEpochMillis"])
    ]
)
data class DeadlineAlertEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val scheduledAtEpochMillis: Long,
    val type: String,
    val isActive: Boolean,
    @ColumnInfo(defaultValue = "0") val isFired: Boolean = false
)
