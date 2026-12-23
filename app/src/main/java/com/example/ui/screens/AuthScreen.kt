package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.firebase.onGoogleSignInClicked
import com.example.data.firebase.registerWithEmailPassword
import com.example.data.firebase.sendPasswordReset
import com.example.data.firebase.signInWithEmailPassword
import com.example.data.model.AppBranding
import com.example.data.prefs.AppLanguage
import com.example.ui.components.BrandingImage
import com.example.ui.i18n.LanguageTogglePill
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings

private val AuthBg = Color(0xFF060612)
private val AuthFieldBg = Color(0xFF141428)
private val AuthFieldBorder = Color(0xFF2B2A48)
private val AuthFieldFocus = Color(0xFF7B5CFA)
private val AuthPlaceholder = Color(0xFF70708D)
private val AuthViolet = Color(0xFF6C4DFF)
private val AuthVioletLink = Color(0xFF9E8CFF)
private val AuthErrorBg = Color(0xFF3A1624)
private val AuthErrorText = Color(0xFFFFB2C2)
private val AuthSuccessBg = Color(0xFF11352A)
private val AuthSuccessText = Color(0xFF7AF0BE)

@Composable
fun AuthScreen(
    branding: AppBranding = AppBranding(),
    language: AppLanguage = LocalAppLanguage.current,
    onChangeLanguage: ((AppLanguage) -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    onAuthSuccess: () -> Unit,
    onEnterDemoMode: () -> Unit = {},
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    if (onBack != null) {
        BackHandler(onBack = onBack)
    }

    var isRegisterMode by rememberSaveable { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    // Form state
    var fullName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var referralCode by rememberSaveable { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var acceptedTerms by rememberSaveable { mutableStateOf(false) }

    val resolvedAppTitle = if (branding.appTitle.isBlank() || branding.appTitle == "Income Kori") {
        strings.appName
    } else branding.appTitle
    val resolvedLoginTitle = if (branding.loginTitle.isBlank() || branding.loginTitle == "Welcome back!") {
        strings.authLoginTitle
    } else branding.loginTitle
    val resolvedLoginSubtitle = if (branding.loginSubtitle.isBlank() || branding.loginSubtitle == "Watch ads, complete tasks, and earn rewards") {
        strings.authLoginSubtitle
    } else branding.loginSubtitle
    val resolvedRegisterTitle = if (branding.registerTitle.isBlank() || branding.registerTitle == "Create Account") {
        strings.authRegisterTitle
    } else branding.registerTitle
    val resolvedRegisterSubtitle = if (branding.registerSubtitle.isBlank() || branding.registerSubtitle == "Free registration") {
        strings.authRegisterSubtitle
    } else branding.registerSubtitle

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AuthBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 480.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (onBack != null || onChangeLanguage != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (onBack != null) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("auth_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = strings.back,
                                tint = Color.White
                            )
                        }
                    } else {
                        Spacer(Modifier.size(48.dp))
                    }
                    if (onChangeLanguage != null) {
                        LanguageTogglePill(
                            language = language,
                            onToggle = onChangeLanguage,
                            darkStyle = true
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = isRegisterMode,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "auth_hero_card"
            ) { registerMode ->
                AuthHeroCard(
                    appTitle = resolvedAppTitle,
                    title = if (registerMode) resolvedRegisterTitle else resolvedLoginTitle,
                    subtitle = if (registerMode) resolvedRegisterSubtitle else resolvedLoginSubtitle,
                    logoImage = branding.logoImage,
                    showLogoImage = branding.showLogoImage,
                    bannerImage = if (registerMode) {
                        branding.registerBannerImage.ifBlank { branding.loginBannerImage }
                    } else {
                        branding.loginBannerImage
                    },
                    showBanner = if (registerMode) {
                        branding.registerShowBanner || (branding.registerBannerImage.isBlank() && branding.loginShowBanner)
                    } else {
                        branding.loginShowBanner
                    },
                    bannerOpacity = branding.loginBannerOpacity.toFloat().coerceIn(0.05f, 1.0f)
                )
            }

            Spacer(Modifier.height(22.dp))

            AnimatedVisibility(visible = errorMessage != null) {
                Surface(
                    color = AuthErrorBg,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AuthErrorText.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp)
                ) {
                    Text(
                        text = errorMessage.orEmpty(),
                        color = AuthErrorText,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    )
                }
            }

            AnimatedVisibility(visible = infoMessage != null) {
                Surface(
                    color = AuthSuccessBg,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AuthSuccessText.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp)
                ) {
                    Text(
                        text = infoMessage.orEmpty(),
                        color = AuthSuccessText,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    )
                }
            }

            if (isRegisterMode) {
                // Full Name
                AuthLabeledField(
                    label = strings.authFullName,
                    value = fullName,
                    onValueChange = { if (it.length <= 80) fullName = it },
                    placeholder = strings.authFullNameHint,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier.testTag("register_name_input")
                )
                Spacer(Modifier.height(14.dp))
            }

            // Email
            AuthLabeledField(
                label = strings.authEmail,
                value = email,
                onValueChange = { if (it.length <= 120) email = it },
                placeholder = strings.authEmailHint,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier.testTag(if (isRegisterMode) "register_email_input" else "login_email_input")
            )

            Spacer(Modifier.height(14.dp))

            // Password
            AuthLabeledField(
                label = strings.authPassword,
                value = password,
                onValueChange = { if (it.length <= 128) password = it },
                placeholder = strings.authPasswordHint,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = if (isRegisterMode) ImeAction.Next else ImeAction.Done
                ),
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (passwordVisible) strings.authHidePassword else strings.authShowPassword,
                            tint = AuthPlaceholder
                        )
                    }
                },
                modifier = Modifier.testTag(if (isRegisterMode) "register_password_input" else "login_password_input")
            )

            if (isRegisterMode) {
                Spacer(Modifier.height(14.dp))
                AuthLabeledField(
                    label = strings.authReferralOptional,
                    value = referralCode,
                    onValueChange = { input ->
                        val cleaned = input.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }
                        if (cleaned.length <= 20) referralCode = cleaned
                    },
                    placeholder = strings.authReferralHint,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Done
                    ),
                    modifier = Modifier.testTag("register_referral_input")
                )

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { acceptedTerms = !acceptedTerms },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = acceptedTerms,
                        onCheckedChange = { acceptedTerms = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = AuthViolet,
                            uncheckedColor = Color.White.copy(alpha = 0.85f),
                            checkmarkColor = Color.White
                        ),
                        modifier = Modifier.testTag("register_terms_checkbox")
                    )
                    Text(
                        text = strings.authAgreeTerms,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }

                Spacer(Modifier.height(14.dp))

                Button(
                    onClick = {
                        errorMessage = null
                        infoMessage = null
                        if (!acceptedTerms) {
                            errorMessage = strings.authTermsRequiredError
                            return@Button
                        }
                        isLoading = true
                        registerWithEmailPassword(
                            fullName = fullName,
                            email = email,
                            password = password,
                            referralCode = referralCode,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isLoading = false
                                errorMessage = msg
                            },
                            scope = scope
                        )
                    },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AuthViolet,
                        contentColor = Color.White,
                        disabledContainerColor = AuthViolet.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("register_submit_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Text(
                            text = strings.register,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                AuthModeSwitchText(
                    prefix = strings.authHaveAccount,
                    action = strings.login,
                    onClick = {
                        errorMessage = null
                        infoMessage = null
                        isRegisterMode = false
                    },
                    testTag = "switch_to_login_button"
                )
            } else {
                // Forgot password link
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = {
                            errorMessage = null
                            infoMessage = null
                            isLoading = true
                            sendPasswordReset(
                                email = email,
                                onSuccess = { msg ->
                                    isLoading = false
                                    infoMessage = msg
                                },
                                onError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                scope = scope
                            )
                        },
                        enabled = !isLoading,
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("forgot_password_button")
                    ) {
                        Text(
                            text = strings.authForgotPassword,
                            style = MaterialTheme.typography.bodyMedium,
                            color = AuthVioletLink,
                            textDecoration = TextDecoration.Underline,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                // Primary Login button
                Button(
                    onClick = {
                        errorMessage = null
                        infoMessage = null
                        isLoading = true
                        signInWithEmailPassword(
                            email = email,
                            password = password,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isLoading = false
                                errorMessage = msg
                            },
                            scope = scope
                        )
                    },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AuthViolet,
                        contentColor = Color.White,
                        disabledContainerColor = AuthViolet.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("login_submit_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Text(
                            text = strings.login,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Google Sign-In button matching mockup
                OutlinedButton(
                    onClick = {
                        errorMessage = null
                        infoMessage = null
                        isLoading = true
                        val credentialManager = CredentialManager.create(context)
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isLoading = false
                                errorMessage = msg
                            },
                            scope = scope,
                            onAuthCancelled = {
                                isLoading = false
                            }
                        )
                    },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, AuthFieldBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = AuthFieldBg,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("google_sign_in_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "G",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = strings.authContinueGoogle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                AuthModeSwitchText(
                    prefix = strings.authNoAccount,
                    action = strings.register,
                    onClick = {
                        errorMessage = null
                        infoMessage = null
                        isRegisterMode = true
                    },
                    testTag = "switch_to_register_button"
                )
            }

            Spacer(Modifier.height(14.dp))

            TextButton(
                onClick = { if (onBack != null) onBack() else onEnterDemoMode() },
                enabled = !isLoading,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("explore_demo_mode_button")
            ) {
                Text(
                    text = strings.authExplorePreview,
                    style = MaterialTheme.typography.labelLarge,
                    color = AuthPlaceholder,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
fun AuthHeroCard(
    appTitle: String,
    title: String,
    subtitle: String,
    logoImage: String,
    showLogoImage: Boolean,
    bannerImage: String,
    showBanner: Boolean,
    bannerOpacity: Float,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 166.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF3A1FB0),
                        Color(0xFF5D3BE0),
                        Color(0xFF7756FA)
                    ),
                    start = Offset(0f, 300f),
                    end = Offset(900f, 0f)
                )
            )
    ) {
        // Custom Income Kori banner artwork (admin-editable) blended smoothly with left-side scrim for crisp white text
        if (showBanner) {
            BrandingImage(
                source = bannerImage,
                fallbackRes = R.drawable.auth_hero_banner_1798049466267,
                contentDescription = "Income Kori banner artwork",
                contentScale = ContentScale.Crop,
                alpha = bannerOpacity.coerceIn(0.05f, 1.0f),
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xA624117A),
                                Color(0x404B2BC7),
                                Color.Transparent
                            )
                        )
                    )
            )
        } else {
            // Top-right soft radial highlight when banner image is disabled
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0x66A993FF),
                                Color.Transparent
                            ),
                            center = Offset(780f, 60f),
                            radius = 480f
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth(if (showBanner) 0.70f else 1f)
                .padding(start = 22.dp, top = 22.dp, bottom = 22.dp, end = if (showBanner) 8.dp else 22.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (showLogoImage) {
                    BrandingImage(
                        source = logoImage,
                        fallbackRes = R.drawable.ic_incomekori_logo_1798034291347,
                        contentDescription = "$appTitle logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(Modifier.width(8.dp))
                } else {
                    Text(
                        text = "৳",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = appTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(18.dp))

            Text(
                text = title,
                fontSize = 28.sp,
                lineHeight = 33.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFEEE9FF),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AuthLabeledField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardOptions: KeyboardOptions,
    modifier: Modifier = Modifier,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = placeholder,
                    color = AuthPlaceholder,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = keyboardOptions,
            visualTransformation = visualTransformation,
            trailingIcon = trailingIcon,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = AuthFieldBg,
                unfocusedContainerColor = AuthFieldBg,
                focusedBorderColor = AuthFieldFocus,
                unfocusedBorderColor = AuthFieldBorder,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                cursorColor = AuthVioletLink
            ),
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
        )
    }
}

@Composable
private fun AuthModeSwitchText(
    prefix: String,
    action: String,
    onClick: () -> Unit,
    testTag: String,
) {
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = Color(0xFFA0A0B8))) {
                    append(prefix)
                }
                withStyle(
                    SpanStyle(
                        color = AuthVioletLink,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = TextDecoration.Underline
                    )
                ) {
                    append(action)
                }
            },
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
