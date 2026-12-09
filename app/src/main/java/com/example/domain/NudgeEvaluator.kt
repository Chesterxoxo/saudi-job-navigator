package com.example.domain

import com.example.data.ApplicationStatus
import com.example.data.JobApplication
import java.util.Calendar
import java.util.concurrent.TimeUnit

enum class NudgeType {
    INTERVIEW_PREP_READY,
    FOLLOW_UP_DUE,
    CONFIRM_APPLIED
}

data class ApplicationNudge(
    val application: JobApplication,
    val type: NudgeType,
    val daysSinceUpdate: Int
)

data class DailyGoalProgress(
    val completedToday: Int,
    val target: Int,
    val progressFraction: Float
)

data class PipelineInsights(
    val totalTracked: Int = 0,
    val submittedCount: Int = 0,
    val engagedCount: Int = 0,
    val responseRatePercent: Int = 0,
    val streakDays: Int = 0,
    val topSourceName: String = "",
    val topSourceCount: Int = 0,
    val statusCounts: Map<ApplicationStatus, Int> = emptyMap()
)

object NudgeEvaluator {

    fun computeDailyGoal(
        applications: List<JobApplication>,
        target: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): DailyGoalProgress {
        val safeTarget = target.coerceIn(1, 25)
        val calNow = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val currentYear = calNow.get(Calendar.YEAR)
        val currentDay = calNow.get(Calendar.DAY_OF_YEAR)

        val calItem = Calendar.getInstance()
        val todayCount = applications.count { app ->
            val ts = app.createdAt ?: app.updatedAt
            if (ts == null) {
                false
            } else {
                calItem.time = ts.toDate()
                calItem.get(Calendar.YEAR) == currentYear &&
                    calItem.get(Calendar.DAY_OF_YEAR) == currentDay
            }
        }

        val fraction = (todayCount.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
        return DailyGoalProgress(
            completedToday = todayCount,
            target = safeTarget,
            progressFraction = fraction
        )
    }

    fun computePipelineInsights(
        applications: List<JobApplication>,
        nowMillis: Long = System.currentTimeMillis()
    ): PipelineInsights {
        if (applications.isEmpty()) return PipelineInsights()

        val statusCounts = ApplicationStatus.entries.associateWith { status ->
            applications.count { it.statusEnum == status }
        }
        val engagedCount = (statusCounts[ApplicationStatus.CONTACTED] ?: 0) +
            (statusCounts[ApplicationStatus.INTERVIEW] ?: 0) +
            (statusCounts[ApplicationStatus.OFFER] ?: 0)
        val submittedCount = (statusCounts[ApplicationStatus.APPLIED] ?: 0) +
            engagedCount +
            (statusCounts[ApplicationStatus.REJECTED] ?: 0)
        val responseRate = if (submittedCount > 0) {
            ((engagedCount * 100f) / submittedCount).toInt().coerceIn(0, 100)
        } else {
            0
        }

        val topSource = applications
            .groupingBy { it.source.trim().ifBlank { "يدوي" } }
            .eachCount()
            .maxByOrNull { it.value }

        val activeDayKeys = HashSet<Pair<Int, Int>>()
        val itemCal = Calendar.getInstance()
        applications.forEach { app ->
            listOfNotNull(app.createdAt, app.updatedAt).forEach { ts ->
                itemCal.time = ts.toDate()
                activeDayKeys.add(itemCal.get(Calendar.YEAR) to itemCal.get(Calendar.DAY_OF_YEAR))
            }
        }

        val cursor = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val todayKey = cursor.get(Calendar.YEAR) to cursor.get(Calendar.DAY_OF_YEAR)
        if (todayKey !in activeDayKeys) {
            cursor.add(Calendar.DAY_OF_YEAR, -1)
        }
        var streak = 0
        while (streak < 365) {
            val key = cursor.get(Calendar.YEAR) to cursor.get(Calendar.DAY_OF_YEAR)
            if (key in activeDayKeys) {
                streak++
                cursor.add(Calendar.DAY_OF_YEAR, -1)
            } else {
                break
            }
        }

        return PipelineInsights(
            totalTracked = applications.size,
            submittedCount = submittedCount,
            engagedCount = engagedCount,
            responseRatePercent = responseRate,
            streakDays = streak,
            topSourceName = topSource?.key.orEmpty(),
            topSourceCount = topSource?.value ?: 0,
            statusCounts = statusCounts
        )
    }

    fun buildPipelineShareReport(
        userProfile: UserProfile,
        applications: List<JobApplication>,
        insights: PipelineInsights
    ): String = buildString {
        appendLine("ملخص التقديم على الوظائف — ${userProfile.name}")
        appendLine("المدينة: ${userProfile.city}")
        appendLine("إجمالي المتابعات: ${insights.totalTracked} | تم التقديم: ${insights.submittedCount} | تفاعل/مقابلات: ${insights.engagedCount} (${insights.responseRatePercent}%)")
        if (insights.streakDays > 0) {
            appendLine("سلسلة النشاط الحالية: ${insights.streakDays} يوم")
        }
        if (insights.topSourceName.isNotBlank()) {
            appendLine("أقوى مصدر: ${insights.topSourceName} (${insights.topSourceCount})")
        }
        appendLine()
        appendLine("أحدث الطلبات:")
        applications.take(10).forEachIndexed { index, app ->
            val title = listOf(app.company.ifBlank { null }, app.role)
                .filterNotNull()
                .joinToString(" - ")
            appendLine("${index + 1}. $title [${app.statusEnum.label}] (${app.source})")
        }
    }.trimEnd()

    fun evaluateApplicationNudges(
        applications: List<JobApplication>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<ApplicationNudge> {
        val nudges = mutableListOf<ApplicationNudge>()
        for (app in applications) {
            if (app.id.isBlank()) continue
            val tsMillis = (app.updatedAt ?: app.createdAt)?.toDate()?.time ?: nowMillis
            val elapsedDays = TimeUnit.MILLISECONDS
                .toDays((nowMillis - tsMillis).coerceAtLeast(0L))
                .toInt()

            when (app.statusEnum) {
                ApplicationStatus.INTERVIEW -> {
                    nudges.add(
                        ApplicationNudge(
                            application = app,
                            type = NudgeType.INTERVIEW_PREP_READY,
                            daysSinceUpdate = elapsedDays
                        )
                    )
                }

                ApplicationStatus.APPLIED -> {
                    if (elapsedDays >= FOLLOW_UP_THRESHOLD_DAYS) {
                        nudges.add(
                            ApplicationNudge(
                                application = app,
                                type = NudgeType.FOLLOW_UP_DUE,
                                daysSinceUpdate = elapsedDays
                            )
                        )
                    }
                }

                ApplicationStatus.OPENED -> {
                    nudges.add(
                        ApplicationNudge(
                            application = app,
                            type = NudgeType.CONFIRM_APPLIED,
                            daysSinceUpdate = elapsedDays
                        )
                    )
                }

                ApplicationStatus.CONTACTED,
                ApplicationStatus.OFFER,
                ApplicationStatus.REJECTED -> Unit
            }
        }
        return nudges.sortedWith(
            compareBy<ApplicationNudge> { it.type.ordinal }
                .thenByDescending { it.daysSinceUpdate }
        )
    }

    private const val FOLLOW_UP_THRESHOLD_DAYS = 8
}
