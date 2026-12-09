package com.example.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JobSourcesTest {
    @Test
    fun fallbackCoverLetterDoesNotInventCandidateHistoryOrMetrics() {
        val letter = JobNavigatorCatalog.coverLetter(
            role = "Account Executive",
            company = "Example Co",
            userProfile = UserProfile(
                name = "",
                phone = "",
                email = "",
                linkedin = "",
                city = "Jeddah"
            )
        )

        assertTrue(letter.contains("Account Executive"))
        assertTrue(letter.contains("Example Co"))
        assertFalse(letter.contains("noon Food", ignoreCase = true))
        assertFalse(letter.contains("stc", ignoreCase = true))
        assertFalse(letter.contains("110–125%"))
        assertFalse(letter.contains("55+"))
        assertFalse(letter.contains("7+ years"))
        assertFalse(letter.contains("My CV is attached", ignoreCase = true))
    }

    @Test
    fun fallbackFollowUpDoesNotClaimApplicationWasSubmitted() {
        val letter = JobNavigatorCatalog.followUpLetter(
            role = "Sales Specialist",
            userProfile = UserProfile(
                name = "A User",
                phone = "",
                email = "",
                linkedin = "",
                city = "Jeddah"
            )
        )

        assertTrue(letter.contains("interest in the Sales Specialist role"))
        assertFalse(letter.contains("I applied", ignoreCase = true))
    }

    @Test
    fun profileTipsDoNotSuggestReusingUnverifiedMetrics() {
        val tip = JobNavigatorCatalog.tips[4]
        assertTrue(tip.contains("موثّقة"))
        assertFalse(tip.contains("110–125%"))
        assertFalse(tip.contains("stc"))
    }
}
