package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.config.AppDefaults
import com.example.data.model.RewardClaim
import com.example.data.model.TaskSubmission
import com.example.data.model.UserProfile
import com.example.data.model.WithdrawalRequest
import com.example.data.prefs.AppLanguage
import com.example.ui.components.BrandingImage
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KoriCard
import com.example.ui.components.StatusBadge
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.KoriTheme

@Composable
fun AdminApprovalsTab(
    withdrawals: List<WithdrawalRequest>,
    submissions: List<TaskSubmission>,
    claims: List<RewardClaim>,
    userByUid: Map<String, UserProfile>,
    initialQueue: Int = 0,
    isBusy: Boolean,
    onReviewWithdrawal: (WithdrawalRequest, String, String) -> Unit,
    onReviewTaskSubmission: (TaskSubmission, Boolean, String) -> Unit,
    onReviewRewardClaim: (RewardClaim, Boolean) -> Unit,
    onApproveAllPendingClaims: () -> Unit,
    onPostMessage: (String) -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    val isBangla = LocalAppLanguage.current == AppLanguage.BANGLA
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    var queueIndex by remember { mutableIntStateOf(initialQueue) }
    LaunchedEffect(initialQueue) { queueIndex = initialQueue }

    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var confirmBulkClaims by remember { mutableStateOf(false) }

    val pendingWd = withdrawals.count { it.status == "PENDING" }
    val pendingSub = submissions.count { it.status == "PENDING" }
    val pendingCl = claims.count { it.status == "PENDING" }
    val subTabs = if (isBangla) {
        listOf("পেআউট ($pendingWd)", "টাস্ক ($pendingSub)", "ক্লেইম ($pendingCl)")
    } else {
        listOf("Payouts ($pendingWd)", "Tasks ($pendingSub)", "Claims ($pendingCl)")
    }

    val filterOptions = remember(queueIndex) {
        if (queueIndex == 0) listOf("ALL", "PENDING", "APPROVED", "PAID", "REJECTED")
        else listOf("ALL", "PENDING", "APPROVED", "REJECTED")
    }

    var noteTarget by remember { mutableStateOf<Triple<String, String, (String) -> Unit>?>(null) }
    var previewScreenshotUrl by remember { mutableStateOf<String?>(null) }

    val q = searchQuery.trim().lowercase()
    val filteredWithdrawals = remember(withdrawals, statusFilter, q, userByUid) {
        withdrawals.filter { wd ->
            val user = userByUid[wd.userId]
            val matchesStatus = statusFilter == "ALL" || wd.status == statusFilter
            val matchesQuery = q.isEmpty() ||
                wd.paymentNumber.lowercase().contains(q) ||
                wd.method.lowercase().contains(q) ||
                wd.userId.lowercase().contains(q) ||
                (user?.fullName?.lowercase()?.contains(q) == true)
            matchesStatus && matchesQuery
        }
    }
    val filteredSubmissions = remember(submissions, statusFilter, q, userByUid) {
        submissions.filter { sub ->
            val user = userByUid[sub.userId]
            val matchesStatus = statusFilter == "ALL" || sub.status == statusFilter
            val matchesQuery = q.isEmpty() ||
                sub.taskTitle.lowercase().contains(q) ||
                sub.proofNote.lowercase().contains(q) ||
                sub.category.lowercase().contains(q) ||
                (user?.fullName?.lowercase()?.contains(q) == true)
            matchesStatus && matchesQuery
        }
    }
    val filteredClaims = remember(claims, statusFilter, q, userByUid) {
        claims.filter { cl ->
            val user = userByUid[cl.userId]
            val matchesStatus = statusFilter == "ALL" || cl.status == statusFilter
            val matchesQuery = q.isEmpty() ||
                cl.title.lowercase().contains(q) ||
                cl.claimType.lowercase().contains(q) ||
                (user?.fullName?.lowercase()?.contains(q) == true)
            matchesStatus && matchesQuery
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                subTabs.forEachIndexed { idx, label ->
                    val selected = queueIndex == idx
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable {
                                queueIndex = idx
                                statusFilter = "ALL"
                            },
                        shape = RoundedCornerShape(9.dp),
                        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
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

        // Search & Filter Row
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search user, number, task...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filterOptions) { option ->
                    val label = option.lowercase().replaceFirstChar { it.uppercase() }
                    FilterChip(
                        selected = statusFilter == option,
                        onClick = { statusFilter = option },
                        label = { Text(label, maxLines = 1, softWrap = false) },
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

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (queueIndex) {
                0 -> {
                    if (filteredWithdrawals.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No matching payouts",
                                subtitle = "Try changing the filter or search term.",
                                icon = Icons.Rounded.AccountBalanceWallet
                            )
                        }
                    } else {
                        items(filteredWithdrawals, key = { "${it.userId}_${it.id}" }) { wd ->
                            val userName = userByUid[wd.userId]?.fullName?.takeIf { it.isNotBlank() } ?: "UID ${wd.userId.take(8)}"
                            val methodColor = when (wd.method) {
                                "bKash" -> KoriTheme.colors.bkash
                                "Nagad" -> KoriTheme.colors.nagad
                                else -> KoriTheme.colors.rocket
                            }
                            KoriCard(contentPadding = 14.dp) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(methodColor.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = wd.method.take(1),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = methodColor,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = userName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${wd.method} • ${AppDefaults.formatDateTime(wd.createdAt?.toDate()?.time)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = KoriTheme.colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    StatusBadge(status = wd.status)
                                }
                                Spacer(Modifier.height(10.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = AppDefaults.formatCurrency(wd.amount),
                                                style = MaterialTheme.typography.titleLarge,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Text(
                                                text = wd.paymentNumber,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(wd.paymentNumber))
                                                onPostMessage("Copied ${wd.paymentNumber} (${wd.method})")
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = "Copy payment number",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                                if (wd.note.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "User note: ${wd.note}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = KoriTheme.colors.textSecondary
                                    )
                                }
                                if (wd.adminNote.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Admin / TrxID: ${wd.adminNote}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = KoriTheme.colors.info,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (wd.status == "PENDING" || wd.status == "APPROVED") {
                                    Spacer(Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (wd.status == "PENDING") {
                                            OutlinedButton(
                                                onClick = {
                                                    noteTarget = Triple("Reject Payout", "Optional rejection reason:") { note ->
                                                        onReviewWithdrawal(wd, "REJECTED", note)
                                                    }
                                                },
                                                enabled = !isBusy,
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = KoriTheme.colors.danger),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                            ) { Text("Reject", maxLines = 1, softWrap = false) }
                                            Button(
                                                onClick = { onReviewWithdrawal(wd, "APPROVED", "") },
                                                enabled = !isBusy,
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                            ) { Text("Approve", maxLines = 1, softWrap = false) }
                                        }
                                        Button(
                                            onClick = {
                                                noteTarget = Triple("Mark Paid", "TrxID / payout confirmation note:") { note ->
                                                    onReviewWithdrawal(wd, "PAID", note)
                                                }
                                            },
                                            enabled = !isBusy,
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = KoriTheme.colors.success),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                        ) { Text("Mark Paid", maxLines = 1, softWrap = false) }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (filteredSubmissions.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No matching task proofs",
                                subtitle = "Try another filter or check back for new submissions.",
                                icon = Icons.Rounded.AssignmentTurnedIn
                            )
                        }
                    } else {
                        items(filteredSubmissions, key = { "${it.userId}_${it.id}" }) { sub ->
                            val userName = userByUid[sub.userId]?.fullName?.takeIf { it.isNotBlank() } ?: "UID ${sub.userId.take(8)}"
                            KoriCard(contentPadding = 14.dp) {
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
                                            text = "$userName • ${sub.category} • +${AppDefaults.formatCurrency(sub.rewardAmount)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = KoriTheme.colors.success,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    StatusBadge(status = sub.status)
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Proof: ${sub.proofNote}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (sub.adminNote.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Admin note: ${sub.adminNote}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = KoriTheme.colors.info
                                    )
                                }
                                if (sub.proofUrl.startsWith("data:image/") ||
                                    sub.proofUrl.startsWith("https://") ||
                                    sub.proofUrl.startsWith("http://")
                                ) {
                                    Spacer(Modifier.height(8.dp))
                                    BrandingImage(
                                        source = sub.proofUrl,
                                        fallbackRes = null,
                                        contentDescription = "Task proof screenshot",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(170.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { previewScreenshotUrl = sub.proofUrl }
                                    )
                                }
                                if (sub.proofUrl.startsWith("https://") || sub.proofUrl.startsWith("http://")) {
                                    TextButton(
                                        onClick = {
                                            try {
                                                uriHandler.openUri(sub.proofUrl)
                                            } catch (_: Exception) {
                                                onPostMessage("Could not open link on this device.")
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 4.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) { Text("Open Proof Link", maxLines = 1) }
                                }
                                if (sub.status == "PENDING") {
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                noteTarget = Triple("Reject Task Proof", "Reason for rejection:") { note ->
                                                    onReviewTaskSubmission(sub, false, note)
                                                }
                                            },
                                            enabled = !isBusy,
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = KoriTheme.colors.danger),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                        ) { Text("Reject", maxLines = 1, softWrap = false) }
                                        Button(
                                            onClick = { onReviewTaskSubmission(sub, true, "Approved by admin") },
                                            enabled = !isBusy,
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = KoriTheme.colors.success),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                        ) { Text("Approve & Pay", maxLines = 1, softWrap = false) }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    if (pendingCl > 1) {
                        item {
                            Button(
                                onClick = { confirmBulkClaims = true },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = KoriTheme.colors.success),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Approve All $pendingCl Pending Claims", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                    if (filteredClaims.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No matching reward claims",
                                subtitle = "Pending check-in, ad verification, and survey claims appear here.",
                                icon = Icons.Rounded.VerifiedUser
                            )
                        }
                    } else {
                        items(filteredClaims, key = { "${it.userId}_${it.id}" }) { claim ->
                            val userName = userByUid[claim.userId]?.fullName?.takeIf { it.isNotBlank() } ?: "UID ${claim.userId.take(8)}"
                            KoriCard(contentPadding = 14.dp) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = claim.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "$userName • ${claim.claimType} • +${AppDefaults.formatCurrency(claim.rewardAmount)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = KoriTheme.colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    StatusBadge(status = claim.status)
                                }
                                if (claim.status == "PENDING") {
                                    Spacer(Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { onReviewRewardClaim(claim, false) },
                                            enabled = !isBusy,
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = KoriTheme.colors.danger),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                        ) { Text("Reject", maxLines = 1, softWrap = false) }
                                        Button(
                                            onClick = { onReviewRewardClaim(claim, true) },
                                            enabled = !isBusy,
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = KoriTheme.colors.success),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                        ) { Text("Approve & Pay", maxLines = 1, softWrap = false) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmBulkClaims) {
        AlertDialog(
            onDismissRequest = { confirmBulkClaims = false },
            title = { Text("Approve all $pendingCl claims?") },
            text = { Text("Each pending claim will be marked Approved and credited to its user's wallet immediately.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmBulkClaims = false
                        onApproveAllPendingClaims()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KoriTheme.colors.success),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Approve All") }
            },
            dismissButton = {
                TextButton(onClick = { confirmBulkClaims = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Cancel")
                }
            }
        )
    }

    noteTarget?.let { (title, label, onConfirm) ->
        var note by remember { mutableStateOf("") }
        val isTaskReject = title.contains("Task", ignoreCase = true) || title.contains("টাস্ক")
        val isReject = title.contains("Reject", ignoreCase = true) || title.contains("বাতিল")
        val quickReasons = remember(isTaskReject, isReject, isBangla) {
            when {
                isReject && isTaskReject -> if (isBangla) {
                    listOf(
                        "স্ক্রিনশট অস্পষ্ট বা কাটা",
                        "ভুল প্রুফ দেওয়া হয়েছে",
                        "টাস্ক সম্পূর্ণ করা হয়নি",
                        "ডুপ্লিকেট স্ক্রিনশট"
                    )
                } else {
                    listOf(
                        "Unclear or cropped screenshot",
                        "Wrong proof submitted",
                        "Task not completed",
                        "Duplicate submission"
                    )
                }
                isReject -> if (isBangla) {
                    listOf(
                        "পেমেন্ট নম্বর সঠিক নয়",
                        "ডুপ্লিকেট রিকোয়েস্ট",
                        "ভুয়া কাজের সন্দেহ"
                    )
                } else {
                    listOf(
                        "Invalid payment number",
                        "Duplicate payout request",
                        "Suspicious activity detected"
                    )
                }
                else -> emptyList()
            }
        }
        AlertDialog(
            onDismissRequest = { noteTarget = null },
            title = { Text(title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (quickReasons.isNotEmpty()) {
                        Text(
                            text = if (isBangla) "দ্রুত কারণ নির্বাচন করুন:" else "Quick reject reasons:",
                            style = MaterialTheme.typography.labelSmall,
                            color = KoriTheme.colors.textSecondary
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(quickReasons) { preset ->
                                FilterChip(
                                    selected = note.trim() == preset,
                                    onClick = { note = preset },
                                    label = { Text(preset, maxLines = 1, softWrap = false) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = KoriTheme.colors.dangerContainer,
                                        selectedLabelColor = KoriTheme.colors.danger
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { if (it.length <= 300) note = it },
                        label = { Text(label) },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_note_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        noteTarget = null
                        onConfirm(note.trim())
                    },
                    colors = if (isReject) {
                        ButtonDefaults.buttonColors(containerColor = KoriTheme.colors.danger)
                    } else ButtonDefaults.buttonColors(),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("admin_note_confirm_button")
                ) { Text(if (isBangla) "নিশ্চিত করুন" else "Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { noteTarget = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(if (isBangla) "বাতিল" else "Cancel")
                }
            }
        )
    }

    previewScreenshotUrl?.let { imgSrc ->
        var scale by remember(imgSrc) { mutableFloatStateOf(1f) }
        var offset by remember(imgSrc) { mutableStateOf(Offset.Zero) }
        val zoomPercent = (scale * 100).toInt()

        AlertDialog(
            onDismissRequest = { previewScreenshotUrl = null },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (isBangla) "প্রুফ স্ক্রিনশট" else "Proof Screenshot")
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "$zoomPercent%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 220.dp, max = 380.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clipToBounds()
                            .pointerInput(imgSrc) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (scale > 1.2f) {
                                            scale = 1f
                                            offset = Offset.Zero
                                        } else {
                                            scale = 2.5f
                                        }
                                    }
                                )
                            }
                            .pointerInput(imgSrc) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val newScale = (scale * zoom).coerceIn(1f, 4f)
                                    scale = newScale
                                    offset = if (newScale > 1f) {
                                        Offset(
                                            x = (offset.x + pan.x).coerceIn(-600f, 600f),
                                            y = (offset.y + pan.y).coerceIn(-600f, 600f)
                                        )
                                    } else Offset.Zero
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        BrandingImage(
                            source = imgSrc,
                            fallbackRes = null,
                            contentDescription = "Full task proof screenshot preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = offset.x,
                                    translationY = offset.y
                                )
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isBangla) "জুম করতে দুই আঙুলে টানুন বা ডাবল-ট্যাপ করুন" else "Pinch or double-tap to zoom",
                            style = MaterialTheme.typography.labelSmall,
                            color = KoriTheme.colors.textSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        Row {
                            IconButton(
                                onClick = {
                                    scale = (scale - 0.5f).coerceAtLeast(1f)
                                    if (scale == 1f) offset = Offset.Zero
                                },
                                modifier = Modifier.testTag("proof_zoom_out_button")
                            ) {
                                Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out")
                            }
                            IconButton(
                                onClick = { scale = (scale + 0.5f).coerceAtMost(4f) },
                                modifier = Modifier.testTag("proof_zoom_in_button")
                            ) {
                                Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in")
                            }
                            IconButton(
                                onClick = {
                                    scale = 1f
                                    offset = Offset.Zero
                                },
                                modifier = Modifier.testTag("proof_zoom_reset_button")
                            ) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset zoom")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { previewScreenshotUrl = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(if (isBangla) "বন্ধ করুন" else "Close") }
            }
        )
    }
}
