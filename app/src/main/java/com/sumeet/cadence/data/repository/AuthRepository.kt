package com.sumeet.cadence.data.repository

import android.util.Log
import com.sumeet.cadence.data.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.IDToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.jsonPrimitive
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor() {

    private val TAG = "AuthRepository"
    private val client get() = SupabaseClient.client

    private val _currentUserId = MutableStateFlow<String?>(null)
    val currentUserId: StateFlow<String?> = _currentUserId.asStateFlow()

    val isAuthenticated: Boolean get() = _currentUserId.value != null

    suspend fun ensureSession(): Boolean = withContext(Dispatchers.IO) {
        try {
            client.auth.awaitInitialization()
            val session = client.auth.currentSessionOrNull()

            if (session != null) {
                _currentUserId.value = session.user?.id
                Log.d(TAG, "Session restored. userId=${_currentUserId.value}")
                return@withContext true
            }

            Log.d(TAG, "No session found.")
            false
        } catch (e: Exception) {
            Log.e(TAG, "Failed to restore auth session: ${e.message}", e)
            false
        }
    }

    suspend fun signInWithGoogle(idTokenString: String, rawNonce: String): Boolean = withContext(Dispatchers.IO) {
        try {
            client.auth.signInWith(IDToken) {
                idToken = idTokenString
                provider = io.github.jan.supabase.auth.providers.Google
                nonce = rawNonce
            }
            val newSession = client.auth.currentSessionOrNull()
            _currentUserId.value = newSession?.user?.id
            Log.d(TAG, "Google Sign-In successful. userId=${_currentUserId.value}")
            _currentUserId.value != null
        } catch (e: Exception) {
            Log.e(TAG, "Google Sign-In failed: ${e.message}", e)
            false
        }
    }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        try {
            client.auth.signOut()
            _currentUserId.value = null
            Log.d(TAG, "Signed out.")
        } catch (e: Exception) {
            Log.e(TAG, "Sign-out failed: ${e.message}", e)
        }
    }

    fun getUserId(): String? = _currentUserId.value
    
    fun getUserName(): String? {
        return client.auth.currentSessionOrNull()?.user?.userMetadata?.get("full_name")?.jsonPrimitive?.content
            ?: client.auth.currentSessionOrNull()?.user?.userMetadata?.get("name")?.jsonPrimitive?.content
    }

    fun getUserEmail(): String? {
        return client.auth.currentSessionOrNull()?.user?.email
    }
}
