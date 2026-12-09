package com.example.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URI
import java.net.URL
import javax.net.ssl.HttpsURLConnection

data class ChimeraEvaluationResponse(
    val decision: String,
    val reasons: List<String>,
    val expectedSalarySar: Int?,
    val currentSalarySar: Int?,
    val submissionAuthorized: Boolean,
    val requestId: String?
)

/**
 * HTTPS-only client for the read-only career evaluation API.
 * The bearer token must be supplied by an app-managed secure secret provider; it is
 * deliberately not stored, logged, or embedded in this client. This API cannot submit.
 */
class ChimeraBackendClient(
    baseUrl: String,
    private val tokenProvider: () -> String?
) {
    private val endpointBase: String = validateBaseUrl(baseUrl)

    suspend fun evaluateJob(
        companyName: String,
        roleTitle: String,
        location: String,
        jobUrl: String?,
        jobDescription: String = "",
        expectedSalarySar: Int? = null
    ): ChimeraEvaluationResponse = withContext(Dispatchers.IO) {
        val token = tokenProvider()?.trim().orEmpty()
        require(token.length >= 32) { "CHIMERA API credentials are not configured securely." }
        require(companyName.isNotBlank() && companyName.length <= 160) { "Company name is invalid." }
        require(roleTitle.isNotBlank() && roleTitle.length <= 160) { "Role title is invalid." }
        require(location.isNotBlank() && location.length <= 200) { "Location is invalid." }
        require(jobDescription.length <= 20_000) { "Job description is too long." }
        require(jobUrl == null || jobUrl.length <= 2_048) { "Job URL is too long." }
        require(expectedSalarySar == null || expectedSalarySar in 1..1_000_000) { "Expected salary is invalid." }

        val payload = JSONObject().apply {
            put("company_name", companyName.trim())
            put("role_title", roleTitle.trim())
            put("location", location.trim())
            if (!jobUrl.isNullOrBlank()) put("job_url", jobUrl.trim())
            if (jobDescription.isNotBlank()) put("job_description", jobDescription.trim())
            if (expectedSalarySar != null) put("expected_salary", expectedSalarySar)
        }
        val body = payload.toString().toByteArray(Charsets.UTF_8)
        val result = postJson("$endpointBase/career/evaluate", token, body)
        val root = JSONObject(result)
        val reasonsArray = root.optJSONArray("reasons") ?: JSONArray()
        val reasons = (0 until reasonsArray.length()).mapNotNull { index ->
            reasonsArray.optString(index).takeIf { it.isNotBlank() }
        }
        val serverDecision = root.optString("decision", "PATH_B_REVIEW")
        ChimeraEvaluationResponse(
            decision = serverDecision.takeIf { it in setOf("PATH_A_AUTO", "PATH_B_REVIEW", "REJECT") } ?: "PATH_B_REVIEW",
            reasons = reasons,
            expectedSalarySar = root.intOrNull("expected_salary_sar"),
            currentSalarySar = null,
            submissionAuthorized = false,
            requestId = root.optString("request_id").takeIf { it.isNotBlank() }
        )
    }

    suspend fun checkHealth(): Boolean = withContext(Dispatchers.IO) {
        var connection: HttpsURLConnection? = null
        try {
            connection = (URL("$endpointBase/health").openConnection() as HttpsURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5_000
                readTimeout = 5_000
                instanceFollowRedirects = false
                setRequestProperty("Accept", "application/json")
            }
            connection.responseCode in 200..299
        } catch (_: Exception) {
            false
        } finally {
            connection?.disconnect()
        }
    }

    private fun postJson(urlText: String, token: String, body: ByteArray): String {
        var connection: HttpsURLConnection? = null
        try {
            connection = (URL(urlText).openConnection() as HttpsURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 15_000
                doOutput = true
                instanceFollowRedirects = false
                setFixedLengthStreamingMode(body.size)
                setRequestProperty("Authorization", "Bearer $token")
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
            }
            connection.outputStream.use { it.write(body) }
            val status = connection.responseCode
            if (status !in 200..299) {
                throw IOException("Career evaluation request failed (HTTP $status).")
            }
            val bytes = connection.inputStream.use { input ->
                val output = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(4_096)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > MAX_RESPONSE_BYTES) throw IOException("Career evaluation response is too large.")
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            }
            return bytes.toString(Charsets.UTF_8)
        } finally {
            connection?.disconnect()
        }
    }

    private fun JSONObject.intOrNull(key: String): Int? {
        if (isNull(key) || !has(key)) return null
        val value = opt(key)
        return (value as? Number)?.toInt()
    }

    companion object {
        private const val MAX_RESPONSE_BYTES = 64 * 1024

        private fun validateBaseUrl(baseUrl: String): String {
            val uri = try {
                URI(baseUrl.trim()).normalize()
            } catch (_: Exception) {
                throw IllegalArgumentException("CHIMERA backend URL is invalid.")
            }
            require(uri.scheme.equals("https", ignoreCase = true)) { "CHIMERA backend must use HTTPS." }
            require(!uri.host.isNullOrBlank() && uri.userInfo == null && uri.query == null && uri.fragment == null) {
                "CHIMERA backend URL is invalid."
            }
            require(uri.port == -1 || uri.port == 443) { "CHIMERA backend must use the standard HTTPS port." }
            val path = uri.rawPath.orEmpty().trimEnd('/')
            require(!path.contains("..")) { "CHIMERA backend URL path is invalid." }
            return uri.toASCIIString().trimEnd('/')
        }
    }
}
