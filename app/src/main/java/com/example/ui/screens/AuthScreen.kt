package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.config.AppDefaults
import com.example.data.firebase.IncomeKoriRepository
import com.example.data.firebase.launchBiometricPrompt
import com.example.data.firebase.normalizeBangladeshPhone
import com.example.data.firebase.onGoogleSignInClicked
import com.example.data.firebase.registerWithEmailPassword
import com.example.data.firebase.sendPasswordReset
import com.example.data.firebase.signInWithEmailPassword
import com.example.data.firebase.startPhoneVerification
import com.example.data.firebase.verifyPhoneOtpCode
import com.example.data.model.AppBranding
import com.example.data.prefs.AppLanguage
import com.example.data.prefs.SecurityPreferences
import com.example.ui.i18n.LocalAppStrings
import com.google.firebase.Firebase
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class AuthFlowStep {
    LOGIN,
    REGISTER_INFO,
    REGISTER_VERIFY,
    REGISTER_PAYMENT_PIN,
    WELCOME,
}

@Composable
fun AuthScreen(
    branding: AppBranding = AppBranding(),
    language: AppLanguage = AppLanguage.ENGLISH,
    onChangeLanguage: (AppLanguage) -> Unit = {},
    onBack: (() -> Unit)? = null,
    onStartOnboarding: () -> Unit = {},
    onAuthSuccess: () -> Unit,
    onFinishOnboarding: (openFirstTask: Boolean) -> Unit = { onAuthSuccess() },
    onEnterDemoMode: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val securityPrefs = remember(context) { SecurityPreferences(context.applicationContext) }

    var step by remember { mutableStateOf(AuthFlowStep.LOGIN) }
    var isBusy by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    // Login state
    var loginIdentifier by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var loginPasswordVisible by remember { mutableStateOf(false) }

    // Register Step 1 state
    var regFullName by remember { mutableStateOf("") }
    var regEmail by remember { mutableStateOf("") }
    var regPhone by remember { mutableStateOf("") }
    var regPassword by remember { mutableStateOf("") }
    var regReferral by remember { mutableStateOf("") }
    var regAgreedTerms by remember { mutableStateOf(false) }

    // Verify Step 2 state
    var otpCode by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var resendSeconds by remember { mutableIntStateOf(45) }
    var phoneVerified by remember { mutableStateOf(false) }

    // Payment & PIN Step 3 state
    var payoutMethod by remember { mutableStateOf("bKash") }
    var payoutNumber by remember { mutableStateOf("") }
    var pinCode by remember { mutableStateOf("") }
    var pinConfirm by remember { mutableStateOf("") }

    // Live 45s countdown while on Verify step
    LaunchedEffect(step, resendSeconds) {
        if (step == AuthFlowStep.REGISTER_VERIFY && resendSeconds > 0) {
            delay(1000L)
            resendSeconds -= 1
        }
    }

    // Handle Android Back cleanly across steps
    BackHandler(enabled = true) {
        errorMessage = null
        infoMessage = null
        when (step) {
            AuthFlowStep.LOGIN -> onBack?.invoke()
            AuthFlowStep.REGISTER_INFO -> step = AuthFlowStep.LOGIN
            AuthFlowStep.REGISTER_VERIFY -> step = AuthFlowStep.REGISTER_INFO
            AuthFlowStep.REGISTER_PAYMENT_PIN -> step = AuthFlowStep.REGISTER_VERIFY
            AuthFlowStep.WELCOME -> onFinishOnboarding(false)
        }
    }

    fun requestOtpSms(forceResend: Boolean) {
        isBusy = true
        errorMessage = null
        infoMessage = null
        startPhoneVerification(
            context = context,
            phoneRaw = regPhone,
            resendToken = if (forceResend) resendToken else null,
            onCodeSent = { vid, token ->
                verificationId = vid
                resendToken = token
                resendSeconds = 45
                isBusy = false
                infoMessage = strings.authFlow.otpSentNotice
            },
            onAutoVerified = {
                phoneVerified = true
                isBusy = false
                payoutNumber = payoutNumber.ifBlank { regPhone }
                step = AuthFlowStep.REGISTER_PAYMENT_PIN
            },
            onError = { msg ->
                isBusy = false
                errorMessage = msg
            },
            scope = scope
        )
    }

    fun handleGoogleLogin() {
        isBusy = true
        errorMessage = null
        infoMessage = null
        val credentialManager = CredentialManager.create(context)
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isBusy = false
                scope.launch {
                    securityPrefs.saveLastEmail(Firebase.auth.currentUser?.email.orEmpty())
                }
                onAuthSuccess()
            },
            onAuthError = { msg ->
                isBusy = false
                errorMessage = msg
            },
            onAuthCancelled = {
                isBusy = false
            },
            scope = scope
        )
    }

    fun handleEmailOrMobileLogin() {
        val raw = loginIdentifier.trim()
        errorMessage = null
        infoMessage = null

        if (raw.isEmpty()) {
            errorMessage = strings.authFlow.phoneLoginHintError
            return
        }
        val looksLikePhone = raw.all { it.isDigit() || it == '+' || it == '-' || it == ' ' } &&
            normalizeBangladeshPhone(raw) != null
        if (looksLikePhone) {
            errorMessage = strings.authFlow.phoneLoginHintError
            return
        }

        isBusy = true
        signInWithEmailPassword(
            email = raw,
            password = loginPassword,
            onAuthSuccess = {
                isBusy = false
                scope.launch {
                    securityPrefs.saveLastEmail(raw)
                }
                onAuthSuccess()
            },
            onAuthError = { msg ->
                isBusy = false
                errorMessage = msg
            },
            scope = scope
        )
    }

    fun handleFingerprintLogin() {
        errorMessage = null
        infoMessage = null
        if (Firebase.auth.currentUser == null) {
            errorMessage = strings.authFlow.fingerprintNoAccount
            return
        }
        launchBiometricPrompt(
            context = context,
            title = strings.authFlow.fingerprintTitle,
            subtitle = strings.authFlow.fingerprintSubtitle,
            cancelLabel = strings.cancel,
            onSuccess = {
                onAuthSuccess()
            },
            onError = { msg ->
                errorMessage = msg
            }
        )
    }

    fun handleRegisterStep1Submit() {
        errorMessage = null
        infoMessage = null
        val cleanName = regFullName.trim()
        val cleanEmail = regEmail.trim()
        val cleanPhone = regPhone.trim()

        if (cleanName.length < 2) {
            errorMessage = if (language == AppLanguage.BANGLA) {
                "অনুগ্রহ করে আপনার পুরো নাম লিখুন।"
            } else {
                "Please enter your full name (at least 2 characters)."
            }
            return
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            errorMessage = if (language == AppLanguage.BANGLA) {
                "সঠিক Gmail ঠিকানা লিখুন।"
            } else {
                "Please enter a valid Gmail address."
            }
            return
        }
        if (!AppDefaults.BD_PHONE_REGEX.matches(cleanPhone)) {
            errorMessage = strings.phoneErrorMsg
            return
        }
        if (regPassword.length < 8) {
            errorMessage = if (language == AppLanguage.BANGLA) {
                "পাসওয়ার্ড কমপক্ষে ৮ অক্ষরের হতে হবে।"
            } else {
                "Password must be at least 8 characters."
            }
            return
        }
        if (!regAgreedTerms) {
            errorMessage = strings.authTermsRequiredError
            return
        }

        // Keep AuthScreen mounted across Steps 2, 3, and Welcome when FirebaseAuth flips non-null.
        onStartOnboarding()
        isBusy = true
        registerWithEmailPassword(
            fullName = cleanName,
            email = cleanEmail,
            password = regPassword,
            referralCode = regReferral,
            onAuthSuccess = {
                isBusy = false
                payoutNumber = cleanPhone
                scope.launch {
                    securityPrefs.saveLastEmail(cleanEmail)
                    withContext(Dispatchers.IO) {
                        try {
                            val dbId = context.getString(R.string.firestore_database_id)
                            val repo = IncomeKoriRepository(FirebaseFirestore.getInstance(dbId))
                            repo.syncOnboardingProfile(
                                fullName = cleanName,
                                phone = cleanPhone,
                                referredByCode = regReferral
                            )
                        } catch (_: Exception) {
                            // Profile sync retries inside AuthenticatedIncomeKoriApp
                        }
                    }
                }
                resendSeconds = 45
                step = AuthFlowStep.REGISTER_VERIFY
                requestOtpSms(forceResend = false)
            },
            onAuthError = { msg ->
                isBusy = false
                errorMessage = msg
            },
            scope = scope
        )
    }

    fun handleVerifyOtpSubmit() {
        val vid = verificationId
        if (vid.isNullOrBlank()) {
            errorMessage = if (language == AppLanguage.BANGLA) {
                "এখনো SMS কোড আসেনি। আবার পাঠান অথবা নিচে থেকে পরে যাচাই করুন।"
            } else {
                "No SMS verification session active. Resend code or tap Verify later below."
            }
            return
        }
        isBusy = true
        errorMessage = null
        infoMessage = null
        verifyPhoneOtpCode(
            verificationId = vid,
            smsCode = otpCode,
            onSuccess = {
                isBusy = false
                phoneVerified = true
                payoutNumber = payoutNumber.ifBlank { regPhone }
                step = AuthFlowStep.REGISTER_PAYMENT_PIN
            },
            onError = { msg ->
                isBusy = false
                errorMessage = msg
            },
            scope = scope
        )
    }

    fun handleFinishPaymentAndPin() {
        errorMessage = null
        infoMessage = null
        val cleanAccount = payoutNumber.trim()
        if (!AppDefaults.BD_PHONE_REGEX.matches(cleanAccount)) {
            errorMessage = strings.phoneErrorMsg
            return
        }
        if (pinCode.length != 4 || !pinCode.all(Char::isDigit)) {
            errorMessage = strings.authFlow.pinLengthError
            return
        }
        if (pinCode != pinConfirm) {
            errorMessage = strings.authFlow.pinMismatchError
            return
        }
        isBusy = true
        scope.launch {
            securityPrefs.saveOnboardingSetup(
                payoutMethod = payoutMethod,
                payoutNumber = cleanAccount,
                rawPin = pinCode,
                verifiedPhone = if (phoneVerified) regPhone else "",
                email = regEmail.trim()
            )
            withContext(Dispatchers.IO) {
                try {
                    val dbId = context.getString(R.string.firestore_database_id)
                    val repo = IncomeKoriRepository(FirebaseFirestore.getInstance(dbId))
                    repo.syncOnboardingProfile(
                        fullName = regFullName.trim(),
                        phone = cleanAccount,
                        referredByCode = regReferral
                    )
                } catch (_: Exception) {
                    // Non-blocking; retried in main app
                }
            }
            isBusy = false
            step = AuthFlowStep.WELCOME
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AuthPalette.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
        ) {
            AuthTopBar(
                language = language,
                onChangeLanguage = onChangeLanguage,
                onBack = when (step) {
                    AuthFlowStep.LOGIN -> onBack
                    AuthFlowStep.REGISTER_INFO -> {
                        {
                            errorMessage = null
                            step = AuthFlowStep.LOGIN
                        }
                    }
                    AuthFlowStep.REGISTER_VERIFY -> {
                        {
                            errorMessage = null
                            infoMessage = null
                            step = AuthFlowStep.REGISTER_INFO
                        }
                    }
                    AuthFlowStep.REGISTER_PAYMENT_PIN -> {
                        {
                            errorMessage = null
                            step = AuthFlowStep.REGISTER_VERIFY
                        }
                    }
                    AuthFlowStep.WELCOME -> null
                }
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 8.dp)
            ) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "auth_step_transition"
                ) { activeStep ->
                    when (activeStep) {
                        AuthFlowStep.LOGIN -> {
                            LoginStepContent(
                                branding = branding,
                                identifier = loginIdentifier,
                                onIdentifierChange = { loginIdentifier = it },
                                password = loginPassword,
                                onPasswordChange = { loginPassword = it },
                                passwordVisible = loginPasswordVisible,
                                onTogglePassword = { loginPasswordVisible = !loginPasswordVisible },
                                isBusy = isBusy,
                                errorMessage = errorMessage,
                                infoMessage = infoMessage,
                                onGoogleClick = ::handleGoogleLogin,
                                onForgotPassword = {
                                    errorMessage = null
                                    infoMessage = null
                                    isBusy = true
                                    sendPasswordReset(
                                        email = loginIdentifier,
                                        onSuccess = { msg ->
                                            isBusy = false
                                            infoMessage = msg
                                        },
                                        onError = { msg ->
                                            isBusy = false
                                            errorMessage = msg
                                        },
                                        scope = scope
                                    )
                                },
                                onLoginClick = ::handleEmailOrMobileLogin,
                                onFingerprintClick = ::handleFingerprintLogin,
                                onGoRegister = {
                                    errorMessage = null
                                    infoMessage = null
                                    step = AuthFlowStep.REGISTER_INFO
                                }
                            )
                        }

                        AuthFlowStep.REGISTER_INFO -> {
                            RegisterInfoStep(
                                language = language,
                                fullName = regFullName,
                                onFullNameChange = { regFullName = it },
                                email = regEmail,
                                onEmailChange = { regEmail = it },
                                phone = regPhone,
                                onPhoneChange = { regPhone = it },
                                password = regPassword,
                                onPasswordChange = { regPassword = it },
                                referralCode = regReferral,
                                onReferralCodeChange = { regReferral = it },
                                agreedTerms = regAgreedTerms,
                                onAgreedTermsChange = { regAgreedTerms = it },
                                isBusy = isBusy,
                                errorMessage = errorMessage,
                                onSubmit = ::handleRegisterStep1Submit
                            )
                        }

                        AuthFlowStep.REGISTER_VERIFY -> {
                            VerifyPhoneStep(
                                language = language,
                                phone = regPhone,
                                otpCode = otpCode,
                                onOtpCodeChange = { otpCode = it },
                                secondsRemaining = resendSeconds,
                                isBusy = isBusy,
                                errorMessage = errorMessage,
                                infoMessage = infoMessage,
                                onResend = { requestOtpSms(forceResend = true) },
                                onVerify = ::handleVerifyOtpSubmit,
                                onSkip = {
                                    errorMessage = null
                                    infoMessage = null
                                    payoutNumber = payoutNumber.ifBlank { regPhone }
                                    step = AuthFlowStep.REGISTER_PAYMENT_PIN
                                }
                            )
                        }

                        AuthFlowStep.REGISTER_PAYMENT_PIN -> {
                            PaymentAndPinStep(
                                language = language,
                                selectedMethod = payoutMethod,
                                onSelectMethod = { payoutMethod = it },
                                accountNumber = payoutNumber,
                                onAccountNumberChange = { payoutNumber = it },
                                pin = pinCode,
                                onPinChange = { pinCode = it },
                                confirmPin = pinConfirm,
                                onConfirmPinChange = { pinConfirm = it },
                                isBusy = isBusy,
                                errorMessage = errorMessage,
                                onFinish = ::handleFinishPaymentAndPin
                            )
                        }

                        AuthFlowStep.WELCOME -> {
                            WelcomeCompleteStep(
                                onExploreFirstTask = {
                                    onFinishOnboarding(true)
                                }
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun LoginStepContent(
    branding: AppBranding,
    identifier: String,
    onIdentifierChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    passwordVisible: Boolean,
    onTogglePassword: () -> Unit,
    isBusy: Boolean,
    errorMessage: String?,
    infoMessage: String?,
    onGoogleClick: () -> Unit,
    onForgotPassword: () -> Unit,
    onLoginClick: () -> Unit,
    onFingerprintClick: () -> Unit,
    onGoRegister: () -> Unit,
) {
    val strings = LocalAppStrings.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = strings.authLoginTitle,
            fontSize = 30.sp,
            lineHeight = 36.sp,
            fontWeight = FontWeight.ExtraBold,
            color = AuthPalette.Heading
        )

        AuthVioletIconBadge(
            logoImage = branding.logoImage,
            showLogoImage = branding.showLogoImage && branding.logoImage.isNotBlank()
        )

        Spacer(Modifier.height(2.dp))

        if (!errorMessage.isNullOrBlank()) {
            AuthStatusBanner(message = errorMessage, isError = true)
        } else if (!infoMessage.isNullOrBlank()) {
            AuthStatusBanner(message = infoMessage, isError = false)
        }

        AuthOutlinedPillButton(
            text = strings.authContinueGoogle,
            onClick = onGoogleClick,
            enabled = !isBusy,
            testTag = "google_signin_button"
        )

        Text(
            text = strings.authFlow.orDivider,
            style = MaterialTheme.typography.bodyMedium,
            color = AuthPalette.Muted,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp)
        )

        AuthLightField(
            label = strings.authFlow.mobileOrEmailLabel,
            value = identifier,
            onValueChange = onIdentifierChange,
            placeholder = strings.authFlow.mobileOrEmailHint,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.testTag("login_identifier_input")
        )

        AuthLightField(
            label = strings.authPassword,
            value = password,
            onValueChange = onPasswordChange,
            placeholder = "••••••••",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = onTogglePassword) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (passwordVisible) strings.authHidePassword else strings.authShowPassword,
                        tint = AuthPalette.Muted
                    )
                }
            },
            modifier = Modifier.testTag("login_password_input")
        )

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            AuthTextAction(
                text = strings.authForgotPassword,
                onClick = onForgotPassword,
                color = AuthPalette.Muted,
                fontWeight = FontWeight.Medium,
                testTag = "forgot_password_button"
            )
        }

        AuthPrimaryPillButton(
            text = strings.login,
            onClick = onLoginClick,
            isLoading = isBusy,
            testTag = "login_submit_button"
        )

        AuthOutlinedPillButton(
            text = strings.authFlow.fingerprintBtn,
            onClick = onFingerprintClick,
            enabled = !isBusy,
            testTag = "fingerprint_login_button"
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onGoRegister)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("switch_to_register_button"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = AuthPalette.Body)) {
                        append(strings.authNoAccount)
                    }
                    withStyle(SpanStyle(color = AuthPalette.Heading, fontWeight = FontWeight.Bold)) {
                        append(strings.authFlow.newCreateAccount)
                    }
                },
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }
    }
}
