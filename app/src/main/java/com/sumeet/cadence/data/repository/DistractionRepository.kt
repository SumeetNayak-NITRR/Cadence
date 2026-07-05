package com.sumeet.cadence.data.repository

import com.sumeet.cadence.data.SupabaseClient
import com.sumeet.cadence.data.model.DistractionEvent
import io.github.jan.supabase.postgrest.from
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DistractionRepository @Inject constructor() {

    private val db get() = SupabaseClient.client

    suspend fun recordDistractionStart(event: DistractionEvent): String? {
        return try {
            val result = db.from("distraction_events")
                .insert(event) { select() }
                .decodeSingle<DistractionEvent>()
            result.id
        } catch (e: Exception) { null }
    }

    suspend fun recordDistractionEnd(
        eventId: String,
        endedAt: String,
        durationMin: Double,
        dismissed: Boolean = false,
        snoozed: Boolean = false,
        ignored: Boolean = false
    ): Boolean {
        return try {
            db.from("distraction_events")
                .update({
                    set("ended_at", endedAt)
                    set("duration_min", durationMin)
                    set("dismissed", dismissed)
                    set("snoozed", snoozed)
                    set("ignored", ignored)
                }) { filter { eq("id", eventId) } }
            true
        } catch (e: Exception) { false }
    }

    suspend fun getDistractionsForDate(dateKey: String): List<DistractionEvent> {
        return try {
            db.from("distraction_events")
                .select { filter { eq("date_key", dateKey) } }
                .decodeList<DistractionEvent>()
        } catch (e: Exception) { emptyList() }
    }
}
