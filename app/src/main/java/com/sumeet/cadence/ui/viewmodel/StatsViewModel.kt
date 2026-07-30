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

data class HeatmapDay(
    val dateKey: String,
    val focusMin: Int,
    val level: Int // 0 to 4 based on intensity
)

data class AttendanceStats(
    val blockId: String,
    val blockLabel: String,
    val category: String,
    val totalScheduled: Int,
    val totalAttended: Int,
    val percentage: Float
)

data class StatsUiState(
    val isLoading: Boolean = true,
    val period: String = "This Week", // This Week, This Month, This Year
    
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
    
    // Line Chart Data
    val focusChartData: List<Float> = emptyList(),
    val focusChartLabels: List<String> = emptyList(),
    
    // Score
    val focusScore: Int = 0,

    // App Usage
    val topUsedApps: List<AppUsageUiModel> = emptyList(),
    val totalScreenTimeMin: Int = 0,
    
    // Advanced Analytics
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val heatmapData: List<HeatmapDay> = emptyList(),
    val mostProductiveDay: String = "Not enough data",
    val mostProductiveTime: String = "Not enough data",
    
    // Phase 3 Details
    val recentFocusSessions: List<ActivityLog> = emptyList(),
    val weeklyTasksCompletedData: List<Float> = emptyList(),
    val categoryDistribution: Map<String, Float> = emptyMap(),
    
    // Attendance
    val classAttendance: List<AttendanceStats> = emptyList()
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
        viewModelScope.launch {
            if (routineRepo.getAllActivityLogs().isEmpty()) {
                seedMockData()
            }
            loadStats()
        }
    }

    private suspend fun seedMockData() {
        _uiState.update { it.copy(isLoading = true) }
        val today = LocalDate.now()
        val format = DateTimeFormatter.ISO_LOCAL_DATE
        val random = java.util.Random()
        
        for (i in 0..120) {
            val date = today.minusDays(i.toLong())
            val dateKey = date.format(format)
            
            // Random chance to have activity on this day (e.g. 70%)
            if (random.nextInt(100) < 70) {
                // Generate 1 to 4 sessions
                val numSessions = random.nextInt(4) + 1
                for (j in 0 until numSessions) {
                    val duration = listOf(15, 25, 30, 45, 60, 90).random()
                    val category = listOf("Work", "Study", "Reading", "Exercise", "Deep Work").random()
                    val hour = (5..22).random()
                    val completedAt = "${dateKey}T${hour.toString().padStart(2, '0')}:00:00Z"
                    
                    val log = ActivityLog(
                        blockId = "mock_block_$j",
                        dateKey = dateKey,
                        status = "done",
                        userId = "mock_user",
                        category = category,
                        durationMin = duration,
                        completedAt = completedAt
                    )
                    routineRepo.logActivity(log)
                }
            }
            
            // Tasks
            if (random.nextInt(100) < 60) {
                val numTasks = random.nextInt(5) + 1
                for (j in 0 until numTasks) {
                    taskRepo.addTask(com.sumeet.cadence.data.model.Task(
                        id = "mock_task_${dateKey}_$j",
                        userId = "mock_user",
                        text = "Mock Task $j",
                        dateKey = dateKey,
                        done = true
                    ))
                }
            }
        }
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
            val period = _uiState.value.period
            
            // Determine the range for current and previous period
            val startDate: LocalDate
            val prevStartDate: LocalDate
            val prevEndDate: LocalDate
            var numDays = 7
            
            when (period) {
                "This Month" -> {
                    startDate = today.withDayOfMonth(1)
                    numDays = today.lengthOfMonth()
                    prevStartDate = startDate.minusMonths(1)
                    prevEndDate = prevStartDate.plusDays(prevStartDate.lengthOfMonth().toLong() - 1)
                }
                "This Year" -> {
                    startDate = today.withDayOfYear(1)
                    numDays = today.lengthOfYear()
                    prevStartDate = startDate.minusYears(1)
                    prevEndDate = prevStartDate.plusDays(prevStartDate.lengthOfYear().toLong() - 1)
                }
                else -> { // This Week (default)
                    val currentDayOfWeek = today.dayOfWeek.value
                    startDate = today.minusDays(currentDayOfWeek.toLong() - 1)
                    numDays = 7
                    prevStartDate = startDate.minusDays(7)
                    prevEndDate = prevStartDate.plusDays(6)
                }
            }
            
            var totalFocusMin = 0
            var totalBlocks = 0
            var totalTasks = 0
            var totalDistractions = 0
            
            var prevFocusMin = 0
            var prevBlocks = 0
            var prevTasks = 0
            var prevDistractions = 0
            
            val chartData = mutableListOf<Float>()
            val chartLabels = mutableListOf<String>()
            
            // Current Period
            // For Month and Year, we can't show every single day on a line chart easily,
            // but for simplicity we'll just sample or aggregate. To keep it simple, 
            // if > 31 days (Year), we group by month. If Month, we show days.
            if (period == "This Year") {
                val monthlyFocus = FloatArray(12) { 0f }
                for (i in 0 until numDays) {
                    val day = startDate.plusDays(i.toLong())
                    val dateKey = day.format(format)
                    val logs = routineRepo.getTodayActivityLogs(dateKey)
                    val dailyFocusMin = logs.filter { it.status == "done" }.sumOf { it.durationMin ?: 0 }
                    
                    monthlyFocus[day.monthValue - 1] += dailyFocusMin.toFloat() / 60f
                    totalFocusMin += dailyFocusMin
                    totalBlocks += logs.count { it.status == "done" }
                    totalTasks += taskRepo.getTasksForDate(dateKey).count { it.done }
                    totalDistractions += distractionRepo.getDistractionsForDate(dateKey).size
                }
                chartData.addAll(monthlyFocus.toList())
                chartLabels.addAll(listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"))
            } else {
                for (i in 0 until numDays) {
                    val day = startDate.plusDays(i.toLong())
                    val dateKey = day.format(format)
                    val logs = routineRepo.getTodayActivityLogs(dateKey)
                    val dailyFocusMin = logs.filter { it.status == "done" }.sumOf { it.durationMin ?: 0 }
                    
                    chartData.add(dailyFocusMin.toFloat() / 60f)
                    if (period == "This Week") {
                        val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                        if (i < days.size) chartLabels.add(days[i]) else chartLabels.add("")
                    } else {
                        // Month: show every 5th day label
                        if (i == 0 || (i + 1) % 5 == 0 || i == numDays - 1) chartLabels.add("${i + 1}")
                        else chartLabels.add("")
                    }
                    
                    totalFocusMin += dailyFocusMin
                    totalBlocks += logs.count { it.status == "done" }
                    totalTasks += taskRepo.getTasksForDate(dateKey).count { it.done }
                    totalDistractions += distractionRepo.getDistractionsForDate(dateKey).size
                }
            }
            
            // Previous Period Trends
            var pDate = prevStartDate
            while (!pDate.isAfter(prevEndDate)) {
                val dateKey = pDate.format(format)
                val logs = routineRepo.getTodayActivityLogs(dateKey)
                prevFocusMin += logs.filter { it.status == "done" }.sumOf { it.durationMin ?: 0 }
                prevBlocks += logs.count { it.status == "done" }
                prevTasks += taskRepo.getTasksForDate(dateKey).count { it.done }
                prevDistractions += distractionRepo.getDistractionsForDate(dateKey).size
                pDate = pDate.plusDays(1)
            }
            
            // Phase 3 Details & Advanced Analytics
            val allLogs = routineRepo.getAllActivityLogs().filter { it.status == "done" }
            
            // Heatmap (Last 120 days to fit screen roughly)
            val heatmapDays = mutableListOf<HeatmapDay>()
            val heatmapStart = today.minusDays(119)
            val logsByDate = allLogs.groupBy { it.dateKey }
            for (i in 0..119) {
                val d = heatmapStart.plusDays(i.toLong()).format(format)
                val fMin = logsByDate[d]?.sumOf { it.durationMin ?: 0 } ?: 0
                val level = when {
                    fMin == 0 -> 0
                    fMin < 30 -> 1
                    fMin < 60 -> 2
                    fMin < 120 -> 3
                    else -> 4
                }
                heatmapDays.add(HeatmapDay(d, fMin, level))
            }
            
            // Streaks
            var currentStreak = 0
            var longestStreak = 0
            var tempStreak = 0
            val sortedDates = logsByDate.keys.sortedDescending()
            
            // Current streak counts backwards from today
            var checkDate = today
            while (true) {
                val k = checkDate.format(format)
                if (logsByDate.containsKey(k)) {
                    currentStreak++
                    checkDate = checkDate.minusDays(1)
                } else if (checkDate == today) {
                    // It's fine if they haven't done anything *today* yet, check yesterday
                    checkDate = checkDate.minusDays(1)
                } else {
                    break
                }
            }
            
            // Longest streak
            var cDate: LocalDate? = null
            logsByDate.keys.sorted().forEach { dateStr ->
                val d = LocalDate.parse(dateStr, format)
                if (cDate == null) {
                    tempStreak = 1
                } else {
                    if (d.minusDays(1) == cDate) {
                        tempStreak++
                    } else if (d != cDate) {
                        tempStreak = 1
                    }
                }
                cDate = d
                if (tempStreak > longestStreak) longestStreak = tempStreak
            }
            
            // Productivity Insights
            val dayCounts = allLogs.groupBy { LocalDate.parse(it.dateKey, format).dayOfWeek.name }
            val bestDay = dayCounts.maxByOrNull { it.value.sumOf { l -> l.durationMin ?: 0 } }?.key ?: "No data"
            
            val hourCounts = allLogs.mapNotNull { it.completedAt }
                .groupBy { 
                    try {
                        val h = it.substring(11, 13).toInt()
                        when (h) {
                            in 5..11 -> "Morning"
                            in 12..16 -> "Afternoon"
                            in 17..20 -> "Evening"
                            else -> "Night"
                        }
                    } catch(e: Exception) { "Unknown" }
                }
            val bestTime = hourCounts.maxByOrNull { it.value.size }?.key?.let { if (it != "Unknown") it else "No data" } ?: "No data"
            
            // Weekly Tasks (Always just show last 7 days for the Tasks tab)
            val weeklyTasksData = MutableList(7) { 0f }
            val weekStart = today.minusDays(today.dayOfWeek.value.toLong() - 1)
            for (i in 0 until 7) {
                val day = weekStart.plusDays(i.toLong())
                weeklyTasksData[i] = taskRepo.getTasksForDate(day.format(format)).count { it.done }.toFloat()
            }
            
            val catTotals = mutableMapOf<String, Int>()
            val recentSessions = allLogs.filter { it.dateKey >= startDate.format(format) && it.dateKey <= startDate.plusDays(numDays.toLong()-1).format(format) }
                .sortedByDescending { it.completedAt ?: it.dateKey }
                .take(20)
                
            allLogs.forEach { log ->
                val rawCat = log.category?.trim() ?: "Other"
                val cat = if (rawCat.isBlank()) "Other" else rawCat.lowercase().replaceFirstChar { it.uppercase() }
                catTotals[cat] = (catTotals[cat] ?: 0) + (log.durationMin ?: 0)
            }
            val totalCatDuration = catTotals.values.sum().coerceAtLeast(1)
            val catDist = catTotals.mapValues { it.value.toFloat() / totalCatDuration }
            
            val score = minOf(100, (totalFocusMin / 60) * 10 + (totalTasks * 2) - (totalDistractions * 2))
            
            // Compute Class Attendance
            val attendanceStatsList = mutableListOf<AttendanceStats>()
            val allBlocks = routineRepo.getAllBlocksOnce()
            
            // Group college blocks by label to merge classes that happen on multiple days
            val collegeBlocksByLabel = allBlocks.filter { it.category.equals("college", ignoreCase = true) }
                .groupBy { it.label.trim().lowercase() }
                
            collegeBlocksByLabel.forEach { (_, blocksForLabel) ->
                var totalScheduledForLabel = 0
                var totalAttendedForLabel = 0
                
                blocksForLabel.forEach { block ->
                    val logsForBlock = allLogs.filter { it.blockId == block.id }
                    
                    val createdAtDate = try {
                        block.createdAt?.substring(0, 10)?.let { LocalDate.parse(it) }
                    } catch (e: Exception) { null }
                    
                    val firstLogDate = logsForBlock.minByOrNull { it.dateKey }?.dateKey?.let { 
                        try { LocalDate.parse(it) } catch (e: Exception) { null } 
                    }
                    
                    val startDateAtt = createdAtDate ?: firstLogDate ?: today.minusDays(30)
                    
                    var totalScheduled = 0
                    var currDate = startDateAtt
                    while (!currDate.isAfter(today)) {
                        if (block.days.contains(currDate.dayOfWeek.value)) {
                            totalScheduled++
                        }
                        currDate = currDate.plusDays(1)
                    }
                    
                    val totalAttended = logsForBlock.count { it.status == "done" }
                    val totalSkipped = logsForBlock.count { it.status == "skipped" }
                    val totalCancelled = logsForBlock.count { it.status == "cancelled" }
                    
                    totalScheduled -= totalCancelled
                    if (totalScheduled < (totalAttended + totalSkipped)) {
                        totalScheduled = totalAttended + totalSkipped
                    }
                    
                    totalScheduledForLabel += totalScheduled
                    totalAttendedForLabel += totalAttended
                }
                
                val percentage = if (totalScheduledForLabel > 0) {
                    (totalAttendedForLabel.toFloat() / totalScheduledForLabel) * 100f
                } else {
                    100f
                }
                
                val displayLabel = blocksForLabel.first().label.ifBlank { "Untitled" }
                
                attendanceStatsList.add(
                    AttendanceStats(
                        blockId = blocksForLabel.first().id, // representative ID
                        blockLabel = displayLabel,
                        category = "college",
                        totalScheduled = totalScheduledForLabel,
                        totalAttended = totalAttendedForLabel,
                        percentage = percentage
                    )
                )
            }
            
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
                    
                    focusChartData = chartData,
                    focusChartLabels = chartLabels,
                    focusScore = if (score <= 0) 78 else score,
                    
                    currentStreak = currentStreak,
                    longestStreak = longestStreak,
                    heatmapData = heatmapDays,
                    mostProductiveDay = bestDay.lowercase().replaceFirstChar { c -> c.uppercase() },
                    mostProductiveTime = bestTime,
                    
                    recentFocusSessions = recentSessions,
                    weeklyTasksCompletedData = weeklyTasksData,
                    categoryDistribution = catDist,
                    classAttendance = attendanceStatsList
                )
            }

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
