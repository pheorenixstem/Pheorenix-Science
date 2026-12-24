package com.example.ui.screens.avatar

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.data.AvatarArchetype
import com.example.data.AvatarMood
import com.example.data.PhysicsCharacter
import com.example.ui.screens.sim3d.Vec3
import com.example.ui.screens.sim3d.rotateAndProject
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

fun DrawScope.drawAvatar3D(
    character: PhysicsCharacter,
    mood: AvatarMood,
    time: Float,
    yaw: Float,
    pitch: Float,
    amplitude: Float,
    accentOverride: Color = character.primaryColor,
    glowIntensity: Float = 1.0f,
) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val baseScale = minOf(size.width, size.height) * 0.25f

    val activeAmp = when (mood) {
        AvatarMood.SPEAKING -> (0.35f + 0.55f * abs(sin(time * 9.5f)) + amplitude * 0.45f).coerceIn(0f, 1.3f)
        AvatarMood.LISTENING -> (0.22f + amplitude * 0.9f).coerceIn(0.1f, 1.3f)
        AvatarMood.THINKING -> 0.30f + 0.14f * sin(time * 4.5f)
        AvatarMood.IDLE -> 0.08f + 0.04f * sin(time * 1.9f)
    }

    val primary = accentOverride
    val secondary = accentOverride.copy(alpha = 0.72f)
    val zoom = 1.0f + activeAmp * 0.08f
    val glowMul = glowIntensity.coerceIn(0.25f, 1.5f)

    // Central radiant holographic glow
    val coreProj = rotateAndProject(Vec3(0f, 0f, 0f), yaw, pitch, zoom, center, baseScale)
    val coreR = (38f + activeAmp * 26f) * coreProj.scale * (0.85f + 0.18f * glowMul)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(
                Color.White.copy(alpha = (0.95f * glowMul).coerceIn(0.35f, 1f)),
                primary.copy(alpha = (0.85f * glowMul).coerceIn(0.2f, 1f)),
                secondary.copy(alpha = (0.22f * glowMul).coerceIn(0.05f, 0.5f)),
                Color.Transparent,
            ),
            center = coreProj.screen,
            radius = coreR * 2.1f,
        ),
        radius = coreR * 2.1f,
        center = coreProj.screen,
    )

    fun drawRing3D(
        radius: Float,
        tiltX: Float,
        tiltZ: Float,
        color: Color,
        strokeWidth: Float = 2.6f,
        waveFreq: Float = 0f,
    ) {
        val path = Path()
        val segs = 64
        for (i in 0..segs) {
            val a = (i.toFloat() / segs) * 2f * PI.toFloat()
            val mod = if (waveFreq > 0f) 1f + activeAmp * 0.22f * sin(waveFreq * a + time * 6f) else 1f
            val rx = cos(a) * radius * mod
            val rz = sin(a) * radius * mod
            val y1 = rz * sin(tiltX)
            val z1 = rz * cos(tiltX)
            val x2 = rx * cos(tiltZ) - y1 * sin(tiltZ)
            val y2 = rx * sin(tiltZ) + y1 * cos(tiltZ)
            val pt = rotateAndProject(Vec3(x2, y2, z1), yaw, pitch, zoom, center, baseScale)
            if (i == 0) path.moveTo(pt.screen.x, pt.screen.y) else path.lineTo(pt.screen.x, pt.screen.y)
        }
        drawPath(path, color, style = Stroke(strokeWidth, cap = StrokeCap.Round))
    }

    fun drawEdge(a: Vec3, b: Vec3, color: Color, width: Float = 2.4f) {
        val p1 = rotateAndProject(a, yaw, pitch, zoom, center, baseScale)
        val p2 = rotateAndProject(b, yaw, pitch, zoom, center, baseScale)
        drawLine(color, p1.screen, p2.screen, strokeWidth = width, cap = StrokeCap.Round)
    }

    when (character.archetype) {
        AvatarArchetype.NOVA_ORBITAL -> {
            drawRing3D(1.55f, 0.35f + time * 0.25f, 0.4f, primary.copy(alpha = 0.85f), 3.2f, waveFreq = 6f)
            drawRing3D(1.25f, -0.8f, -0.6f + time * 0.3f, Color(0xFFBAE6FD).copy(alpha = 0.7f), 2.4f)
            drawRing3D(1.85f, 1.1f, 0.1f, secondary.copy(alpha = 0.45f), 1.8f, waveFreq = 8f)
            // Orbiting star beads
            for (i in 0 until 8) {
                val a = time * 1.4f + i * (PI.toFloat() / 4f)
                val pt = rotateAndProject(
                    Vec3(cos(a) * 1.55f, sin(a * 2f) * 0.45f, sin(a) * 1.55f),
                    yaw, pitch, zoom, center, baseScale
                )
                drawCircle(Color.White, 5f * pt.scale, pt.screen)
            }
        }
        AvatarArchetype.ALBERT_RELATIVITY -> {
            // 3D Relativistic Light Cone (double hourglass)
            val rings = 8
            for (k in 0 until 2) {
                val sign = if (k == 0) 1f else -1f
                for (i in 0 until rings) {
                    val a = (i.toFloat() / rings) * 2f * PI.toFloat() + time * 0.3f
                    val rim = Vec3(cos(a) * 1.35f, sign * 1.45f, sin(a) * 1.35f)
                    drawEdge(Vec3(0f, 0f, 0f), rim, primary.copy(alpha = 0.65f), 2.2f)
                }
                val conePath = Path()
                for (i in 0..48) {
                    val a = (i.toFloat() / 48f) * 2f * PI.toFloat()
                    val pt = rotateAndProject(Vec3(cos(a) * 1.35f, sign * 1.45f, sin(a) * 1.35f), yaw, pitch, zoom, center, baseScale)
                    if (i == 0) conePath.moveTo(pt.screen.x, pt.screen.y) else conePath.lineTo(pt.screen.x, pt.screen.y)
                }
                drawPath(conePath, primary.copy(alpha = 0.85f), style = Stroke(2.8f))
            }
            drawRing3D(1.55f, 0f, 0f, Color(0xFFFDE68A).copy(alpha = 0.55f), 2.0f, waveFreq = 5f)
        }
        AvatarArchetype.SERA_QUANTUM -> {
            // 3D Bloch Sphere with oscillating quantum state vector
            drawRing3D(1.45f, 0f, 0f, primary.copy(alpha = 0.7f), 2.4f, waveFreq = 6f)
            drawRing3D(1.45f, PI.toFloat() / 2f, 0f, primary.copy(alpha = 0.5f), 2.0f)
            drawRing3D(1.45f, PI.toFloat() / 2f, PI.toFloat() / 2f, Color(0xFFDDD6FE).copy(alpha = 0.45f), 2.0f)

            val theta = 0.6f + 0.55f * sin(time * 1.3f)
            val phi = time * (1.2f + activeAmp * 2.0f)
            val tip = Vec3(1.45f * sin(theta) * cos(phi), 1.45f * cos(theta), 1.45f * sin(theta) * sin(phi))
            drawEdge(Vec3(0f, -1.75f, 0f), Vec3(0f, 1.75f, 0f), Color(0xFF94A3B8).copy(alpha = 0.5f), 1.6f)
            drawEdge(Vec3(0f, 0f, 0f), tip, Color(0xFF34D399), 4.0f)
            val tipP = rotateAndProject(tip, yaw, pitch, zoom, center, baseScale)
            drawCircle(Color(0xFF34D399), 11f * tipP.scale, tipP.screen)
            drawCircle(Color.White, 5f * tipP.scale, tipP.screen)

            // Quantum cloud sparks
            for (i in 0 until 45) {
                val t = (i + 0.5f) / 45f
                val ct = 1f - 2f * t
                val st = sqrt((1f - ct * ct).coerceAtLeast(0f))
                val pAng = 2.3999f * i + time * 0.7f
                val rad = 1.1f + 0.25f * sin(time * 3f + i)
                val pt = rotateAndProject(Vec3(rad * st * cos(pAng), rad * ct, rad * st * sin(pAng)), yaw, pitch, zoom, center, baseScale)
                drawCircle(primary.copy(alpha = 0.55f), 3.4f * pt.scale, pt.screen)
            }
        }
        AvatarArchetype.ORION_EXPLORER -> {
            // Rotating Dyson-sphere geodesic rings + telemetry poles
            drawRing3D(1.5f, 0.2f + time * 0.2f, 0f, primary.copy(alpha = 0.9f), 3.2f, waveFreq = 4f)
            drawRing3D(1.5f, 1.1f, time * 0.3f, primary.copy(alpha = 0.75f), 2.8f)
            drawRing3D(1.5f, -0.7f, -time * 0.25f, Color(0xFFA7F3D0).copy(alpha = 0.65f), 2.2f)
            for (i in 0 until 12) {
                val a = (i / 12f) * 2f * PI.toFloat() + time * 0.4f
                drawEdge(Vec3(cos(a) * 1.25f, -0.6f, sin(a) * 1.25f), Vec3(cos(a) * 1.25f, 0.6f, sin(a) * 1.25f), primary.copy(alpha = 0.42f), 2f)
            }
        }
        AvatarArchetype.LYRA_PHOTON -> {
            // Crystalline refractive octahedron prism + outward light rays
            val r = 1.38f + activeAmp * 0.16f
            val verts = listOf(
                Vec3(0f, r, 0f),
                Vec3(0f, -r, 0f),
                Vec3(r, 0f, 0f),
                Vec3(-r, 0f, 0f),
                Vec3(0f, 0f, r),
                Vec3(0f, 0f, -r),
            )
            val edges = listOf(
                0 to 2, 0 to 3, 0 to 4, 0 to 5,
                1 to 2, 1 to 3, 1 to 4, 1 to 5,
                2 to 4, 4 to 3, 3 to 5, 5 to 2,
            )
            edges.forEach { (i, j) ->
                drawEdge(verts[i], verts[j], primary.copy(alpha = 0.9f), 3.0f)
            }
            // Twin photon beams
            drawEdge(Vec3(-2.1f, 0f, 0f), Vec3(2.1f, 0f, 0f), Color(0xFFFDE68A).copy(alpha = 0.7f), 2.5f)
            drawRing3D(1.68f, 0.4f, time * 0.25f, primary.copy(alpha = 0.55f), 2.0f, waveFreq = 9f)
        }
        AvatarArchetype.ATLAS_GYRO -> {
            // Triple precision gyroscope gimbal rings
            drawRing3D(1.68f, time * 0.5f, 0f, primary.copy(alpha = 0.9f), 3.6f)
            drawRing3D(1.36f, PI.toFloat() / 2f, time * 0.75f, Color(0xFF93C5FD).copy(alpha = 0.85f), 3.2f)
            drawRing3D(1.04f, -time * 0.9f, PI.toFloat() / 3f, Color(0xFFFDE68A).copy(alpha = 0.8f), 2.8f, waveFreq = 5f)
            drawEdge(Vec3(0f, -1.85f, 0f), Vec3(0f, 1.85f, 0f), primary.copy(alpha = 0.65f), 2.4f)
        }
    }

    // Inner glowing crystal nucleus
    drawCircle(Color.White, (12f + activeAmp * 9f) * coreProj.scale, coreProj.screen)
}
