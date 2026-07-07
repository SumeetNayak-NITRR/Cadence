package com.sumeet.cadence.service

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.sumeet.cadence.R
import com.sumeet.cadence.ui.theme.LocalAppColors
import com.sumeet.cadence.ui.theme.LocalAppTypography
import com.sumeet.cadence.ui.theme.LocalCadenceColors
import com.sumeet.cadence.ui.theme.LocalIsNeumorphic
import com.sumeet.cadence.ui.theme.cadenceDarkColors
import com.sumeet.cadence.ui.theme.cadenceTypography
import com.sumeet.cadence.ui.theme.darkAppColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow

class FloatingTimerManager(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var overlayView: ComposeView? = null

    private class TimerLifecycleOwner : LifecycleOwner, SavedStateRegistryOwner {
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

    private var lifecycleOwner: TimerLifecycleOwner? = null

    fun showTimer(snoozeEndMillisFlow: StateFlow<Long?>) {
        if (overlayView != null) return

        overlayView = ComposeView(context).apply {
            setContent {
                CompositionLocalProvider(
                    LocalAppColors provides darkAppColors,
                    LocalIsNeumorphic provides false,
                    LocalAppTypography provides cadenceTypography,
                    LocalCadenceColors provides cadenceDarkColors,
                ) {
                    FloatingTimerUI(snoozeEndMillisFlow)
                }
            }
        }

        lifecycleOwner = TimerLifecycleOwner()
        overlayView?.setViewTreeLifecycleOwner(lifecycleOwner)
        overlayView?.setViewTreeSavedStateRegistryOwner(lifecycleOwner)

        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        layoutParams.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        layoutParams.y = 120 // Offset from the top edge to avoid notch

        try {
            windowManager.addView(overlayView, layoutParams)
        } catch (e: Exception) {
            e.printStackTrace()
            overlayView = null
        }
    }

    fun hideTimer() {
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

@Composable
fun FloatingTimerUI(snoozeEndMillisFlow: StateFlow<Long?>) {
    val snoozeEnd by snoozeEndMillisFlow.collectAsState()
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current

    var remainingSeconds by remember { mutableStateOf(0L) }

    LaunchedEffect(snoozeEnd) {
        while (true) {
            val end = snoozeEnd
            if (end != null) {
                val now = System.currentTimeMillis()
                remainingSeconds = maxOf(0L, (end - now) / 1000L)
            } else {
                remainingSeconds = 0L
            }
            delay(1000L)
        }
    }

    if (snoozeEnd != null && remainingSeconds > 0) {
        val minutes = remainingSeconds / 60
        val seconds = remainingSeconds % 60
        val timeString = String.format("%02d:%02d", minutes, seconds)

        val isUrgent = remainingSeconds < 60
        val bgColor = if (isUrgent) colors.danger else colors.surfaceHigh
        val contentColor = if (isUrgent) Color.White else colors.textPrimary

        Box(
            modifier = Modifier
                .padding(8.dp)
                .clip(CircleShape)
                .background(bgColor.copy(alpha = 0.9f))
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_launcher_foreground), // Placeholder
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = contentColor
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = timeString,
                    style = typo.labelLarge.copy(
                        color = contentColor,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                )
            }
        }
    }
}
