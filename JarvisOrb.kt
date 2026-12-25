package com.jarvis.assistant.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jarvis.assistant.service.OrbState
import com.jarvis.assistant.ui.theme.LocalJarvisPalette
import kotlin.math.PI
import kotlin.math.sin

/**
 * Siri-inspired glowing fluid AI orb rendered with smooth layered gradients and rotating neon ribbons.
 */
@Composable
fun JarvisOrb(
    state: OrbState,
    amplitude: Float,
    modifier: Modifier = Modifier,
    size: Dp = 210.dp
) {
    val palette = LocalJarvisPalette.current
    val transition = rememberInfiniteTransition(label = "orb")

    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (state) {
                    OrbState.SPEAKING, OrbState.THINKING -> 4200
                    OrbState.LISTENING, OrbState.CONNECTING -> 5800
                    else -> 11000
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbPhase"
    )

    val breathe by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbBreathe"
    )

    val smoothAmp by animateFloatAsState(
        targetValue = amplitude.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 280f, dampingRatio = 0.72f),
        label = "orbAmp"
    )

    val primary = when (state) {
        OrbState.ERROR -> palette.danger
        OrbState.THINKING -> palette.accentViolet
        OrbState.LISTENING -> palette.accentCyan
        else -> palette.accentCyan
    }
    val secondary = when (state) {
        OrbState.ERROR -> Color(0xFFF97316)
        OrbState.SPEAKING -> Color(0xFFEC4899)
        else -> palette.accentBlue
    }
    val tertiary = palette.accentViolet

    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val baseRadius = (this.size.minDimension / 2f) * 0.62f * breathe * (1f + smoothAmp * 0.14f)

        // Outer ambient neon halo
        drawCircle(
            brush = RadialGradient(
                colors = listOf(
                    primary.copy(alpha = 0.34f + smoothAmp * 0.2f),
                    secondary.copy(alpha = 0.16f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = baseRadius * 1.65f
            ),
            radius = baseRadius * 1.65f,
            center = Offset(cx, cy)
        )

        // Deep glass core sphere
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF0A142D),
                    Color(0xFF050914)
                ),
                center = Offset(cx, cy),
                radius = baseRadius
            ),
            radius = baseRadius,
            center = Offset(cx, cy)
        )

        // Rotating fluid gradient ribbons (Siri-like energy flow)
        for (i in 0 until 3) {
            val angle = phase * (if (i % 2 == 0) 1f else -1.2f) + i * 52f
            val colorA = listOf(primary, tertiary, secondary)[i]
            val colorB = listOf(secondary, primary, tertiary)[i]
            rotate(degrees = angle, pivot = Offset(cx, cy)) {
                val path = Path().apply {
                    val steps = 64
                    for (s in 0..steps) {
                        val t = (s.toFloat() / steps) * (2f * PI.toFloat())
                        val wave = sin(t * (2 + i) + phase * 0.04f) * (baseRadius * (0.08f + smoothAmp * 0.12f))
                        val rx = (baseRadius * (0.88f - i * 0.08f)) + wave
                        val ry = (baseRadius * (0.58f + i * 0.1f)) - wave * 0.5f
                        val px = cx + kotlin.math.cos(t) * rx
                        val py = cy + sin(t) * ry
                        if (s == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                drawPath(
                    path = path,
                    brush = Brush.linearGradient(
                        colors = listOf(colorA.copy(alpha = 0.72f), colorB.copy(alpha = 0.25f), colorA.copy(alpha = 0.72f)),
                        start = Offset(cx - baseRadius, cy - baseRadius),
                        end = Offset(cx + baseRadius, cy + baseRadius)
                    ),
                    style = Stroke(width = (3.5.dp.toPx() + smoothAmp * 4.dp.toPx()), cap = StrokeCap.Round),
                    blendMode = BlendMode.Plus
                )
            }
        }

        // Specular neon rim ring
        drawCircle(
            brush = Brush.sweepGradient(
                colors = listOf(primary, tertiary, secondary, primary),
                center = Offset(cx, cy)
            ),
            radius = baseRadius,
            center = Offset(cx, cy),
            style = Stroke(width = 2.4.dp.toPx())
        )

        // Inner highlight glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.35f), Color.Transparent),
                center = Offset(cx - baseRadius * 0.28f, cy - baseRadius * 0.3f),
                radius = baseRadius * 0.7f
            ),
            radius = baseRadius * 0.7f,
            center = Offset(cx - baseRadius * 0.28f, cy - baseRadius * 0.3f)
        )
    }
}

private fun RadialGradient(colors: List<Color>, center: Offset, radius: Float): Brush =
    Brush.radialGradient(colors = colors, center = center, radius = radius)

@Composable
fun VoiceWaveBars(
    state: OrbState,
    amplitude: Float,
    modifier: Modifier = Modifier,
    barCount: Int = 18
) {
    val palette = LocalJarvisPalette.current
    val transition = rememberInfiniteTransition(label = "wave")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "wavePhase"
    )
    val active = state == OrbState.LISTENING || state == OrbState.SPEAKING || state == OrbState.THINKING

    Row(
        modifier = modifier.height(34.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until barCount) {
            val factor = if (active) {
                val s = ((sin(t + i * 0.55f) + 1f) / 2f)
                (0.2f + s * (0.45f + amplitude * 0.4f)).coerceIn(0.18f, 1f)
            } else {
                0.16f + ((sin(i * 0.7f) + 1f) / 2f) * 0.14f
            }
            Canvas(
                modifier = Modifier
                    .width(3.dp)
                    .height(32.dp)
            ) {
                val h = size.height * factor
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(palette.accentCyan, palette.accentViolet)
                    ),
                    topLeft = Offset(0f, (size.height - h) / 2f),
                    size = Size(size.width, h),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
        }
    }
}
