package com.sumeet.cadence.service

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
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
import com.sumeet.cadence.data.FocusState
import com.sumeet.cadence.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.cos
import kotlin.math.sin

import com.sumeet.cadence.data.AppPreferences

class FloatingTimerManager(private val context: Context, private val prefs: AppPreferences) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var overlayView: ComposeView? = null
    private var pomodoroOverlayView: ComposeView? = null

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
    private var pomodoroLifecycleOwner: TimerLifecycleOwner? = null

    private var lastWidgetX: Int? = null
    private var lastWidgetY: Int? = null

    // ── Snooze pill overlay (distraction timer) ────────────────────────────────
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
        layoutParams.y = 120

        try {
            windowManager.addView(overlayView, layoutParams)
        } catch (e: Exception) {
            e.printStackTrace()
            overlayView = null
        }
    }

    fun hideTimer() {
        overlayView?.let {
            try { windowManager.removeView(it) } catch (e: Exception) { e.printStackTrace() }
            lifecycleOwner?.handleDestroy()
            overlayView = null
            lifecycleOwner = null
        }
    }

    // ── Pomodoro floating widget overlay ──────────────────────────────────────
    fun showPomodoroWidget() {
        if (pomodoroOverlayView != null) return

        // Compose view — tap is handled via the View-level touch listener below
        // so we pass a no-op lambda; the real tap fires from touch listener.
        pomodoroOverlayView = ComposeView(context).apply {
            setContent {
                CompositionLocalProvider(
                    LocalAppColors provides darkAppColors,
                    LocalIsNeumorphic provides false,
                    LocalAppTypography provides cadenceTypography,
                    LocalCadenceColors provides cadenceDarkColors,
                ) {
                    PomodoroFloatingWidget(prefs)
                }
            }
        }

        pomodoroLifecycleOwner = TimerLifecycleOwner()
        pomodoroOverlayView?.setViewTreeLifecycleOwner(pomodoroLifecycleOwner)
        pomodoroOverlayView?.setViewTreeSavedStateRegistryOwner(pomodoroLifecycleOwner)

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
        // Use TOP|START so x/y map directly to screen coords (easier for drag math)
        layoutParams.gravity = Gravity.TOP or Gravity.START

        // Place bottom-right by default, or use last dragged position
        if (lastWidgetX != null && lastWidgetY != null) {
            layoutParams.x = lastWidgetX!!
            layoutParams.y = lastWidgetY!!
        } else {
            val displayMetrics = context.resources.displayMetrics
            layoutParams.x = displayMetrics.widthPixels - 300   // ~88dp widget + 24dp margin
            layoutParams.y = displayMetrics.heightPixels - 600  // 200dp from bottom
        }

        // Drag state
        var startRawX = 0f
        var startRawY = 0f
        var startParamX = 0
        var startParamY = 0
        val TAP_SLOP = 12f   // pixels — below this is a tap, above is a drag

        pomodoroOverlayView?.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startRawX  = event.rawX
                    startRawY  = event.rawY
                    startParamX = layoutParams.x
                    startParamY = layoutParams.y
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - startRawX
                    val dy = event.rawY - startRawY
                    layoutParams.x = (startParamX + dx).toInt()
                    layoutParams.y = (startParamY + dy).toInt()
                    try {
                        windowManager.updateViewLayout(pomodoroOverlayView, layoutParams)
                    } catch (_: Exception) {}
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val dx = event.rawX - startRawX
                    val dy = event.rawY - startRawY
                    // Save the dragged position
                    lastWidgetX = layoutParams.x
                    lastWidgetY = layoutParams.y
                    
                    // Treat as tap only if movement was within slop
                    if (dx * dx + dy * dy < TAP_SLOP * TAP_SLOP) {
                        val intent = Intent(context, com.sumeet.cadence.ui.screen.FlipClockActivity::class.java)
                            .apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                        context.startActivity(intent)
                    }
                    true
                }
                else -> false
            }
        }

        try {
            windowManager.addView(pomodoroOverlayView, layoutParams)
        } catch (e: Exception) {
            e.printStackTrace()
            pomodoroOverlayView = null
        }
    }


    fun hidePomodoroWidget() {
        pomodoroOverlayView?.let {
            try { windowManager.removeView(it) } catch (e: Exception) { e.printStackTrace() }
            pomodoroLifecycleOwner?.handleDestroy()
            pomodoroOverlayView = null
            pomodoroLifecycleOwner = null
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Snooze Pill UI (distraction timer)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun FloatingTimerUI(snoozeEndMillisFlow: StateFlow<Long?>) {
    val snoozeEnd by snoozeEndMillisFlow.collectAsState()
    val colors = LocalAppColors.current
    val typo = LocalAppTypography.current

    var remainingSeconds by remember { mutableStateOf(0L) }

    LaunchedEffect(snoozeEnd) {
        while (true) {
            val end = snoozeEnd
            remainingSeconds = if (end != null) maxOf(0L, (end - System.currentTimeMillis()) / 1000L) else 0L
            delay(1000L)
        }
    }

    if (snoozeEnd != null && remainingSeconds > 0) {
        val minutes = remainingSeconds / 60
        val seconds = remainingSeconds % 60
        val isUrgent = remainingSeconds < 60
        val bgColor = if (isUrgent) colors.danger else Color(0xFF1A1A2E)
        val ringColor = if (isUrgent) colors.danger else colors.primary

        Row(
            modifier = Modifier
                .padding(8.dp)
                .clip(CircleShape)
                .background(bgColor.copy(alpha = 0.92f))
                .padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(ringColor)
            )
            Text(
                text = String.format("%02d:%02d", minutes, seconds),
                style = typo.labelLarge.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Pomodoro Floating Widget — circular overlay with mini HUD ring
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun PomodoroFloatingWidget(prefs: AppPreferences) {
    val isRunning by FocusState.isFocusing.collectAsState()
    val timeLeft  by FocusState.pomoTimeLeft.collectAsState()
    
    val pomoLengthMins = prefs.pomoLength.collectAsState(initial = 25f).value
    val totalSeconds = (pomoLengthMins * 60).toInt()
    
    val progress = if (totalSeconds > 0) (timeLeft.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f) else 0f
    val minutes = timeLeft / 60
    val seconds = timeLeft % 60

    val colors = LocalAppColors.current
    val color  = colors.primary

    val inf = rememberInfiniteTransition(label = "widget")

    val rotOuter by inf.animateFloat(
        initialValue = 0f, targetValue = -360f,
        animationSpec = infiniteRepeatable(tween(20000, easing = LinearEasing)),
        label = "wRotOuter"
    )
    val rotMid by inf.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(12000, easing = LinearEasing)),
        label = "wRotMid"
    )
    val breathe by inf.animateFloat(
        initialValue = 0f, targetValue = if (isRunning) 1f else 0f,
        animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "wBreathe"
    )

    Box(
        modifier = Modifier
            .size(88.dp)
            .clip(CircleShape)
            .background(Color(0xFF0D0D1A).copy(alpha = 0.92f)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2
            val cy = size.height / 2
            val maxR = size.width / 2

            // Ambient glow
            if (isRunning) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(color.copy(0.18f * breathe), Color.Transparent),
                        center = Offset(cx, cy), radius = maxR * 0.85f
                    ),
                    radius = maxR * 0.85f, center = Offset(cx, cy)
                )
            }

            // Outer dashes
            rotate(rotOuter, pivot = Offset(cx, cy)) {
                drawArc(
                    color = color.copy(alpha = 0.25f),
                    startAngle = 0f, sweepAngle = 360f, useCenter = false,
                    style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 12f))),
                    topLeft = Offset(cx - maxR * 0.92f, cy - maxR * 0.92f),
                    size = Size(maxR * 1.84f, maxR * 1.84f)
                )
            }

            // Middle dots
            rotate(rotMid, pivot = Offset(cx, cy)) {
                drawArc(
                    color = color.copy(alpha = 0.40f),
                    startAngle = 0f, sweepAngle = 360f, useCenter = false,
                    style = Stroke(1.5f.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f, 8f))),
                    topLeft = Offset(cx - maxR * 0.75f, cy - maxR * 0.75f),
                    size = Size(maxR * 1.50f, maxR * 1.50f)
                )
            }

            // Progress track
            val trackR = maxR * 0.60f
            drawArc(
                color = color.copy(alpha = 0.12f),
                startAngle = -90f, sweepAngle = 360f, useCenter = false,
                style = Stroke(8.dp.toPx(), cap = StrokeCap.Round),
                topLeft = Offset(cx - trackR, cy - trackR),
                size = Size(trackR * 2, trackR * 2)
            )

            // Progress arc
            if (progress > 0.01f) {
                drawArc(
                    color = color,
                    startAngle = -90f, sweepAngle = 360f * progress, useCenter = false,
                    style = Stroke(8.dp.toPx(), cap = StrokeCap.Round),
                    topLeft = Offset(cx - trackR, cy - trackR),
                    size = Size(trackR * 2, trackR * 2)
                )

                // Arc tip dot
                val tipAngle = (-90f + 360f * progress) * (Math.PI / 180f).toFloat()
                drawCircle(
                    color = Color.White,
                    radius = 3.5f.dp.toPx(),
                    center = Offset(cx + trackR * cos(tipAngle), cy + trackR * sin(tipAngle))
                )
            }
        }

        // Timer text
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = String.format("%02d:%02d", minutes, seconds),
                style = androidx.compose.material3.MaterialTheme.typography.labelMedium.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    fontSize = 13.sp
                )
            )
            if (isRunning) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(colors.primary)
                )
            }
        }
    }
}
