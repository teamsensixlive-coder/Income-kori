package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.config.AppDefaults
import com.example.data.model.Announcement
import com.example.data.model.CatalogTask
import com.example.data.model.SurveyItem
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KoriCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.KoriTheme

@Composable
fun AdminManageTab(
    tasks: List<CatalogTask>,
    surveys: List<SurveyItem>,
    announcements: List<Announcement>,
    initialSection: Int = 0,
    isBusy: Boolean,
    onSaveTask: (CatalogTask) -> Unit,
    onToggleTaskActive: (String, Boolean) -> Unit,
    onDeleteTask: (String) -> Unit,
    onSaveSurvey: (SurveyItem) -> Unit,
    onToggleSurveyActive: (String, Boolean) -> Unit,
    onDeleteSurvey: (String) -> Unit,
    onSaveAnnouncement: (Announcement) -> Unit,
    onToggleAnnouncementActive: (String, Boolean) -> Unit,
    onDeleteAnnouncement: (String) -> Unit,
) {
    var sectionIndex by remember { mutableIntStateOf(initialSection) }
    LaunchedEffect(initialSection) { sectionIndex = initialSection }

    val sections = listOf(
        "Tasks (${tasks.count { it.active }})",
        "Surveys (${surveys.count { it.active }})",
        "Notices (${announcements.count { it.active }})"
    )

    var editingTask by remember { mutableStateOf<CatalogTask?>(null) }
    var editingSurvey by remember { mutableStateOf<SurveyItem?>(null) }
    var editingAnnouncement by remember { mutableStateOf<Announcement?>(null) }
    var deleteConfirm by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    sections.forEachIndexed { idx, label ->
                        val selected = sectionIndex == idx
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .clickable { sectionIndex = idx },
                            shape = RoundedCornerShape(9.dp),
                            color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 2.dp)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) MaterialTheme.colorScheme.primary else KoriTheme.colors.textSecondary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
            Button(
                onClick = {
                    when (sectionIndex) {
                        0 -> editingTask = CatalogTask(active = true, requiresManualReview = true, rewardAmount = 15.0, estimatedMinutes = 3L, category = "Social Media")
                        1 -> editingSurvey = SurveyItem(active = true, rewardAmount = 20.0, estimatedMinutes = 4L, questionsCount = 6L, provider = "Kori Research")
                        else -> editingAnnouncement = Announcement(active = true, priority = "NORMAL")
                    }
                },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("New", maxLines = 1, softWrap = false)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (sectionIndex) {
                0 -> {
                    if (tasks.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No tasks published",
                                subtitle = "Tap New above to publish a task to the user marketplace.",
                                icon = Icons.Rounded.AssignmentTurnedIn
                            )
                        }
                    } else {
                        items(tasks, key = { it.id }) { task ->
                            KoriCard(contentPadding = 14.dp) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = task.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val slotSummary = if (task.maxSlots > 0L) " • ${task.completedSlots}/${task.maxSlots} slots" else ""
                                        Text(
                                            text = "${task.category} • +${AppDefaults.formatCurrency(task.rewardAmount)} • ~${task.estimatedMinutes}m$slotSummary",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = KoriTheme.colors.success,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Switch(
                                        checked = task.active,
                                        onCheckedChange = { onToggleTaskActive(task.id, it) },
                                        enabled = !isBusy
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusBadge(status = if (task.active) "ACTIVE" else "PENDING")
                                    Row {
                                        IconButton(onClick = { editingTask = task }, enabled = !isBusy) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Edit task", tint = MaterialTheme.colorScheme.primary)
                                        }
                                        IconButton(
                                            onClick = { deleteConfirm = "Delete task \"${task.title}\"?" to { onDeleteTask(task.id) } },
                                            enabled = !isBusy
                                        ) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete task", tint = KoriTheme.colors.danger)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (surveys.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No surveys published",
                                subtitle = "Tap New above to add a survey to the Earn center.",
                                icon = Icons.Rounded.Quiz
                            )
                        }
                    } else {
                        items(surveys, key = { it.id }) { survey ->
                            KoriCard(contentPadding = 14.dp) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = survey.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${survey.provider} • +${AppDefaults.formatCurrency(survey.rewardAmount)} • ${survey.questionsCount} Qs",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = KoriTheme.colors.success,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Switch(
                                        checked = survey.active,
                                        onCheckedChange = { onToggleSurveyActive(survey.id, it) },
                                        enabled = !isBusy
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusBadge(status = if (survey.active) "ACTIVE" else "PENDING")
                                    Row {
                                        IconButton(onClick = { editingSurvey = survey }, enabled = !isBusy) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Edit survey", tint = MaterialTheme.colorScheme.primary)
                                        }
                                        IconButton(
                                            onClick = { deleteConfirm = "Delete survey \"${survey.title}\"?" to { onDeleteSurvey(survey.id) } },
                                            enabled = !isBusy
                                        ) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete survey", tint = KoriTheme.colors.danger)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    if (announcements.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No announcements",
                                subtitle = "Tap New above to broadcast an update to all users.",
                                icon = Icons.Rounded.Campaign
                            )
                        }
                    } else {
                        items(announcements, key = { it.id }) { ann ->
                            KoriCard(contentPadding = 14.dp) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = ann.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (ann.priority == "IMPORTANT") {
                                                Surface(color = KoriTheme.colors.dangerContainer, shape = RoundedCornerShape(50)) {
                                                    Text(
                                                        text = "IMPORTANT",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = KoriTheme.colors.danger,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = ann.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = KoriTheme.colors.textSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Switch(
                                        checked = ann.active,
                                        onCheckedChange = { onToggleAnnouncementActive(ann.id, it) },
                                        enabled = !isBusy
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    IconButton(onClick = { editingAnnouncement = ann }, enabled = !isBusy) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit announcement", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(
                                        onClick = { deleteConfirm = "Delete announcement \"${ann.title}\"?" to { onDeleteAnnouncement(ann.id) } },
                                        enabled = !isBusy
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete announcement", tint = KoriTheme.colors.danger)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    deleteConfirm?.let { (message, action) ->
        AlertDialog(
            onDismissRequest = { deleteConfirm = null },
            title = { Text("Confirm Delete") },
            text = { Text(message) },
            confirmButton = {
                Button(
                    onClick = {
                        deleteConfirm = null
                        action()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KoriTheme.colors.danger),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirm = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Cancel")
                }
            }
        )
    }

    editingTask?.let { initial ->
        TaskEditorDialog(
            initial = initial,
            onDismiss = { editingTask = null },
            onSave = {
                editingTask = null
                onSaveTask(it)
            }
        )
    }

    editingSurvey?.let { initial ->
        SurveyEditorDialog(
            initial = initial,
            onDismiss = { editingSurvey = null },
            onSave = {
                editingSurvey = null
                onSaveSurvey(it)
            }
        )
    }

    editingAnnouncement?.let { initial ->
        AnnouncementEditorDialog(
            initial = initial,
            onDismiss = { editingAnnouncement = null },
            onSave = {
                editingAnnouncement = null
                onSaveAnnouncement(it)
            }
        )
    }
}

@Composable
private fun TaskEditorDialog(initial: CatalogTask, onDismiss: () -> Unit, onSave: (CatalogTask) -> Unit) {
    var title by remember { mutableStateOf(initial.title) }
    var category by remember { mutableStateOf(initial.category.ifBlank { "Social Media" }) }
    var reward by remember { mutableStateOf(initial.rewardAmount.toInt().toString()) }
    var minutes by remember { mutableStateOf(initial.estimatedMinutes.toString()) }
    var maxSlots by remember { mutableStateOf(if (initial.maxSlots > 0L) initial.maxSlots.toString() else "") }
    var actionUrl by remember { mutableStateOf(initial.actionUrl) }
    var desc by remember { mutableStateOf(initial.description) }
    var req by remember { mutableStateOf(initial.requirements) }
    var steps by remember { mutableStateOf(initial.steps) }
    var manualReview by remember { mutableStateOf(initial.requiresManualReview) }
    val categories = remember { AppDefaults.TASK_CATEGORIES.filter { it != "All" } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Publish New Task" else "Edit Task") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat, maxLines = 1, softWrap = false) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = reward,
                        onValueChange = { if (it.all { c -> c.isDigit() || c == '.' }) reward = it },
                        label = { Text("Reward (৳)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minutes,
                        onValueChange = { if (it.all(Char::isDigit)) minutes = it },
                        label = { Text("Minutes") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = maxSlots,
                    onValueChange = { if (it.all(Char::isDigit) && it.length <= 6) maxSlots = it },
                    label = { Text("Max Slots (blank / 0 = Unlimited)") },
                    placeholder = { Text("e.g. 50") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = steps,
                    onValueChange = { if (it.length <= 1000) steps = it },
                    label = { Text("Step-by-Step Instructions (one per line)") },
                    placeholder = { Text("Open the link\nFollow / complete the action\nTake a clear screenshot") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = req, onValueChange = { req = it }, label = { Text("Proof Requirements") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = actionUrl, onValueChange = { actionUrl = it }, label = { Text("Action URL (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Manual Review Required", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = manualReview, onCheckedChange = { manualReview = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            title = title.trim(),
                            category = category,
                            rewardAmount = reward.toDoubleOrNull() ?: 10.0,
                            estimatedMinutes = (minutes.toLongOrNull() ?: 3L).coerceIn(1L, 120L),
                            maxSlots = (maxSlots.toLongOrNull() ?: 0L).coerceIn(0L, 100_000L),
                            actionUrl = actionUrl.trim(),
                            description = desc.trim().ifBlank { title.trim() },
                            steps = steps.trim(),
                            requirements = req.trim().ifBlank { "Submit confirmation note." },
                            requiresManualReview = manualReview
                        )
                    )
                },
                enabled = title.trim().length >= 3,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text(if (initial.id.isBlank()) "Publish" else "Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        }
    )
}

@Composable
private fun SurveyEditorDialog(initial: SurveyItem, onDismiss: () -> Unit, onSave: (SurveyItem) -> Unit) {
    var title by remember { mutableStateOf(initial.title) }
    var provider by remember { mutableStateOf(initial.provider) }
    var reward by remember { mutableStateOf(initial.rewardAmount.toInt().toString()) }
    var minutes by remember { mutableStateOf(initial.estimatedMinutes.toString()) }
    var questions by remember { mutableStateOf(initial.questionsCount.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Publish New Survey" else "Edit Survey") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = provider, onValueChange = { provider = it }, label = { Text("Provider") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = reward,
                    onValueChange = { if (it.all { c -> c.isDigit() || c == '.' }) reward = it },
                    label = { Text("Reward (৳)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = minutes,
                        onValueChange = { if (it.all(Char::isDigit)) minutes = it },
                        label = { Text("Minutes") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = questions,
                        onValueChange = { if (it.all(Char::isDigit)) questions = it },
                        label = { Text("Questions") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            title = title.trim(),
                            provider = provider.trim().ifBlank { "Income Kori" },
                            rewardAmount = reward.toDoubleOrNull() ?: 15.0,
                            estimatedMinutes = (minutes.toLongOrNull() ?: 4L).coerceIn(1L, 60L),
                            questionsCount = (questions.toLongOrNull() ?: 6L).coerceIn(1L, 100L)
                        )
                    )
                },
                enabled = title.trim().length >= 3,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text(if (initial.id.isBlank()) "Publish" else "Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        }
    )
}

@Composable
private fun AnnouncementEditorDialog(initial: Announcement, onDismiss: () -> Unit, onSave: (Announcement) -> Unit) {
    var title by remember { mutableStateOf(initial.title) }
    var message by remember { mutableStateOf(initial.message) }
    var important by remember { mutableStateOf(initial.priority == "IMPORTANT") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "New Announcement" else "Edit Announcement") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Message") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Mark as Important", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = important, onCheckedChange = { important = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            title = title.trim(),
                            message = message.trim(),
                            priority = if (important) "IMPORTANT" else "NORMAL"
                        )
                    )
                },
                enabled = title.trim().length >= 2 && message.trim().length >= 4,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text(if (initial.id.isBlank()) "Publish" else "Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        }
    )
}
