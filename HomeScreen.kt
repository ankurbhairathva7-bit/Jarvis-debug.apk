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
import kotlin.math.cos
import kotlin.math.sin

/**
 * Siri-inspired glowing plasma silk-ribbon orb.
 * Supports cool sapphire/cyan mode (Home) and vivid pink/violet/cyan plasma mode (Voice).
 */
@Composable
fun JarvisOrb(
    state: OrbState,
    amplitude: Float,
    modifier: Modifier = Modifier,
    size: Dp = 210.dp,
    plasmaViolet: Boolean = false
) {
    val palette = LocalJarvisPalette.current
    val transition = rememberInfiniteTransition(label = "orb")

    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (state) {
                    OrbState.SPEAKING, OrbState.THINKING -> 3800
                    OrbState.LISTENING, OrbState.CONNECTING -> 5200
                    else -> 10500
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbPhase"
    )

    val breathe by transition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbBreathe"
    )

    val smoothAmp by animateFloatAsState(
        targetValue = amplitude.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 280f, dampingRatio = 0.72f),
        label = "orbAmp"
    )

    val cCyan = if (state == OrbState.ERROR) palette.danger else Color(0xFF00E5FF)
    val cBlue = if (state == OrbState.ERROR) Color(0xFFF97316) else Color(0xFF3B82F6)
    val cViolet = if (plasmaViolet) Color(0xFFB366FF) else Color(0xFF7C3AED)
    val cMagenta = if (plasmaViolet) Color(0xFFFF4FD8) else Color(0xFFEC4899)

    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val center = Offset(cx, cy)
        val baseRadius = (this.size.minDimension / 2f) * 0.56f * breathe * (1f + smoothAmp * 0.14f)

        // Concentric soft ambient glow rings
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    (if (plasmaViolet) cViolet else cBlue).copy(alpha = 0.36f + smoothAmp * 0.18f),
                    cMagenta.copy(alpha = if (plasmaViolet) 0.18f else 0.08f),
                    Color.Transparent
                ),
                center = center,
                radius = baseRadius * 1.9f
            ),
            radius = baseRadius * 1.9f,
            center = center
        )

        if (plasmaViolet) {
            for (r in 1..2) {
                drawCircle(
                    color = cViolet.copy(alpha = 0.16f / r),
                    radius = baseRadius * (1.28f + r * 0.18f),
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }

        // Translucent deep core sphere
        drawCircle(
            brush = Brush.radialGradient(
                colors = if (plasmaViolet) {
                    listOf(Color(0xFF2E1A6B), Color(0xFF100A2E), Color(0xFF040310))
                } else {
                    listOf(Color(0xFF0B1F4E), Color(0xFF040A1E), Color(0xFF02040B))
                },
                center = Offset(cx - baseRadius * 0.15f, cy - baseRadius * 0.15f),
                radius = baseRadius * 1.08f
            ),
            radius = baseRadius,
            center = center
        )

        // Layered silk plasma waves inside the sphere
        val waveConfigs = if (plasmaViolet) {
            listOf(
                Triple(cMagenta, cCyan, 1.0f),
                Triple(cCyan, cViolet, -1.25f),
                Triple(cBlue, cMagenta, 0.85f),
                Triple(Color.White.copy(alpha = 0.8f), cCyan, -0.7f)
            )
        } else {
            listOf(
                Triple(cCyan, cBlue, 1.0f),
                Triple(cBlue, cViolet, -1.15f),
                Triple(Color(0xFF60A5FA), cMagenta, 0.78f),
                Triple(Color.White.copy(alpha = 0.75f), cCyan, -0.65f)
            )
        }

        waveConfigs.forEachIndexed { i, (colorA, colorB, speed) ->
            rotate(degrees = phase * speed + i * 44f, pivot = center) {
                val path = Path().apply {
                    val steps = 72
                    for (s in 0..steps) {
                        val t = (s.toFloat() / steps) * (2f * PI.toFloat())
                        val ripple = sin(t * (2 + (i % 2)) + phase * 0.035f) *
                            (baseRadius * (0.09f + smoothAmp * 0.11f))
                        val rx = baseRadius * (0.91f - i * 0.07f) + ripple
                        val ry = baseRadius * (0.48f + i * 0.1f) - ripple * 0.45f
                        val px = cx + cos(t) * rx
                        val py = cy + sin(t) * ry
                        if (s == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                drawPath(
                    path = path,
                    brush = Brush.linearGradient(
                        colors = listOf(colorA.copy(alpha = 0.42f), colorB.copy(alpha = 0.16f), colorA.copy(alpha = 0.36f)),
                        start = Offset(cx - baseRadius, cy - baseRadius),
                        end = Offset(cx + baseRadius, cy + baseRadius)
                    ),
                    style = Stroke(width = (10.dp.toPx() + smoothAmp * 5.dp.toPx()), cap = StrokeCap.Round),
                    blendMode = BlendMode.Plus
                )
                drawPath(
                    path = path,
                    brush = Brush.linearGradient(
                        colors = listOf(colorA.copy(alpha = 0.92f), colorB.copy(alpha = 0.45f), colorA.copy(alpha = 0.9f)),
                        start = Offset(cx - baseRadius, cy),
                        end = Offset(cx + baseRadius, cy)
                    ),
                    style = Stroke(width = (2.2.dp.toPx() + smoothAmp * 2.dp.toPx()), cap = StrokeCap.Round),
                    blendMode = BlendMode.Plus
                )
            }
        }

        // Specular sweeping rim ring
        drawCircle(
            brush = Brush.sweepGradient(
                colors = if (plasmaViolet) {
                    listOf(cCyan, cBlue, cViolet, cMagenta, cCyan)
                } else {
                    listOf(cCyan, Color(0xFF93C5FD), cBlue, cViolet, cMagenta, cCyan)
                },
                center = center
            ),
            radius = baseRadius,
            center = center,
            style = Stroke(width = 2.6.dp.toPx())
        )

        // Glass specular highlight arc (top-left)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.45f), Color.Transparent),
                center = Offset(cx - baseRadius * 0.3f, cy - baseRadius * 0.34f),
                radius = baseRadius * 0.62f
            ),
            radius = baseRadius * 0.62f,
            center = Offset(cx - baseRadius * 0.3f, cy - baseRadius * 0.34f)
        )
    }
}

@Composable
fun VoiceWaveBars(
    state: OrbState,
    amplitude: Float,
    modifier: Modifier = Modifier,
    barCount: Int = 20
) {
    val palette = LocalJarvisPalette.current
    val transition = rememberInfiniteTransition(label = "wave")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing), RepeatMode.Restart),
        label = "wavePhase"
    )
    val active = state == OrbState.LISTENING || state == OrbState.SPEAKING || state == OrbState.THINKING

    Row(
        modifier = modifier.height(30.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until barCount) {
            val edgeFade = sin(((i + 0.5f) / barCount) * PI.toFloat()).coerceIn(0.25f, 1f)
            val factor = if (active) {
                val s = (sin(t + i * 0.6f) + 1f) / 2f
                (0.18f + s * (0.48f + amplitude * 0.38f)) * edgeFade
            } else {
                (0.14f + ((sin(i * 0.85f) + 1f) / 2f) * 0.16f) * edgeFade
            }
            Canvas(
                modifier = Modifier
                    .width(2.6.dp)
                    .height(28.dp)
            ) {
                val h = (size.height * factor).coerceAtLeast(4f)
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF38BDF8), palette.accentViolet)
                    ),
                    topLeft = Offset(0f, (size.height - h) / 2f),
                    size = Size(size.width, h),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
        }
    }
}
