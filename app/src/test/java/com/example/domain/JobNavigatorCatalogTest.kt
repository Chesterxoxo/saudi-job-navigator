package com.example.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JobNavigatorCatalogTest {

    @Test
    fun coverLetterDoesNotAddCareerClaimsWithoutProfileEvidence() {
        val letter = JobNavigatorCatalog.coverLetter(
            role = "Business Development Manager",
            company = "Example Company",
            userProfile = UserProfile(
                name = "Ahmed",
                phone = "",
                email = "",
                linkedin = "",
                city = "Jeddah"
            )
        )

        assertFalse(letter.contains("110–125%"))
        assertFalse(letter.contains("Top 5%"))
        assertFalse(letter.contains("within nine months"))
        assertFalse(letter.contains("55+"))
        assertFalse(letter.contains("22%"))
        assertFalse(letter.contains("30%"))
        assertFalse(letter.contains("7+ years of experience in Saudi Arabia"))
    }

    @Test
    fun coverLetterIncludesOnlyClaimsSupportedByProfileSummary() {
        val letter = JobNavigatorCatalog.coverLetter(
            role = "Business Development Manager",
            company = "Example Company",
            userProfile = UserProfile(
                name = "Ahmed",
                phone = "",
                email = "",
                linkedin = "",
                city = "Jeddah",
                cvSummary = "At noon Food delivered 110–125% of target and was promoted to BDM within nine months. At stc ranked Top 5% in 2023."
            )
        )

        assertTrue(letter.contains("110–125%"))
        assertTrue(letter.contains("Top 5%"))
        assertTrue(letter.contains("within nine months"))
    }

    @Test
    fun coverLetterDoesNotInventContactDetailsWhenProfileIsEmpty() {
        val letter = JobNavigatorCatalog.coverLetter(
            role = "Sales Executive",
            userProfile = UserProfile(
                name = "",
                phone = "",
                email = "",
                linkedin = "",
                city = "Jeddah"
            )
        )

        assertFalse(letter.contains("@"))
        assertFalse(letter.contains("+966"))
        assertFalse(letter.contains("currently working in key account management"))
        assertFalse(letter.contains("My CV is attached"))
    }
}
