package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.config.AppDefaults
import com.example.data.model.AppConfig
import com.example.data.prefs.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.KoriTheme

private data class FaqEntry(
    val question: String,
    val answer: String,
)

private fun openSupportUri(
    context: Context,
    rawUrl: String,
    onFallbackMessage: ((String) -> Unit)?,
    missingMessage: String,
) {
    val cleaned = rawUrl.trim()
    if (cleaned.isBlank()) {
        onFallbackMessage?.invoke(missingMessage)
        return
    }
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(cleaned)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        onFallbackMessage?.invoke(missingMessage)
    }
}

fun buildWhatsappUri(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return ""
    if (trimmed.startsWith("https://") || trimmed.startsWith("http://")) return trimmed
    val digits = trimmed.filter { it.isDigit() }
    if (digits.isBlank()) return ""
    val normalized = if (digits.length == 11 && digits.startsWith("01")) "88$digits" else digits
    return "https://wa.me/$normalized"
}

fun buildTelegramUri(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return ""
    if (trimmed.startsWith("https://") || trimmed.startsWith("http://")) return trimmed
    val handle = trimmed.removePrefix("@").trim()
    return if (handle.isNotBlank()) "https://t.me/$handle" else ""
}

fun formatCountdownMmSs(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0L)
    val mins = safe / 60L
    val secs = safe % 60L
    return "%02d:%02d".format(mins, secs)
}

@Composable
fun PinLockoutBanner(
    remainingSeconds: Long,
    isBangla: Boolean,
    modifier: Modifier = Modifier,
) {
    val timeText = formatCountdownMmSs(remainingSeconds)
    Surface(
        color = KoriTheme.colors.dangerContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("pin_lockout_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.LockClock,
                contentDescription = if (isBangla) "PIN লকআউট" else "PIN locked",
                tint = KoriTheme.colors.danger,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isBangla) {
                        "নিরাপত্তার জন্য PIN সাময়িকভাবে লক করা হয়েছে"
                    } else {
                        "PIN temporarily locked for security"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = KoriTheme.colors.danger
                )
                Text(
                    text = if (isBangla) {
                        "৫ বার ভুল PIN দেওয়া হয়েছে। পুনরায় চেষ্টা করতে পারবেন: $timeText"
                    } else {
                        "Too many wrong attempts. Try again in $timeText"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun SupportQuickStrip(
    appConfig: AppConfig,
    onOpenFullHelp: () -> Unit,
    onPostMessage: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val isBangla = LocalAppLanguage.current == AppLanguage.BANGLA
    val context = LocalContext.current
    val telegramUri = buildTelegramUri(appConfig.supportTelegramUrl)
    val whatsappUri = buildWhatsappUri(appConfig.supportWhatsappUrl)
    val supportEmail = appConfig.supportEmail.ifBlank { AppDefaults.SUPPORT_EMAIL }

    KoriCard(
        contentPadding = 14.dp,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier.testTag("wallet_support_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SupportAgent,
                    contentDescription = if (isBangla) "সাপোর্ট হেল্প ডেস্ক" else "Support help desk",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isBangla) "পেআউট সাপোর্ট ও হেল্প ডেস্ক" else "Payout Support & Help Desk",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (isBangla) {
                        "পেমেন্ট বা TrxID নিয়ে কোনো সমস্যা? সরাসরি যোগাযোগ করুন।"
                    } else {
                        "Need help with a payout or TrxID? Reach us directly."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = KoriTheme.colors.textSecondary
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SupportMiniAction(
                label = "Telegram",
                icon = Icons.AutoMirrored.Rounded.Send,
                tint = Color(0xFF0088CC),
                onClick = {
                    openSupportUri(
                        context = context,
                        rawUrl = telegramUri,
                        onFallbackMessage = onPostMessage,
                        missingMessage = if (isBangla) {
                            "টেলিগ্রাম সাপোর্ট লিংক এখনো সেট করা হয়নি। ইমেইলে যোগাযোগ করুন।"
                        } else {
                            "Telegram link is not configured yet. Please contact via email."
                        }
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("wallet_support_telegram")
            )
            SupportMiniAction(
                label = "WhatsApp",
                icon = Icons.Rounded.Chat,
                tint = Color(0xFF1E9E52),
                onClick = {
                    openSupportUri(
                        context = context,
                        rawUrl = whatsappUri,
                        onFallbackMessage = onPostMessage,
                        missingMessage = if (isBangla) {
                            "হোয়াটসঅ্যাপ সাপোর্ট লিংক এখনো সেট করা হয়নি। ইমেইলে যোগাযোগ করুন।"
                        } else {
                            "WhatsApp link is not configured yet. Please contact via email."
                        }
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("wallet_support_whatsapp")
            )
            SupportMiniAction(
                label = if (isBangla) "FAQ" else "FAQ",
                icon = Icons.AutoMirrored.Rounded.HelpOutline,
                tint = MaterialTheme.colorScheme.primary,
                onClick = onOpenFullHelp,
                modifier = Modifier
                    .weight(1f)
                    .testTag("wallet_support_faq")
            )
        }
        if (supportEmail.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            TextButton(
                onClick = {
                    openSupportUri(
                        context = context,
                        rawUrl = "mailto:$supportEmail?subject=${Uri.encode("IncomeKori Payout Help")}",
                        onFallbackMessage = onPostMessage,
                        missingMessage = supportEmail
                    )
                },
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Email,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = supportEmail,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SupportMiniAction(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = tint.copy(alpha = 0.12f),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = tint,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SupportHelpDialog(
    appConfig: AppConfig,
    userEmail: String = "",
    onPostMessage: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val isBangla = LocalAppLanguage.current == AppLanguage.BANGLA
    val context = LocalContext.current
    val telegramUri = buildTelegramUri(appConfig.supportTelegramUrl)
    val whatsappUri = buildWhatsappUri(appConfig.supportWhatsappUrl)
    val supportEmail = appConfig.supportEmail.ifBlank { AppDefaults.SUPPORT_EMAIL }
    val minWithdrawText = AppDefaults.formatCurrency(
        if (appConfig.minWithdrawalAmount > 0.0) appConfig.minWithdrawalAmount else AppDefaults.MIN_WITHDRAWAL_AMOUNT
    )

    val faqs = remember(isBangla, minWithdrawText) {
        if (isBangla) {
            listOf(
                FaqEntry(
                    question = "পেমেন্ট পেতে কত সময় লাগে?",
                    answer = "অ্যাডমিন অনুমোদনের সাধারণত ২৪–৭২ ঘণ্টার মধ্যে আপনার bKash, Nagad অথবা Rocket নম্বরে টাকা পাঠানো হয় এবং ওয়ালেটে TrxID দেখা যায়।"
                ),
                FaqEntry(
                    question = "সর্বনিম্ন কত টাকা উত্তোলন করা যায়?",
                    answer = "বর্তমান সর্বনিম্ন উত্তোলনের সীমা $minWithdrawText। অ্যাডমিন প্রয়োজনে এটি পরিবর্তন করতে পারেন।"
                ),
                FaqEntry(
                    question = "টাস্ক প্রুফ কেন রিজেক্ট হয়?",
                    answer = "অস্পষ্ট বা ভুয়া স্ক্রিনশট, ভুল ইউজারনেম অথবা নির্দেশনা অসম্পূর্ণ থাকলে প্রুফ বাতিল হতে পারে। বাতিলের কারণ ওয়ালেট/টাস্ক কার্ডে দেখানো হয়।"
                ),
                FaqEntry(
                    question = "রেফারেল বোনাস কখন ব্যালেন্সে যোগ হয়?",
                    answer = "আপনার রেফারেল কোড ব্যবহার করে নতুন বন্ধু সাইন-আপ করে প্রথম ভেরিফায়েড টাস্ক সম্পন্ন করলেই বোনাস যোগ হয়।"
                ),
                FaqEntry(
                    question = "ভুল PIN দিলে অ্যাকাউন্ট লক হলে কী করব?",
                    answer = "নিরাপত্তার জন্য পরপর ৫ বার ভুল PIN দিলে ৫ মিনিটের জন্য লক হয়। কাউন্টডাউন শেষ হলে আবার সঠিক PIN দিয়ে চেষ্টা করতে পারবেন।"
                ),
            )
        } else {
            listOf(
                FaqEntry(
                    question = "How long do payouts take?",
                    answer = "After admin approval, bKash, Nagad, and Rocket payouts are usually processed within 24–72 hours with a TrxID shown in your Wallet."
                ),
                FaqEntry(
                    question = "What is the minimum withdrawal?",
                    answer = "The current minimum withdrawal amount is $minWithdrawText. Admins can update this live."
                ),
                FaqEntry(
                    question = "Why was my task proof rejected?",
                    answer = "Blurry screenshots, missing details, or incomplete steps can cause rejection. Check the rejection reason directly on the task card."
                ),
                FaqEntry(
                    question = "When do I receive my referral bonus?",
                    answer = "Referral bonuses unlock after your invited friend signs up with your code and completes their first verified task."
                ),
                FaqEntry(
                    question = "What if my payout PIN gets locked?",
                    answer = "For security, 5 consecutive wrong PIN attempts trigger a 5-minute cooldown. Once the countdown finishes, try again."
                ),
            )
        }
    }

    var expandedFaqIndex by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SupportAgent,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (isBangla) "হেল্প ডেস্ক ও FAQ" else "Help Desk & FAQ",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isBangla) {
                        "পেআউট, টাস্ক বা অ্যাকাউন্ট সংক্রান্ত যেকোনো সহায়তার জন্য সরাসরি যোগাযোগ করুন:"
                    } else {
                        "Reach our support team directly for payout, task, or account help:"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = KoriTheme.colors.textSecondary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            openSupportUri(
                                context = context,
                                rawUrl = telegramUri,
                                onFallbackMessage = onPostMessage,
                                missingMessage = if (isBangla) {
                                    "টেলিগ্রাম সাপোর্ট লিংক এখনো সেট করা হয়নি।"
                                } else {
                                    "Telegram support link is not set yet."
                                }
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF0088CC),
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("support_dialog_telegram_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Telegram", maxLines = 1, softWrap = false, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            openSupportUri(
                                context = context,
                                rawUrl = whatsappUri,
                                onFallbackMessage = onPostMessage,
                                missingMessage = if (isBangla) {
                                    "হোয়াটসঅ্যাপ সাপোর্ট লিংক এখনো সেট করা হয়নি।"
                                } else {
                                    "WhatsApp support link is not set yet."
                                }
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF1E9E52),
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("support_dialog_whatsapp_button")
                    ) {
                        Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("WhatsApp", maxLines = 1, softWrap = false, fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedButton(
                    onClick = {
                        val bodyText = if (userEmail.isNotBlank()) "Account Email: $userEmail\nIssue: " else ""
                        openSupportUri(
                            context = context,
                            rawUrl = "mailto:$supportEmail?subject=${Uri.encode("IncomeKori Support")}&body=${Uri.encode(bodyText)}",
                            onFallbackMessage = onPostMessage,
                            missingMessage = supportEmail
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("support_dialog_email_button")
                ) {
                    Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = supportEmail,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                HorizontalDivider(color = KoriTheme.colors.cardBorder, modifier = Modifier.padding(vertical = 4.dp))

                Text(
                    text = if (isBangla) "সাধারণ প্রশ্নোত্তর (FAQ)" else "Frequently Asked Questions",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    faqs.forEachIndexed { idx, faq ->
                        val expanded = expandedFaqIndex == idx
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (expanded) 0.7f else 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { expandedFaqIndex = if (expanded) -1 else idx }
                                .testTag("support_faq_item_$idx")
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = faq.question,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        tint = KoriTheme.colors.textSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                AnimatedVisibility(visible = expanded) {
                                    Text(
                                        text = faq.answer,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = KoriTheme.colors.textSecondary,
                                        modifier = Modifier.padding(top = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("support_dialog_close_button")
            ) {
                Text(if (isBangla) "বন্ধ করুন" else "Close")
            }
        }
    )
}
