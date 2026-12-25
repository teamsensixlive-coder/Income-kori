package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.config.AppDefaults
import com.example.config.WithdrawalMethod
import com.example.data.model.AppConfig
import com.example.data.model.TransactionRecord
import com.example.data.model.UserProfile
import com.example.data.model.WalletSummary
import com.example.data.model.WithdrawalRequest
import com.example.data.prefs.AppLanguage
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GradientActionButton
import com.example.ui.components.KoriCard
import com.example.ui.components.PinLockoutBanner
import com.example.ui.components.StatusBadge
import com.example.ui.components.SupportHelpDialog
import com.example.ui.components.SupportQuickStrip
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.KoriTheme

@Composable
fun WalletScreen(
    profile: UserProfile?,
    wallet: WalletSummary,
    withdrawals: List<WithdrawalRequest>,
    transactions: List<TransactionRecord>,
    isBusy: Boolean,
    isGuestMode: Boolean = false,
    appConfig: AppConfig = AppConfig(),
    preferredMethod: String = "bKash",
    preferredAccountNumber: String = "",
    hasWithdrawalPin: Boolean = false,
    pinLockoutRemainingSeconds: Long = 0L,
    onVerifyPin: (suspend (String) -> Boolean)? = null,
    onPostMessage: ((String) -> Unit)? = null,
    onRequestLogin: () -> Unit = {},
    onSubmitWithdrawal: (
        method: String,
        paymentNumber: String,
        amount: Double,
        availableBalance: Double,
        note: String,
    ) -> Unit,
) {
    val strings = LocalAppStrings.current
    val isBangla = LocalAppLanguage.current == AppLanguage.BANGLA
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var showSupportDialog by remember { mutableStateOf(false) }
    var liveLockoutSeconds by remember(pinLockoutRemainingSeconds) { mutableLongStateOf(pinLockoutRemainingSeconds) }
    LaunchedEffect(liveLockoutSeconds) {
        if (liveLockoutSeconds > 0L) {
            delay(1000L)
            liveLockoutSeconds = (liveLockoutSeconds - 1L).coerceAtLeast(0L)
        }
    }
    var selectedMethod by remember(preferredMethod) {
        mutableStateOf(
            WithdrawalMethod.entries.firstOrNull { it.label.equals(preferredMethod, ignoreCase = true) }
                ?: WithdrawalMethod.BKASH
        )
    }
    var paymentNumber by remember(preferredAccountNumber, profile?.phone) {
        mutableStateOf(preferredAccountNumber.ifBlank { profile?.phone.orEmpty() })
    }
    var amountText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var showTransactionsTab by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var enteredPin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }
    var isVerifyingPin by remember { mutableStateOf(false) }

    val minWithdrawal = if (appConfig.minWithdrawalAmount > 0.0) {
        appConfig.minWithdrawalAmount
    } else AppDefaults.MIN_WITHDRAWAL_AMOUNT
    val parsedAmount = amountText.trim().toDoubleOrNull() ?: 0.0
    val phoneValid = AppDefaults.BD_PHONE_REGEX.matches(paymentNumber.trim())
    val amountValid = parsedAmount >= minWithdrawal &&
        parsedAmount <= AppDefaults.MAX_WITHDRAWAL_AMOUNT &&
        parsedAmount <= wallet.availableBalance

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
                    text = strings.walletTitle,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = strings.walletSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = KoriTheme.colors.textSecondary
                )
            }
        }

        // Balance Overview Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(KoriTheme.colors.heroStart, MaterialTheme.colorScheme.primary)
                        )
                    )
                    .padding(20.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.availableBalance,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFE3DCFF)
                        )
                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = strings.serverLocked,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = AppDefaults.formatCurrency(wallet.availableBalance),
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        WalletStatChip(
                            label = strings.pendingLabel,
                            value = AppDefaults.formatCurrency(wallet.pendingBalance),
                            modifier = Modifier.weight(1f)
                        )
                        WalletStatChip(
                            label = strings.earnedShort,
                            value = AppDefaults.formatCurrency(wallet.totalEarned),
                            modifier = Modifier.weight(1f)
                        )
                        WalletStatChip(
                            label = strings.withdrawnShort,
                            value = AppDefaults.formatCurrency(wallet.totalWithdrawn),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Withdrawal Form
        item {
            KoriCard(contentPadding = 18.dp) {
                Text(
                    text = strings.requestWithdrawal,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = strings.minWithdrawalHintFormat.format(AppDefaults.formatCurrency(minWithdrawal)),
                    style = MaterialTheme.typography.bodySmall,
                    color = KoriTheme.colors.textSecondary
                )
                Spacer(Modifier.height(14.dp))

                Text(
                    text = strings.selectMethod,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    WithdrawalMethod.entries.forEach { method ->
                        val brandColor = when (method) {
                            WithdrawalMethod.BKASH -> KoriTheme.colors.bkash
                            WithdrawalMethod.NAGAD -> KoriTheme.colors.nagad
                            WithdrawalMethod.ROCKET -> KoriTheme.colors.rocket
                        }
                        val selected = selectedMethod == method
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) brandColor else KoriTheme.colors.cardBorder,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { selectedMethod = method }
                                .testTag("method_${method.label.lowercase()}"),
                            color = if (selected) brandColor.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(8.dp)
                            ) {
                                Text(
                                    text = method.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) brandColor else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = paymentNumber,
                    onValueChange = { if (it.length <= 11 && it.all(Char::isDigit)) paymentNumber = it },
                    label = { Text(strings.accountNumberFormat.format(selectedMethod.label)) },
                    placeholder = { Text("017XXXXXXXX") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    isError = paymentNumber.isNotEmpty() && !phoneValid,
                    supportingText = if (paymentNumber.isNotEmpty() && !phoneValid) {
                        { Text(strings.phoneErrorMsg) }
                    } else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wallet_number_input")
                )

                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        if (input.length <= 8 && input.all { it.isDigit() || it == '.' }) {
                            amountText = input
                        }
                    },
                    label = { Text("${strings.amountLabel} (${AppDefaults.CURRENCY_SYMBOL})") },
                    placeholder = { Text("100") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    isError = amountText.isNotEmpty() && !amountValid,
                    supportingText = {
                        when {
                            amountText.isNotEmpty() && parsedAmount < minWithdrawal ->
                                Text(strings.amountMinErrorFormat.format(AppDefaults.formatCurrency(minWithdrawal)))
                            amountText.isNotEmpty() && parsedAmount > wallet.availableBalance ->
                                Text(strings.amountExceedsErrorFormat.format(AppDefaults.formatCurrency(wallet.availableBalance)))
                            else -> Text(strings.quickSelectBelow)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wallet_amount_input")
                )

                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(100, 200, 500, 1000).forEach { quick ->
                        val isSelected = amountText == quick.toString()
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else KoriTheme.colors.cardBorder,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { amountText = quick.toString() },
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                Text(
                                    text = "৳$quick",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { if (it.length <= 200) noteText = it },
                    label = { Text(strings.optionalNoteLabel) },
                    placeholder = { Text(strings.optionalNoteHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(16.dp))
                GradientActionButton(
                    text = if (isGuestMode) strings.login else strings.submitMethodRequestFormat.format(selectedMethod.label),
                    onClick = {
                        if (isGuestMode) {
                            onRequestLogin()
                        } else if (hasWithdrawalPin && onVerifyPin != null) {
                            enteredPin = ""
                            pinError = null
                            showPinDialog = true
                        } else {
                            onSubmitWithdrawal(
                                selectedMethod.label,
                                paymentNumber.trim(),
                                parsedAmount,
                                wallet.availableBalance,
                                noteText.trim()
                            )
                            amountText = ""
                            noteText = ""
                        }
                    },
                    enabled = if (isGuestMode) true else (phoneValid && amountValid && !isBusy),
                    loading = isBusy,
                    icon = Icons.Rounded.Payments,
                    modifier = Modifier.testTag("wallet_submit_withdrawal")
                )
            }
        }

        // Direct Payout Help Desk & Support Card
        item {
            SupportQuickStrip(
                appConfig = appConfig,
                onOpenFullHelp = { showSupportDialog = true },
                onPostMessage = onPostMessage
            )
        }

        // History Tabs
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    HistoryTab(
                        label = strings.withdrawalsTabFormat.format(withdrawals.size),
                        selected = !showTransactionsTab,
                        onClick = { showTransactionsTab = false },
                        modifier = Modifier.weight(1f)
                    )
                    HistoryTab(
                        label = strings.ledgerTabFormat.format(transactions.size),
                        selected = showTransactionsTab,
                        onClick = { showTransactionsTab = true },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (!showTransactionsTab) {
            if (withdrawals.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = strings.noWithdrawalsTitle,
                        subtitle = strings.noWithdrawalsSubtitle,
                        icon = Icons.Rounded.AccountBalanceWallet
                    )
                }
            } else {
                items(withdrawals, key = { it.id }) { wd ->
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
                                    .size(42.dp)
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
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${wd.method} • ${wd.paymentNumber}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = AppDefaults.formatDateTime(wd.createdAt?.toDate()?.time),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KoriTheme.colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = AppDefaults.formatCurrency(wd.amount),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(4.dp))
                                StatusBadge(status = wd.status)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        PayoutStatusTimeline(status = wd.status, isBangla = isBangla)
                        if (wd.adminNote.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (wd.status == "REJECTED") {
                                    KoriTheme.colors.dangerContainer
                                } else {
                                    KoriTheme.colors.successContainer.copy(alpha = 0.7f)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (wd.status == "REJECTED") {
                                                if (isBangla) "বাতিলের কারণ" else "Rejection Note"
                                            } else {
                                                if (isBangla) "TrxID / পেমেন্ট নোট" else "TrxID / Payout Note"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (wd.status == "REJECTED") KoriTheme.colors.danger else KoriTheme.colors.success,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = wd.adminNote,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    if (wd.status != "REJECTED") {
                                        IconButton(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(wd.adminNote))
                                                onPostMessage?.invoke(
                                                    if (isBangla) "TrxID / নোট কপি হয়েছে!" else "TrxID / note copied!"
                                                )
                                            },
                                            modifier = Modifier.testTag("wallet_copy_trx_${wd.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = if (isBangla) "TrxID কপি করুন" else "Copy TrxID",
                                                tint = KoriTheme.colors.success,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (transactions.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = strings.noLedgerTitle,
                        subtitle = strings.noLedgerSubtitle,
                        icon = Icons.Rounded.ReceiptLong
                    )
                }
            } else {
                items(transactions, key = { it.id }) { tx ->
                    KoriCard(contentPadding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (tx.credit) KoriTheme.colors.successContainer
                                        else KoriTheme.colors.dangerContainer
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (tx.credit) Icons.Rounded.TrendingUp else Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = if (tx.credit) KoriTheme.colors.success else KoriTheme.colors.danger,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tx.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${tx.category} • ${AppDefaults.formatDateTime(tx.createdAt?.toDate()?.time)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KoriTheme.colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${if (tx.credit) "+" else "-"}${AppDefaults.formatCurrency(tx.amount)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (tx.credit) KoriTheme.colors.success else KoriTheme.colors.danger,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(4.dp))
                                StatusBadge(status = tx.status)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPinDialog && onVerifyPin != null) {
        val isLockedOut = liveLockoutSeconds > 0L
        AlertDialog(
            onDismissRequest = { if (!isVerifyingPin) showPinDialog = false },
            title = { Text(strings.authFlow.enterPinTitle, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.authFlow.enterPinSubtitle, style = MaterialTheme.typography.bodySmall)
                    if (isLockedOut) {
                        PinLockoutBanner(
                            remainingSeconds = liveLockoutSeconds,
                            isBangla = isBangla
                        )
                    }
                    OutlinedTextField(
                        value = enteredPin,
                        enabled = !isLockedOut && !isVerifyingPin,
                        onValueChange = { raw ->
                            if (raw.length <= 4 && raw.all(Char::isDigit)) {
                                enteredPin = raw
                                pinError = null
                            }
                        },
                        label = { Text(strings.authFlow.pin4Label) },
                        placeholder = { Text("••••") },
                        singleLine = true,
                        isError = pinError != null,
                        supportingText = pinError?.let { err -> { Text(err) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wallet_pin_verify_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isLockedOut && enteredPin.length == 4 && !isVerifyingPin,
                    onClick = {
                        isVerifyingPin = true
                        scope.launch {
                            val valid = onVerifyPin(enteredPin)
                            isVerifyingPin = false
                            if (valid) {
                                showPinDialog = false
                                onSubmitWithdrawal(
                                    selectedMethod.label,
                                    paymentNumber.trim(),
                                    parsedAmount,
                                    wallet.availableBalance,
                                    noteText.trim()
                                )
                                amountText = ""
                                noteText = ""
                            } else {
                                pinError = strings.authFlow.wrongPinError
                            }
                        }
                    },
                    modifier = Modifier.testTag("wallet_pin_confirm_button")
                ) {
                    Text(strings.authFlow.confirmAndWithdraw)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }, enabled = !isVerifyingPin) {
                    Text(strings.cancel)
                }
            }
        )
    }

    if (showSupportDialog) {
        SupportHelpDialog(
            appConfig = appConfig,
            userEmail = profile?.email.orEmpty(),
            onPostMessage = onPostMessage,
            onDismiss = { showSupportDialog = false }
        )
    }
}

@Composable
private fun WalletStatChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = Color.White.copy(alpha = 0.14f),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFD6CCFF),
                maxLines = 1
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HistoryTab(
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
        shape = RoundedCornerShape(10.dp)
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
private fun PayoutStatusTimeline(
    status: String,
    isBangla: Boolean,
) {
    val normalized = status.uppercase()
    val rejected = normalized == "REJECTED"
    val stepIndex = when (normalized) {
        "PENDING" -> 0
        "APPROVED" -> 1
        "PAID" -> 2
        "REJECTED" -> 1
        else -> 0
    }
    val labels = if (rejected) {
        if (isBangla) listOf("রিকোয়েস্ট", "বাতিল") else listOf("Requested", "Rejected")
    } else {
        if (isBangla) listOf("পেন্ডিং", "অনুমোদিত", "পরিশোধিত") else listOf("Pending", "Approved", "Paid")
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        labels.forEachIndexed { idx, label ->
            val reached = idx <= stepIndex
            val dotColor = when {
                rejected && idx == 1 -> KoriTheme.colors.danger
                reached -> KoriTheme.colors.success
                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(dotColor),
                    contentAlignment = Alignment.Center
                ) {
                    if (reached) {
                        Icon(
                            imageVector = if (rejected && idx == 1) Icons.Rounded.Close else Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (reached) FontWeight.Bold else FontWeight.Normal,
                    color = when {
                        rejected && idx == 1 -> KoriTheme.colors.danger
                        reached -> MaterialTheme.colorScheme.onSurface
                        else -> KoriTheme.colors.textTertiary
                    },
                    maxLines = 1,
                    softWrap = false
                )
            }
            if (idx < labels.lastIndex) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp)
                        .height(2.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (idx < stepIndex && !rejected) KoriTheme.colors.success
                            else if (rejected) KoriTheme.colors.danger.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        )
                )
            }
        }
    }
}
