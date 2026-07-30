package com.sumeet.cadence.data.local.dao

import androidx.room.*
import com.sumeet.cadence.data.local.entity.RoutineBlockEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RoutineBlockDao {

    @Query("SELECT * FROM routine_blocks WHERE days LIKE '%' || :dayOfWeek || '%' ORDER BY sort_order ASC, start_time ASC")
    fun getBlocksForDay(dayOfWeek: Int): Flow<List<RoutineBlockEntity>>

    @Query("SELECT * FROM routine_blocks ORDER BY sort_order ASC, start_time ASC")
    fun getAllBlocks(): Flow<List<RoutineBlockEntity>>

    @Query("SELECT * FROM routine_blocks ORDER BY sort_order ASC, start_time ASC")
    suspend fun getAllBlocksOnce(): List<RoutineBlockEntity>

    @Upsert
    suspend fun upsert(block: RoutineBlockEntity)

    @Upsert
    suspend fun upsertAll(blocks: List<RoutineBlockEntity>)

    @Delete
    suspend fun delete(block: RoutineBlockEntity)

    @Query("DELETE FROM routine_blocks WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM routine_blocks")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM routine_blocks")
    suspend fun count(): Int
}
