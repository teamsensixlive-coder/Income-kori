package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.prefs.AppLanguage
import com.example.ui.components.BrandingImage
import com.example.ui.i18n.LanguageTogglePill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.localizeDigits

// Light-lavender palette matching the attached Auth & Onboarding designs
object AuthPalette {
    val Background = Color(0xFFF5F3FC)
    val CardWhite = Color(0xFFFFFFFF)
    val Primary = Color(0xFF5235D8)
    val PrimaryDark = Color(0xFF4328C2)
    val PrimarySoft = Color(0xFFECE8FC)
    val Heading = Color(0xFF1B1633)
    val Body = Color(0xFF4E4866)
    val Muted = Color(0xFF7B7496)
    val FieldBorder = Color(0xFF938DAB)
    val ErrorBg = Color(0xFFFFEFEF)
    val ErrorText = Color(0xFFB42318)
    val ErrorBorder = Color(0xFFF5B7B1)
    val SuccessBg = Color(0xFFECFDF3)
    val SuccessText = Color(0xFF067647)
    val SuccessBorder = Color(0xFFA6F4C5)
}

@Composable
fun AuthTopBar(
    language: AppLanguage,
    onChangeLanguage: (AppLanguage) -> Unit,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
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
                    tint = AuthPalette.Heading
                )
            }
        } else {
            Spacer(Modifier.size(48.dp))
        }
        LanguageTogglePill(
            language = language,
            onToggle = onChangeLanguage,
            darkStyle = false
        )
    }
}

@Composable
fun AuthVioletIconBadge(
    logoImage: String,
    showLogoImage: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(66.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(AuthPalette.Primary),
        contentAlignment = Alignment.Center
    ) {
        if (showLogoImage && logoImage.isNotBlank()) {
            BrandingImage(
                source = logoImage,
                fallbackRes = R.drawable.ic_incomekori_logo_1798034291347,
                contentDescription = "Income Kori logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(66.dp)
                    .clip(RoundedCornerShape(20.dp))
            )
        } else {
            Text(
                text = "৳",
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
        }
    }
}

@Composable
fun AuthStepHeader(
    stepNumber: Int,
    totalSteps: Int,
    title: String,
    language: AppLanguage,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = AuthPalette.PrimarySoft,
                shape = CircleShape
            ) {
                Box(
                    modifier = Modifier.size(38.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${localizeDigits(stepNumber, language)}.",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = AuthPalette.Primary
                    )
                }
            }
            Text(
                text = title,
                fontSize = 26.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                color = AuthPalette.Heading,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (idx in 1..totalSteps) {
                val active = idx <= stepNumber
                Box(
                    modifier = Modifier
                        .height(5.dp)
                        .width(if (idx == stepNumber) 28.dp else 14.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (active) AuthPalette.Primary else Color(0xFFD6D0EE))
                )
            }
        }
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(14.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = AuthPalette.Body
            )
        }
    }
}

@Composable
fun AuthLightField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    modifier: Modifier = Modifier,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = AuthPalette.Heading,
            modifier = Modifier.padding(bottom = 7.dp)
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = placeholder,
                    color = AuthPalette.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            singleLine = true,
            isError = isError,
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = keyboardOptions,
            visualTransformation = visualTransformation,
            trailingIcon = trailingIcon,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = AuthPalette.CardWhite,
                unfocusedContainerColor = AuthPalette.CardWhite,
                errorContainerColor = AuthPalette.CardWhite,
                focusedBorderColor = AuthPalette.Primary,
                unfocusedBorderColor = AuthPalette.FieldBorder,
                errorBorderColor = AuthPalette.ErrorText,
                focusedTextColor = AuthPalette.Heading,
                unfocusedTextColor = AuthPalette.Heading,
                cursorColor = AuthPalette.Primary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
        )
    }
}

@Composable
fun AuthPrimaryPillButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = AuthPalette.Primary,
            contentColor = Color.White,
            disabledContainerColor = AuthPalette.Primary.copy(alpha = 0.55f),
            disabledContentColor = Color.White.copy(alpha = 0.85f)
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .testTag(testTag)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Text(
                text = text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AuthOutlinedPillButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled && !isLoading,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.5.dp, AuthPalette.Primary),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = AuthPalette.CardWhite,
            contentColor = AuthPalette.Primary
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .testTag(testTag)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = AuthPalette.Primary,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Text(
                text = text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AuthStatusBanner(
    message: String,
    isError: Boolean,
    modifier: Modifier = Modifier,
) {
    val bg = if (isError) AuthPalette.ErrorBg else AuthPalette.SuccessBg
    val border = if (isError) AuthPalette.ErrorBorder else AuthPalette.SuccessBorder
    val fg = if (isError) AuthPalette.ErrorText else AuthPalette.SuccessText
    val icon = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle

    Surface(
        color = bg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, border),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = fg
            )
        }
    }
}

@Composable
fun AuthTextAction(
    text: String,
    onClick: () -> Unit,
    color: Color = AuthPalette.Body,
    fontWeight: FontWeight = FontWeight.Medium,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = fontWeight,
            color = color
        )
    }
}

/**
 * Preserved hero card used by AdminBrandingTab preview.
 */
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
