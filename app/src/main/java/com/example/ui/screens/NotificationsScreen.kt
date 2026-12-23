package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.heightIn
import com.example.config.AppDefaults
import com.example.data.model.Announcement
import com.example.data.model.AppNotification
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KoriCard
import com.example.ui.components.SectionHeader
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.KoriTheme

@Composable
fun NotificationsScreen(
    notifications: List<AppNotification>,
    announcements: List<Announcement>,
    isGuestMode: Boolean = false,
    onRequestLogin: () -> Unit = {},
    onMarkRead: (String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("notifications_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings.back
                    )
                }
                Text(
                    text = strings.notificationsTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        if (announcements.isNotEmpty()) {
            item {
                SectionHeader(title = strings.announcementsTitle)
            }
            items(announcements, key = { "ann_${it.id}" }) { ann ->
                KoriCard(
                    contentPadding = 14.dp,
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Campaign,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ann.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = ann.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = KoriTheme.colors.textSecondary
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(title = strings.accountUpdatesTitle)
        }

        if (isGuestMode) {
            item {
                KoriCard(
                    contentPadding = 16.dp,
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    Text(
                        text = strings.signInCardTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = strings.loginToSeeNotifications,
                        style = MaterialTheme.typography.bodySmall,
                        color = KoriTheme.colors.textSecondary
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onRequestLogin,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text(strings.login)
                    }
                }
            }
        } else if (notifications.isEmpty()) {
            item {
                EmptyStateCard(
                    title = strings.noNotificationsYet,
                    subtitle = strings.noNotificationsSubtitle,
                    icon = Icons.Rounded.Notifications
                )
            }
        } else {
            items(notifications, key = { it.id }) { notif ->
                val icon = when (notif.type) {
                    "NEW_TASK" -> Icons.Rounded.AssignmentTurnedIn
                    "REWARD", "DAILY_REWARD" -> Icons.Rounded.TrendingUp
                    "WITHDRAWAL" -> Icons.Rounded.AccountBalanceWallet
                    "REFERRAL" -> Icons.Rounded.CardGiftcard
                    else -> Icons.Rounded.Campaign
                }
                KoriCard(
                    contentPadding = 14.dp,
                    containerColor = if (notif.read) {
                        MaterialTheme.colorScheme.surface
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    },
                    onClick = {
                        if (!notif.read) onMarkRead(notif.id)
                    }
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = notif.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                if (!notif.read) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = notif.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = KoriTheme.colors.textSecondary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = AppDefaults.formatDateTime(notif.createdAt?.toDate()?.time),
                                style = MaterialTheme.typography.labelSmall,
                                color = KoriTheme.colors.textTertiary
                            )
                        }
                    }
                }
            }
        }
    }
}
