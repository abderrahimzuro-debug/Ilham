package com.ilham.app.ui.components

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ilham.app.ui.theme.IlhamColors
import com.ilham.app.ui.theme.IlhamGradients
import com.ilham.app.ui.theme.IlhamMotion
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Launch splash: a single choreographed 1.4s entrance — the khatam lattice
 * breathes in, the rosette medallion settles while its gold ring draws
 * itself, then the wordmark rises over an expanding gold hairline.
 * No perpetual rotation. Honors the system animator-duration setting
 * (reduced motion snaps straight to the final frame).
 */
@Composable
fun IlhamSplashOverlay(
    visible: Boolean,
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val reducedMotion = remember {
        Settings.Global.getInt(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1
        ) == 0
    }

    val latticeAlpha = remember { Animatable(0f) }
    val latticeScale = remember { Animatable(1.07f) }
    val emblemScale = remember { Animatable(0.72f) }
    val emblemAlpha = remember { Animatable(0f) }
    val emblemRotation = remember { Animatable(-7f) }
    val ringProgress = remember { Animatable(0f) }
    val nameProgress = remember { Animatable(0f) }
    val hairlineProgress = remember { Animatable(0f) }
    val taglineAlpha = remember { Animatable(0f) }

    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect
        if (reducedMotion) {
            latticeAlpha.snapTo(1f)
            latticeScale.snapTo(1f)
            emblemScale.snapTo(1f)
            emblemAlpha.snapTo(1f)
            emblemRotation.snapTo(0f)
            ringProgress.snapTo(1f)
            nameProgress.snapTo(1f)
            hairlineProgress.snapTo(1f)
            taglineAlpha.snapTo(1f)
            delay(300)
            onFinished()
            return@LaunchedEffect
        }
        coroutineScope {
            launch { latticeAlpha.animateTo(1f, tween(1100, easing = IlhamMotion.EmphasizedDecelerateEasing)) }
            launch { latticeScale.animateTo(1f, tween(2600, easing = LinearEasing)) }
            launch { emblemAlpha.animateTo(1f, tween(420, easing = IlhamMotion.EmphasizedEasing, delayMillis = 60)) }
            launch { emblemScale.animateTo(1f, tween(640, easing = IlhamMotion.EmphasizedEasing, delayMillis = 60)) }
            launch { emblemRotation.animateTo(0f, tween(640, easing = IlhamMotion.EmphasizedEasing, delayMillis = 60)) }
            launch { ringProgress.animateTo(1f, tween(760, easing = IlhamMotion.EmphasizedDecelerateEasing, delayMillis = 140)) }
            launch { nameProgress.animateTo(1f, tween(540, easing = IlhamMotion.EmphasizedEasing, delayMillis = 240)) }
            launch { hairlineProgress.animateTo(1f, tween(480, easing = IlhamMotion.EmphasizedEasing, delayMillis = 430)) }
            launch { taglineAlpha.animateTo(1f, tween(520, easing = IlhamMotion.EmphasizedEasing, delayMillis = 540)) }
        }
        delay(320)
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200)),
        exit = fadeOut(tween(300, easing = IlhamMotion.EmphasizedEasing)) +
            scaleOut(tween(300, easing = IlhamMotion.EmphasizedEasing), transformOrigin = TransformOrigin.Center)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(IlhamGradients.splashBackground)
        ) {
            // Breathing khatam lattice backdrop
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = latticeScale.value
                        scaleY = latticeScale.value
                        alpha = latticeAlpha.value
                    }
            ) {
                IlhamStarLattice(
                    modifier = Modifier.fillMaxSize(),
                    color = IlhamColors.GoldLight.copy(alpha = 0.13f),
                    starRadius = 30.dp,
                    strokeWidth = 1.dp
                )
            }

            // Soft golden glow behind the emblem
            Canvas(modifier = Modifier.fillMaxSize()) {
                val glowCenter = Offset(size.width / 2f, size.height * 0.40f)
                val glowRadius = size.minDimension * 0.44f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            IlhamColors.GoldAntique.copy(alpha = 0.18f),
                            Color.Transparent
                        ),
                        center = glowCenter,
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = glowCenter
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp)
            ) {
                Box(
                    modifier = Modifier.size(176.dp),
                    contentAlignment = Alignment.Center
                ) {
                    IlhamRosette(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = emblemScale.value
                                scaleY = emblemScale.value
                                rotationZ = emblemRotation.value
                                alpha = emblemAlpha.value
                            },
                        color = IlhamColors.GoldLight,
                        ringProgress = ringProgress.value
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))

                Text(
                    text = "إلهام",
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Bold,
                    color = IlhamColors.GoldLight,
                    modifier = Modifier
                        .offset(y = 14.dp * (1f - nameProgress.value))
                        .graphicsLayer { alpha = nameProgress.value }
                )

                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .width(132.dp * hairlineProgress.value)
                        .height(1.5.dp)
                        .background(IlhamGradients.goldAccent, RoundedCornerShape(50))
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "رفيقك للقرآن والذكر والصلاة",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.78f * taglineAlpha.value)
                )
            }
        }
    }
}

/**
 * Hero card with deep emerald gradient, a faint khatam lattice, a rosette
 * watermark bleeding off the end edge, and an inset gold frame — the
 * signature surface for next-prayer, dhikr and playback heroes.
 */
@Composable
fun IlhamHeroCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp)),
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.dp, IlhamColors.GoldAntique.copy(alpha = 0.38f)),
        shadowElevation = 8.dp
    ) {
        Box(modifier = Modifier.background(IlhamGradients.emeraldHero)) {
            IlhamStarLattice(
                modifier = Modifier.matchParentSize(),
                color = Color.White.copy(alpha = 0.07f),
                starRadius = 24.dp,
                strokeWidth = 1.dp
            )
            IlhamRosette(
                modifier = Modifier
                    .size(210.dp)
                    .align(Alignment.CenterEnd)
                    .offset(x = 68.dp),
                color = IlhamColors.GoldLight.copy(alpha = 0.14f)
            )
            Canvas(modifier = Modifier.matchParentSize()) {
                val inset = 9.dp.toPx()
                drawRoundRect(
                    color = IlhamColors.GoldLight.copy(alpha = 0.20f),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    cornerRadius = CornerRadius(20.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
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
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            content = content
        )
    }
}

/**
 * Section heading: gold khatam star bullet, bold title, fading hairline.
 */
@Composable
fun IlhamSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IlhamKhatamStar(
            modifier = Modifier.size(15.dp),
            color = IlhamColors.GoldAntique
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                            Color.Transparent
                        )
                    )
                )
        )
    }
}

/**
 * Delicate Islamic ornamental divider: edge-fading gold hairlines with a
 * centered eight-pointed star.
 */
@Composable
fun IlhamOrnamentalDivider(
    modifier: Modifier = Modifier,
    color: Color = IlhamColors.GoldAntique.copy(alpha = 0.65f)
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, color.copy(alpha = 0.6f))))
        )
        Spacer(modifier = Modifier.width(10.dp))
        IlhamKhatamStar(modifier = Modifier.size(14.dp), color = color)
        Spacer(modifier = Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.6f), Color.Transparent)))
        )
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
        enter = fadeIn(tween(IlhamMotion.ScreenTransitionMs, easing = IlhamMotion.EmphasizedEasing)) +
            slideInVertically(
                animationSpec = tween(IlhamMotion.ScreenTransitionMs, easing = IlhamMotion.EmphasizedEasing),
                initialOffsetY = { it / 12 }
            ),
        exit = fadeOut(tween(150))
    ) {
        content()
    }
}
