package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.AiStreamState
import com.example.ai.PipelineCoachState
import com.example.data.ApplicationStatus
import com.example.data.JobApplication
import com.example.domain.ApplicationNudge
import com.example.domain.JobNavigatorCatalog
import com.example.domain.NudgeEvaluator
import com.example.domain.NudgeType
import com.example.domain.PipelineInsights
import com.example.domain.UserProfile
import com.example.ui.ExternalActions
import com.example.ui.UiState
import com.example.ui.components.PipelineInsightsCard
import com.example.ui.components.PipelineNudgesAndCoachSection
import com.google.firebase.Timestamp
import java.text.DateFormat
import java.util.Locale

@Composable
fun ApplicationsScreen(
    applicationsState: UiState<List<JobApplication>>,
    userProfile: UserProfile,
    outreachAiStates: Map<String, AiStreamState>,
    nudges: List<ApplicationNudge>,
    nudgeByAppId: Map<String, ApplicationNudge>,
    pipelineInsights: PipelineInsights,
    pipelineCoachState: PipelineCoachState,
    queuedAppIds: Set<String>,
    queueCount: Int,
    onOpenImportSheet: () -> Unit,
    onOpenBatchQueue: () -> Unit,
    onEnqueueApp: (JobApplication) -> Unit,
    onOpenListingInAppBrowser: (JobApplication) -> Unit,
    onAnalyzePipeline: () -> Unit,
    onLaunchInterviewPrepForApp: (JobApplication) -> Unit,
    onGenerateOutreach: (JobApplication, Boolean) -> Unit,
    onAddManual: (company: String, role: String, email: String, phone: String, url: String) -> Unit,
    onUpdateStatus: (JobApplication, ApplicationStatus) -> Unit,
    onUpdateContact: (JobApplication, String, String) -> Unit,
    onUpdateNotes: (JobApplication, String) -> Unit,
    onMarkContacted: (JobApplication) -> Unit,
    onDelete: (String) -> Unit,
    onStartSearching: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedFilter by remember { mutableStateOf<ApplicationStatus?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddForm by remember { mutableStateOf(false) }

    var companyInput by remember { mutableStateOf("") }
    var roleInput by remember { mutableStateOf("Sales Specialist") }
    var emailInput by remember { mutableStateOf("") }
    var phoneInput by remember { mutableStateOf("") }
    var urlInput by remember { mutableStateOf("") }

    when (applicationsState) {
        is UiState.Loading -> {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }

        is UiState.Error -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = applicationsState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        is UiState.Success -> {
            val applications = applicationsState.data
            val filtered = remember(applications, selectedFilter, searchQuery) {
                val query = searchQuery.trim().lowercase()
                applications.filter { app ->
                    val statusMatches = selectedFilter == null || app.statusEnum == selectedFilter
                    val queryMatches = query.isEmpty() ||
                        app.company.lowercase().contains(query) ||
                        app.role.lowercase().contains(query) ||
                        app.source.lowercase().contains(query) ||
                        app.notes.lowercase().contains(query)
                    statusMatches && queryMatches
                }
            }

            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Text(
                        text = stringResource(R.string.applications_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // 3 Stat Counters
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf(
                            ApplicationStatus.APPLIED,
                            ApplicationStatus.INTERVIEW,
                            ApplicationStatus.OFFER
                        ).forEach { st ->
                            val count = applications.count { it.statusEnum == st }
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = count.toString(),
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = st.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Pipeline Analytics, Streak & Funnel Card
                if (applications.isNotEmpty()) {
                    item {
                        PipelineInsightsCard(
                            insights = pipelineInsights,
                            onExportReport = {
                                val report = NudgeEvaluator.buildPipelineShareReport(
                                    userProfile = userProfile,
                                    applications = applications,
                                    insights = pipelineInsights
                                )
                                ExternalActions.shareText(
                                    context = context,
                                    subject = context.getString(R.string.export_pipeline_btn),
                                    text = report
                                )
                            }
                        )
                    }
                }

                // Follow-Up Nudges + AI Pipeline Coach
                if (applications.isNotEmpty()) {
                    item {
                        PipelineNudgesAndCoachSection(
                            nudges = nudges,
                            pipelineCoachState = pipelineCoachState,
                            onConfirmApplied = { app ->
                                onUpdateStatus(app, ApplicationStatus.APPLIED)
                            },
                            onDraftFollowUp = { app ->
                                onGenerateOutreach(app, true)
                            },
                            onLaunchInterviewPrep = onLaunchInterviewPrepForApp,
                            onAnalyzePipeline = onAnalyzePipeline
                        )
                    }
                }

                // Workflow Quick Actions: Smart Import + Guided Batch Apply Queue
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenImportSheet,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("apps_open_import_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddLink,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.import_job_title),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenBatchQueue,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("apps_open_queue_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.PlaylistAddCheck,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.batch_queue_title, queueCount),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Add Manual Job Toggle + Form
                item {
                    Column {
                        Button(
                            onClick = { showAddForm = !showAddForm },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("toggle_add_job_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiary,
                                contentColor = MaterialTheme.colorScheme.onTertiary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.add_manual_job),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        AnimatedVisibility(visible = showAddForm) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp),
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = companyInput,
                                        onValueChange = { if (it.length <= 120) companyInput = it },
                                        label = { Text("اسم الشركة *") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("manual_company_input"),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    OutlinedTextField(
                                        value = roleInput,
                                        onValueChange = { if (it.length <= 120) roleInput = it },
                                        label = { Text("المسمى الوظيفي") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    OutlinedTextField(
                                        value = emailInput,
                                        onValueChange = { if (it.length <= 200) emailInput = it },
                                        label = { Text("إيميل التوظيف") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    OutlinedTextField(
                                        value = phoneInput,
                                        onValueChange = { if (it.length <= 60) phoneInput = it },
                                        label = { Text("رقم واتساب / هاتف") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    OutlinedTextField(
                                        value = urlInput,
                                        onValueChange = { if (it.length <= 1000) urlInput = it },
                                        label = { Text("رابط الإعلان") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    Button(
                                        onClick = {
                                            if (companyInput.trim().isNotEmpty()) {
                                                onAddManual(
                                                    companyInput,
                                                    roleInput,
                                                    emailInput,
                                                    phoneInput,
                                                    urlInput
                                                )
                                                companyInput = ""
                                                emailInput = ""
                                                phoneInput = ""
                                                urlInput = ""
                                                showAddForm = false
                                            }
                                        },
                                        enabled = companyInput.trim().isNotEmpty(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("save_manual_job_button"),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(stringResource(R.string.save_btn))
                                    }
                                }
                            }
                        }
                    }
                }

                // Search bar & Status Filter Row
                if (applications.isNotEmpty()) {
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { if (it.length <= 100) searchQuery = it },
                            placeholder = { Text(stringResource(R.string.apps_search_hint)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = stringResource(R.string.cancel_btn)
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("apps_search_input")
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterPill(
                            label = "${stringResource(R.string.filter_all)} (${applications.size})",
                            selected = selectedFilter == null,
                            onClick = { selectedFilter = null }
                        )
                        ApplicationStatus.entries.forEach { st ->
                            val stCount = applications.count { it.statusEnum == st }
                            val labelWithCount = if (stCount > 0) "${st.label} ($stCount)" else st.label
                            FilterPill(
                                label = labelWithCount,
                                selected = selectedFilter == st,
                                onClick = { selectedFilter = st }
                            )
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WorkOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(40.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = stringResource(R.string.empty_apps_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.empty_apps_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = onStartSearching,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.start_searching_btn))
                                }
                            }
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { app ->
                        ApplicationCard(
                            app = app,
                            userProfile = userProfile,
                            nudge = nudgeByAppId[app.id],
                            isInQueue = app.id in queuedAppIds,
                            aiOutreachState = outreachAiStates[app.id] ?: AiStreamState.Idle,
                            onOpenListing = { onOpenListingInAppBrowser(app) },
                            onEnqueue = { onEnqueueApp(app) },
                            onGenerateOutreach = { isFollowUp -> onGenerateOutreach(app, isFollowUp) },
                            onUpdateStatus = { newStatus -> onUpdateStatus(app, newStatus) },
                            onUpdateContact = { email, phone -> onUpdateContact(app, email, phone) },
                            onUpdateNotes = { notes -> onUpdateNotes(app, notes) },
                            onMarkContacted = { onMarkContacted(app) },
                            onDelete = { onDelete(app.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier.heightIn(min = 40.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ApplicationCard(
    app: JobApplication,
    userProfile: UserProfile,
    nudge: ApplicationNudge?,
    isInQueue: Boolean,
    aiOutreachState: AiStreamState,
    onOpenListing: () -> Unit,
    onEnqueue: () -> Unit,
    onGenerateOutreach: (Boolean) -> Unit,
    onUpdateStatus: (ApplicationStatus) -> Unit,
    onUpdateContact: (String, String) -> Unit,
    onUpdateNotes: (String) -> Unit,
    onMarkContacted: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    var contactOpen by remember(app.id) { mutableStateOf(false) }
    var statusMenuOpen by remember(app.id) { mutableStateOf(false) }
    var emailDraft by remember(app.id, app.email) { mutableStateOf(app.email) }
    var phoneDraft by remember(app.id, app.phone) { mutableStateOf(app.phone) }
    var notesDraft by remember(app.id, app.notes) { mutableStateOf(app.notes) }

    LaunchedEffect(aiOutreachState) {
        if (aiOutreachState !is AiStreamState.Idle) {
            contactOpen = true
        }
    }

    val displayTimestamp = app.updatedAt ?: app.createdAt ?: Timestamp.now()
    val formattedDate = remember(displayTimestamp) {
        DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.forLanguageTag("ar-SA"))
            .format(displayTimestamp.toDate())
    }

    val subject = "Application – ${app.role} – ${userProfile.name}"
    val aiDraftText = when (aiOutreachState) {
        is AiStreamState.Success -> aiOutreachState.text
        is AiStreamState.Streaming -> aiOutreachState.text
        else -> null
    }
    val body = aiDraftText ?: JobNavigatorCatalog.coverLetter(app.role, app.company.ifBlank { null }, userProfile)
    val follow = aiDraftText ?: JobNavigatorCatalog.followUpLetter(app.role, app.company.ifBlank { null }, userProfile)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.company.ifBlank { app.role },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = buildString {
                        if (app.company.isNotBlank()) {
                            append(app.role)
                            append(" · ")
                        }
                        append(app.source)
                        append(" · ")
                        append(formattedDate)
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (app.notes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = app.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (nudge != null) {
                        val badgeLabel = when (nudge.type) {
                            NudgeType.CONFIRM_APPLIED -> stringResource(R.string.nudge_confirm_applied)
                            NudgeType.FOLLOW_UP_DUE -> "${stringResource(R.string.nudge_followup_due)} (${nudge.daysSinceUpdate}d)"
                            NudgeType.INTERVIEW_PREP_READY -> stringResource(R.string.nudge_interview_ready)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f)
                        ) {
                            Text(
                                text = badgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onTertiary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Box {
                    Surface(
                        onClick = { statusMenuOpen = true },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondary,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.heightIn(min = 40.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = app.statusEnum.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondary
                            )
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSecondary
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = statusMenuOpen,
                        onDismissRequest = { statusMenuOpen = false }
                    ) {
                        ApplicationStatus.entries.forEach { st ->
                            DropdownMenuItem(
                                text = { Text(st.label) },
                                onClick = {
                                    onUpdateStatus(st)
                                    statusMenuOpen = false
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (app.url.isNotBlank()) {
                    Button(
                        onClick = onOpenListing,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.open_listing_btn), style = MaterialTheme.typography.labelMedium)
                    }
                }

                OutlinedButton(
                    onClick = { contactOpen = !contactOpen },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.heightIn(min = 44.dp)
                ) {
                    Text(stringResource(R.string.contact_btn), style = MaterialTheme.typography.labelMedium)
                }

                OutlinedButton(
                    onClick = onEnqueue,
                    enabled = !isInQueue,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .testTag("enqueue_app_${app.id}")
                ) {
                    if (!isInQueue) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = if (isInQueue) {
                            stringResource(R.string.batch_in_queue_label)
                        } else {
                            stringResource(R.string.batch_add_to_queue_btn)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                TextButton(
                    onClick = onDelete,
                    modifier = Modifier.heightIn(min = 44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = stringResource(R.string.delete_btn),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.delete_btn),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            AnimatedVisibility(visible = contactOpen) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = emailDraft,
                            onValueChange = {
                                if (it.length <= 200) {
                                    emailDraft = it
                                    onUpdateContact(it, phoneDraft)
                                }
                            },
                            label = { Text(stringResource(R.string.company_email_hint)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )
                        OutlinedTextField(
                            value = phoneDraft,
                            onValueChange = {
                                if (it.length <= 60) {
                                    phoneDraft = it
                                    onUpdateContact(emailDraft, it)
                                }
                            },
                            label = { Text(stringResource(R.string.company_phone_hint)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )
                        OutlinedTextField(
                            value = notesDraft,
                            onValueChange = {
                                if (it.length <= 1000) {
                                    notesDraft = it
                                    onUpdateNotes(it)
                                }
                            },
                            label = { Text(stringResource(R.string.notes_label)) },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )

                        val emailTarget = emailDraft.trim()
                        val phoneTarget = phoneDraft.trim()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutreachButton(
                                label = stringResource(R.string.gmail_apply),
                                icon = Icons.Default.Email,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onMarkContacted()
                                    ExternalActions.openUrl(
                                        context,
                                        JobNavigatorCatalog.gmailLink(emailTarget, subject, body)
                                    )
                                }
                            )
                            OutreachButton(
                                label = stringResource(R.string.gmail_followup),
                                icon = Icons.Default.Email,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onMarkContacted()
                                    ExternalActions.openUrl(
                                        context,
                                        JobNavigatorCatalog.gmailLink(emailTarget, "Follow-up – $subject", follow)
                                    )
                                }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutreachButton(
                                label = stringResource(R.string.outlook_btn),
                                icon = Icons.Default.Email,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onMarkContacted()
                                    ExternalActions.openUrl(
                                        context,
                                        JobNavigatorCatalog.outlookLink(emailTarget, subject, body)
                                    )
                                }
                            )
                            OutreachButton(
                                label = stringResource(R.string.mail_app_btn),
                                icon = Icons.Default.Email,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onMarkContacted()
                                    ExternalActions.openUrl(
                                        context,
                                        JobNavigatorCatalog.mailtoLink(emailTarget, subject, body)
                                    )
                                }
                            )
                        }

                        if (phoneTarget.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutreachButton(
                                    label = stringResource(R.string.whatsapp_btn),
                                    icon = Icons.AutoMirrored.Filled.Chat,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        onMarkContacted()
                                        ExternalActions.openUrl(
                                            context,
                                            JobNavigatorCatalog.whatsappLink(phoneTarget, follow)
                                        )
                                    }
                                )
                                OutreachButton(
                                    label = stringResource(R.string.call_btn),
                                    icon = Icons.Default.Call,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        ExternalActions.openUrl(context, "tel:$phoneTarget")
                                    }
                                )
                            }
                        }

                        OutreachButton(
                            label = stringResource(R.string.linkedin_recruiter_btn),
                            icon = Icons.Default.Search,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                ExternalActions.openUrl(
                                    context,
                                    JobNavigatorCatalog.linkedInRecruiterLink(app.company)
                                )
                            }
                        )

                        OutlinedButton(
                            onClick = {
                                onGenerateOutreach(app.statusEnum != ApplicationStatus.OPENED)
                            },
                            enabled = aiOutreachState !is AiStreamState.Loading &&
                                aiOutreachState !is AiStreamState.Streaming,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .testTag("ai_tailor_message_btn_${app.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = stringResource(R.string.ai_tailor_message_btn),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.ai_tailor_message_btn),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }

                        when (aiOutreachState) {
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
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = aiOutreachState.text,
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                            }

                            is AiStreamState.Success -> {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(
                                                text = aiOutreachState.text,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        TextButton(
                                            onClick = {
                                                ExternalActions.copyToClipboard(
                                                    context,
                                                    "AI Outreach",
                                                    aiOutreachState.text
                                                )
                                            },
                                            modifier = Modifier.heightIn(min = 44.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ContentCopy,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(stringResource(R.string.ai_copy_generated_btn))
                                        }
                                    }
                                }
                            }

                            is AiStreamState.Error -> {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = aiOutreachState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            AiStreamState.Idle -> Unit
                        }

                        Text(
                            text = stringResource(R.string.attach_cv_reminder),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OutreachButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.heightIn(min = 44.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
