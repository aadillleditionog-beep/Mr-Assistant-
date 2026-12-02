package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.OrbAnimationStyle
import com.example.core.OrbPreset
import com.example.core.OrbState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * MrOrb: Luxury futuristic audio-reactive AI circle.
 * Audio reactivity is driven strictly by real microphone/playback amplitude (0f..1f)
 * read inside the Canvas draw phase for smooth 60fps rendering with zero randomness.
 */
@Composable
fun MrOrb(
    orbState: OrbState,
    audioAmplitudeProvider: () -> Float,
    preset: OrbPreset = OrbPreset.AURORA,
    style: OrbAnimationStyle = OrbAnimationStyle.SMOOTH_PULSE,
    sizeDp: Dp = 210.dp,
    glowIntensity: Float = 0.75f,
    animationSpeed: Float = 1.0f,
    reduceMotion: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val speedFactor = animationSpeed.coerceIn(0.4f, 2.0f)
    val transition = rememberInfiniteTransition(label = "mr_orb_motion")

    val breathPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = (3400 / speedFactor).toInt().coerceAtLeast(1200),
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_phase"
    )

    val orbitAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = (4200 / speedFactor).toInt().coerceAtLeast(1400),
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_angle"
    )

    val rippleProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = (2000 / speedFactor).toInt().coerceAtLeast(900),
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "ripple_progress"
    )

    val targetStateScale = when (orbState) {
        OrbState.IDLE -> 1.0f
        OrbState.WAKE_ARMED -> 1.02f
        OrbState.LISTENING -> 1.05f
        OrbState.PROCESSING -> 1.03f
        OrbState.SPEAKING -> 1.07f
        OrbState.ERROR -> 0.98f
        OrbState.PAUSED -> 0.94f
    }

    val stateScale by animateFloatAsState(
        targetValue = targetStateScale,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 240f),
        label = "state_scale"
    )

    val palette = when (orbState) {
        OrbState.ERROR -> listOf(Color(0xFFEF4444), Color(0xFFF97316), Color(0xFFFCA5A5))
        OrbState.PAUSED -> listOf(Color(0xFF94A3B8), Color(0xFFCBD5E1), Color(0xFF64748B))
        else -> preset.colors
    }
    val glowColor = when (orbState) {
        OrbState.ERROR -> Color(0xFFEF4444)
        OrbState.PAUSED -> Color(0xFF94A3B8)
        else -> preset.glowHex
    }

    val orbDescription = "${stringResource(R.string.cd_mr_orb)} — ${orbState.statusLabel}"
    val clickableMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            role = Role.Button,
            onClick = onClick
        )
    } else Modifier

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(sizeDp + 52.dp)
            .semantics { contentDescription = orbDescription }
            .testTag("mr_orb_visualizer")
            .then(clickableMod)
    ) {
        Canvas(modifier = Modifier.size(sizeDp + 48.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = (minOf(size.width, size.height) * 0.36f)
            val realAmp = if (orbState == OrbState.LISTENING || orbState == OrbState.SPEAKING) {
                audioAmplitudeProvider().coerceIn(0f, 1f)
            } else {
                0f
            }

            // Declared calm idle breathing vs real audio-coupled expansion (1.00 .. 1.18)
            val idleBreath = if (reduceMotion || orbState == OrbState.PAUSED) 0f else (breathPhase - 0.5f) * 0.045f
            val audioExpansion = realAmp * 0.16f
            val effectiveRadius = baseRadius * (stateScale + idleBreath + audioExpansion)

            // 1. Soft Luminous Outer Halo (visible cleanly on white background)
            val haloAlpha = (0.14f + glowIntensity * 0.22f + realAmp * 0.18f).coerceIn(0.08f, 0.58f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glowColor.copy(alpha = haloAlpha),
                        palette.first().copy(alpha = haloAlpha * 0.45f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = effectiveRadius * (1.42f + realAmp * 0.25f)
                ),
                radius = effectiveRadius * (1.42f + realAmp * 0.25f),
                center = center
            )

            // 2. Wake-Armed Subtle Outer Ring
            if (orbState == OrbState.WAKE_ARMED) {
                drawCircle(
                    color = palette.first().copy(alpha = 0.42f),
                    radius = effectiveRadius * 1.18f,
                    center = center,
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }

            // 3. Audio-reactive Ripple Rings (Ripple style or active Listening/Speaking)
            if (!reduceMotion && (style == OrbAnimationStyle.RIPPLE_RINGS || orbState == OrbState.LISTENING || orbState == OrbState.SPEAKING)) {
                val ringCount = if (style == OrbAnimationStyle.RIPPLE_RINGS) 3 else 2
                for (i in 0 until ringCount) {
                    val phase = (rippleProgress + i * (1f / ringCount)) % 1f
                    val ringRadius = effectiveRadius * (1.02f + phase * (0.34f + realAmp * 0.26f))
                    val ringAlpha = ((1f - phase) * (0.28f + realAmp * 0.42f)).coerceIn(0f, 0.65f)
                    drawCircle(
                        color = palette[i % palette.size].copy(alpha = ringAlpha),
                        radius = ringRadius,
                        center = center,
                        style = Stroke(width = (1.8f + realAmp * 2.2f).dp.toPx())
                    )
                }
            }

            // 4. Main Orb Body (Smooth Sphere or Fluid Organic Blob)
            val sweepColors = palette + palette.first()
            rotate(degrees = if (reduceMotion) 0f else orbitAngle * 0.45f, pivot = center) {
                if (style == OrbAnimationStyle.FLUID_BLOB && !reduceMotion) {
                    val path = Path()
                    val steps = 64
                    val wobbleAmp = (0.03f + realAmp * 0.09f) * effectiveRadius
                    val phaseRad = (orbitAngle * PI / 180.0)
                    for (step in 0..steps) {
                        val theta = (step.toDouble() / steps) * 2.0 * PI
                        val wave = sin(theta * 3.0 + phaseRad) * wobbleAmp +
                            cos(theta * 5.0 - phaseRad * 1.3) * (wobbleAmp * 0.45)
                        val r = effectiveRadius + wave.toFloat()
                        val x = center.x + (r * cos(theta)).toFloat()
                        val y = center.y + (r * sin(theta)).toFloat()
                        if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    path.close()
                    drawPath(
                        path = path,
                        brush = Brush.sweepGradient(colors = sweepColors, center = center)
                    )
                } else {
                    drawCircle(
                        brush = Brush.sweepGradient(colors = sweepColors, center = center),
                        radius = effectiveRadius,
                        center = center
                    )
                }
            }

            // 5. Inner Iridescent Depth Core (gives glassmorphic dimension on pure white)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.62f + realAmp * 0.2f),
                        palette.first().copy(alpha = 0.28f),
                        palette.last().copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(
                        center.x - effectiveRadius * 0.22f,
                        center.y - effectiveRadius * 0.22f
                    ),
                    radius = effectiveRadius * 0.95f
                ),
                radius = effectiveRadius * 0.92f,
                center = center
            )

            // 6. Crisp Inner Rim Highlight
            drawCircle(
                color = Color.White.copy(alpha = 0.55f),
                radius = effectiveRadius * 0.86f,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )

            // 7. Processing / Thinking Orbiting Arc (no audio coupling)
            if (orbState == OrbState.PROCESSING) {
                rotate(degrees = if (reduceMotion) 45f else orbitAngle * 1.8f, pivot = center) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(Color.Transparent, palette.first(), Color.White, palette.last()),
                            center = center
                        ),
                        startAngle = 0f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(
                            center.x - effectiveRadius * 1.15f,
                            center.y - effectiveRadius * 1.15f
                        ),
                        size = androidx.compose.ui.geometry.Size(
                            effectiveRadius * 2.3f,
                            effectiveRadius * 2.3f
                        ),
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
        }
    }
}
