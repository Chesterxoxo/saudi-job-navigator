package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ApplicationStatus(val key: String, val label: String) {
    OPENED("opened", "تم فتح البحث"),
    APPLIED("applied", "تم التقديم"),
    CONTACTED("contacted", "تم التواصل"),
    INTERVIEW("interview", "مقابلة"),
    OFFER("offer", "عرض وظيفي"),
    REJECTED("rejected", "مرفوض");

    companion object {
        fun fromKey(key: String): ApplicationStatus =
            entries.firstOrNull { it.key == key } ?: OPENED
    }
}

@Keep
@IgnoreExtraProperties
data class JobApplication(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "",
    val source: String = "",
    val company: String = "",
    val url: String = "",
    val email: String = "",
    val phone: String = "",
    val status: String = ApplicationStatus.OPENED.key,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: ApplicationStatus
        get() = ApplicationStatus.fromKey(status)
}

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val linkedin: String = "",
    val city: String = "Jeddah",
    val customRoles: List<String> = emptyList(),
    val cvSummary: String = "",
    val dailyGoalTarget: Int = 5,
    val recommendationLang: String = "bilingual",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
