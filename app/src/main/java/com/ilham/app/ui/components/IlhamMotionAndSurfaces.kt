package com.ilham.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ilham.app.ui.theme.IlhamColors
import com.ilham.app.ui.theme.IlhamGradients
import com.ilham.app.ui.theme.IlhamMotion
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Animated launch splash overlay with an emerald night gradient,
 * rotating geometric Islamic 8-point star, and gold wordmark.
 */
@Composable
fun IlhamSplashOverlay(
    visible: Boolean,
    onFinished: () -> Unit
) {
    val emblemScale = remember { Animatable(0.76f) }
    val contentAlpha = remember { Animatable(0f) }

    val infinite = rememberInfiniteTransition(label = "ilham_splash_star")
    val starRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "star_rotation"
    )
    val glowPulse by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )

    LaunchedEffect(visible) {
        if (visible) {
            emblemScale.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
            )
            contentAlpha.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing)
            )
            delay(IlhamMotion.SplashDurationMs.toLong())
            onFinished()
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)),
        exit = fadeOut(tween(420))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(IlhamGradients.splashBackground),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.scale(emblemScale.value)
            ) {
                Box(
                    modifier = Modifier.size(164.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val radius = size.minDimension / 2f
                        val center = Offset(size.width / 2f, size.height / 2f)

                        // Soft outer golden halo
                        drawCircle(
                            color = IlhamColors.GoldAntique.copy(alpha = 0.14f * glowPulse),
                            radius = radius * 0.96f,
                            center = center
                        )
                        drawCircle(
                            color = IlhamColors.GoldAntique.copy(alpha = 0.45f),
                            radius = radius * 0.82f,
                            center = center,
                            style = Stroke(width = 2.dp.toPx())
                        )

                        // Slowly rotating Islamic 8-point geometric star (Rub el Hizb)
                        rotate(degrees = starRotation, pivot = center) {
                            val half = radius * 0.56f
                            drawRect(
                                color = IlhamColors.GoldLight.copy(alpha = 0.9f),
                                topLeft = Offset(center.x - half, center.y - half),
                                size = androidx.compose.ui.geometry.Size(half * 2f, half * 2f),
                                style = Stroke(width = 2.4.dp.toPx())
                            )
                            rotate(degrees = 45f, pivot = center) {
                                drawRect(
                                    color = IlhamColors.GoldAntique.copy(alpha = 0.9f),
                                    topLeft = Offset(center.x - half, center.y - half),
                                    size = androidx.compose.ui.geometry.Size(half * 2f, half * 2f),
                                    style = Stroke(width = 2.4.dp.toPx())
                                )
                            }
                        }

                        // Inner core dot
                        drawCircle(
                            color = IlhamColors.GoldLight,
                            radius = 7.dp.toPx(),
                            center = center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "إلهام",
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = IlhamColors.GoldLight,
                    modifier = Modifier.alpha(contentAlpha.value)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "رفيقك للقرآن والذكر والصلاة",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.80f),
                    modifier = Modifier.alpha(contentAlpha.value)
                )
            }
        }
    }
}

/**
 * Hero card with deep emerald gradient and subtle gold rim — ideal for
 * the next-prayer countdown and active Surah playback banner.
 */
@Composable
fun IlhamHeroCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, IlhamColors.GoldAntique.copy(alpha = 0.40f)),
        shadowElevation = 6.dp
    ) {
        Box(modifier = Modifier.background(IlhamGradients.emeraldHero)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                content = content
            )
        }
    }
}

/**
 * Grouped settings/list card matching modern clean Islamic companion apps.
 */
@Composable
fun IlhamSettingsGroupCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            content = content
        )
    }
}

/**
 * Crisp section heading with a minimal antique-gold vertical accent bar.
 */
@Composable
fun IlhamSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(IlhamColors.GoldAntique)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

/**
 * Delicate Islamic ornamental divider with a centered gold diamond motif.
 */
@Composable
fun IlhamOrnamentalDivider(
    modifier: Modifier = Modifier,
    color: Color = IlhamColors.GoldAntique.copy(alpha = 0.65f)
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(16.dp)
    ) {
        val midY = size.height / 2f
        val midX = size.width / 2f
        val diamond = 5.dp.toPx()

        drawLine(
            color = color.copy(alpha = 0.45f),
            start = Offset(0f, midY),
            end = Offset(midX - diamond * 2.2f, midY),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = color.copy(alpha = 0.45f),
            start = Offset(midX + diamond * 2.2f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.dp.toPx()
        )

        val path = Path().apply {
            moveTo(midX, midY - diamond)
            lineTo(midX + diamond, midY)
            lineTo(midX, midY + diamond)
            lineTo(midX - diamond, midY)
            close()
        }
        drawPath(path = path, color = color)
    }
}

/**
 * Smooth entrance animation wrapper for screen content transitions.
 */
@Composable
fun IlhamScreenEntrance(
    content: @Composable () -> Unit
) {
    val visible = remember { androidx.compose.runtime.mutableStateOf(false) }
    LaunchedEffect(Unit) { visible.value = true }

    AnimatedVisibility(
        visible = visible.value,
        enter = fadeIn(tween(IlhamMotion.ScreenTransitionMs, easing = FastOutSlowInEasing)) +
            slideInVertically(
                animationSpec = tween(IlhamMotion.ScreenTransitionMs, easing = FastOutSlowInEasing),
                initialOffsetY = { it / 16 }
            ),
        exit = fadeOut(tween(150))
    ) {
        content()
    }
}
