package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.prefs.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.KoriTheme
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

data class CelebrationEvent(
    val title: String,
    val subtitle: String,
    val amountText: String? = null,
)

private data class ConfettiPiece(
    val startXFraction: Float,
    val speedFactor: Float,
    val swayAmplitude: Float,
    val swayFrequency: Float,
    val phase: Float,
    val widthPx: Float,
    val heightPx: Float,
    val rotationSpeed: Float,
    val color: Color,
)

/**
 * Pure Jetpack Compose celebration overlay with smooth Canvas confetti particles
 * and a spring-animated reward card for task submissions, daily check-ins, surveys,
 * and balance credits. Zero external dependencies.
 */
@Composable
fun CelebrationOverlay(
    event: CelebrationEvent?,
    onDismiss: () -> Unit,
) {
    val isBangla = LocalAppLanguage.current == AppLanguage.BANGLA

    AnimatedVisibility(
        visible = event != null,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(220))
    ) {
        val activeEvent = event ?: return@AnimatedVisibility
        val confettiProgress = remember(activeEvent) { Animatable(0f) }
        val cardScale = remember(activeEvent) { Animatable(0.75f) }

        val pieces = remember(activeEvent) {
            val palette = listOf(
                Color(0xFF6C4CF1),
                Color(0xFF00B894),
                Color(0xFFFFB703),
                Color(0xFFFB7185),
                Color(0xFF38BDF8),
                Color(0xFFA78BFA)
            )
            val rng = Random(activeEvent.hashCode())
            List(56) { idx ->
                ConfettiPiece(
                    startXFraction = rng.nextFloat(),
                    speedFactor = 0.65f + rng.nextFloat() * 0.85f,
                    swayAmplitude = 18f + rng.nextFloat() * 44f,
                    swayFrequency = 2f + rng.nextFloat() * 3.5f,
                    phase = rng.nextFloat() * (2f * PI.toFloat()),
                    widthPx = 10f + rng.nextFloat() * 10f,
                    heightPx = 16f + rng.nextFloat() * 14f,
                    rotationSpeed = 120f + rng.nextFloat() * 240f,
                    color = palette[idx % palette.size]
                )
            }
        }

        LaunchedEffect(activeEvent) {
            cardScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        LaunchedEffect(activeEvent) {
            confettiProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 2800, easing = LinearEasing)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.48f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .testTag("celebration_overlay"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val p = confettiProgress.value
                val alphaFade = (1f - ((p - 0.72f) / 0.28f).coerceIn(0f, 1f))
                if (alphaFade > 0.01f) {
                    pieces.forEach { piece ->
                        val localT = (p * piece.speedFactor).coerceAtMost(1.25f)
                        val x = piece.startXFraction * size.width +
                            sin(localT * piece.swayFrequency * PI.toFloat() + piece.phase) * piece.swayAmplitude
                        val y = -40f + localT * (size.height + 120f)
                        val angle = localT * piece.rotationSpeed
                        rotate(degrees = angle, pivot = Offset(x, y)) {
                            drawRect(
                                color = piece.color.copy(alpha = alphaFade),
                                topLeft = Offset(x - piece.widthPx / 2f, y - piece.heightPx / 2f),
                                size = Size(piece.widthPx, piece.heightPx)
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                shadowElevation = 16.dp,
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 380.dp)
                    .fillMaxWidth()
                    .scale(cardScale.value)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primary,
                                        KoriTheme.colors.success
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Celebration,
                            contentDescription = if (isBangla) "অভিনন্দন" else "Celebration",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    Text(
                        text = activeEvent.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                    if (!activeEvent.amountText.isNullOrBlank()) {
                        Surface(
                            color = KoriTheme.colors.successContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = activeEvent.amountText,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = KoriTheme.colors.success,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Text(
                        text = activeEvent.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = KoriTheme.colors.textSecondary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(6.dp))

                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("celebration_dismiss_button")
                    ) {
                        Text(
                            text = if (isBangla) "দারুণ! চালিয়ে যান" else "Awesome!",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
