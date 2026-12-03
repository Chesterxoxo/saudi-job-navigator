package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ApplicationEntity
import com.example.data.ApplicationRepository
import com.example.data.ApplicationStatus
import com.example.domain.JobNavigatorCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SearchConfigState(
    val selectedSourceIds: List<String> = JobNavigatorCatalog.primarySources.map { it.id },
    val selectedRoles: List<String> = listOf("Sales Specialist", "Business Development Executive"),
    val extraRoles: List<String> = emptyList(),
    val selectedCityId: String = "all"
)

class MainViewModel(
    private val repository: ApplicationRepository
) : ViewModel() {

    private val _searchConfig = MutableStateFlow(SearchConfigState())
    val searchConfig: StateFlow<SearchConfigState> = _searchConfig.asStateFlow()

    private val _doneTaskKeys = MutableStateFlow<Set<String>>(emptySet())
    val doneTaskKeys: StateFlow<Set<String>> = _doneTaskKeys.asStateFlow()

    val applications: StateFlow<List<ApplicationEntity>> = repository.applications
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun toggleSource(sourceId: String) {
        _searchConfig.update { state ->
            val next = if (sourceId in state.selectedSourceIds) {
                state.selectedSourceIds - sourceId
            } else {
                state.selectedSourceIds + sourceId
            }
            state.copy(selectedSourceIds = next)
        }
    }

    fun toggleAllSources() {
        val allIds = JobNavigatorCatalog.primarySources.map { it.id }
        _searchConfig.update { state ->
            val allSelected = state.selectedSourceIds.size == allIds.size
            state.copy(selectedSourceIds = if (allSelected) emptyList() else allIds)
        }
    }

    fun toggleRole(role: String) {
        _searchConfig.update { state ->
            val next = if (role in state.selectedRoles) {
                state.selectedRoles - role
            } else {
                state.selectedRoles + role
            }
            state.copy(selectedRoles = next)
        }
    }

    fun addCustomRole(rawRole: String) {
        val trimmed = rawRole.trim().take(60)
        if (trimmed.isEmpty()) return
        _searchConfig.update { state ->
            val updatedExtra = if (
                trimmed !in JobNavigatorCatalog.defaultRoles &&
                trimmed !in JobNavigatorCatalog.suggestedRoles &&
                trimmed !in state.extraRoles
            ) {
                state.extraRoles + trimmed
            } else {
                state.extraRoles
            }
            val updatedSelected = if (trimmed !in state.selectedRoles) {
                state.selectedRoles + trimmed
            } else {
                state.selectedRoles
            }
            state.copy(
                extraRoles = updatedExtra,
                selectedRoles = updatedSelected
            )
        }
    }

    fun selectCity(cityId: String) {
        _searchConfig.update { it.copy(selectedCityId = cityId) }
    }

    fun resetSessionDoneTasks() {
        _doneTaskKeys.value = emptySet()
    }

    fun markTaskOpened(taskKey: String, role: String, sourceName: String, url: String) {
        _doneTaskKeys.update { it + taskKey }
        viewModelScope.launch {
            repository.addIfUrlNotTracked(
                role = role,
                source = sourceName,
                url = url
            )
        }
    }

    fun addManualApplication(
        company: String,
        role: String,
        email: String,
        phone: String,
        url: String
    ) {
        if (company.trim().isEmpty()) return
        viewModelScope.launch {
            repository.addManual(
                company = company,
                role = role,
                email = email,
                phone = phone,
                url = url
            )
        }
    }

    fun updateApplicationStatus(application: ApplicationEntity, newStatus: ApplicationStatus) {
        viewModelScope.launch {
            repository.update(application.copy(status = newStatus.key))
        }
    }

    fun updateApplicationContact(application: ApplicationEntity, email: String, phone: String) {
        val cleanEmail = email.trim()
        val cleanPhone = phone.trim()
        if (cleanEmail == application.email && cleanPhone == application.phone) return
        viewModelScope.launch {
            repository.update(application.copy(email = cleanEmail, phone = cleanPhone))
        }
    }

    fun markContactedIfNeeded(application: ApplicationEntity) {
        val current = application.statusEnum
        if (current == ApplicationStatus.OPENED || current == ApplicationStatus.APPLIED) {
            updateApplicationStatus(application, ApplicationStatus.CONTACTED)
        }
    }

    fun deleteApplication(id: String) {
        viewModelScope.launch {
            repository.deleteById(id)
        }
    }

    class Factory(private val repository: ApplicationRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
                return MainViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
