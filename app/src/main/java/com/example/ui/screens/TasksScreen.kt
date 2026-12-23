package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.config.AppDefaults
import com.example.data.model.CatalogTask
import com.example.data.model.TaskSubmission
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KoriCard
import com.example.ui.components.StatusBadge
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.KoriTheme

@Composable
fun TasksScreen(
    tasks: List<CatalogTask>,
    submissions: List<TaskSubmission>,
    selectedCategory: String,
    isBusy: Boolean,
    isGuestMode: Boolean = false,
    onRequestLogin: () -> Unit = {},
    onSelectCategory: (String) -> Unit,
    onSubmitProof: (task: CatalogTask, proofNote: String, proofUrl: String) -> Unit,
    onPostMessage: (String, Boolean) -> Unit,
) {
    val strings = LocalAppStrings.current
    val uriHandler = LocalUriHandler.current
    var showSubmissionsOnly by remember { mutableStateOf(false) }
    var activeTaskForProof by remember { mutableStateOf<CatalogTask?>(null) }

    val filteredTasks = remember(tasks, selectedCategory) {
        if (selectedCategory == "All") tasks
        else tasks.filter { it.category.equals(selectedCategory, ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = strings.tasksTitle,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = strings.tasksSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = KoriTheme.colors.textSecondary
                )
            }
        }

        // Toggle Available vs My Submissions
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    SegmentTab(
                        label = strings.availableTabFormat.format(tasks.size),
                        selected = !showSubmissionsOnly,
                        onClick = { showSubmissionsOnly = false },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tasks_available_tab")
                    )
                    SegmentTab(
                        label = strings.submittedTabFormat.format(submissions.size),
                        selected = showSubmissionsOnly,
                        onClick = { showSubmissionsOnly = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tasks_submissions_tab")
                    )
                }
            }
        }

        if (!showSubmissionsOnly) {
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(AppDefaults.TASK_CATEGORIES) { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { onSelectCategory(category) },
                            label = { Text(category) },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            if (filteredTasks.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = strings.noTasksTitle,
                        subtitle = strings.noTasksSubtitle,
                        icon = Icons.Rounded.AssignmentTurnedIn
                    )
                }
            } else {
                items(filteredTasks, key = { it.id }) { task ->
                    val latestSubmission = submissions.firstOrNull { it.taskId == task.id }
                    TaskItemCard(
                        task = task,
                        submission = latestSubmission,
                        isBusy = isBusy,
                        onStartTask = {
                            if (task.actionUrl.startsWith("https://") || task.actionUrl.startsWith("http://")) {
                                try {
                                    uriHandler.openUri(task.actionUrl)
                                } catch (_: Exception) {
                                    onPostMessage("Could not open task link on this device.", true)
                                }
                            } else {
                                onPostMessage(strings.requirements, false)
                            }
                        },
                        onSubmitProof = {
                            if (isGuestMode) onRequestLogin() else activeTaskForProof = task
                        }
                    )
                }
            }
        } else {
            if (submissions.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = strings.noSubmissionsTitle,
                        subtitle = strings.noSubmissionsSubtitle,
                        icon = Icons.Rounded.UploadFile
                    )
                }
            } else {
                items(submissions, key = { it.id }) { sub ->
                    KoriCard(contentPadding = 16.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sub.taskTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${sub.category} • ${AppDefaults.formatDateTime(sub.createdAt?.toDate()?.time)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KoriTheme.colors.textSecondary
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            StatusBadge(status = sub.status)
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "${strings.proofLabelPrefix} ${sub.proofNote}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (sub.adminNote.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "${strings.adminNotePrefix} ${sub.adminNote}",
                                style = MaterialTheme.typography.bodySmall,
                                color = KoriTheme.colors.info
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "${strings.rewardLabelPrefix} ${AppDefaults.formatCurrency(sub.rewardAmount)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = KoriTheme.colors.success,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    activeTaskForProof?.let { task ->
        TaskProofDialog(
            task = task,
            onDismiss = { activeTaskForProof = null },
            onSubmit = { note, url ->
                activeTaskForProof = null
                onSubmitProof(task, note, url)
            }
        )
    }
}

@Composable
private fun SegmentTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        color = if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(10.dp),
        tonalElevation = if (selected) 1.dp else 0.dp
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.primary else KoriTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TaskItemCard(
    task: CatalogTask,
    submission: TaskSubmission?,
    isBusy: Boolean,
    onStartTask: () -> Unit,
    onSubmitProof: () -> Unit,
) {
    val strings = LocalAppStrings.current
    KoriCard(contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = task.category,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Surface(
                color = KoriTheme.colors.successContainer,
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = "+${AppDefaults.formatCurrency(task.rewardAmount)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = KoriTheme.colors.success,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = task.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = task.description,
            style = MaterialTheme.typography.bodyMedium,
            color = KoriTheme.colors.textSecondary
        )
        Spacer(Modifier.height(10.dp))
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = strings.requirements,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = task.requirements,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = KoriTheme.colors.textTertiary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "~${task.estimatedMinutes} ${strings.minutesShort} • ${if (task.requiresManualReview) strings.manualReview else strings.autoCheck}",
                    style = MaterialTheme.typography.bodySmall,
                    color = KoriTheme.colors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (submission != null) {
                Spacer(Modifier.width(8.dp))
                StatusBadge(status = submission.status)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onStartTask,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = strings.start,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Button(
                onClick = onSubmitProof,
                enabled = !isBusy && submission?.status != "APPROVED",
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("submit_proof_${task.id}")
            ) {
                Text(
                    text = if (submission?.status == "APPROVED") strings.approved else strings.submitProof,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TaskProofDialog(
    task: CatalogTask,
    onDismiss: () -> Unit,
    onSubmit: (proofNote: String, proofUrl: String) -> Unit,
) {
    val strings = LocalAppStrings.current
    var proofNote by remember { mutableStateOf("") }
    var proofUrl by remember { mutableStateOf("") }
    val urlError = proofUrl.isNotBlank() &&
        !(proofUrl.trim().startsWith("https://") || proofUrl.trim().startsWith("http://"))

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.submitProof) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${task.title} (+${AppDefaults.formatCurrency(task.rewardAmount)})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = task.requirements,
                    style = MaterialTheme.typography.bodySmall,
                    color = KoriTheme.colors.textSecondary
                )
                OutlinedTextField(
                    value = proofNote,
                    onValueChange = { if (it.length <= 500) proofNote = it },
                    label = { Text(strings.proofDetailsLabel) },
                    placeholder = { Text(strings.proofDetailsHint) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = proofUrl,
                    onValueChange = { if (it.length <= 500) proofUrl = it },
                    label = { Text(strings.screenshotLinkLabel) },
                    placeholder = { Text("https://...") },
                    isError = urlError,
                    supportingText = if (urlError) {
                        { Text(strings.screenshotLinkError) }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(proofNote.trim(), proofUrl.trim()) },
                enabled = proofNote.trim().length >= 5 && !urlError,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(strings.submit)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(strings.cancel)
            }
        }
    )
}
