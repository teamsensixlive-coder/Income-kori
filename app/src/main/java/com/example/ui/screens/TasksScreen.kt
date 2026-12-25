package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.config.AppDefaults
import com.example.data.model.CatalogTask
import com.example.data.model.TaskSubmission
import com.example.data.prefs.AppLanguage
import com.example.ui.components.BrandingImage
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KoriCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.encodeUriToDataUrl
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.KoriTheme
import kotlinx.coroutines.launch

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
                        if (sub.proofUrl.startsWith("data:image/") ||
                            sub.proofUrl.startsWith("https://") ||
                            sub.proofUrl.startsWith("http://")
                        ) {
                            Spacer(Modifier.height(8.dp))
                            BrandingImage(
                                source = sub.proofUrl,
                                fallbackRes = null,
                                contentDescription = "Submitted screenshot proof",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }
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
    val isBangla = LocalAppLanguage.current == AppLanguage.BANGLA
    val hasSlotLimit = task.maxSlots > 0L
    val remainingSlots = if (hasSlotLimit) (task.maxSlots - task.completedSlots).coerceAtLeast(0L) else Long.MAX_VALUE
    val slotsFull = hasSlotLimit && remainingSlots <= 0L
    val slotProgress = if (hasSlotLimit) {
        (task.completedSlots.toFloat() / task.maxSlots.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val parsedSteps = remember(task.steps) {
        task.steps.lines().map { it.trim().removePrefix("-").removePrefix("•").trim() }.filter { it.isNotBlank() }
    }

    KoriCard(contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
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
                if (hasSlotLimit) {
                    Surface(
                        color = if (slotsFull) KoriTheme.colors.dangerContainer else KoriTheme.colors.warningContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = if (slotsFull) {
                                if (isBangla) "স্লট শেষ" else "Full"
                            } else {
                                if (isBangla) "$remainingSlots/${task.maxSlots} বাকি" else "$remainingSlots left"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (slotsFull) KoriTheme.colors.danger else KoriTheme.colors.warning,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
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
        if (hasSlotLimit) {
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { slotProgress },
                color = if (slotsFull) KoriTheme.colors.danger else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (isBangla) {
                    "সম্পন্ন হয়েছে: ${task.completedSlots} / ${task.maxSlots} জন"
                } else {
                    "Slots filled: ${task.completedSlots} / ${task.maxSlots}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (slotsFull) KoriTheme.colors.danger else KoriTheme.colors.textSecondary
            )
        }
        if (parsedSteps.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isBangla) "ধাপে ধাপে নির্দেশনা" else "Step-by-Step Guide",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    parsedSteps.forEachIndexed { idx, stepText ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = stepText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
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
            val buttonDisabled = isBusy || submission?.status == "APPROVED" || (slotsFull && submission == null)
            Button(
                onClick = onSubmitProof,
                enabled = !buttonDisabled,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("submit_proof_${task.id}")
            ) {
                Text(
                    text = when {
                        submission?.status == "APPROVED" -> strings.approved
                        slotsFull && submission == null -> if (isBangla) "স্লট শেষ" else "Slots Full"
                        else -> strings.submitProof
                    },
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
    val isBangla = LocalAppLanguage.current == AppLanguage.BANGLA
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var proofNote by remember { mutableStateOf("") }
    var uploadedDataUri by remember { mutableStateOf("") }
    var manualLink by remember { mutableStateOf("") }
    var isEncoding by remember { mutableStateOf(false) }
    var uploadError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isEncoding = true
            uploadError = null
            scope.launch {
                val result = encodeUriToDataUrl(
                    context = context.applicationContext,
                    uri = uri,
                    maxDimension = 800,
                    initialQuality = 78
                )
                isEncoding = false
                result.onSuccess { encoded ->
                    uploadedDataUri = encoded
                    manualLink = ""
                }.onFailure { err ->
                    uploadError = err.message ?: if (isBangla) {
                        "ছবি আপলোড করা যায়নি। অন্য ছবি নির্বাচন করুন।"
                    } else {
                        "Could not process this screenshot. Please pick another image."
                    }
                }
            }
        }
    }

    val urlError = uploadedDataUri.isBlank() &&
        manualLink.isNotBlank() &&
        !(manualLink.trim().startsWith("https://") || manualLink.trim().startsWith("http://"))

    val finalProofSource = uploadedDataUri.ifBlank { manualLink.trim() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.submitProof) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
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
                val dialogSteps = remember(task.steps) {
                    task.steps.lines().map { it.trim().removePrefix("-").removePrefix("•").trim() }.filter { it.isNotBlank() }
                }
                if (dialogSteps.isNotEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (isBangla) "ধাপগুলো মিলিয়ে নিন:" else "Check steps before submitting:",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            dialogSteps.forEachIndexed { idx, line ->
                                Text(
                                    text = "${idx + 1}. $line",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = proofNote,
                    onValueChange = { if (it.length <= 500) proofNote = it },
                    label = { Text(strings.proofDetailsLabel) },
                    placeholder = { Text(strings.proofDetailsHint) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                // Direct Screenshot Upload (Zero-Permission Android Photo Picker)
                Text(
                    text = if (isBangla) "স্ক্রিনশট আপলোড করুন (ঐচ্ছিক)" else "Upload Screenshot (optional)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (uploadedDataUri.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(14.dp))
                    ) {
                        BrandingImage(
                            source = uploadedDataUri,
                            fallbackRes = null,
                            contentDescription = "Selected screenshot proof",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            color = Color.Black.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                        ) {
                            IconButton(
                                onClick = { uploadedDataUri = "" },
                                modifier = Modifier.testTag("remove_proof_screenshot_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = if (isBangla) "ছবি সরান" else "Remove screenshot",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isEncoding,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("change_proof_screenshot_button")
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isBangla) "অন্য স্ক্রিনশট বেছে নিন" else "Change Screenshot")
                    }
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 76.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = !isEncoding) {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("upload_proof_screenshot_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (isEncoding) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = if (isBangla) "ছবি প্রস্তুত হচ্ছে..." else "Preparing screenshot...",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = if (isBangla) "গ্যালারি থেকে স্ক্রিনশট আপলোড করুন" else "Pick Screenshot from Gallery",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                if (!uploadError.isNullOrBlank()) {
                    Text(
                        text = uploadError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (uploadedDataUri.isBlank()) {
                    OutlinedTextField(
                        value = manualLink,
                        onValueChange = { if (it.length <= 500) manualLink = it },
                        label = {
                            Text(
                                if (isBangla) "অথবা স্ক্রিনশট লিংক দিন (ঐচ্ছিক)" else "Or paste screenshot link (optional)"
                            )
                        },
                        placeholder = { Text("https://...") },
                        isError = urlError,
                        supportingText = if (urlError) {
                            { Text(strings.screenshotLinkError) }
                        } else null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(proofNote.trim(), finalProofSource) },
                enabled = proofNote.trim().length >= 5 && !urlError && !isEncoding,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_submit_proof_button")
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
