package com.sumeet.cadence.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.sumeet.cadence.data.local.dao.ActivityLogDao
import com.sumeet.cadence.data.local.dao.AppUsageDao
import com.sumeet.cadence.data.local.dao.GoalDao
import com.sumeet.cadence.data.local.dao.RoutineBlockDao
import com.sumeet.cadence.data.local.dao.TaskDao
import com.sumeet.cadence.data.local.entity.ActivityLogEntity
import com.sumeet.cadence.data.local.entity.AppUsageSessionEntity
import com.sumeet.cadence.data.local.entity.GoalEntity
import com.sumeet.cadence.data.local.entity.RoutineBlockEntity
import com.sumeet.cadence.data.local.entity.TaskEntity

@Database(
    entities = [
        RoutineBlockEntity::class,
        TaskEntity::class,
        ActivityLogEntity::class,
        GoalEntity::class,
        AppUsageSessionEntity::class,
    ],
    version = 3,
    exportSchema = false
)
abstract class CadenceDatabase : RoomDatabase() {

    abstract fun routineBlockDao(): RoutineBlockDao
    abstract fun taskDao(): TaskDao
    abstract fun activityLogDao(): ActivityLogDao
    abstract fun goalDao(): GoalDao
    abstract fun appUsageDao(): AppUsageDao

    companion object {
        @Volatile private var INSTANCE: CadenceDatabase? = null

        fun getInstance(context: Context): CadenceDatabase =
            INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    CadenceDatabase::class.java,
                    "cadence.db"
                )
                    // Dev only — safe to remove before final release
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
