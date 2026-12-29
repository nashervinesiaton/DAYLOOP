package com.nash.dayloop.data.local

import android.content.Context
import androidx.room3.ColumnTypeConverters
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import androidx.sqlite.driver.AndroidSQLiteDriver
import kotlinx.coroutines.Dispatchers

@Database(
    entities = [
        TaskEntity::class,
        TaskActivityEntity::class,
        DatabaseMetadataEntity::class,
        TaskReminderEntity::class,
        DeadlineAlertEntity::class
    ],
    version = 3,
    exportSchema = true
)
@ColumnTypeConverters(TaskConverters::class)
abstract class DayloopDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun taskReminderDao(): TaskReminderDao
    abstract fun deadlineAlertDao(): DeadlineAlertDao

    companion object {
        @Volatile
        private var instance: DayloopDatabase? = null

        fun getInstance(context: Context): DayloopDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder<DayloopDatabase>(
                    context.applicationContext,
                    "dayloop.db"
                )
                    .setDriver(AndroidSQLiteDriver())
                    .setQueryCoroutineContext(Dispatchers.IO)
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }

        internal val MIGRATION_1_2 = object : Migration(1, 2) {
            override suspend fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    "ALTER TABLE tasks ADD COLUMN scheduledTimeMinutes INTEGER"
                )
                connection.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS task_reminders (
                        id TEXT NOT NULL,
                        taskId TEXT NOT NULL,
                        scheduledAtEpochMillis INTEGER NOT NULL,
                        type TEXT NOT NULL,
                        isActive INTEGER NOT NULL,
                        createdAtEpochMillis INTEGER NOT NULL,
                        PRIMARY KEY(id),
                        FOREIGN KEY(taskId) REFERENCES tasks(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                connection.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_task_reminders_taskId ON task_reminders(taskId)"
                )
                connection.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_task_reminders_isActive_scheduledAtEpochMillis ON task_reminders(isActive, scheduledAtEpochMillis)"
                )
            }
        }

        internal val MIGRATION_2_3 = object : Migration(2, 3) {
            override suspend fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    "ALTER TABLE tasks ADD COLUMN deadlineAlertPreference TEXT NOT NULL DEFAULT 'NONE'"
                )
                connection.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS deadline_alerts (
                        id TEXT NOT NULL,
                        taskId TEXT NOT NULL,
                        scheduledAtEpochMillis INTEGER NOT NULL,
                        type TEXT NOT NULL,
                        isActive INTEGER NOT NULL,
                        isFired INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY(id),
                        FOREIGN KEY(taskId) REFERENCES tasks(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                connection.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_deadline_alerts_taskId ON deadline_alerts(taskId)"
                )
                connection.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_deadline_alerts_isActive_scheduledAtEpochMillis ON deadline_alerts(isActive, scheduledAtEpochMillis)"
                )
            }
        }
    }
}
