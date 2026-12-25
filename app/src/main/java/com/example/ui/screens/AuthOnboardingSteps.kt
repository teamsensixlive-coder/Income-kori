package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.firebase.formatMaskedBdPhone
import com.example.data.prefs.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.localizeDigits

@Composable
fun RegisterInfoStep(
    language: AppLanguage,
    fullName: String,
    onFullNameChange: (String) -> Unit,
    email: String,
    onEmailChange: (String) -> Unit,
    phone: String,
    onPhoneChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    referralCode: String,
    onReferralCodeChange: (String) -> Unit,
    agreedTerms: Boolean,
    onAgreedTermsChange: (Boolean) -> Unit,
    isBusy: Boolean,
    errorMessage: String?,
    onSubmit: () -> Unit,
) {
    val strings = LocalAppStrings.current
    var passwordVisible by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        AuthStepHeader(
            stepNumber = 1,
            totalSteps = 3,
            title = strings.authFlow.step1Title,
            subtitle = strings.authFlow.step1Subtitle,
            language = language
        )

        if (!errorMessage.isNullOrBlank()) {
            AuthStatusBanner(message = errorMessage, isError = true)
        }

        AuthLightField(
            label = strings.authFullName,
            value = fullName,
            onValueChange = onFullNameChange,
            placeholder = strings.authFullNameHint,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier.testTag("register_name_input")
        )

        AuthLightField(
            label = strings.authFlow.gmailLabel,
            value = email,
            onValueChange = onEmailChange,
            placeholder = strings.authFlow.gmailHint,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.testTag("register_email_input")
        )

        AuthLightField(
            label = strings.authFlow.mobileLabel,
            value = phone,
            onValueChange = { raw ->
                if (raw.length <= 11 && raw.all(Char::isDigit)) onPhoneChange(raw)
            },
            placeholder = strings.authFlow.mobileHint,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.testTag("register_phone_input")
        )

        AuthLightField(
            label = strings.authFlow.passwordMinLabel,
            value = password,
            onValueChange = onPasswordChange,
            placeholder = "••••••••",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (passwordVisible) strings.authHidePassword else strings.authShowPassword,
                        tint = AuthPalette.Muted
                    )
                }
            },
            modifier = Modifier.testTag("register_password_input")
        )

        AuthLightField(
            label = strings.authFlow.referralShortLabel,
            value = referralCode,
            onValueChange = { if (it.length <= 20) onReferralCodeChange(it.uppercase()) },
            placeholder = strings.authReferralHint,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
            modifier = Modifier.testTag("register_referral_input")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { onAgreedTermsChange(!agreedTerms) }
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = agreedTerms,
                onCheckedChange = onAgreedTermsChange,
                colors = CheckboxDefaults.colors(
                    checkedColor = AuthPalette.Primary,
                    uncheckedColor = AuthPalette.FieldBorder,
                    checkmarkColor = Color.White
                ),
                modifier = Modifier.testTag("register_terms_checkbox")
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = strings.authFlow.agreeTermsShort,
                style = MaterialTheme.typography.bodyMedium,
                color = AuthPalette.Heading
            )
        }

        Spacer(Modifier.height(4.dp))

        AuthPrimaryPillButton(
            text = strings.authFlow.nextStepBtn,
            onClick = onSubmit,
            isLoading = isBusy,
            testTag = "register_next_button"
        )
    }
}

@Composable
fun VerifyPhoneStep(
    language: AppLanguage,
    phone: String,
    otpCode: String,
    onOtpCodeChange: (String) -> Unit,
    secondsRemaining: Int,
    isBusy: Boolean,
    errorMessage: String?,
    infoMessage: String?,
    onResend: () -> Unit,
    onVerify: () -> Unit,
    onSkip: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val masked = remember(phone) { formatMaskedBdPhone(phone) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        AuthStepHeader(
            stepNumber = 2,
            totalSteps = 3,
            title = strings.authFlow.step2Title,
            subtitle = strings.authFlow.codeSentFormat.format(masked),
            language = language
        )

        if (!errorMessage.isNullOrBlank()) {
            AuthStatusBanner(message = errorMessage, isError = true)
        } else if (!infoMessage.isNullOrBlank()) {
            AuthStatusBanner(message = infoMessage, isError = false)
        }

        AuthLightField(
            label = strings.authFlow.sixDigitCodeLabel,
            value = otpCode,
            onValueChange = { raw ->
                if (raw.length <= 6 && raw.all(Char::isDigit)) onOtpCodeChange(raw)
            },
            placeholder = "------",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.testTag("verify_otp_input")
        )

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            if (secondsRemaining > 0) {
                Text(
                    text = strings.authFlow.resendInFormat.format(localizeDigits(secondsRemaining, language)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AuthPalette.Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                AuthTextAction(
                    text = strings.authFlow.resendCodeBtn,
                    onClick = onResend,
                    color = AuthPalette.Primary,
                    fontWeight = FontWeight.Bold,
                    testTag = "verify_resend_button"
                )
            }
        }

        AuthPrimaryPillButton(
            text = strings.authFlow.verifyBtn,
            onClick = onVerify,
            isLoading = isBusy,
            testTag = "verify_submit_button"
        )

        // Security info card matching mockup
        Surface(
            color = AuthPalette.CardWhite,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, Color(0xFFE7E2F7)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.authFlow.securityCardTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = AuthPalette.Heading
                )
                SecurityBulletRow(strings.authFlow.securityPoint1)
                SecurityBulletRow(strings.authFlow.securityPoint2)
                SecurityBulletRow(strings.authFlow.securityPoint3)
            }
        }

        // Honest skip path when Firebase Phone SMS isn't configured or carrier delays SMS
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            AuthTextAction(
                text = strings.authFlow.skipVerifyBtn,
                onClick = onSkip,
                color = AuthPalette.Muted,
                fontWeight = FontWeight.SemiBold,
                testTag = "verify_skip_button"
            )
        }
    }
}

@Composable
private fun SecurityBulletRow(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            tint = AuthPalette.Heading,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = AuthPalette.Body
        )
    }
}

@Composable
fun PaymentAndPinStep(
    language: AppLanguage,
    selectedMethod: String,
    onSelectMethod: (String) -> Unit,
    accountNumber: String,
    onAccountNumberChange: (String) -> Unit,
    pin: String,
    onPinChange: (String) -> Unit,
    confirmPin: String,
    onConfirmPinChange: (String) -> Unit,
    isBusy: Boolean,
    errorMessage: String?,
    onFinish: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val methods = remember { listOf("bKash", "Nagad", "Rocket") }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        AuthStepHeader(
            stepNumber = 3,
            totalSteps = 3,
            title = strings.authFlow.step3Title,
            subtitle = null,
            language = language
        )

        if (!errorMessage.isNullOrBlank()) {
            AuthStatusBanner(message = errorMessage, isError = true)
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = strings.authFlow.payoutWhereLabel,
                style = MaterialTheme.typography.bodyLarge,
                color = AuthPalette.Body
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                methods.forEach { method ->
                    val isSelected = selectedMethod.equals(method, ignoreCase = true)
                    Surface(
                        color = AuthPalette.CardWhite,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) AuthPalette.Primary else AuthPalette.FieldBorder,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { onSelectMethod(method) }
                            .testTag("payout_chip_${method.lowercase()}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 12.dp)
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = AuthPalette.Heading,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                            }
                            Text(
                                text = method,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = AuthPalette.Heading,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        AuthLightField(
            label = strings.authFlow.accountNumberLabel,
            value = accountNumber,
            onValueChange = { raw ->
                if (raw.length <= 11 && raw.all(Char::isDigit)) onAccountNumberChange(raw)
            },
            placeholder = "01XXXXXXXXX",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.testTag("pin_account_number_input")
        )

        AuthLightField(
            label = strings.authFlow.pin4Label,
            value = pin,
            onValueChange = { raw ->
                if (raw.length <= 4 && raw.all(Char::isDigit)) onPinChange(raw)
            },
            placeholder = "••••",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.testTag("pin_code_input")
        )

        AuthLightField(
            label = strings.authFlow.pinConfirmLabel,
            value = confirmPin,
            onValueChange = { raw ->
                if (raw.length <= 4 && raw.all(Char::isDigit)) onConfirmPinChange(raw)
            },
            placeholder = "••••",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.testTag("pin_confirm_input")
        )

        Spacer(Modifier.height(4.dp))

        AuthPrimaryPillButton(
            text = strings.authFlow.finishSetupBtn,
            onClick = onFinish,
            isLoading = isBusy,
            testTag = "finish_setup_button"
        )
    }
}

@Composable
fun WelcomeCompleteStep(
    onExploreFirstTask: () -> Unit,
) {
    val strings = LocalAppStrings.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(Modifier.height(8.dp))

        Text(
            text = strings.authFlow.welcomeHeading,
            fontSize = 32.sp,
            lineHeight = 38.sp,
            fontWeight = FontWeight.ExtraBold,
            color = AuthPalette.Heading
        )

        Text(
            text = strings.authFlow.welcomeSubtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = AuthPalette.Body
        )

        Spacer(Modifier.height(4.dp))

        WelcomeChecklistCard(
            title = strings.authFlow.welcomeStep1Title,
            subtitle = strings.authFlow.welcomeStep1Desc
        )
        WelcomeChecklistCard(
            title = strings.authFlow.welcomeStep2Title,
            subtitle = strings.authFlow.welcomeStep2Desc
        )
        WelcomeChecklistCard(
            title = strings.authFlow.welcomeStep3Title,
            subtitle = strings.authFlow.welcomeStep3Desc
        )

        Spacer(Modifier.height(8.dp))

        AuthPrimaryPillButton(
            text = strings.authFlow.exploreFirstTaskBtn,
            onClick = onExploreFirstTask,
            testTag = "welcome_first_task_button"
        )
    }
}

@Composable
private fun WelcomeChecklistCard(
    title: String,
    subtitle: String,
) {
    Surface(
        color = AuthPalette.CardWhite,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, Color(0xFFE7E2F7)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(AuthPalette.Primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = AuthPalette.Heading
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AuthPalette.Body
                )
            }
        }
    }
}
