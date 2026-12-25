package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.security.SecurityThreat
import com.example.ui.i18n.LocalAppLanguage
import com.example.data.prefs.AppLanguage

@Composable
fun SecurityShieldScreen(
    threat: SecurityThreat,
    onExit: () -> Unit,
) {
    val isBangla = LocalAppLanguage.current == AppLanguage.BANGLA

    val title = if (isBangla) {
        "নিরাপত্তা সতর্কতা"
    } else {
        "Security Protection Active"
    }

    val message = when (threat) {
        SecurityThreat.DEBUGGER_ATTACHED,
        SecurityThreat.HOOK_FRAMEWORK_DETECTED,
        SecurityThreat.APP_TAMPERED_DEBUGGABLE,
        SecurityThreat.INVALID_SIGNATURE -> if (isBangla) {
            "অ্যাপটিতে অননুমোদিত পরিবর্তন বা ডিবাগিং টুল শনাক্ত হয়েছে। আপনার অ্যাকাউন্ট ও ব্যালেন্স সুরক্ষিত রাখতে এই পরিবেশে অ্যাপটি বন্ধ রাখা হয়েছে।"
        } else {
            "Unauthorized modification or a debugging tool was detected. For your account and balance safety, access is blocked in this environment."
        }
        SecurityThreat.ROOTED_DEVICE -> if (isBangla) {
            "এই ডিভাইসটি রুট করা বলে শনাক্ত হয়েছে। আর্থিক তথ্য ও লগইন সুরক্ষার জন্য IncomeKori রুট করা ডিভাইসে চলে না।"
        } else {
            "This device appears to be rooted. To protect your login and payout security, IncomeKori cannot run on rooted devices."
        }
        SecurityThreat.NONE -> if (isBangla) {
            "আপনার অ্যাকাউন্ট সুরক্ষিত রাখতে যাচাইকরণ সম্পন্ন হয়নি।"
        } else {
            "Security verification did not pass."
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.errorContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = title,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(4.dp))

                Button(
                    onClick = onExit,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("security_shield_exit_button")
                ) {
                    Text(
                        text = if (isBangla) "অ্যাপ বন্ধ করুন" else "Close App",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
