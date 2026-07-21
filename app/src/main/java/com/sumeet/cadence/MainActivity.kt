package com.sumeet.cadence

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sumeet.cadence.data.AppPreferences
import com.sumeet.cadence.data.repository.AuthRepository
import com.sumeet.cadence.data.sync.SyncManager
import com.sumeet.cadence.ui.screen.MainScaffold
import com.sumeet.cadence.ui.theme.TrackerTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var prefs: AppPreferences
    @Inject lateinit var syncManager: SyncManager
    @Inject lateinit var authRepository: AuthRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContent {
            val themeMode = prefs.themeMode.collectAsStateWithLifecycle().value
            val currentUserId by authRepository.currentUserId.collectAsStateWithLifecycle()
            var sessionChecked by remember { mutableStateOf(false) }

            LaunchedEffect(Unit) {
                authRepository.ensureSession()
                if (authRepository.isAuthenticated) {
                    syncManager.syncAll()
                }
                sessionChecked = true
            }

            TrackerTheme(themeMode = themeMode) {
                if (!sessionChecked) {
                    androidx.compose.foundation.layout.Box(
                        modifier = androidx.compose.ui.Modifier
                            .fillMaxSize()
                            .background(com.sumeet.cadence.ui.theme.LocalAppColors.current.background),
                        contentAlignment = androidx.compose.ui.Alignment.Center
                    ) {
                        androidx.compose.material3.CircularProgressIndicator(
                            color = com.sumeet.cadence.ui.theme.LocalAppColors.current.primary
                        )
                    }
                } else if (currentUserId != null) {
                    MainScaffold()
                } else {
                    com.sumeet.cadence.ui.screen.LoginScreen(
                        authRepository = authRepository,
                        onLoginSuccess = {
                            lifecycleScope.launch { syncManager.syncAll() }
                        }
                    )
                }
            }
        }
    }
}