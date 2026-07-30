package com.sumeet.cadence.data

import android.util.Log
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.serializer.KotlinXSerializer
import kotlinx.serialization.json.Json

object SupabaseClient {

    private const val TAG = "SupabaseClient"

    val client by lazy {
        Log.d(TAG, "Initializing Supabase client...")
        try {
            val c = createSupabaseClient(
                supabaseUrl = "https://rtphnkfbiemournnjrga.supabase.co",
                supabaseKey = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InJ0cGhua2ZiaWVtb3Vybm5qcmdhIiwicm9sZSI6ImFub24iLCJpYXQiOjE3ODMxNzgxOTEsImV4cCI6MjA5ODc1NDE5MX0.c2CoNbClw3CBNYBXjnxJ2gHwEfH6eJlQoMAEEC8pF8Q"
            ) {
                install(Postgrest)
                install(Auth)
                install(Realtime)
                defaultSerializer = KotlinXSerializer(Json {
                    ignoreUnknownKeys = true
                    isLenient = true
                    coerceInputValues = true
                })
            }
            Log.d(TAG, "Supabase client initialized successfully")
            c
        } catch (e: Exception) {
            Log.e(TAG, "FATAL: Failed to initialize Supabase client: ${e.message}", e)
            throw e
        }
    }

    /** Convenience accessor — returns the logged-in user's UUID or null. */
    fun getCurrentUserId(): String? =
        try { client.auth.currentSessionOrNull()?.user?.id } catch (_: Exception) { null }
}
