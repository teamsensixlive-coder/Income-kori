package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.config.AppDefaults
import com.example.data.model.ReferralRecord
import com.example.data.model.UserProfile
import com.example.ui.components.BrandingImage
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KoriCard
import com.example.data.model.AppConfig
import com.example.ui.components.MetricPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.KoriTheme

@Composable
fun ReferralScreen(
    profile: UserProfile?,
    referrals: List<ReferralRecord>,
    referralHeroBanner: String = "",
    appConfig: AppConfig = AppConfig(),
    isBusy: Boolean,
    isGuestMode: Boolean = false,
    onRequestLogin: () -> Unit = {},
    onApplyReferralCode: (code: String, ownCode: String) -> Unit,
    onPostMessage: (String, Boolean) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current

    val ownCode = profile?.referralCode.orEmpty()
    val referralLink = if (ownCode.isNotBlank()) "${AppDefaults.REFERRAL_LINK_BASE}$ownCode" else ""
    var codeInput by remember { mutableStateOf("") }

    val qualifiedCount = referrals.count { it.status == "QUALIFIED" }
    val totalReferralEarnings = referrals.filter { it.status == "QUALIFIED" }.sumOf { it.bonusAmount }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("referral_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings.back
                    )
                }
                Text(
                    text = strings.referAndEarn,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                BrandingImage(
                    source = referralHeroBanner,
                    fallbackRes = R.drawable.img_referral_gift_1798034292076,
                    contentDescription = "Referral reward illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xE63D24B5), Color(0x886C4DFF), Color(0x226C4DFF))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .fillMaxWidth(0.72f)
                ) {
                    val liveBonus = if (appConfig.referralBonusAmount > 0.0) appConfig.referralBonusAmount else AppDefaults.REFERRAL_BONUS_AMOUNT
                    Text(
                        text = strings.referralHeroTitleFormat.format(AppDefaults.formatCurrency(liveBonus)),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = strings.referralHeroSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFEDE8FF)
                    )
                }
            }
        }

        // Share Code Card
        item {
            KoriCard(contentPadding = 18.dp) {
                Text(
                    text = strings.yourReferralCode,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(10.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isGuestMode) strings.login.uppercase() else ownCode.ifBlank { "..." },
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                if (isGuestMode) {
                                    onRequestLogin()
                                } else if (ownCode.isNotBlank()) {
                                    clipboardManager.setText(AnnotatedString(ownCode))
                                    onPostMessage("Referral code $ownCode copied!", false)
                                }
                            },
                            modifier = Modifier.testTag("referral_copy_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = strings.copyCode,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (isGuestMode) {
                                onRequestLogin()
                            } else if (referralLink.isNotBlank()) {
                                clipboardManager.setText(AnnotatedString(referralLink))
                                onPostMessage("Referral link copied!", false)
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.copyLink, maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = {
                            if (isGuestMode) {
                                onRequestLogin()
                            } else if (ownCode.isNotBlank()) {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Join Income Kori and earn rewards safely! Use my referral code $ownCode: $referralLink"
                                    )
                                }
                                context.startActivity(Intent.createChooser(intent, strings.shareBtn))
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("referral_share_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.shareBtn, maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        // Stats Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricPill(
                    label = strings.totalInvited,
                    value = referrals.size.toString(),
                    icon = Icons.Rounded.Group,
                    accent = MaterialTheme.colorScheme.primary,
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.weight(1f)
                )
                MetricPill(
                    label = strings.qualifiedLabel,
                    value = qualifiedCount.toString(),
                    icon = Icons.Rounded.VerifiedUser,
                    accent = KoriTheme.colors.success,
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            MetricPill(
                label = strings.totalReferralEarnings,
                value = AppDefaults.formatCurrency(totalReferralEarnings),
                icon = Icons.Rounded.CardGiftcard,
                accent = KoriTheme.colors.warning,
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Apply Friend's Referral Code (Anti-fraud: once, blocks self-referral)
        item {
            KoriCard(contentPadding = 16.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = KoriTheme.colors.info,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (profile?.referredByCode.isNullOrBlank()) {
                            strings.haveReferralCode
                        } else {
                            strings.referralCodeApplied
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(Modifier.height(6.dp))
                if (profile?.referredByCode.isNullOrBlank()) {
                    Text(
                        text = strings.referralRuleHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = KoriTheme.colors.textSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = codeInput,
                            onValueChange = { if (it.length <= 20) codeInput = it.uppercase() },
                            label = { Text(strings.friendsCodeLabel) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (isGuestMode) {
                                    onRequestLogin()
                                } else {
                                    onApplyReferralCode(codeInput, ownCode)
                                    codeInput = ""
                                }
                            },
                            enabled = if (isGuestMode) true else (codeInput.trim().length >= 6 && !isBusy),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 52.dp)
                        ) {
                            Text(if (isGuestMode) strings.login else strings.apply)
                        }
                    }
                } else {
                    Text(
                        text = strings.linkedToCodeFormat.format(profile?.referredByCode.orEmpty()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = KoriTheme.colors.success
                    )
                }
            }
        }

        // Referral History
        item {
            SectionHeader(title = strings.invitedFriendsTitle)
        }

        if (referrals.isEmpty()) {
            item {
                EmptyStateCard(
                    title = strings.noReferralsTitle,
                    subtitle = strings.noReferralsSubtitle,
                    icon = Icons.Rounded.Group
                )
            }
        } else {
            items(referrals, key = { it.id }) { ref ->
                KoriCard(contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ref.invitedName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = AppDefaults.formatDateTime(ref.createdAt?.toDate()?.time),
                                style = MaterialTheme.typography.bodySmall,
                                color = KoriTheme.colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "+${AppDefaults.formatCurrency(ref.bonusAmount)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = KoriTheme.colors.success,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            StatusBadge(status = ref.status)
                        }
                    }
                }
            }
        }
    }
}
