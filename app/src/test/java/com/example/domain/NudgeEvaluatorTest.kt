package com.example.domain

import com.example.data.ApplicationStatus
import com.example.data.JobApplication
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date
import java.util.concurrent.TimeUnit

class NudgeEvaluatorTest {

    @Test
    fun firstFollowUpReminderStartsAtEightDays() {
        val now = 1_800_000_000_000L
        val sevenDaysAgo = Timestamp(Date(now - TimeUnit.DAYS.toMillis(7)))
        val eightDaysAgo = Timestamp(Date(now - TimeUnit.DAYS.toMillis(8)))

        val sevenDayApplication = JobApplication(
            id = "seven",
            status = ApplicationStatus.APPLIED.key,
            createdAt = sevenDaysAgo,
            updatedAt = sevenDaysAgo
        )
        val eightDayApplication = JobApplication(
            id = "eight",
            status = ApplicationStatus.APPLIED.key,
            createdAt = eightDaysAgo,
            updatedAt = eightDaysAgo
        )

        assertTrue(NudgeEvaluator.evaluateApplicationNudges(listOf(sevenDayApplication), now).isEmpty())
        val due = NudgeEvaluator.evaluateApplicationNudges(listOf(eightDayApplication), now)
        assertEquals(1, due.size)
        assertEquals(NudgeType.FOLLOW_UP_DUE, due.single().type)
    }
}
