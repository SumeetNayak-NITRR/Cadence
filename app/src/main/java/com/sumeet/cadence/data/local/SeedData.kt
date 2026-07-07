package com.sumeet.cadence.data.local

import android.content.Context
import android.content.SharedPreferences
import com.sumeet.cadence.data.local.entity.RoutineBlockEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Inserts default routine blocks on the very first app launch.
 * Checks a SharedPreferences flag "has_seeded" so it only runs once.
 */
object SeedData {

    private val defaultBlocks = listOf(
        RoutineBlockEntity("seed1",  "Morning Routine",    "06:00", "06:30", "health",   days = "0,1,2,3,4,5,6"),
        RoutineBlockEntity("seed2",  "Exercise / Walk",    "06:30", "07:30", "fitness",  days = "1,2,3,4,5"),
        RoutineBlockEntity("seed3",  "Breakfast",          "07:30", "08:00", "health",   days = "0,1,2,3,4,5,6"),
        RoutineBlockEntity("seed4",  "Deep Work Block 1",  "09:00", "11:00", "study",    days = "1,2,3,4,5"),
        RoutineBlockEntity("seed5",  "Short Break",        "11:00", "11:15", "health",   days = "1,2,3,4,5"),
        RoutineBlockEntity("seed6",  "Deep Work Block 2",  "11:15", "13:00", "study",    days = "1,2,3,4,5"),
        RoutineBlockEntity("seed7",  "Lunch",              "13:00", "13:45", "health",   days = "0,1,2,3,4,5,6"),
        RoutineBlockEntity("seed8",  "Work Block 3",       "14:30", "16:30", "study",    days = "1,2,3,4,5"),
        RoutineBlockEntity("seed9",  "Exercise / Sport",   "17:00", "18:30", "fitness",  days = "1,2,3,4,5"),
        RoutineBlockEntity("seedA",  "Dinner",             "19:30", "20:00", "health",   days = "0,1,2,3,4,5,6"),
        RoutineBlockEntity("seedB",  "Evening Wind Down",  "22:00", "22:30", "health",   days = "0,1,2,3,4,5,6"),
    ).mapIndexed { i, block -> block.copy(sortOrder = i) }

    fun seedIfNeeded(context: Context, db: CadenceDatabase) {
        val prefs: SharedPreferences = context.getSharedPreferences("cadence_seed", Context.MODE_PRIVATE)

        CoroutineScope(Dispatchers.IO).launch {
            val existing = db.routineBlockDao().count()
            if (existing == 0 || !prefs.getBoolean("has_seeded", false)) {
                db.routineBlockDao().upsertAll(defaultBlocks)
                prefs.edit().putBoolean("has_seeded", true).apply()
            }
        }
    }
}
