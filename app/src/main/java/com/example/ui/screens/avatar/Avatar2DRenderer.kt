package com.example.ui.screens.avatar

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.data.AvatarArchetype
import com.example.data.AvatarMood
import com.example.data.PhysicsCharacter
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

fun DrawScope.drawAvatar2D(
    character: PhysicsCharacter,
    mood: AvatarMood,
    time: Float,
    amplitude: Float,
    accentOverride: Color = character.primaryColor,
    glowIntensity: Float = 1.0f,
) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val center = Offset(cx, cy)
    val unit = minOf(size.width, size.height) * 0.25f

    val activeAmp = when (mood) {
        AvatarMood.SPEAKING -> (0.38f + 0.55f * abs(sin(time * 9.5f)) + amplitude * 0.5f).coerceIn(0f, 1.2f)
        AvatarMood.LISTENING -> (0.2f + amplitude * 0.95f).coerceIn(0.1f, 1.2f)
        AvatarMood.THINKING -> 0.28f + 0.14f * sin(time * 4f)
        AvatarMood.IDLE -> 0.08f + 0.04f * sin(time * 1.8f)
    }

    val breathing = 1f + 0.03f * sin(time * 2.1f)
    val primary = accentOverride
    val secondary = accentOverride.copy(alpha = 0.72f)
    val glowAlphaMul = glowIntensity.coerceIn(0.25f, 1.5f)

    // Deep halo glow aura
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                primary.copy(alpha = ((0.34f + activeAmp * 0.24f) * glowAlphaMul).coerceIn(0f, 0.85f)),
                secondary.copy(alpha = (0.14f * glowAlphaMul).coerceIn(0f, 0.4f)),
                Color.Transparent,
            ),
            center = center,
            radius = unit * (2.2f + activeAmp * 0.45f) * (0.85f + 0.15f * glowAlphaMul),
        ),
        radius = unit * (2.2f + activeAmp * 0.45f) * (0.85f + 0.15f * glowAlphaMul),
        center = center,
    )

    // Expanding acoustic ripple rings
    val ringCount = if (mood == AvatarMood.IDLE) 2 else 3
    for (i in 0 until ringCount) {
        val phase = ((time * (if (mood == AvatarMood.SPEAKING) 1.1f else 0.55f) + i * 0.34f) % 1f)
        val r = unit * (1.05f + phase * (0.75f + activeAmp * 0.55f))
        val alpha = (1f - phase) * (if (mood == AvatarMood.IDLE) 0.22f else 0.52f)
        drawCircle(
            color = primary.copy(alpha = alpha),
            radius = r,
            center = center,
            style = Stroke(width = if (mood == AvatarMood.SPEAKING) 2.5f else 1.6f),
        )
    }

    // Archetype background signature motif
    when (character.archetype) {
        AvatarArchetype.NOVA_ORBITAL -> {
            for (angle in listOf(-28f, 34f)) {
                rotate(degrees = angle + time * (if (angle < 0) 14f else -10f), pivot = center) {
                    drawOval(
                        color = primary.copy(alpha = 0.55f),
                        topLeft = Offset(cx - unit * 1.48f, cy - unit * 0.42f),
                        size = Size(unit * 2.96f, unit * 0.84f),
                        style = Stroke(width = 2.6f),
                    )
                }
            }
        }
        AvatarArchetype.ALBERT_RELATIVITY -> {
            // Relativistic spacetime light-cone cross behind head
            val conePath = Path().apply {
                moveTo(cx, cy)
                lineTo(cx - unit * 1.35f, cy - unit * 1.25f)
                lineTo(cx + unit * 1.35f, cy - unit * 1.25f)
                close()
                moveTo(cx, cy)
                lineTo(cx - unit * 1.35f, cy + unit * 1.25f)
                lineTo(cx + unit * 1.35f, cy + unit * 1.25f)
                close()
            }
            drawPath(conePath, primary.copy(alpha = 0.14f))
            drawPath(conePath, primary.copy(alpha = 0.45f), style = Stroke(2f))
        }
        AvatarArchetype.SERA_QUANTUM -> {
            // Interference petal waves
            val wavePath = Path()
            for (i in 0..90) {
                val a = (i / 90f) * 2f * PI.toFloat()
                val mod = unit * (1.28f + 0.18f * sin(6f * a + time * 3.2f) * (0.6f + activeAmp))
                val px = cx + cos(a) * mod
                val py = cy + sin(a) * mod
                if (i == 0) wavePath.moveTo(px, py) else wavePath.lineTo(px, py)
            }
            drawPath(wavePath, primary.copy(alpha = 0.6f), style = Stroke(2.4f))
        }
        AvatarArchetype.ORION_EXPLORER -> {
            // Tactical segmented telemetry arc
            for (i in 0 until 4) {
                drawArc(
                    color = primary.copy(alpha = 0.65f),
                    startAngle = i * 90f + 12f + time * 18f,
                    sweepAngle = 54f,
                    useCenter = false,
                    topLeft = Offset(cx - unit * 1.38f, cy - unit * 1.38f),
                    size = Size(unit * 2.76f, unit * 2.76f),
                    style = Stroke(width = 4f, cap = StrokeCap.Round),
                )
            }
        }
        AvatarArchetype.LYRA_PHOTON -> {
            // Radiant prism burst rays
            val rayCount = 12
            for (i in 0 until rayCount) {
                val a = (i.toFloat() / rayCount) * 2f * PI.toFloat() + time * 0.45f
                val inner = unit * 1.05f
                val outer = unit * (1.35f + (if (i % 2 == 0) 0.25f else 0.08f) + activeAmp * 0.22f)
                drawLine(
                    color = if (i % 2 == 0) primary.copy(alpha = 0.7f) else Color(0xFFFDE68A).copy(alpha = 0.55f),
                    start = Offset(cx + cos(a) * inner, cy + sin(a) * inner),
                    end = Offset(cx + cos(a) * outer, cy + sin(a) * outer),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round,
                )
            }
        }
        AvatarArchetype.ATLAS_GYRO -> {
            // Double mechanical compass rings
            drawCircle(primary.copy(alpha = 0.4f), radius = unit * 1.36f, center = center, style = Stroke(3.2f))
            for (i in 0 until 8) {
                val a = (i.toFloat() / 8f) * 2f * PI.toFloat() - time * 0.35f
                drawCircle(
                    color = primary.copy(alpha = 0.85f),
                    radius = 5f,
                    center = Offset(cx + cos(a) * unit * 1.36f, cy + sin(a) * unit * 1.36f),
                )
            }
        }
    }

    // Stylized floating head / portrait shell
    val bobY = sin(time * 2.4f) * unit * 0.05f
    val headCenter = Offset(cx, cy + bobY)
    val headR = unit * 0.86f * breathing

    drawCircle(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF1A2744), Color(0xFF0A1121)),
            startY = headCenter.y - headR,
            endY = headCenter.y + headR,
        ),
        radius = headR,
        center = headCenter,
    )
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(primary.copy(alpha = 0.9f), secondary.copy(alpha = 0.45f)),
            start = Offset(cx - headR, headCenter.y - headR),
            end = Offset(cx + headR, headCenter.y + headR),
        ),
        radius = headR,
        center = headCenter,
        style = Stroke(width = 3.5f),
    )

    // Shoulders collar silhouette
    val collarPath = Path().apply {
        moveTo(cx - unit * 0.72f, headCenter.y + headR * 0.96f)
        quadraticTo(cx, headCenter.y + headR * 1.32f, cx + unit * 0.72f, headCenter.y + headR * 0.96f)
    }
    drawPath(collarPath, primary.copy(alpha = 0.5f), style = Stroke(3.2f, cap = StrokeCap.Round))

    // Expressive visor band for Orion / sleek eyes for all
    val eyeY = headCenter.y - headR * 0.14f
    val eyeOffsetX = headR * 0.34f
    val blinkCycle = (time % 4.2f)
    val isBlinking = blinkCycle > 4.02f

    if (character.archetype == AvatarArchetype.ORION_EXPLORER) {
        drawRoundRect(
            color = Color(0xFF06251D),
            topLeft = Offset(cx - headR * 0.62f, eyeY - headR * 0.19f),
            size = Size(headR * 1.24f, headR * 0.38f),
            cornerRadius = CornerRadius(headR * 0.18f, headR * 0.18f),
        )
        drawRoundRect(
            color = primary.copy(alpha = 0.85f),
            topLeft = Offset(cx - headR * 0.62f, eyeY - headR * 0.19f),
            size = Size(headR * 1.24f, headR * 0.38f),
            cornerRadius = CornerRadius(headR * 0.18f, headR * 0.18f),
            style = Stroke(2.2f),
        )
    }

    val eyeHeight = when {
        isBlinking -> headR * 0.04f
        mood == AvatarMood.LISTENING -> headR * 0.22f
        mood == AvatarMood.THINKING -> headR * 0.12f
        else -> headR * 0.16f
    }
    val gazeX = if (mood == AvatarMood.THINKING) sin(time * 2.2f) * headR * 0.08f else 0f

    for (dir in listOf(-1f, 1f)) {
        val ex = cx + dir * eyeOffsetX + gazeX
        drawRoundRect(
            color = if (mood == AvatarMood.THINKING) Color(0xFFFDE68A) else primary,
            topLeft = Offset(ex - headR * 0.12f, eyeY - eyeHeight / 2f),
            size = Size(headR * 0.24f, eyeHeight),
            cornerRadius = CornerRadius(eyeHeight, eyeHeight),
        )
        if (!isBlinking) {
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = (eyeHeight * 0.22f).coerceAtLeast(2f),
                center = Offset(ex - headR * 0.03f, eyeY - eyeHeight * 0.18f),
            )
        }
    }

    // Reactive mouth / voice-wave synthesizer
    val mouthY = headCenter.y + headR * 0.30f
    when (mood) {
        AvatarMood.SPEAKING, AvatarMood.LISTENING -> {
            val bars = 7
            val spacing = headR * 0.11f
            for (i in 0 until bars) {
                val rel = i - (bars - 1) / 2f
                val env = (1f - abs(rel) / 4f).coerceAtLeast(0.25f)
                val barH = headR * (0.06f + env * activeAmp * 0.34f * (0.55f + 0.45f * abs(sin(time * 12f + i * 0.9f))))
                val bx = cx + rel * spacing
                drawLine(
                    color = if (mood == AvatarMood.LISTENING) Color(0xFF34D399) else Color.White,
                    start = Offset(bx, mouthY - barH / 2f),
                    end = Offset(bx, mouthY + barH / 2f),
                    strokeWidth = 4.5f,
                    cap = StrokeCap.Round,
                )
            }
        }
        AvatarMood.THINKING -> {
            for (i in -1..1) {
                val pulse = 0.5f + 0.5f * sin(time * 7f - i * 1.1f)
                drawCircle(
                    color = primary.copy(alpha = 0.4f + pulse * 0.6f),
                    radius = (4.5f + pulse * 3f),
                    center = Offset(cx + i * headR * 0.18f, mouthY),
                )
            }
        }
        AvatarMood.IDLE -> {
            val smile = Path().apply {
                moveTo(cx - headR * 0.24f, mouthY - 2f)
                quadraticTo(cx, mouthY + headR * 0.14f, cx + headR * 0.24f, mouthY - 2f)
            }
            drawPath(smile, primary.copy(alpha = 0.85f), style = Stroke(3.6f, cap = StrokeCap.Round))
        }
    }

    // Orbiting spark particles
    for (i in 0 until 6) {
        val a = time * (0.7f + (i % 2) * 0.35f) + i * (2f * PI.toFloat() / 6f)
        val orbitR = unit * (1.18f + (i % 3) * 0.18f + activeAmp * 0.12f)
        val px = cx + cos(a) * orbitR
        val py = cy + sin(a) * orbitR * 0.72f
        drawCircle(
            color = if (i % 2 == 0) primary else Color.White,
            radius = if (i % 2 == 0) 4.5f else 3f,
            center = Offset(px, py),
        )
    }
}
