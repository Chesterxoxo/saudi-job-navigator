package com.example.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CareerJobScreeningTest {

    @Test
    fun acceptsSaudiB2bSalesRoleForReview() {
        val result = CareerJobScreening.screen(
            JobCandidate(
                title = "Enterprise B2B Sales Manager",
                company = "Example Co.",
                location = "Riyadh, Saudi Arabia",
                description = "Manage strategic accounts and partnerships"
            )
        )

        assertEquals(ScreeningDecision.ELIGIBLE_FOR_REVIEW, result.decision)
        assertTrue(result.score >= 75)
        assertTrue(result.duplicateKey.isNotBlank())
    }

    @Test
    fun excludesFemaleOnlyRoles() {
        val result = CareerJobScreening.screen(
            JobCandidate("Sales Executive", "Example Co.", "Jeddah, Saudi Arabia",
                "Female candidates only")
        )

        assertEquals(ScreeningDecision.EXCLUDED, result.decision)
    }

    @Test
    fun excludesSaudiNationalsOnlyRoles() {
        val result = CareerJobScreening.screen(
            JobCandidate("Account Manager", "Example Co.", "Riyadh",
                "Saudi nationals only")
        )

        assertEquals(ScreeningDecision.EXCLUDED, result.decision)
    }

    @Test
    fun doesNotTreatSalesforceAsSalesRole() {
        val result = CareerJobScreening.screen(
            JobCandidate("Salesforce Administrator", "Example Co.", "Riyadh, Saudi Arabia")
        )

        assertEquals(ScreeningDecision.NEEDS_MANUAL_REVIEW, result.decision)
    }

    @Test
    fun asksForReviewWhenLocationIsNotKnownToBeSaudi() {
        val result = CareerJobScreening.screen(
            JobCandidate("Sales Executive", "Example Co.", "Remote")
        )

        assertEquals(ScreeningDecision.NEEDS_MANUAL_REVIEW, result.decision)
    }

    @Test
    fun descriptionMentionOfSaudiCustomersDoesNotProveJobLocation() {
        val result = CareerJobScreening.screen(
            JobCandidate(
                title = "Sales Executive",
                company = "Example Co.",
                location = "Remote",
                description = "The role serves customers in Saudi Arabia"
            )
        )

        assertEquals(ScreeningDecision.NEEDS_MANUAL_REVIEW, result.decision)
    }

    @Test
    fun excludesArabicFemaleOnlyWording() {
        val result = CareerJobScreening.screen(
            JobCandidate("مندوبة مبيعات", "Example Co.", "جدة", "مطلوب موظفات فقط")
        )

        assertEquals(ScreeningDecision.EXCLUDED, result.decision)
    }

    @Test
    fun excludesForeignCountryWhenCityComesFirst() {
        val result = CareerJobScreening.screen(
            JobCandidate("Sales Manager", "Example Co.", "Dubai, United Arab Emirates")
        )

        assertEquals(ScreeningDecision.EXCLUDED, result.decision)
    }

    @Test
    fun doesNotExcludeNegatedFemaleOnlyMention() {
        val result = CareerJobScreening.screen(
            JobCandidate(
                "Sales Executive",
                "Example Co.",
                "Jeddah, Saudi Arabia",
                "This position is not female only."
            )
        )

        assertEquals(ScreeningDecision.ELIGIBLE_FOR_REVIEW, result.decision)
    }

    @Test
    fun doesNotExcludeNegatedSaudiNationalityMention() {
        val result = CareerJobScreening.screen(
            JobCandidate(
                "Account Manager",
                "Example Co.",
                "Riyadh, Saudi Arabia",
                "The phrase Saudi nationals only is not a requirement for this role."
            )
        )

        assertEquals(ScreeningDecision.ELIGIBLE_FOR_REVIEW, result.decision)
    }

    @Test
    fun doesNotExcludeArabicSaudiNationalityMentionNegatedAsNotRequired() {
        val result = CareerJobScreening.screen(
            JobCandidate(
                "Account Manager",
                "Example Co.",
                "Riyadh, Saudi Arabia",
                "شرط الجنسية السعودية غير مطلوب لهذا الدور"
            )
        )

        assertEquals(ScreeningDecision.ELIGIBLE_FOR_REVIEW, result.decision)
    }

    @Test
    fun doesNotExcludeFemaleOnlyPhraseWhenExplicitlyNotARestriction() {
        val result = CareerJobScreening.screen(
            JobCandidate(
                "Sales Executive",
                "Example Co.",
                "Jeddah, Saudi Arabia",
                "Female only is not a restriction for this position."
            )
        )

        assertEquals(ScreeningDecision.ELIGIBLE_FOR_REVIEW, result.decision)
    }

    @Test
    fun stillExcludesRestrictionMentionedAfterLongDescriptionPrefix() {
        val longDescription = "A".repeat(300) + " Female candidates only."

        val result = CareerJobScreening.screen(
            JobCandidate("Sales Executive", "Example Co.", "Jeddah, Saudi Arabia", longDescription)
        )

        assertEquals(ScreeningDecision.EXCLUDED, result.decision)
    }

    @Test
    fun duplicateKeyIgnoresCaseAndPunctuation() {
        val first = CareerJobScreening.duplicateKey("Example, Inc.", "Sales Manager")
        val second = CareerJobScreening.duplicateKey("EXAMPLE INC", "sales-manager")

        assertEquals(first, second)
        assertFalse(first.isBlank())
    }
}
