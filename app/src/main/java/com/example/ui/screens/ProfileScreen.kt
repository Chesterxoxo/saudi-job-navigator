package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.AiStreamState
import com.example.ai.InterviewPrepState
import com.example.ai.JobMatchState
import com.example.data.JobApplication
import com.example.domain.JobNavigatorCatalog
import com.example.domain.RecommendationLanguage
import com.example.domain.UserProfile
import com.example.ui.ExternalActions
import com.example.ui.components.JobMatchAnalyzerCard
import com.example.ui.components.RecommendationLanguageSelector
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    userProfile: UserProfile,
    selectedRoles: List<String>,
    trackedApplications: List<JobApplication>,
    coverLetterAiState: AiStreamState,
    interviewPrepState: InterviewPrepState,
    coachAdviceState: AiStreamState,
    jobMatchState: JobMatchState,
    onGenerateSmartLetter: (role: String, company: String, tailoredInsights: String?) -> Unit,
    onGenerateInterviewPrep: (role: String, company: String) -> Unit,
    onAskCareerCoach: (question: String) -> Unit,
    onAnalyzeJobMatch: (jobDescription: String, targetRole: String?) -> Unit,
    onAddSuggestedRole: (String) -> Unit,
    onSelectLanguage: (RecommendationLanguage) -> Unit,
    onSaveProfile: (
        name: String,
        phone: String,
        email: String,
        linkedin: String,
        city: String,
        cvSummary: String,
        dailyGoalTarget: Int,
        recommendationLang: RecommendationLanguage
    ) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var roleForLetter by remember { mutableStateOf("Sales Specialist") }
    var companyForLetter by remember { mutableStateOf("") }
    var coachQuestion by remember { mutableStateOf("") }
    var jdInput by remember { mutableStateOf("") }
    var copiedKey by remember { mutableStateOf("") }
    var isEditing by remember { mutableStateOf(false) }

    var nameInput by remember(userProfile) { mutableStateOf(userProfile.name) }
    var phoneInput by remember(userProfile) { mutableStateOf(userProfile.phone) }
    var emailInput by remember(userProfile) { mutableStateOf(userProfile.email) }
    var linkedinInput by remember(userProfile) { mutableStateOf(userProfile.linkedin) }
    var cityInput by remember(userProfile) { mutableStateOf(userProfile.city) }
    var cvSummaryInput by remember(userProfile) { mutableStateOf(userProfile.cvSummary) }
    var dailyGoalInput by remember(userProfile) { mutableIntStateOf(userProfile.dailyGoalTarget) }
    var langInput by remember(userProfile) { mutableStateOf(userProfile.recommendationLang) }

    LaunchedEffect(copiedKey) {
        if (copiedKey.isNotEmpty()) {
            delay(1500)
            copiedKey = ""
        }
    }

    val profileFields = remember(userProfile) {
        listOf(
            "الاسم" to userProfile.name,
            "الجوال" to userProfile.phone,
            "الإيميل" to userProfile.email,
            "LinkedIn" to userProfile.linkedin,
            "المدينة" to userProfile.city
        )
    }

    val fallbackTemplateLetter = remember(roleForLetter, companyForLetter, userProfile) {
        JobNavigatorCatalog.coverLetter(
            role = roleForLetter.ifBlank { "Sales Specialist" },
            company = companyForLetter.trim().ifBlank { null },
            userProfile = userProfile
        )
    }

    val displayedLetter = when (coverLetterAiState) {
        is AiStreamState.Streaming -> coverLetterAiState.text
        is AiStreamState.Success -> coverLetterAiState.text
        else -> fallbackTemplateLetter
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.profile_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .testTag("sign_out_button"),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = stringResource(R.string.sign_out_btn),
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.sign_out_btn),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        // Profile fields tap-to-copy + edit mode
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.profile_copy_hint),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { isEditing = !isEditing },
                            modifier = Modifier.heightIn(min = 44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = stringResource(R.string.edit_profile_btn),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isEditing) stringResource(R.string.cancel_btn) else stringResource(R.string.edit_profile_btn),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    AnimatedVisibility(visible = isEditing) {
                        Column(
                            modifier = Modifier.padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = nameInput,
                                onValueChange = { if (it.length <= 100) nameInput = it },
                                label = { Text("الاسم") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = phoneInput,
                                onValueChange = { if (it.length <= 60) phoneInput = it },
                                label = { Text("الجوال") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = emailInput,
                                onValueChange = { if (it.length <= 200) emailInput = it },
                                label = { Text("الإيميل") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = linkedinInput,
                                onValueChange = { if (it.length <= 300) linkedinInput = it },
                                label = { Text("LinkedIn") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = cityInput,
                                onValueChange = { if (it.length <= 100) cityInput = it },
                                label = { Text("المدينة") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = cvSummaryInput,
                                onValueChange = { if (it.length <= 3000) cvSummaryInput = it },
                                label = { Text(stringResource(R.string.cv_summary_label)) },
                                placeholder = { Text(stringResource(R.string.cv_summary_hint)) },
                                minLines = 3,
                                maxLines = 6,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_cv_summary_input"),
                                shape = RoundedCornerShape(12.dp)
                            )
                            Text(
                                text = stringResource(R.string.cv_quick_chips_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "+ 7+ سنوات مبيعات B2B بالسعودية" to "7+ سنوات خبرة في مبيعات B2B بالسوق السعودي",
                                    "+ تحقيق 120% من التارجت" to "تحقيق 120% من أهداف المبيعات السنوية",
                                    "+ إدارة حسابات كبرى وتفاوض" to "إدارة الحسابات الكبرى والتفاوض وإغلاق العقود"
                                ).forEach { (chipLabel, snippet) ->
                                    Surface(
                                        onClick = {
                                            if (snippet !in cvSummaryInput) {
                                                cvSummaryInput = if (cvSummaryInput.isBlank()) {
                                                    snippet
                                                } else {
                                                    "${cvSummaryInput.trimEnd()} • $snippet"
                                                }.take(3000)
                                            }
                                        },
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                    ) {
                                        Text(
                                            text = chipLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.daily_goal_target_label),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { if (dailyGoalInput > 1) dailyGoalInput-- },
                                        modifier = Modifier.heightIn(min = 44.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Remove,
                                            contentDescription = "إنقاص الهدف"
                                        )
                                    }
                                    Text(
                                        text = dailyGoalInput.toString(),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    OutlinedButton(
                                        onClick = { if (dailyGoalInput < 25) dailyGoalInput++ },
                                        modifier = Modifier.heightIn(min = 44.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = "زيادة الهدف"
                                        )
                                    }
                                }
                            }
                            Text(
                                text = stringResource(R.string.rec_lang_label),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            RecommendationLanguageSelector(
                                selected = langInput,
                                onSelect = { langInput = it }
                            )
                            Button(
                                onClick = {
                                    onSaveProfile(
                                        nameInput,
                                        phoneInput,
                                        emailInput,
                                        linkedinInput,
                                        cityInput,
                                        cvSummaryInput,
                                        dailyGoalInput,
                                        langInput
                                    )
                                    isEditing = false
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("save_profile_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(stringResource(R.string.save_profile_btn))
                            }
                        }
                    }

                    if (!isEditing) {
                        Spacer(modifier = Modifier.height(8.dp))
                        profileFields.forEachIndexed { index, (label, value) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        ExternalActions.copyToClipboard(context, label, value)
                                        copiedKey = label
                                    }
                                    .padding(vertical = 10.dp)
                                    .testTag("copy_profile_$label"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = value,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Text(
                                    text = if (copiedKey == label) "✓" else stringResource(R.string.copy_action),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (index < profileFields.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                            }
                        }
                        if (userProfile.cvSummary.isNotBlank()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                            Column(modifier = Modifier.padding(top = 10.dp)) {
                                Text(
                                    text = stringResource(R.string.cv_summary_label),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = userProfile.cvSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        RecommendationLanguageSelector(
                            selected = userProfile.recommendationLang,
                            onSelect = onSelectLanguage
                        )
                    }
                }
            }
        }

        // Cover Letter Generator (Template + Gemini AI)
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.cover_letter_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val quickRoles = remember(selectedRoles) {
                        (selectedRoles + JobNavigatorCatalog.suggestedRoles).distinct().take(6)
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            quickRoles.forEach { role ->
                                val active = roleForLetter.equals(role, ignoreCase = true)
                                Surface(
                                    onClick = { roleForLetter = role },
                                    shape = RoundedCornerShape(50),
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(
                                        1.dp,
                                        if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                    )
                                ) {
                                    Text(
                                        text = role,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = roleForLetter,
                            onValueChange = { if (it.length <= 120) roleForLetter = it },
                            singleLine = true,
                            label = { Text("Role title") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cover_letter_role_input"),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = companyForLetter,
                        onValueChange = { if (it.length <= 120) companyForLetter = it },
                        singleLine = true,
                        label = { Text(stringResource(R.string.ai_company_optional_hint)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cover_letter_company_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    if (coverLetterAiState is AiStreamState.Error) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                        ) {
                            Text(
                                text = coverLetterAiState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            if (coverLetterAiState is AiStreamState.Loading) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(bottom = 8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Text(
                                        text = stringResource(R.string.ai_generating_label),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = displayedLetter,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onGenerateSmartLetter(roleForLetter, companyForLetter, null)
                            },
                            enabled = coverLetterAiState !is AiStreamState.Loading &&
                                coverLetterAiState !is AiStreamState.Streaming,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("ai_generate_letter_btn"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = stringResource(R.string.ai_generate_letter_btn),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.ai_generate_letter_btn),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = {
                                ExternalActions.copyToClipboard(context, "Cover Letter", displayedLetter)
                                copiedKey = "letter"
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("copy_full_letter_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = if (copiedKey == "letter") Icons.Default.Check else Icons.Default.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (copiedKey == "letter") {
                                    stringResource(R.string.copied_check)
                                } else {
                                    stringResource(R.string.copy_letter_btn)
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            val roleTitle = roleForLetter.ifBlank { "Sales Specialist" }
                            val subject = "Application – $roleTitle – ${userProfile.name}"
                            ExternalActions.openUrl(
                                context,
                                JobNavigatorCatalog.gmailLink(to = "", subject = subject, body = displayedLetter)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp)
                            .testTag("cover_letter_send_email_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.cover_letter_send_email_btn),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Job Description Match & Gap Analyzer Card
        item {
            JobMatchAnalyzerCard(
                jobDescriptionInput = jdInput,
                onJobDescriptionChange = { jdInput = it },
                trackedApplications = trackedApplications,
                jobMatchState = jobMatchState,
                onAnalyzeMatch = { jd ->
                    onAnalyzeJobMatch(jd, roleForLetter)
                },
                onAddSuggestedRole = onAddSuggestedRole,
                onUseInsightsForCoverLetter = { match ->
                    val insights = buildString {
                        append("Angle: ${match.tailoredAngle}. ")
                        if (match.matchingStrengths.isNotEmpty()) {
                            append("Strengths: ${match.matchingStrengths.joinToString(", ")}. ")
                        }
                        if (match.cvKeywords.isNotEmpty()) {
                            append("Keywords: ${match.cvKeywords.joinToString(", ")}.")
                        }
                    }
                    onGenerateSmartLetter(roleForLetter, companyForLetter, insights)
                }
            )
        }

        // Gemini Career Coach & Structured Interview Prep Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Psychology,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.ai_coach_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.ai_coach_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = { onGenerateInterviewPrep(roleForLetter, companyForLetter) },
                        enabled = interviewPrepState !is InterviewPrepState.Loading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("ai_interview_prep_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (interviewPrepState is InterviewPrepState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onTertiary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.ai_generating_label))
                        } else {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.ai_interview_prep_btn))
                        }
                    }

                    when (interviewPrepState) {
                        is InterviewPrepState.Error -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = interviewPrepState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        is InterviewPrepState.Success -> {
                            val prep = interviewPrepState.data
                            if (prep.keyTalkingPoints.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "نقاط قوة مقترحة لمقابلة ${prep.role}:",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSecondary
                                        )
                                        prep.keyTalkingPoints.forEach { point ->
                                            Text(
                                                text = "• $point",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSecondary
                                            )
                                        }
                                    }
                                }
                            }
                            prep.questions.forEachIndexed { index, q ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "${index + 1}. ${q.question}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "نصيحة: ${q.tip}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "إجابة مقترحة: ${q.sampleAnswer}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        else -> Unit
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = coachQuestion,
                            onValueChange = { if (it.length <= 400) coachQuestion = it },
                            placeholder = { Text(stringResource(R.string.ai_ask_coach_hint)) },
                            maxLines = 2,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ai_ask_coach_input"),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Button(
                            onClick = {
                                if (coachQuestion.isNotBlank()) {
                                    onAskCareerCoach(coachQuestion)
                                }
                            },
                            enabled = coachQuestion.isNotBlank() &&
                                coachAdviceState !is AiStreamState.Loading &&
                                coachAdviceState !is AiStreamState.Streaming,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .testTag("ai_ask_coach_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = stringResource(R.string.ai_ask_coach_btn),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    when (coachAdviceState) {
                        is AiStreamState.Loading -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = stringResource(R.string.ai_generating_label),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        is AiStreamState.Streaming -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = coachAdviceState.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        is AiStreamState.Success -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = coachAdviceState.text,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    TextButton(
                                        onClick = {
                                            ExternalActions.copyToClipboard(
                                                context,
                                                "Career Advice",
                                                coachAdviceState.text
                                            )
                                            copiedKey = "advice"
                                        },
                                        modifier = Modifier.heightIn(min = 44.dp)
                                    ) {
                                        Text(
                                            text = if (copiedKey == "advice") {
                                                stringResource(R.string.copied_check)
                                            } else {
                                                stringResource(R.string.ai_copy_generated_btn)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        is AiStreamState.Error -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = coachAdviceState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        AiStreamState.Idle -> Unit
                    }
                }
            }
        }

        // Suggestions Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondary
                        )
                        Text(
                            text = stringResource(R.string.suggestions_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        JobNavigatorCatalog.tips.forEach { tip ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = tip,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
