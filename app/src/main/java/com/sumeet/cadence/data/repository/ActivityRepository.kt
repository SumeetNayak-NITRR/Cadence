package com.sumeet.cadence.data.repository

import com.sumeet.cadence.data.SupabaseClient
import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class ActivityLogEntry(
    val id: String = "",
    @SerialName("block_id") val blockId: String? = null,
    @SerialName("block_label") val blockLabel: String = "",
    val category: String = "",
    val status: String = "",
    @SerialName("date_key") val dateKey: String = "",
    @SerialName("duration_min") val durationMin: Int? = null,
    @SerialName("journal_emoji") val journalEmoji: String? = null,
    @SerialName("journal_note") val journalNote: String? = null
)

@Singleton
class ActivityRepository @Inject constructor() {

    private val db get() = SupabaseClient.client

    suspend fun logBlock(
        blockId: String?,
        blockLabel: String,
        category: String,
        status: String,
        dateKey: String,
        durationMin: Int? = null,
        journalEmoji: String? = null,
        journalNote: String? = null
    ): Boolean {
        return try {
            db.from("activity_log").insert(
                ActivityLogEntry(
                    blockId = blockId,
                    blockLabel = blockLabel,
                    category = category,
                    status = status,
                    dateKey = dateKey,
                    durationMin = durationMin,
                    journalEmoji = journalEmoji,
                    journalNote = journalNote
                )
            )
            true
        } catch (e: Exception) { false }
    }

    suspend fun getActivityForDate(dateKey: String): List<ActivityLogEntry> {
        return try {
            db.from("activity_log")
                .select { filter { eq("date_key", dateKey) } }
                .decodeList<ActivityLogEntry>()
        } catch (e: Exception) { emptyList() }
    }
}
