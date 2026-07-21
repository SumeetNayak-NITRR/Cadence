package com.sumeet.cadence.service

import android.content.Context
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.os.Build
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.sumeet.cadence.ui.component.DistractionOverlayUI
import com.sumeet.cadence.ui.component.HardBlockOverlayUI
import com.sumeet.cadence.ui.theme.LocalAppColors
import com.sumeet.cadence.ui.theme.LocalAppTypography
import com.sumeet.cadence.ui.theme.LocalCadenceColors
import com.sumeet.cadence.ui.theme.LocalIsNeumorphic
import com.sumeet.cadence.ui.theme.cadenceDarkColors
import com.sumeet.cadence.ui.theme.cadenceTypography
import com.sumeet.cadence.ui.theme.darkAppColors

class DistractionOverlayManager(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var overlayView: ComposeView? = null

    // Custom LifecycleOwner required for ComposeView outside an Activity
    private class OverlayLifecycleOwner : LifecycleOwner, SavedStateRegistryOwner {
        private val lifecycleRegistry = LifecycleRegistry(this)
        private val savedStateRegistryController = SavedStateRegistryController.create(this)

        init {
            savedStateRegistryController.performRestore(null)
            lifecycleRegistry.currentState = Lifecycle.State.RESUMED
        }

        override val lifecycle: Lifecycle get() = lifecycleRegistry
        override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry

        fun handleDestroy() {
            lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        }
    }

    private var lifecycleOwner: OverlayLifecycleOwner? = null

    fun showOverlay(
        activeBlockLabel: String,
        appName: String,
        appIcon: Drawable?,
        onDismiss: () -> Unit,
        onSnooze: (Int) -> Unit
    ) {
        if (overlayView != null) return // Already showing

        overlayView = ComposeView(context).apply {
            setContent {
                // Use CompositionLocalProvider directly instead of TrackerTheme
                // to avoid the Activity-dependent SideEffect for status bar coloring
                // (which crashes when context is a Service, not an Activity)
                CompositionLocalProvider(
                    LocalAppColors provides darkAppColors,
                    LocalIsNeumorphic provides false,
                    LocalAppTypography provides cadenceTypography,
                    LocalCadenceColors provides cadenceDarkColors,
                ) {
                    MaterialTheme(
                        colorScheme = darkColorScheme(
                            primary = darkAppColors.primary,
                            background = darkAppColors.background,
                            surface = darkAppColors.surface,
                        )
                    ) {
                        DistractionOverlayUI(
                            blockLabel = activeBlockLabel,
                            appName = appName,
                            appIcon = appIcon,
                            onDismiss = {
                                hideOverlay()
                                onDismiss()
                            },
                            onSnooze = { duration ->
                                hideOverlay()
                                onSnooze(duration)
                            }
                        )
                    }
                }
            }
        }

        lifecycleOwner = OverlayLifecycleOwner()
        overlayView?.setViewTreeLifecycleOwner(lifecycleOwner)
        overlayView?.setViewTreeSavedStateRegistryOwner(lifecycleOwner)

        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        layoutParams.gravity = Gravity.CENTER

        try {
            windowManager.addView(overlayView, layoutParams)
        } catch (e: Exception) {
            e.printStackTrace()
            overlayView = null
        }
    }

    fun showHardBlockOverlay(
        appName: String,
        appIcon: Drawable?,
        isStrict: Boolean = false,
        onCloseApp: () -> Unit
    ) {
        if (overlayView != null) return // Already showing

        overlayView = ComposeView(context).apply {
            setContent {
                CompositionLocalProvider(
                    LocalAppColors provides darkAppColors,
                    LocalIsNeumorphic provides false,
                    LocalAppTypography provides cadenceTypography,
                    LocalCadenceColors provides cadenceDarkColors,
                ) {
                    MaterialTheme(
                        colorScheme = darkColorScheme(
                            primary = darkAppColors.primary,
                            background = darkAppColors.background,
                            surface = darkAppColors.surface,
                        )
                    ) {
                        HardBlockOverlayUI(
                            appName = appName,
                            appIcon = appIcon,
                            isStrict = isStrict,
                            onCloseApp = {
                                hideOverlay()
                                onCloseApp()
                            }
                        )
                    }
                }
            }
        }

        lifecycleOwner = OverlayLifecycleOwner()
        overlayView?.setViewTreeLifecycleOwner(lifecycleOwner)
        overlayView?.setViewTreeSavedStateRegistryOwner(lifecycleOwner)

        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        layoutParams.gravity = Gravity.CENTER

        try {
            windowManager.addView(overlayView, layoutParams)
        } catch (e: Exception) {
            e.printStackTrace()
            overlayView = null
        }
    }

    fun hideOverlay() {
        overlayView?.let {
            try {
                windowManager.removeView(it)
            } catch (e: Exception) {
                e.printStackTrace()
            }
            lifecycleOwner?.handleDestroy()
            overlayView = null
            lifecycleOwner = null
        }
    }
}
