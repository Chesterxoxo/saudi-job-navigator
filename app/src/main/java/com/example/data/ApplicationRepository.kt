package com.example.data

import kotlinx.coroutines.flow.Flow
import java.util.UUID

class ApplicationRepository(private val dao: ApplicationDao) {
    val applications: Flow<List<ApplicationEntity>> = dao.getAllApplications()

    suspend fun addIfUrlNotTracked(
        role: String,
        source: String,
        url: String
    ) {
        if (url.isNotBlank() && dao.existsByUrl(url)) return
        dao.insert(
            ApplicationEntity(
                id = UUID.randomUUID().toString(),
                role = role,
                source = source,
                company = "",
                url = url,
                email = "",
                phone = "",
                status = ApplicationStatus.OPENED.key,
                createdAt = System.currentTimeMillis(),
                notes = ""
            )
        )
    }

    suspend fun addManual(
        company: String,
        role: String,
        email: String,
        phone: String,
        url: String
    ) {
        dao.insert(
            ApplicationEntity(
                id = UUID.randomUUID().toString(),
                role = role.ifBlank { "Sales Specialist" },
                source = "يدوي",
                company = company.trim().take(100),
                url = url.trim().take(200),
                email = email.trim().take(200),
                phone = phone.trim().take(200),
                status = ApplicationStatus.APPLIED.key,
                createdAt = System.currentTimeMillis(),
                notes = ""
            )
        )
    }

    suspend fun update(application: ApplicationEntity) {
        dao.update(application)
    }

    suspend fun deleteById(id: String) {
        dao.deleteById(id)
    }
}
