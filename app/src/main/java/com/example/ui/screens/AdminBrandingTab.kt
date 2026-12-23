package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppBranding
import com.example.ui.components.BrandingImage
import com.example.ui.components.GradientActionButton
import com.example.ui.components.KoriCard
import com.example.ui.components.encodeUriToDataUrl
import com.example.ui.components.isValidBrandingUrlOrData
import com.example.ui.theme.KoriTheme
import kotlinx.coroutines.launch

private enum class BrandingSlot(val label: String, val maxDim: Int) {
    LOGO("App Logo", 256),
    LOGIN_BANNER("Login Card Banner", 640),
    REGISTER_BANNER("Register Card Banner", 640),
    HOME_BANNER("Home Hero Banner", 640),
    REFERRAL_BANNER("Referral Hero Banner", 640),
}

@Composable
fun AdminBrandingTab(
    branding: AppBranding,
    isBusy: Boolean,
    onSaveBranding: (AppBranding) -> Unit,
    onPostMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var previewMode by remember { mutableIntStateOf(0) } // 0 = Login, 1 = Register
    var appTitle by remember(branding) { mutableStateOf(branding.appTitle) }
    var loginTitle by remember(branding) { mutableStateOf(branding.loginTitle) }
    var loginSubtitle by remember(branding) { mutableStateOf(branding.loginSubtitle) }
    var registerTitle by remember(branding) { mutableStateOf(branding.registerTitle) }
    var registerSubtitle by remember(branding) { mutableStateOf(branding.registerSubtitle) }
    var logoImage by remember(branding) { mutableStateOf(branding.logoImage) }
    var showLogoImage by remember(branding) { mutableStateOf(branding.showLogoImage) }
    var loginBannerImage by remember(branding) { mutableStateOf(branding.loginBannerImage) }
    var loginShowBanner by remember(branding) { mutableStateOf(branding.loginShowBanner) }
    var loginBannerOpacity by remember(branding) { mutableDoubleStateOf(branding.loginBannerOpacity.coerceIn(0.05, 1.0)) }
    var registerBannerImage by remember(branding) { mutableStateOf(branding.registerBannerImage) }
    var registerShowBanner by remember(branding) { mutableStateOf(branding.registerShowBanner) }
    var homeHeroBanner by remember(branding) { mutableStateOf(branding.homeHeroBanner) }
    var referralHeroBanner by remember(branding) { mutableStateOf(branding.referralHeroBanner) }

    var activePickerSlot by remember { mutableStateOf<BrandingSlot?>(null) }
    var urlDialogSlot by remember { mutableStateOf<BrandingSlot?>(null) }
    var isProcessingImage by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val slot = activePickerSlot ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult
        isProcessingImage = true
        scope.launch {
            val result = encodeUriToDataUrl(
                context = context,
                uri = uri,
                maxDimension = slot.maxDim,
                initialQuality = if (slot == BrandingSlot.LOGO) 82 else 74
            )
            isProcessingImage = false
            result.fold(
                onSuccess = { dataUrl ->
                    when (slot) {
                        BrandingSlot.LOGO -> {
                            logoImage = dataUrl
                            showLogoImage = true
                        }
                        BrandingSlot.LOGIN_BANNER -> {
                            loginBannerImage = dataUrl
                            loginShowBanner = true
                        }
                        BrandingSlot.REGISTER_BANNER -> {
                            registerBannerImage = dataUrl
                            registerShowBanner = true
                        }
                        BrandingSlot.HOME_BANNER -> homeHeroBanner = dataUrl
                        BrandingSlot.REFERRAL_BANNER -> referralHeroBanner = dataUrl
                    }
                    onPostMessage("${slot.label} loaded! Tap Publish Changes to apply live.")
                },
                onFailure = { err ->
                    onPostMessage(err.message ?: "Unable to process selected image.")
                }
            )
        }
    }

    fun launchPicker(slot: BrandingSlot) {
        activePickerSlot = slot
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    fun currentDraft() = AppBranding(
        appTitle = appTitle.trim().ifBlank { "Income Kori" },
        loginTitle = loginTitle.trim().ifBlank { "Welcome back!" },
        loginSubtitle = loginSubtitle.trim(),
        registerTitle = registerTitle.trim().ifBlank { "Create Account" },
        registerSubtitle = registerSubtitle.trim(),
        logoImage = logoImage.trim(),
        showLogoImage = showLogoImage,
        loginBannerImage = loginBannerImage.trim(),
        loginShowBanner = loginShowBanner,
        loginBannerOpacity = loginBannerOpacity.coerceIn(0.05, 1.0),
        registerBannerImage = registerBannerImage.trim(),
        registerShowBanner = registerShowBanner,
        homeHeroBanner = homeHeroBanner.trim(),
        referralHeroBanner = referralHeroBanner.trim(),
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Live Hero Preview Card
        item {
            KoriCard(contentPadding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Live Auth Preview",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(modifier = Modifier.padding(3.dp)) {
                            listOf("Login", "Register").forEachIndexed { idx, label ->
                                val selected = previewMode == idx
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 40.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { previewMode = idx }
                                        .padding(horizontal = 2.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) MaterialTheme.colorScheme.primary else KoriTheme.colors.textSecondary,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF060612))
                        .padding(10.dp)
                ) {
                    val isReg = previewMode == 1
                    AuthHeroCard(
                        appTitle = appTitle.ifBlank { "Income Kori" },
                        title = if (isReg) registerTitle.ifBlank { "Create Account" } else loginTitle.ifBlank { "Welcome back!" },
                        subtitle = if (isReg) registerSubtitle else loginSubtitle,
                        logoImage = logoImage,
                        showLogoImage = showLogoImage,
                        bannerImage = if (isReg) registerBannerImage.ifBlank { loginBannerImage } else loginBannerImage,
                        showBanner = if (isReg) registerShowBanner || (registerBannerImage.isBlank() && loginShowBanner) else loginShowBanner,
                        bannerOpacity = loginBannerOpacity.toFloat().coerceIn(0.05f, 1.0f)
                    )
                }
            }
        }

        // Branding Copy & Titles
        item {
            KoriCard(contentPadding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Login & Register Text",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    TextButton(
                        onClick = {
                            val defaults = AppBranding()
                            appTitle = defaults.appTitle
                            loginTitle = defaults.loginTitle
                            loginSubtitle = defaults.loginSubtitle
                            registerTitle = defaults.registerTitle
                            registerSubtitle = defaults.registerSubtitle
                            logoImage = defaults.logoImage
                            showLogoImage = defaults.showLogoImage
                            loginBannerImage = defaults.loginBannerImage
                            loginShowBanner = defaults.loginShowBanner
                            loginBannerOpacity = defaults.loginBannerOpacity
                            registerBannerImage = defaults.registerBannerImage
                            registerShowBanner = defaults.registerShowBanner
                            homeHeroBanner = defaults.homeHeroBanner
                            referralHeroBanner = defaults.referralHeroBanner
                            onPostMessage("Draft reset to default visuals. Tap Publish Changes to apply.")
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reset All")
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = appTitle,
                    onValueChange = { if (it.length <= 40) appTitle = it },
                    label = { Text("App Name on Header") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = loginTitle,
                    onValueChange = { if (it.length <= 60) loginTitle = it },
                    label = { Text("Login Headline") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = loginSubtitle,
                    onValueChange = { if (it.length <= 140) loginSubtitle = it },
                    label = { Text("Login Subtitle") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = registerTitle,
                    onValueChange = { if (it.length <= 60) registerTitle = it },
                    label = { Text("Registration Headline") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = registerSubtitle,
                    onValueChange = { if (it.length <= 140) registerSubtitle = it },
                    label = { Text("Registration Subtitle") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Logo Editor
        item {
            BrandingAssetCard(
                title = "Login & Header Logo",
                subtitle = "Shown next to your brand name on the Login & Registration cards.",
                imageSource = logoImage,
                fallbackRes = R.drawable.ic_incomekori_logo_1798034291347,
                toggleLabel = "Use logo image instead of ৳ symbol",
                toggleChecked = showLogoImage,
                onToggleChange = { showLogoImage = it },
                isProcessing = isProcessingImage && activePickerSlot == BrandingSlot.LOGO,
                onPickGallery = { launchPicker(BrandingSlot.LOGO) },
                onEnterUrl = { urlDialogSlot = BrandingSlot.LOGO },
                onResetDefault = {
                    logoImage = ""
                    showLogoImage = false
                },
                previewAspectSquare = true
            )
        }

        // Login Hero Banner Editor
        item {
            BrandingAssetCard(
                title = "Login Card Banner Picture",
                subtitle = "Add or replace a background picture blended inside the Login violet card.",
                imageSource = loginBannerImage,
                fallbackRes = R.drawable.auth_hero_banner_1798049466267,
                toggleLabel = "Show picture on Login card",
                toggleChecked = loginShowBanner,
                onToggleChange = { loginShowBanner = it },
                isProcessing = isProcessingImage && activePickerSlot == BrandingSlot.LOGIN_BANNER,
                onPickGallery = { launchPicker(BrandingSlot.LOGIN_BANNER) },
                onEnterUrl = { urlDialogSlot = BrandingSlot.LOGIN_BANNER },
                onResetDefault = {
                    loginBannerImage = ""
                    loginShowBanner = true
                    loginBannerOpacity = 0.92
                },
                extraContent = {
                    if (loginShowBanner) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Banner Image Opacity",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${(loginBannerOpacity * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = loginBannerOpacity.toFloat(),
                            onValueChange = { loginBannerOpacity = it.toDouble() },
                            valueRange = 0.05f..1.0f
                        )
                    }
                }
            )
        }

        // Register Hero Banner Editor
        item {
            BrandingAssetCard(
                title = "Registration Card Banner Picture",
                subtitle = "Optional custom background picture specifically for the Register card.",
                imageSource = registerBannerImage,
                fallbackRes = R.drawable.auth_hero_banner_1798049466267,
                toggleLabel = "Show picture on Register card",
                toggleChecked = registerShowBanner,
                onToggleChange = { registerShowBanner = it },
                isProcessing = isProcessingImage && activePickerSlot == BrandingSlot.REGISTER_BANNER,
                onPickGallery = { launchPicker(BrandingSlot.REGISTER_BANNER) },
                onEnterUrl = { urlDialogSlot = BrandingSlot.REGISTER_BANNER },
                onResetDefault = {
                    registerBannerImage = ""
                    registerShowBanner = true
                }
            )
        }

        // Existing Home Hero Banner Editor
        item {
            BrandingAssetCard(
                title = "Home Wallet Banner (Existing)",
                subtitle = "Replace or restore the background artwork on the Home balance card.",
                imageSource = homeHeroBanner,
                fallbackRes = R.drawable.img_hero_fintech_1798034291207,
                toggleLabel = null,
                toggleChecked = true,
                onToggleChange = null,
                isProcessing = isProcessingImage && activePickerSlot == BrandingSlot.HOME_BANNER,
                onPickGallery = { launchPicker(BrandingSlot.HOME_BANNER) },
                onEnterUrl = { urlDialogSlot = BrandingSlot.HOME_BANNER },
                onResetDefault = { homeHeroBanner = "" }
            )
        }

        // Existing Referral Hero Banner Editor
        item {
            BrandingAssetCard(
                title = "Referral Banner (Existing)",
                subtitle = "Replace or restore the gift banner on the Refer & Earn screen.",
                imageSource = referralHeroBanner,
                fallbackRes = R.drawable.img_referral_gift_1798034292076,
                toggleLabel = null,
                toggleChecked = true,
                onToggleChange = null,
                isProcessing = isProcessingImage && activePickerSlot == BrandingSlot.REFERRAL_BANNER,
                onPickGallery = { launchPicker(BrandingSlot.REFERRAL_BANNER) },
                onEnterUrl = { urlDialogSlot = BrandingSlot.REFERRAL_BANNER },
                onResetDefault = { referralHeroBanner = "" }
            )
        }

        // Publish CTA
        item {
            GradientActionButton(
                text = "Publish Branding Changes",
                icon = Icons.Rounded.Save,
                loading = isBusy || isProcessingImage,
                enabled = !isBusy && !isProcessingImage,
                onClick = { onSaveBranding(currentDraft()) },
                modifier = Modifier.testTag("admin_save_branding_button")
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Tip: Images picked from your gallery are compressed automatically (no storage permission needed). You can also paste any public HTTPS image link.",
                style = MaterialTheme.typography.bodySmall,
                color = KoriTheme.colors.textSecondary
            )
        }
    }

    urlDialogSlot?.let { slot ->
        val initial = when (slot) {
            BrandingSlot.LOGO -> if (logoImage.startsWith("http")) logoImage else ""
            BrandingSlot.LOGIN_BANNER -> if (loginBannerImage.startsWith("http")) loginBannerImage else ""
            BrandingSlot.REGISTER_BANNER -> if (registerBannerImage.startsWith("http")) registerBannerImage else ""
            BrandingSlot.HOME_BANNER -> if (homeHeroBanner.startsWith("http")) homeHeroBanner else ""
            BrandingSlot.REFERRAL_BANNER -> if (referralHeroBanner.startsWith("http")) referralHeroBanner else ""
        }
        ImageUrlDialog(
            slotTitle = slot.label,
            initialUrl = initial,
            onDismiss = { urlDialogSlot = null },
            onApply = { url ->
                when (slot) {
                    BrandingSlot.LOGO -> {
                        logoImage = url
                        showLogoImage = url.isNotBlank()
                    }
                    BrandingSlot.LOGIN_BANNER -> {
                        loginBannerImage = url
                        loginShowBanner = url.isNotBlank()
                    }
                    BrandingSlot.REGISTER_BANNER -> {
                        registerBannerImage = url
                        registerShowBanner = url.isNotBlank()
                    }
                    BrandingSlot.HOME_BANNER -> homeHeroBanner = url
                    BrandingSlot.REFERRAL_BANNER -> referralHeroBanner = url
                }
                urlDialogSlot = null
            }
        )
    }
}

@Composable
private fun BrandingAssetCard(
    title: String,
    subtitle: String,
    imageSource: String,
    @DrawableRes fallbackRes: Int,
    toggleLabel: String?,
    toggleChecked: Boolean,
    onToggleChange: ((Boolean) -> Unit)?,
    isProcessing: Boolean,
    onPickGallery: () -> Unit,
    onEnterUrl: () -> Unit,
    onResetDefault: () -> Unit,
    previewAspectSquare: Boolean = false,
    extraContent: (@Composable () -> Unit)? = null,
) {
    KoriCard(contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Image,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = KoriTheme.colors.textSecondary
                )
            }
        }

        if (toggleLabel != null && onToggleChange != null) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = toggleLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Switch(checked = toggleChecked, onCheckedChange = onToggleChange)
            }
        }

        Spacer(Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .then(
                    if (previewAspectSquare) Modifier.size(92.dp) else Modifier.fillMaxWidth().height(116.dp)
                )
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, KoriTheme.colors.cardBorder, RoundedCornerShape(14.dp))
        ) {
            BrandingImage(
                source = imageSource,
                fallbackRes = fallbackRes,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (imageSource.isNotBlank()) {
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                ) {
                    Text(
                        text = if (imageSource.startsWith("data:")) "Custom Photo" else "Custom URL",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        extraContent?.invoke()

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onPickGallery,
                enabled = !isProcessing,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isProcessing) "Loading..." else "Gallery",
                    maxLines = 1,
                    softWrap = false
                )
            }
            OutlinedButton(
                onClick = onEnterUrl,
                enabled = !isProcessing,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("URL", maxLines = 1, softWrap = false)
            }
            OutlinedButton(
                onClick = onResetDefault,
                enabled = !isProcessing,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Restore default",
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun ImageUrlDialog(
    slotTitle: String,
    initialUrl: String,
    onDismiss: () -> Unit,
    onApply: (String) -> Unit,
) {
    var urlInput by remember { mutableStateOf(initialUrl) }
    val valid = isValidBrandingUrlOrData(urlInput) && urlInput.trim().length <= 2000

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Image URL — $slotTitle") },
        text = {
            Column {
                Text(
                    text = "Paste a direct HTTPS image link (.png, .jpg, or .webp). Leave empty to restore the default asset.",
                    style = MaterialTheme.typography.bodySmall,
                    color = KoriTheme.colors.textSecondary
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("https://example.com/banner.jpg") },
                    singleLine = true,
                    isError = !valid,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply(urlInput.trim()) },
                enabled = valid
            ) { Text("Apply") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
