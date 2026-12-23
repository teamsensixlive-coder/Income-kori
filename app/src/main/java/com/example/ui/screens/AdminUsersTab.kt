package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerifiedUser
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.config.AppDefaults
import com.example.data.model.UserProfile
import com.example.data.model.WalletSummary
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KoriCard
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.StatusBadge
import com.example.ui.theme.KoriTheme

@Composable
fun AdminUsersTab(
    users: List<UserProfile>,
    walletByUid: Map<String, WalletSummary>,
    isBusy: Boolean,
    onUpdateUserStatus: (userId: String, verificationStatus: String, accountStatus: String) -> Unit,
    onAdjustUserWallet: (userId: String, deltaAmount: Double, reason: String) -> Unit,
    onSendUserNotification: (userId: String, title: String, body: String) -> Unit,
    onPostMessage: (String) -> Unit,
) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("ALL") }
    var sortBy by remember { mutableStateOf("NEWEST") }

    var adjustTarget by remember { mutableStateOf<UserProfile?>(null) }
    var notifyTarget by remember { mutableStateOf<UserProfile?>(null) }
    var banConfirmTarget by remember { mutableStateOf<UserProfile?>(null) }

    val filters = listOf("ALL", "VERIFIED", "UNVERIFIED", "BANNED")
    val sorts = listOf("NEWEST" to "Newest", "BALANCE" to "Top Balance", "EARNED" to "Top Earned")

    val filtered = remember(users, walletByUid, query, filter, sortBy) {
        val q = query.trim().lowercase()
        val matching = users.filter { user ->
            val matchesQuery = q.isEmpty() ||
                user.fullName.lowercase().contains(q) ||
                user.email.lowercase().contains(q) ||
                user.phone.lowercase().contains(q) ||
                user.referralCode.lowercase().contains(q)
            val matchesFilter = when (filter) {
                "VERIFIED" -> user.verificationStatus == "VERIFIED"
                "UNVERIFIED" -> user.verificationStatus != "VERIFIED"
                "BANNED" -> user.accountStatus == "BANNED"
                else -> true
            }
            matchesQuery && matchesFilter
        }
        when (sortBy) {
            "BALANCE" -> matching.sortedByDescending { walletByUid[it.userId.ifBlank { it.id }]?.availableBalance ?: 0.0 }
            "EARNED" -> matching.sortedByDescending { walletByUid[it.userId.ifBlank { it.id }]?.totalEarned ?: 0.0 }
            else -> matching.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search name, email, phone, code...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filters) { opt ->
                    val label = opt.lowercase().replaceFirstChar { it.uppercase() }
                    FilterChip(
                        selected = filter == opt,
                        onClick = { filter = opt },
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
            Spacer(Modifier.height(4.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(sorts) { (key, label) ->
                    FilterChip(
                        selected = sortBy == key,
                        onClick = { sortBy = key },
                        label = { Text("Sort: $label", maxLines = 1, softWrap = false) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No matching users",
                    subtitle = "Try clearing your search or switching the status filter.",
                    icon = Icons.Rounded.Group
                )
            }
        } else {
            items(filtered, key = { it.userId.ifBlank { it.id } }) { user ->
                val uid = user.userId.ifBlank { user.id }
                val userWallet = walletByUid[uid]
                KoriCard(contentPadding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ProfileAvatar(photoUrl = user.photoUrl, displayName = user.fullName, size = 44.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = user.fullName.ifBlank { "Member" },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (user.verificationStatus == "VERIFIED") {
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = "Verified",
                                        tint = KoriTheme.colors.success,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            Text(
                                text = user.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = KoriTheme.colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { notifyTarget = user },
                            enabled = !isBusy
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = "Send notification",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UserMiniStat("Balance", AppDefaults.formatCurrency(userWallet?.availableBalance ?: 0.0))
                            UserMiniStat("Earned", AppDefaults.formatCurrency(userWallet?.totalEarned ?: 0.0))
                            UserMiniStat("Paid Out", AppDefaults.formatCurrency(userWallet?.totalWithdrawn ?: 0.0))
                            UserMiniStat("Streak", "${userWallet?.checkinStreak ?: 0}d")
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusBadge(status = user.verificationStatus)
                            StatusBadge(status = user.accountStatus)
                        }
                        TextButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(user.referralCode))
                                onPostMessage("Copied referral code ${user.referralCode}")
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(user.referralCode, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { adjustTarget = user },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Adjust", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = {
                                val nextVer = if (user.verificationStatus == "VERIFIED") "UNVERIFIED" else "VERIFIED"
                                onUpdateUserStatus(uid, nextVer, user.accountStatus)
                            },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = if (user.verificationStatus == "VERIFIED") "Unverify" else "Verify",
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Button(
                            onClick = {
                                if (user.accountStatus == "BANNED") {
                                    onUpdateUserStatus(uid, user.verificationStatus, "ACTIVE")
                                } else {
                                    banConfirmTarget = user
                                }
                            },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (user.accountStatus == "BANNED") KoriTheme.colors.success else KoriTheme.colors.danger
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = if (user.accountStatus == "BANNED") "Unban" else "Ban",
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }

    banConfirmTarget?.let { user ->
        val uid = user.userId.ifBlank { user.id }
        AlertDialog(
            onDismissRequest = { banConfirmTarget = null },
            title = { Text("Ban ${user.fullName}?") },
            text = { Text("This marks the account as BANNED. You can unban the user anytime later.") },
            confirmButton = {
                Button(
                    onClick = {
                        banConfirmTarget = null
                        onUpdateUserStatus(uid, user.verificationStatus, "BANNED")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KoriTheme.colors.danger),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Confirm Ban") }
            },
            dismissButton = {
                TextButton(onClick = { banConfirmTarget = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Cancel")
                }
            }
        )
    }

    notifyTarget?.let { user ->
        val uid = user.userId.ifBlank { user.id }
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { notifyTarget = null },
            title = { Text("Notify ${user.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { if (it.length <= 120) title = it },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { if (it.length <= 500) body = it },
                        label = { Text("Message") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        notifyTarget = null
                        onSendUserNotification(uid, title.trim(), body.trim())
                    },
                    enabled = title.trim().length >= 2 && body.trim().length >= 4,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Send") }
            },
            dismissButton = {
                TextButton(onClick = { notifyTarget = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Cancel")
                }
            }
        )
    }

    adjustTarget?.let { user ->
        val uid = user.userId.ifBlank { user.id }
        var amountText by remember { mutableStateOf("") }
        var reasonText by remember { mutableStateOf("") }
        var isCredit by remember { mutableStateOf(true) }
        val amount = amountText.toDoubleOrNull() ?: 0.0

        AlertDialog(
            onDismissRequest = { adjustTarget = null },
            title = { Text("Adjust Wallet: ${user.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { isCredit = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isCredit) KoriTheme.colors.success else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (isCredit) Color.White else MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) { Text("+ Credit", maxLines = 1, softWrap = false) }
                        Button(
                            onClick = { isCredit = false },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (!isCredit) KoriTheme.colors.danger else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (!isCredit) Color.White else MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) { Text("- Debit", maxLines = 1, softWrap = false) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(10, 25, 50, 100).forEach { preset ->
                            Surface(
                                onClick = { amountText = preset.toString() },
                                color = if (amountText == preset.toString()) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "৳$preset",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (amountText == preset.toString()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { input ->
                            if (input.all { it.isDigit() || it == '.' }) amountText = input
                        },
                        label = { Text("Amount (৳)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reasonText,
                        onValueChange = { reasonText = it },
                        label = { Text("Reason / Ledger Note") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        adjustTarget = null
                        val signed = if (isCredit) amount else -amount
                        onAdjustUserWallet(uid, signed, reasonText)
                    },
                    enabled = amount > 0.0,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Apply") }
            },
            dismissButton = {
                TextButton(
                    onClick = { adjustTarget = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun UserMiniStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = KoriTheme.colors.textSecondary,
            maxLines = 1,
            softWrap = false
        )
    }
}
