package com.sumeet.cadence.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.sumeet.cadence.data.local.entity.AppUsageSessionEntity

@Dao
interface AppUsageDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(session: AppUsageSessionEntity)

    @Query("SELECT * FROM app_usage_sessions WHERE date_key = :dateKey")
    suspend fun getUsageForDate(dateKey: String): List<AppUsageSessionEntity>

    @Query("SELECT package_name, SUM(duration_min) as total_min FROM app_usage_sessions WHERE date_key = :dateKey GROUP BY package_name ORDER BY total_min DESC")
    suspend fun getTopUsageForDate(dateKey: String): List<AppUsageSummary>
}

data class AppUsageSummary(
    @androidx.room.ColumnInfo(name = "package_name") val packageName: String,
    @androidx.room.ColumnInfo(name = "total_min") val totalMin: Double
)
