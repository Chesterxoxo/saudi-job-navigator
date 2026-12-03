package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class ApplicationStatus(val key: String, val label: String) {
    OPENED("opened", "تم فتح البحث"),
    APPLIED("applied", "تم التقديم"),
    CONTACTED("contacted", "تم التواصل"),
    INTERVIEW("interview", "مقابلة"),
    OFFER("offer", "عرض وظيفي"),
    REJECTED("rejected", "مرفوض");

    companion object {
        fun fromKey(key: String): ApplicationStatus =
            entries.find { it.key == key } ?: OPENED
    }
}

@Entity(tableName = "applications")
data class ApplicationEntity(
    @PrimaryKey val id: String,
    val role: String,
    val source: String,
    val company: String,
    val url: String,
    val email: String,
    val phone: String,
    val status: String,
    val createdAt: Long,
    val notes: String
) {
    val statusEnum: ApplicationStatus
        get() = ApplicationStatus.fromKey(status)
}
