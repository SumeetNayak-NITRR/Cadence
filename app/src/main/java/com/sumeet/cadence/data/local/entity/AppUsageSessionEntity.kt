package com.sumeet.cadence.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_usage_sessions")
data class AppUsageSessionEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "user_id") val userId: String = "",
    @ColumnInfo(name = "package_name") val packageName: String,
    @ColumnInfo(name = "app_name") val appName: String,
    @ColumnInfo(name = "started_at") val startedAt: String,
    @ColumnInfo(name = "duration_min") val durationMin: Double,
    @ColumnInfo(name = "date_key") val dateKey: String
)
