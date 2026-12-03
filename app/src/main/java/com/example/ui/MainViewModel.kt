package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiStreamState
import com.example.ai.GeminiJobCoach
import com.example.ai.InterviewPrepState
import com.example.data.ApplicationStatus
import com.example.data.FirestoreRepository
import com.example.data.JobApplication
import com.example.data.UserProfileDoc
import com.example.domain.JobNavigatorCatalog
import com.example.domain.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class SearchConfigState(
    val selectedSourceIds: List<String> = JobNavigatorCatalog.primarySources.map { it.id },
    val selectedRoles: List<String> = listOf("Sales Specialist", "Business Development Executive"),
    val extraRoles: List<String> = emptyList(),
    val selectedCityId: String = "all"
)

class MainViewModel(
    private val repository: FirestoreRepository,
    private val currentUserId: String,
    private val userDisplayName: String,
    private val userEmail: String,
    private val aiCoach: GeminiJobCoach = GeminiJobCoach()
) : ViewModel() {

    private val _searchConfig = MutableStateFlow(SearchConfigState())
    val searchConfig: StateFlow<SearchConfigState> = _searchConfig.asStateFlow()

    private val _doneTaskKeys = MutableStateFlow<Set<String>>(emptySet())
    val doneTaskKeys: StateFlow<Set<String>> = _doneTaskKeys.asStateFlow()

    private val _mutationError = MutableStateFlow<String?>(null)
    val mutationError: StateFlow<String?> = _mutationError.asStateFlow()

    private val _coverLetterAiState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val coverLetterAiState: StateFlow<AiStreamState> = _coverLetterAiState.asStateFlow()

    private val _coachAdviceState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val coachAdviceState: StateFlow<AiStreamState> = _coachAdviceState.asStateFlow()

    private val _interviewPrepState = MutableStateFlow<InterviewPrepState>(InterviewPrepState.Idle)
    val interviewPrepState: StateFlow<InterviewPrepState> = _interviewPrepState.asStateFlow()

    private val _outreachAiStates = MutableStateFlow<Map<String, AiStreamState>>(emptyMap())
    val outreachAiStates: StateFlow<Map<String, AiStreamState>> = _outreachAiStates.asStateFlow()

    private var coverLetterJob: Job? = null
    private var interviewPrepJob: Job? = null
    private var coachAdviceJob: Job? = null
    private val outreachJobs = mutableMapOf<String, Job>()

    val applicationsState: StateFlow<UiState<List<JobApplication>>> =
        repository.observeApplications(currentUserId)
            .map<List<JobApplication>, UiState<List<JobApplication>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing applications", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load applications"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val userProfile: StateFlow<UserProfile> =
        repository.observeUserProfile(currentUserId)
            .map { doc ->
                if (doc != null) {
                    UserProfile(
                        name = doc.name.ifBlank { userDisplayName.ifBlank { JobNavigatorCatalog.profile.name } },
                        phone = doc.phone,
                        email = doc.email.ifBlank { userEmail.ifBlank { JobNavigatorCatalog.profile.email } },
                        linkedin = doc.linkedin,
                        city = doc.city.ifBlank { JobNavigatorCatalog.profile.city }
                    )
                } else {
                    defaultProfile()
                }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing user profile", firestoreError ?: error)
                emit(defaultProfile())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = defaultProfile()
            )

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(
                defaultName = userDisplayName,
                defaultEmail = userEmail
            )
            repository.observeUserProfile(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Failed to sync custom roles", firestoreError ?: error)
                }
                .collect { doc: UserProfileDoc? ->
                    if (doc != null && doc.customRoles.isNotEmpty()) {
                        _searchConfig.update { state ->
                            val mergedExtra = (state.extraRoles + doc.customRoles).distinct()
                            state.copy(extraRoles = mergedExtra)
                        }
                    }
                }
        }
    }

    private fun defaultProfile(): UserProfile = JobNavigatorCatalog.profile.copy(
        name = userDisplayName.ifBlank { JobNavigatorCatalog.profile.name },
        email = userEmail.ifBlank { JobNavigatorCatalog.profile.email }
    )

    fun clearMutationError() {
        _mutationError.value = null
    }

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
        var updatedExtraRoles: List<String> = emptyList()
        _searchConfig.update { state ->
            val nextExtra = if (
                trimmed !in JobNavigatorCatalog.defaultRoles &&
                trimmed !in JobNavigatorCatalog.suggestedRoles &&
                trimmed !in state.extraRoles
            ) {
                (state.extraRoles + trimmed).take(25)
            } else {
                state.extraRoles
            }
            updatedExtraRoles = nextExtra
            val updatedSelected = if (trimmed !in state.selectedRoles) {
                state.selectedRoles + trimmed
            } else {
                state.selectedRoles
            }
            state.copy(
                extraRoles = nextExtra,
                selectedRoles = updatedSelected
            )
        }
        viewModelScope.launch {
            repository.updateCustomRoles(updatedExtraRoles)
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
            val result = repository.addIfUrlNotTracked(
                role = role,
                source = sourceName,
                url = url
            )
            result.onFailure { err ->
                _mutationError.value = err.localizedMessage ?: "تعذر حفظ البحث في السحابة"
            }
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
            val result = repository.addManualApplication(
                company = company,
                role = role,
                email = email,
                phone = phone,
                url = url
            )
            result.onFailure { err ->
                _mutationError.value = err.localizedMessage ?: "تعذر حفظ الطلب"
            }
        }
    }

    fun updateApplicationStatus(application: JobApplication, newStatus: ApplicationStatus) {
        if (application.id.isBlank()) return
        viewModelScope.launch {
            val result = repository.updateApplicationStatus(application.id, newStatus)
            result.onFailure { err ->
                _mutationError.value = err.localizedMessage ?: "تعذر تحديث الحالة"
            }
        }
    }

    fun updateApplicationContact(application: JobApplication, email: String, phone: String) {
        if (application.id.isBlank()) return
        val cleanEmail = email.trim()
        val cleanPhone = phone.trim()
        if (cleanEmail == application.email && cleanPhone == application.phone) return
        viewModelScope.launch {
            val result = repository.updateApplicationContact(application.id, cleanEmail, cleanPhone)
            result.onFailure { err ->
                _mutationError.value = err.localizedMessage ?: "تعذر تحديث بيانات التواصل"
            }
        }
    }

    fun markContactedIfNeeded(application: JobApplication) {
        val current = application.statusEnum
        if (current == ApplicationStatus.OPENED || current == ApplicationStatus.APPLIED) {
            updateApplicationStatus(application, ApplicationStatus.CONTACTED)
        }
    }

    fun deleteApplication(id: String) {
        if (id.isBlank()) return
        viewModelScope.launch {
            val result = repository.deleteApplication(id)
            result.onFailure { err ->
                _mutationError.value = err.localizedMessage ?: "تعذر حذف الطلب"
            }
        }
    }

    fun saveUserProfile(
        name: String,
        phone: String,
        email: String,
        linkedin: String,
        city: String
    ) {
        viewModelScope.launch {
            val result = repository.updateUserProfile(
                name = name,
                phone = phone,
                email = email,
                linkedin = linkedin,
                city = city
            )
            result.onFailure { err ->
                _mutationError.value = err.localizedMessage ?: "تعذر حفظ الملف الشخصي"
            }
        }
    }

    fun generateSmartCoverLetter(role: String, company: String) {
        coverLetterJob?.cancel()
        coverLetterJob = viewModelScope.launch {
            _coverLetterAiState.value = AiStreamState.Loading
            try {
                val fullText = aiCoach.streamCoverLetter(
                    role = role,
                    company = company,
                    userProfile = userProfile.value,
                    onStartAttempt = { _coverLetterAiState.value = AiStreamState.Loading },
                    onAccumulatedText = { partial ->
                        _coverLetterAiState.value = AiStreamState.Streaming(partial)
                    }
                )
                if (fullText.isNotBlank()) {
                    _coverLetterAiState.value = AiStreamState.Success(fullText)
                } else {
                    _coverLetterAiState.value = AiStreamState.Error("أعاد النموذج استجابة فارغة.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Cover letter generation timed out", e)
                _coverLetterAiState.value = AiStreamState.Error("انتهت مهلة التوليد. يرجى المحاولة مرة أخرى.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Cover letter generation failed", e)
                _coverLetterAiState.value = AiStreamState.Error(
                    e.localizedMessage ?: "تعذر توليد رسالة التقديم عبر Gemini."
                )
            }
        }
    }

    fun resetCoverLetterAi() {
        coverLetterJob?.cancel()
        _coverLetterAiState.value = AiStreamState.Idle
    }

    fun generateInterviewPrep(role: String, company: String) {
        interviewPrepJob?.cancel()
        interviewPrepJob = viewModelScope.launch {
            _interviewPrepState.value = InterviewPrepState.Loading
            try {
                val result = aiCoach.generateInterviewPrep(
                    role = role,
                    company = company,
                    userProfile = userProfile.value
                )
                _interviewPrepState.value = InterviewPrepState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Interview prep generation timed out", e)
                _interviewPrepState.value = InterviewPrepState.Error("انتهت مهلة تحضير المقابلة. يرجى المحاولة مرة أخرى.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Interview prep generation failed", e)
                _interviewPrepState.value = InterviewPrepState.Error(
                    e.localizedMessage ?: "تعذر تحضير أسئلة المقابلة."
                )
            }
        }
    }

    fun askCareerCoach(question: String) {
        val cleanQuestion = question.trim()
        if (cleanQuestion.isEmpty()) return
        coachAdviceJob?.cancel()
        coachAdviceJob = viewModelScope.launch {
            _coachAdviceState.value = AiStreamState.Loading
            try {
                val fullText = aiCoach.streamCareerAdvice(
                    question = cleanQuestion,
                    userProfile = userProfile.value,
                    onStartAttempt = { _coachAdviceState.value = AiStreamState.Loading },
                    onAccumulatedText = { partial ->
                        _coachAdviceState.value = AiStreamState.Streaming(partial)
                    }
                )
                if (fullText.isNotBlank()) {
                    _coachAdviceState.value = AiStreamState.Success(fullText)
                } else {
                    _coachAdviceState.value = AiStreamState.Error("أعاد المساعد استجابة فارغة.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Career coach request timed out", e)
                _coachAdviceState.value = AiStreamState.Error("انتهت مهلة الاستجابة. يرجى المحاولة مرة أخرى.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Career coach request failed", e)
                _coachAdviceState.value = AiStreamState.Error(
                    e.localizedMessage ?: "تعذر الحصول على رد من المساعد الذكي."
                )
            }
        }
    }

    fun generateOutreachMessage(app: JobApplication, isFollowUp: Boolean = false) {
        val appId = app.id
        if (appId.isBlank()) return
        outreachJobs[appId]?.cancel()
        outreachJobs[appId] = viewModelScope.launch {
            _outreachAiStates.update { it + (appId to AiStreamState.Loading) }
            try {
                val fullText = aiCoach.streamOutreachMessage(
                    role = app.role,
                    company = app.company,
                    source = app.source,
                    userProfile = userProfile.value,
                    isFollowUp = isFollowUp,
                    onStartAttempt = {
                        _outreachAiStates.update { it + (appId to AiStreamState.Loading) }
                    },
                    onAccumulatedText = { partial ->
                        _outreachAiStates.update { it + (appId to AiStreamState.Streaming(partial)) }
                    }
                )
                if (fullText.isNotBlank()) {
                    _outreachAiStates.update { it + (appId to AiStreamState.Success(fullText)) }
                } else {
                    _outreachAiStates.update {
                        it + (appId to AiStreamState.Error("أعاد النموذج نصًا فارغًا."))
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Outreach message generation timed out for $appId", e)
                _outreachAiStates.update {
                    it + (appId to AiStreamState.Error("انتهت مهلة التوليد. يرجى المحاولة مجددًا."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Outreach message generation failed for $appId", e)
                _outreachAiStates.update {
                    it + (appId to AiStreamState.Error(e.localizedMessage ?: "تعذر صياغة الرسالة الذكية."))
                }
            }
        }
    }

    private companion object {
        const val TAG = "MainViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
