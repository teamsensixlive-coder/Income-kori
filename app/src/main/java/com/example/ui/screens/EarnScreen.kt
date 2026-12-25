package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.config.AdMobConfig
import com.example.config.AppDefaults
import com.example.data.model.RewardClaim
import com.example.data.model.SurveyItem
import com.example.data.model.WalletSummary
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GradientActionButton
import com.example.ui.components.KoriCard
import com.example.data.model.AppConfig
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.KoriTheme
import kotlinx.coroutines.delay

@Composable
fun EarnScreen(
    wallet: WalletSummary,
    rewardClaims: List<RewardClaim>,
    surveys: List<SurveyItem>,
    isBusy: Boolean,
    isGuestMode: Boolean = false,
    appConfig: AppConfig = AppConfig(),
    onRequestLogin: () -> Unit = {},
    onClaimDailyCheckin: (dayNumber: Int, rewardAmount: Double) -> Unit,
    onSubmitAdReward: (currentAdsToday: Int, dailyLimit: Int) -> Unit,
    onSubmitSurvey: (survey: SurveyItem, responseSummary: String) -> Unit,
) {
    val strings = LocalAppStrings.current
    val todayKey = AppDefaults.todayDateKey()
    val todayCheckin = rewardClaims.firstOrNull {
        it.claimType == "CHECKIN" && it.claimDateKey == todayKey
    }
    val adClaimsToday = rewardClaims.count {
        it.claimType == "AD_SSV" && it.claimDateKey == todayKey
    }
    val configuredAdLimit = appConfig.dailyAdLimit.toInt().takeIf { it > 0 } ?: AdMobConfig.DEFAULT_DAILY_AD_LIMIT
    val dailyLimit = if (appConfig.dailyAdLimit > 0L) configuredAdLimit
        else wallet.dailyAdLimit.toInt().takeIf { it > 0 } ?: AdMobConfig.DEFAULT_DAILY_AD_LIMIT
    val activeAdReward = if (appConfig.adRewardAmount > 0.0) appConfig.adRewardAmount else AdMobConfig.DEFAULT_AD_REWARD_AMOUNT
    val adsUsed = maxOf(wallet.adsWatchedToday.toInt(), adClaimsToday)
    val adsRemaining = (dailyLimit - adsUsed).coerceAtLeast(0)

    val currentStreakDay = ((wallet.checkinStreak.toInt()) % AppDefaults.WEEKLY_CHECKIN_REWARDS.size) + 1
    val todayCheckinReward = AppDefaults.WEEKLY_CHECKIN_REWARDS[currentStreakDay - 1]

    var adDialogState by remember { mutableStateOf(false) }
    var adCountdown by remember { mutableIntStateOf(5) }
    var selectedSurvey by remember { mutableStateOf<SurveyItem?>(null) }

    LaunchedEffect(adDialogState, adCountdown) {
        if (adDialogState && adCountdown > 0) {
            delay(1000L)
            adCountdown -= 1
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = strings.earnCenter,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = strings.earnSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = KoriTheme.colors.textSecondary
                )
            }
        }

        // Watch Rewarded Ads Section
        item {
            KoriCard(contentPadding = 18.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayCircle,
                            contentDescription = "Rewarded video ads",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.watchRewardedVideo,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = strings.earnPerVerifiedAdFormat.format(AppDefaults.formatCurrency(activeAdReward)),
                            style = MaterialTheme.typography.bodySmall,
                            color = KoriTheme.colors.success,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "$adsRemaining/$dailyLimit ${strings.leftLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                LinearProgressIndicator(
                    progress = { (adsUsed.toFloat() / dailyLimit.toFloat()).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = KoriTheme.colors.info,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (AdMobConfig.USE_TEST_ADS) strings.testAdMobNote else strings.liveAdMobNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = KoriTheme.colors.textSecondary
                    )
                }
                Spacer(Modifier.height(14.dp))
                GradientActionButton(
                    text = if (adsRemaining > 0) {
                        "${strings.watchAdNow} • +${AppDefaults.formatCurrency(activeAdReward)}"
                    } else {
                        strings.dailyAdLimitReached
                    },
                    onClick = {
                        if (isGuestMode) {
                            onRequestLogin()
                        } else {
                            adCountdown = 5
                            adDialogState = true
                        }
                    },
                    enabled = adsRemaining > 0 && !isBusy,
                    icon = Icons.Rounded.PlayCircle,
                    modifier = Modifier.testTag("earn_watch_ad_button")
                )
            }
        }

        // Daily Check-in Calendar
        item {
            KoriCard(contentPadding = 18.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.weeklyStreakCalendar,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    StatusBadge(
                        status = if (todayCheckin != null) todayCheckin.status else "READY"
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = strings.currentStreakHintFormat.format(wallet.checkinStreak.toInt()),
                    style = MaterialTheme.typography.bodySmall,
                    color = KoriTheme.colors.textSecondary
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AppDefaults.WEEKLY_CHECKIN_REWARDS.forEachIndexed { idx, reward ->
                        val dayNum = idx + 1
                        val isPast = dayNum < currentStreakDay
                        val isToday = dayNum == currentStreakDay
                        val claimedToday = isToday && todayCheckin != null

                        val bgColor = when {
                            isPast || claimedToday -> KoriTheme.colors.successContainer
                            isToday -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        }
                        val borderColor = when {
                            isToday && !claimedToday -> MaterialTheme.colorScheme.primary
                            isPast || claimedToday -> KoriTheme.colors.success
                            else -> Color.Transparent
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 56.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(bgColor)
                                .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                                .padding(vertical = 8.dp, horizontal = 1.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "D$dayNum",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isToday) MaterialTheme.colorScheme.primary else KoriTheme.colors.textSecondary,
                                maxLines = 1,
                                softWrap = false
                            )
                            Spacer(Modifier.height(4.dp))
                            if (isPast || claimedToday) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Claimed",
                                    tint = KoriTheme.colors.success,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Text(
                                    text = "৳${reward.toInt()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                GradientActionButton(
                    text = if (todayCheckin != null) {
                        strings.checkinSubmittedFormat.format(todayCheckin.status)
                    } else {
                        strings.claimDayFormat.format(currentStreakDay, AppDefaults.formatCurrency(todayCheckinReward))
                    },
                    onClick = { onClaimDailyCheckin(currentStreakDay, todayCheckinReward) },
                    enabled = todayCheckin == null && !isBusy,
                    loading = isBusy,
                    modifier = Modifier.testTag("earn_checkin_button")
                )
            }
        }

        // Surveys
        item {
            SectionHeader(title = strings.availableSurveys)
        }

        if (surveys.isEmpty()) {
            item {
                EmptyStateCard(
                    title = strings.noSurveysTitle,
                    subtitle = strings.noSurveysSubtitle,
                    icon = Icons.Rounded.Quiz
                )
            }
        } else {
            items(surveys, key = { it.id }) { survey ->
                val claim = rewardClaims.firstOrNull {
                    it.claimType == "SURVEY" && it.sourceId == survey.id
                }
                KoriCard(contentPadding = 16.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(KoriTheme.colors.successContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Quiz,
                                contentDescription = null,
                                tint = KoriTheme.colors.success,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = survey.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${survey.provider} • ${survey.questionsCount} questions • ~${survey.estimatedMinutes} min",
                                style = MaterialTheme.typography.bodySmall,
                                color = KoriTheme.colors.textSecondary
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = KoriTheme.colors.successContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "+${AppDefaults.formatCurrency(survey.rewardAmount)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = KoriTheme.colors.success,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                        if (claim != null) {
                            StatusBadge(status = claim.status)
                        } else {
                            Button(
                                onClick = {
                                    if (isGuestMode) onRequestLogin() else selectedSurvey = survey
                                },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("start_survey_${survey.id}")
                            ) {
                                Text(strings.startSurvey, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }
    }

    if (adDialogState) {
        AlertDialog(
            onDismissRequest = { if (adCountdown == 0) adDialogState = false },
            icon = {
                Icon(
                    imageVector = if (adCountdown > 0) Icons.Rounded.Schedule else Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = if (adCountdown > 0) strings.adSessionTitle else strings.adReadyVerifyTitle,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (adCountdown > 0) {
                        CircularProgressIndicator(modifier = Modifier.size(36.dp))
                        Text(
                            text = strings.adTimerHintFormat.format(adCountdown),
                            style = MaterialTheme.typography.bodySmall,
                            color = KoriTheme.colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    } else {
                        Surface(
                            color = KoriTheme.colors.infoContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = KoriTheme.colors.info,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = strings.adPendingNotice,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        adDialogState = false
                        onSubmitAdReward(adsUsed, dailyLimit)
                    },
                    enabled = adCountdown == 0 && !isBusy,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(strings.submitForVerification)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { adDialogState = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(strings.cancel)
                }
            }
        )
    }

    selectedSurvey?.let { survey ->
        SurveyDialog(
            survey = survey,
            onDismiss = { selectedSurvey = null },
            onSubmit = { answer ->
                selectedSurvey = null
                onSubmitSurvey(survey, answer)
            }
        )
    }
}

@Composable
private fun SurveyDialog(
    survey: SurveyItem,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit,
) {
    val strings = LocalAppStrings.current
    var responseText by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(survey.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${survey.provider} • ${AppDefaults.formatCurrency(survey.rewardAmount)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = KoriTheme.colors.success,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = strings.surveyPrompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = KoriTheme.colors.textSecondary
                )
                OutlinedTextField(
                    value = responseText,
                    onValueChange = { responseText = it },
                    label = { Text(strings.yourAnswerLabel) },
                    placeholder = { Text(strings.yourAnswerHint) },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(responseText) },
                enabled = responseText.trim().length >= 5,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(strings.submitSurveyBtn)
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
