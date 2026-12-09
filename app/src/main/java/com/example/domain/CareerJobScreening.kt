package com.example.domain

import java.text.Normalizer
import java.util.Locale

/**
 * Deterministic first-pass screening for Saudi commercial roles.
 * This engine does not submit applications or infer missing candidate facts.
 */
data class JobCandidate(
    val title: String,
    val company: String,
    val location: String,
    val description: String = "",
    val url: String = "",
    val source: String = ""
)

enum class ScreeningDecision {
    ELIGIBLE_FOR_REVIEW,
    EXCLUDED,
    NEEDS_MANUAL_REVIEW
}

data class JobScreeningResult(
    val decision: ScreeningDecision,
    val score: Int,
    val duplicateKey: String,
    val reasons: List<String>
)

object CareerJobScreening {
    private val targetRoleTerms = listOf(
        "sales", "business development", "account manager", "key account",
        "account executive", "partnership", "commercial", "client manager",
        "relationship manager", "sales consultant", "sales representative",
        "sales development", "business development representative", "bdm", "bdr", "kam"
    )

    private val femaleOnlyTerms = listOf(
        "female only", "women only", "ladies only", "female candidates only",
        "للنساء فقط", "للسيدات فقط", "للاناث فقط", "للإناث فقط", "نساء فقط", "سيدات فقط", "مطلوب موظفات فقط"
    )

    private val saudiOnlyTerms = listOf(
        "saudi nationals only", "saudis only", "saudi national only",
        "for saudi nationals only", "سعوديين فقط", "السعوديين فقط", "للسعوديين فقط", "سعودي الجنسية فقط",
        "للمواطنين السعوديين فقط"
    )

    private val outsideSaudiTerms = listOf(
        "united arab emirates", "uae", "qatar", "kuwait", "bahrain",
        "oman", "egypt", "jordan", "united kingdom", "usa", "united states"
    )

    fun normalize(value: String): String {
        val folded = Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
        return folded.replace(Regex("[^a-z0-9\\u0600-\\u06FF]+"), " ")
            .trim()
            .replace(Regex("\\s+"), " ")
    }

    fun duplicateKey(company: String, title: String): String {
        val normalizedCompany = normalize(company)
        val normalizedTitle = normalize(title)
        return if (normalizedCompany.isBlank() || normalizedTitle.isBlank()) "" 
        else "$normalizedCompany|$normalizedTitle"
    }

    private fun containsUnnegatedRestriction(text: String, terms: List<String>): Boolean {
        val normalizedText = " $text "
        val negationsBefore = listOf(
            "not", "is not", "are not", "isn't", "aren't", "no longer",
            "not restricted to", "not limited to", "not a", "not an", "not the", "not necessarily",
            "ليس", "ليست", "غير مطلوب", "ليس شرطا", "ليست شرطا", "غير", "لا يشترط",
            "لا يقتصر", "غير مخصص", "غير مقتصر"
        ).map { normalize(it) }
        val negationsAfter = listOf(
            "is not required", "are not required", "isn't required",
            "is not a requirement", "is not mandatory", "not a requirement",
            "is not a restriction", "is not restricted", "not a restriction",
            "غير مطلوب", "ليس شرطا", "ليست شرطا"
        ).map { normalize(it) }

        return terms.any { rawTerm ->
            val term = normalize(rawTerm)
            var from = 0
            while (true) {
                val index = normalizedText.indexOf(" $term ", from)
                if (index < 0) break
                val prefix = normalizedText.substring((index - 36).coerceAtLeast(0), index).trimEnd()
                val suffixStart = index + term.length + 2
                val suffix = normalizedText.substring(
                    suffixStart, (suffixStart + 28).coerceAtMost(normalizedText.length)
                ).trimStart()
                val negatedBefore = negationsBefore.any { prefix.endsWith(it) }
                val negatedAfter = negationsAfter.any { suffix.startsWith(it) }
                if (!negatedBefore && !negatedAfter) return@any true
                from = index + term.length + 2
            }
            false
        }
    }

    fun screen(candidate: JobCandidate): JobScreeningResult {
        val title = normalize(candidate.title)
        val location = normalize(candidate.location)
        val text = normalize(listOf(candidate.title, candidate.location, candidate.description)
            .joinToString(" "))
        val reasons = mutableListOf<String>()

        if (containsUnnegatedRestriction(text, femaleOnlyTerms)) {
            reasons += "إعلان مخصص للنساء فقط"
            return JobScreeningResult(ScreeningDecision.EXCLUDED, 0,
                duplicateKey(candidate.company, candidate.title), reasons)
        }

        if (containsUnnegatedRestriction(text, saudiOnlyTerms)) {
            reasons += "الإعلان يشترط الجنسية السعودية فقط"
            return JobScreeningResult(ScreeningDecision.EXCLUDED, 0,
                duplicateKey(candidate.company, candidate.title), reasons)
        }

        val locationIsSaudi = listOf("saudi arabia", "ksa", "riyadh", "jeddah", "dammam",
            "khobar", "mecca", "makkah", "medina", "madinah", "taif", "tabuk",
            "الرياض", "جدة", "الدمام", "الخبر", "مكة", "المدينة", "الطائف", "تبوك")
            .any { normalize(it) in location }

        val paddedLocation = " $location "
        if (outsideSaudiTerms.any { " ${normalize(it)} " in paddedLocation }) {
            reasons += "الموقع خارج السعودية"
            return JobScreeningResult(ScreeningDecision.EXCLUDED, 0,
                duplicateKey(candidate.company, candidate.title), reasons)
        }

        if (!locationIsSaudi) {
            reasons += "الموقع داخل السعودية غير مؤكد"
            return JobScreeningResult(ScreeningDecision.NEEDS_MANUAL_REVIEW, 0,
                duplicateKey(candidate.company, candidate.title), reasons)
        }

        val paddedTitle = " $title "
        val matchingTerms = targetRoleTerms.filter { " ${normalize(it)} " in paddedTitle }
        if (matchingTerms.isEmpty()) {
            reasons += "المسمى لا يطابق عائلة المبيعات أو تطوير الأعمال أو إدارة الحسابات بوضوح"
            return JobScreeningResult(ScreeningDecision.NEEDS_MANUAL_REVIEW, 20,
                duplicateKey(candidate.company, candidate.title), reasons)
        }

        var score = 60
        if ("manager" in title || "director" in title || "head" in title) score += 15
        if ("enterprise" in text || "b2b" in text || "key account" in text) score += 10
        if ("saudi arabia" in location || "ksa" in location) score += 5
        reasons += "المسمى ضمن الوظائف التجارية المستهدفة"
        reasons += "الموقع داخل السعودية"
        return JobScreeningResult(ScreeningDecision.ELIGIBLE_FOR_REVIEW, score.coerceAtMost(100),
            duplicateKey(candidate.company, candidate.title), reasons)
    }
}
