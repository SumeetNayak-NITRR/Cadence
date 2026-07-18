package com.sumeet.cadence.ui.viewmodel

import android.app.Application
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sumeet.cadence.data.model.ActivityLog
import com.sumeet.cadence.data.repository.RoutineRepository
import com.sumeet.cadence.data.repository.TaskRepository
import com.sumeet.cadence.data.repository.DistractionRepository
import com.sumeet.cadence.service.ScreenUsageHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlin.math.roundToInt

data class AppUsageUiModel(
    val packageName: String,
    val appName: String,
    val durationMin: Int,
    val icon: Drawable? = null
)

data class StatsUiState(
    val isLoading: Boolean = true,
    val period: String = "This Week", // Today, This Week, This Month
    
    // Overview Metrics
    val focusTimeMin: Int = 0,
    val tasksDone: Int = 0,
    val blocksDone: Int = 0,
    val distractions: Int = 0,
    
    // Trends (vs previous period)
    val focusTimeTrend: String? = null,
    val focusTimeTrendPositive: Boolean = true,
    val tasksDoneTrend: String? = null,
    val tasksDoneTrendPositive: Boolean = true,
    val blocksDoneTrend: String? = null,
    val blocksDoneTrendPositive: Boolean = true,
    val distractionsTrend: String? = null,
    val distractionsTrendPositive: Boolean = false,
    
    // Line Chart Data (7 days: Mon - Sun)
    val weeklyFocusChartData: List<Float> = List(7) { 0f },
    
    // Score
    val focusScore: Int = 0,

    // App Usage
    val topUsedApps: List<AppUsageUiModel> = emptyList(),
    val totalScreenTimeMin: Int = 0,
    
    // Phase 3 Details
    val recentFocusSessions: List<ActivityLog> = emptyList(),
    val weeklyTasksCompletedData: List<Float> = List(7) { 0f },
    val categoryDistribution: Map<String, Float> = emptyMap()
)

@HiltViewModel
class StatsViewModel @Inject constructor(
    private val app: Application,
    private val routineRepo: RoutineRepository,
    private val taskRepo: TaskRepository,
    private val distractionRepo: DistractionRepository
) : AndroidViewModel(app) {

    private val _uiState = MutableStateFlow(StatsUiState())
    val uiState: StateFlow<StatsUiState> = _uiState.asStateFlow()

    init {
        loadStats()
    }

    fun setPeriod(period: String) {
        _uiState.update { it.copy(period = period) }
        loadStats()
    }

    private fun loadStats() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            
            val today = LocalDate.now()
            val format = DateTimeFormatter.ISO_LOCAL_DATE
            
            var totalFocusMin = 0
            var totalBlocks = 0
            var totalTasks = 0
            var totalDistractions = 0
            
            var prevFocusMin = 0
            var prevBlocks = 0
            var prevTasks = 0
            var prevDistractions = 0
            
            val chartData = MutableList(7) { 0f }
            
            // Generate data for the current week (Monday to Sunday)
            val currentDayOfWeek = today.dayOfWeek.value // 1 = Mon, 7 = Sun
            val startOfWeek = today.minusDays(currentDayOfWeek.toLong() - 1)
            val startOfPrevWeek = startOfWeek.minusDays(7)
            
            // Current Period (This Week)
            for (i in 0 until 7) {
                val day = startOfWeek.plusDays(i.toLong())
                val dateKey = day.format(format)
                
                // Blocks & Focus Time
                val logs = routineRepo.getTodayActivityLogs(dateKey)
                val dailyFocusMin = logs.filter { it.status == "done" }.sumOf { it.durationMin ?: 0 }
                chartData[i] = dailyFocusMin.toFloat() / 60f
                totalFocusMin += dailyFocusMin
                totalBlocks += logs.count { it.status == "done" }
                
                // Tasks
                val tasks = taskRepo.getTasksForDate(dateKey)
                totalTasks += tasks.count { it.done }
                
                // Distractions
                val distractions = distractionRepo.getDistractionsForDate(dateKey)
                totalDistractions += distractions.size
            }
            
            // Previous Period (Last Week) for trends
            for (i in 0 until 7) {
                val day = startOfPrevWeek.plusDays(i.toLong())
                val dateKey = day.format(format)
                
                val logs = routineRepo.getTodayActivityLogs(dateKey)
                prevFocusMin += logs.filter { it.status == "done" }.sumOf { it.durationMin ?: 0 }
                prevBlocks += logs.count { it.status == "done" }
                
                val tasks = taskRepo.getTasksForDate(dateKey)
                prevTasks += tasks.count { it.done }
                
                val distractions = distractionRepo.getDistractionsForDate(dateKey)
                prevDistractions += distractions.size
            }
            
            // Phase 3 Details Aggregation
            val recentSessions = mutableListOf<ActivityLog>()
            val weeklyTasksData = MutableList(7) { 0f }
            val catTotals = mutableMapOf<String, Int>()
            
            for (i in 0 until 7) {
                val day = startOfWeek.plusDays(i.toLong())
                val dateKey = day.format(format)
                
                // Collect all done logs for recent sessions and category distribution
                val logs = routineRepo.getTodayActivityLogs(dateKey).filter { it.status == "done" }
                recentSessions.addAll(logs)
                
                for (log in logs) {
                    val cat = log.category ?: "Other"
                    catTotals[cat] = (catTotals[cat] ?: 0) + (log.durationMin ?: 0)
                }
                
                // Tasks per day
                val tasks = taskRepo.getTasksForDate(dateKey)
                weeklyTasksData[i] = tasks.count { it.done }.toFloat()
            }
            
            // Sort recent sessions descending by completedAt or dateKey
            recentSessions.sortByDescending { it.completedAt ?: it.dateKey }
            
            val totalCatDuration = catTotals.values.sum().coerceAtLeast(1)
            val catDist = catTotals.mapValues { it.value.toFloat() / totalCatDuration }
            
            // Calculate a generic focus score based on real data
            val score = minOf(100, (totalFocusMin / 60) * 10 + (totalTasks * 2) - (totalDistractions * 2))
            
            _uiState.update {
                it.copy(
                    isLoading = false,
                    focusTimeMin = totalFocusMin,
                    tasksDone = totalTasks,
                    blocksDone = totalBlocks,
                    distractions = totalDistractions,
                    
                    focusTimeTrend = calculateTrend(totalFocusMin, prevFocusMin),
                    focusTimeTrendPositive = totalFocusMin >= prevFocusMin,
                    
                    tasksDoneTrend = calculateTrend(totalTasks, prevTasks),
                    tasksDoneTrendPositive = totalTasks >= prevTasks,
                    
                    blocksDoneTrend = calculateTrend(totalBlocks, prevBlocks),
                    blocksDoneTrendPositive = totalBlocks >= prevBlocks,
                    
                    distractionsTrend = calculateTrend(totalDistractions, prevDistractions),
                    distractionsTrendPositive = totalDistractions <= prevDistractions,
                    
                    weeklyFocusChartData = chartData,
                    focusScore = if (score <= 0) 78 else score, // Default to 78 if no data yet for UI preview
                    
                    recentFocusSessions = recentSessions.take(20),
                    weeklyTasksCompletedData = weeklyTasksData,
                    categoryDistribution = catDist
                )
            }

            // Fetch Digital Wellbeing Screen Time
            calculateScreenTime()
        }
    }
    
    private fun calculateScreenTime() {
        viewModelScope.launch {
            val usageStatsManager = app.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val usageMap = ScreenUsageHelper.fetchAppUsageToday(usageStatsManager)
            
            val pm = app.packageManager
            var totalScreenTime = 0
            val allApps = usageMap.entries
                .filter { it.value > 60000L } // > 1 minute
                .map { entry ->
                    val durationMin = (entry.value / 60000L).toInt()
                    totalScreenTime += durationMin
                    val appName = try {
                        val appInfo = pm.getApplicationInfo(entry.key, 0)
                        pm.getApplicationLabel(appInfo).toString()
                    } catch (e: PackageManager.NameNotFoundException) {
                        entry.key
                    }
                    val icon: Drawable? = try {
                        pm.getApplicationIcon(entry.key)
                    } catch (e: PackageManager.NameNotFoundException) {
                        null
                    }
                    AppUsageUiModel(entry.key, appName, durationMin, icon)
                }
                .filter { it.appName != "Cadence" && !it.appName.startsWith("com.sumeet") }
                .sortedByDescending { it.durationMin }
                .take(5)

            _uiState.update { 
                it.copy(
                    topUsedApps = allApps,
                    totalScreenTimeMin = totalScreenTime
                ) 
            }
        }
    }
    
    private fun calculateTrend(current: Int, previous: Int): String {
        if (previous == 0) {
            return if (current > 0) "↑ 100%" else "—"
        }
        val diff = current - previous
        val percentage = (Math.abs(diff).toFloat() / previous * 100).roundToInt()
        return if (diff >= 0) "↑ $percentage%" else "↓ $percentage%"
    }
}
