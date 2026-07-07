package com.sumeet.cadence

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sumeet.cadence.data.AppPreferences
import com.sumeet.cadence.data.sync.SyncManager
import com.sumeet.cadence.ui.screen.MainScaffold
import com.sumeet.cadence.ui.theme.TrackerTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var prefs: AppPreferences
    @Inject lateinit var syncManager: SyncManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        syncManager.syncAll()
        
        enableEdgeToEdge()
        setContent {
            val themeMode = prefs.themeMode.collectAsStateWithLifecycle().value
            TrackerTheme(themeMode = themeMode) {
                MainScaffold()
            }
        }
    }
}