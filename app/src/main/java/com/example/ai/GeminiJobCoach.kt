package com.example.ai

import android.util.Log
import com.example.domain.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiJobCoach"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data object Loading : AiStreamState
    data class Streaming(val text: String) : AiStreamState
    data class Success(val text: String) : AiStreamState
    data class Error(val message: String) : AiStreamState
}

data class InterviewQuestion(
    val question: String,
    val tip: String,
    val sampleAnswer: String
)

data class InterviewPrepResult(
    val role: String,
    val questions: List<InterviewQuestion>,
    val keyTalkingPoints: List<String>
)

sealed interface InterviewPrepState {
    data object Idle : InterviewPrepState
    data object Loading : InterviewPrepState
    data class Success(val data: InterviewPrepResult) : InterviewPrepState
    data class Error(val message: String) : InterviewPrepState
}

class GeminiJobCoach {

    private val systemInstruction = content {
        text(
            "You are a career coach specializing in the Saudi Arabia job market (Vision 2030, Riyadh, Jeddah, Dammam, NEOM). " +
                "Be concise, practical, respectful, and tailored to the user's profile. Never invent false credentials or degrees."
        )
    }

    private val interviewPrepSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string(description = "Likely interview question in Arabic or English"),
                        "tip" to Schema.string(description = "Concise Arabic guidance on what the Saudi hiring manager looks for"),
                        "sampleAnswer" to Schema.string(description = "Strong, realistic sample answer tailored to the candidate")
                    )
                ),
                description = "4 to 5 targeted interview questions"
            ),
            "keyTalkingPoints" to Schema.array(
                items = Schema.string(),
                description = "3 to 4 concise Arabic key strengths to emphasize in Saudi interviews"
            )
        )
    )

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun createPrepModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = interviewPrepSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryTextModel by lazy {
        createTextModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackTextModel by lazy {
        createTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private val primaryPrepModel by lazy {
        createPrepModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackPrepModel by lazy {
        createPrepModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamCoverLetter(
        role: String,
        company: String?,
        userProfile: UserProfile,
        onStartAttempt: () -> Unit,
        onAccumulatedText: (String) -> Unit
    ): String {
        val cleanRole = role.trim().ifBlank { "Sales Specialist" }
        val cleanCompany = company?.trim().orEmpty()
        val prompt = buildString {
            appendLine("Write a concise, high-impact English cover letter (under 180 words) for a job application in Saudi Arabia.")
            appendLine("Candidate Name: ${userProfile.name}")
            appendLine("Candidate City: ${userProfile.city}")
            if (userProfile.phone.isNotBlank()) appendLine("Phone: ${userProfile.phone}")
            if (userProfile.email.isNotBlank()) appendLine("Email: ${userProfile.email}")
            if (userProfile.linkedin.isNotBlank()) appendLine("LinkedIn: ${userProfile.linkedin}")
            appendLine("Target Role: $cleanRole")
            if (cleanCompany.isNotBlank()) {
                appendLine("Target Company: $cleanCompany")
            }
            appendLine("Keep it crisp, ready to paste into an application portal or email, and include the signature block at the end.")
        }

        return streamTextWithFallback(prompt, onStartAttempt, onAccumulatedText)
    }

    suspend fun streamOutreachMessage(
        role: String,
        company: String?,
        source: String,
        userProfile: UserProfile,
        isFollowUp: Boolean,
        onStartAttempt: () -> Unit,
        onAccumulatedText: (String) -> Unit
    ): String {
        val cleanRole = role.trim().ifBlank { "Sales Specialist" }
        val cleanCompany = company?.trim().orEmpty()
        val prompt = buildString {
            appendLine(
                if (isFollowUp) {
                    "Write a polite, concise follow-up email/WhatsApp message (under 110 words) in English to check on a submitted job application."
                } else {
                    "Write a direct, persuasive outreach email body (under 130 words) in English to send to a hiring manager in Saudi Arabia."
                }
            )
            appendLine("Candidate Name: ${userProfile.name} (${userProfile.city})")
            if (userProfile.phone.isNotBlank()) appendLine("Phone: ${userProfile.phone}")
            if (userProfile.email.isNotBlank()) appendLine("Email: ${userProfile.email}")
            appendLine("Role: $cleanRole")
            if (cleanCompany.isNotBlank()) appendLine("Company: $cleanCompany")
            appendLine("Discovered via: $source")
            appendLine("Do not add placeholders like [Your Experience]; frame it professionally and concisely.")
        }

        return streamTextWithFallback(prompt, onStartAttempt, onAccumulatedText)
    }

    suspend fun streamCareerAdvice(
        question: String,
        userProfile: UserProfile,
        onStartAttempt: () -> Unit,
        onAccumulatedText: (String) -> Unit
    ): String {
        val prompt = buildString {
            appendLine("Answer the candidate's job-search question in clear Arabic (matching the language of the question if written in English).")
            appendLine("Candidate context: Name ${userProfile.name}, based in ${userProfile.city}, applying across Saudi portals.")
            appendLine("Question: ${question.trim()}")
            appendLine("Provide practical, numbered bullet steps tailored to Saudi hiring practices.")
        }

        return streamTextWithFallback(prompt, onStartAttempt, onAccumulatedText)
    }

    suspend fun generateInterviewPrep(
        role: String,
        company: String?,
        userProfile: UserProfile
    ): InterviewPrepResult {
        val cleanRole = role.trim().ifBlank { "Sales Specialist" }
        val cleanCompany = company?.trim().orEmpty()
        val prompt = buildString {
            appendLine("Generate practical interview preparation in Arabic (with key industry English terms where helpful) for a candidate in Saudi Arabia.")
            appendLine("Candidate: ${userProfile.name} based in ${userProfile.city}")
            appendLine("Target Role: $cleanRole")
            if (cleanCompany.isNotBlank()) {
                appendLine("Target Company: $cleanCompany")
            }
            appendLine("Include 4 realistic interview questions, actionable tips, strong sample answers, and 3 key talking points.")
        }

        val jsonString = runWithFallback(
            primary = primaryPrepModel,
            fallback = fallbackPrepModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("أعاد النموذج استجابة فارغة.")
        }

        val root = JSONObject(jsonString)
        val questionsArray = root.getJSONArray("questions")
        val questions = (0 until questionsArray.length()).map { idx ->
            val item = questionsArray.getJSONObject(idx)
            InterviewQuestion(
                question = item.getString("question"),
                tip = item.getString("tip"),
                sampleAnswer = item.getString("sampleAnswer")
            )
        }
        val pointsArray = root.getJSONArray("keyTalkingPoints")
        val points = (0 until pointsArray.length()).map { idx ->
            pointsArray.getString(idx)
        }
        return InterviewPrepResult(
            role = cleanRole,
            questions = questions,
            keyTalkingPoints = points
        )
    }

    private suspend fun streamTextWithFallback(
        prompt: String,
        onStartAttempt: () -> Unit,
        onAccumulatedText: (String) -> Unit
    ): String = runWithFallback(
        primary = primaryTextModel,
        fallback = fallbackTextModel
    ) { model ->
        onStartAttempt()
        val accumulated = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                accumulated.append(delta)
                onAccumulatedText(accumulated.toString())
            }
        }
        accumulated.toString()
    }
}
