package com.example.ui.screens.particles

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.ui.screens.sim3d.Vec3
import com.example.ui.screens.sim3d.rotateAndProject
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.QuantumViolet
import com.example.ui.theme.StellarAmber
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private data class DrawParticleItem(
    val cur: Offset,
    val prev: Offset,
    val depth: Float,
    val scale: Float,
    val color: Color,
    val energy: Float,
)

fun DrawScope.drawParticleField3D(
    simulation: ParticleFieldSimulation,
    params: ParticleFieldParams,
    time: Float,
    yaw: Float,
    pitch: Float,
    zoom: Float,
) {
    val center = Offset(size.width * 0.5f, size.height * 0.5f)
    val baseScale = minOf(size.width, size.height) * 0.23f

    // 1. Subtle equatorial polar reference rings
    val ringColor = if (params.mode == FieldMode.GRAVITY) {
        StellarAmber.copy(alpha = 0.14f)
    } else {
        QuantumViolet.copy(alpha = 0.16f)
    }
    listOf(0.85f, 1.45f, 2.05f).forEach { r ->
        var prevPt: Offset? = null
        val segments = 48
        for (i in 0..segments) {
            val a = (i.toFloat() / segments) * 6.283185f
            val pt = rotateAndProject(
                Vec3(cos(a) * r, 0f, sin(a) * r),
                yaw, pitch, zoom, center, baseScale,
            ).screen
            prevPt?.let { start ->
                drawLine(color = ringColor, start = start, end = pt, strokeWidth = 1f)
            }
            prevPt = pt
        }
    }

    // 2. Optional 3D Field Vector Lattice (g(r) for gravity, probability current J(r) for quantum)
    if (params.showVectors) {
        val gridValues = listOf(-1.2f, -0.4f, 0.4f, 1.2f)
        val yLevels = listOf(-0.6f, 0.6f)
        for (gy in yLevels) {
            for (gx in gridValues) {
                for (gz in gridValues) {
                    val pos = Vec3(gx, gy, gz)
                    val vec = if (params.mode == FieldMode.GRAVITY) {
                        simulation.sampleGravityVector(pos, params.fieldStrength)
                    } else {
                        simulation.sampleQuantumFluxVector(pos, params.quantumState, time, params.fieldStrength)
                    }
                    val mag = sqrt(vec.x * vec.x + vec.y * vec.y + vec.z * vec.z)
                    if (mag < 0.08f) continue
                    val clampedLen = (mag * 0.14f).coerceIn(0.08f, 0.28f)
                    val endPos = Vec3(
                        x = pos.x + (vec.x / mag) * clampedLen,
                        y = pos.y + (vec.y / mag) * clampedLen,
                        z = pos.z + (vec.z / mag) * clampedLen,
                    )
                    val p0 = rotateAndProject(pos, yaw, pitch, zoom, center, baseScale)
                    val p1 = rotateAndProject(endPos, yaw, pitch, zoom, center, baseScale)
                    val vecColor = if (params.mode == FieldMode.GRAVITY) {
                        Color(0xFF38BDF8).copy(alpha = (0.18f + clampedLen * 0.9f).coerceAtMost(0.45f))
                    } else {
                        AuroraEmerald.copy(alpha = (0.16f + clampedLen * 0.9f).coerceAtMost(0.42f))
                    }
                    drawLine(
                        color = vecColor,
                        start = p0.screen,
                        end = p1.screen,
                        strokeWidth = 1.4f,
                        cap = StrokeCap.Round,
                    )
                    drawCircle(
                        color = vecColor.copy(alpha = (vecColor.alpha * 1.4f).coerceAtMost(0.7f)),
                        radius = 1.7f * p1.scale.coerceIn(0.6f, 1.3f),
                        center = p1.screen,
                    )
                }
            }
        }
    }

    // 3. Shockwave / Measurement Collapse Pulse Ring
    if (simulation.shockwaveAlpha > 0.01f && simulation.shockwaveRadius > 0f) {
        val pulseColor = if (params.mode == FieldMode.GRAVITY) StellarAmber else AuroraEmerald
        var prevPt: Offset? = null
        val r = simulation.shockwaveRadius
        val segments = 56
        for (i in 0..segments) {
            val a = (i.toFloat() / segments) * 6.283185f
            val pt = rotateAndProject(
                Vec3(cos(a) * r, 0f, sin(a) * r),
                yaw, pitch, zoom, center, baseScale,
            ).screen
            prevPt?.let { start ->
                drawLine(
                    color = pulseColor.copy(alpha = simulation.shockwaveAlpha * 0.7f),
                    start = start,
                    end = pt,
                    strokeWidth = 2.6f,
                )
            }
            prevPt = pt
        }
    }

    // 4. Quantum Collapse Measurement Marker
    simulation.collapsePoint?.let { cp ->
        val proj = rotateAndProject(cp, yaw, pitch, zoom, center, baseScale)
        drawCircle(
            color = AuroraEmerald.copy(alpha = 0.25f),
            radius = 24f * proj.scale.coerceIn(0.6f, 1.5f),
            center = proj.screen,
        )
        drawCircle(
            color = AuroraEmerald.copy(alpha = 0.9f),
            radius = 10f * proj.scale.coerceIn(0.6f, 1.4f),
            center = proj.screen,
            style = Stroke(width = 2f),
        )
    }

    // 5. Project & depth-sort particles (far -> near painter's order)
    val items = ArrayList<DrawParticleItem>(simulation.particles.size)
    for (p in simulation.particles) {
        val cur = rotateAndProject(p.position(), yaw, pitch, zoom, center, baseScale)
        val prev = rotateAndProject(p.prevPosition(), yaw, pitch, zoom, center, baseScale)
        val color = if (params.mode == FieldMode.GRAVITY) {
            gravityEnergyToColor(p.energy)
        } else {
            phaseToColor(p.phase, p.energy)
        }
        items.add(
            DrawParticleItem(
                cur = cur.screen,
                prev = prev.screen,
                depth = cur.depth,
                scale = cur.scale,
                color = color,
                energy = p.energy,
            )
        )
    }
    items.sortByDescending { it.depth }

    val trailMul = params.trailIntensity.coerceIn(0f, 1f)
    for (item in items) {
        val depthAlpha = (1.15f - (item.depth - 3.2f) * 0.14f).coerceIn(0.28f, 1.0f)
        val radius = (2.1f + item.energy * 1.15f) * item.scale.coerceIn(0.45f, 1.45f)

        // Motion trail streak
        if (trailMul > 0.05f) {
            val dx = item.cur.x - item.prev.x
            val dy = item.cur.y - item.prev.y
            val tailScale = 1.0f + trailMul * 3.8f
            val tailStart = Offset(item.cur.x - dx * tailScale, item.cur.y - dy * tailScale)
            drawLine(
                color = item.color.copy(alpha = (depthAlpha * trailMul * 0.58f).coerceIn(0f, 0.7f)),
                start = tailStart,
                end = item.cur,
                strokeWidth = (radius * 0.85f).coerceAtLeast(1.0f),
                cap = StrokeCap.Round,
            )
        }

        // Soft halo glow
        if (trailMul > 0.25f) {
            drawCircle(
                color = item.color.copy(alpha = (depthAlpha * 0.20f).coerceIn(0.04f, 0.26f)),
                radius = radius * 2.2f,
                center = item.cur,
            )
        }

        // Bright particle core
        drawCircle(
            color = item.color.copy(alpha = depthAlpha),
            radius = radius,
            center = item.cur,
        )
    }

    // 6. Central Attractor(s) / Atomic Nucleus
    for (att in simulation.attractors) {
        val proj = rotateAndProject(Vec3(att.x, att.y, att.z), yaw, pitch, zoom, center, baseScale)
        val coreR = att.radius * proj.scale.coerceIn(0.6f, 1.5f)
        val glowR = coreR * (3.1f + 0.3f * sin(time * 2.8f))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    att.color.copy(alpha = 0.72f),
                    att.color.copy(alpha = 0.18f),
                    Color.Transparent,
                ),
                center = proj.screen,
                radius = glowR,
            ),
            radius = glowR,
            center = proj.screen,
        )
        drawCircle(
            color = Color.White,
            radius = coreR * 0.58f,
            center = proj.screen,
        )
        drawCircle(
            color = att.color.copy(alpha = 0.9f),
            radius = coreR,
            center = proj.screen,
            style = Stroke(width = 1.6f),
        )
    }

    // 7. Compact XYZ Orientation Triad (top-right corner)
    val triadOrigin = Offset(size.width - 42f, 44f)
    val triadLen = 22f
    val axes = listOf(
        Triple(Vec3(1f, 0f, 0f), Color(0xFFFB7185), "x"),
        Triple(Vec3(0f, 1f, 0f), AuroraEmerald, "y"),
        Triple(Vec3(0f, 0f, 1f), Color(0xFF38BDF8), "z"),
    )
    for ((dir, color, _) in axes) {
        val tip = rotateAndProject(dir, yaw, pitch, 1.0f, triadOrigin, triadLen, cameraDist = 12f).screen
        drawLine(
            color = color.copy(alpha = 0.85f),
            start = triadOrigin,
            end = tip,
            strokeWidth = 2f,
            cap = StrokeCap.Round,
        )
        drawCircle(color = color, radius = 2.4f, center = tip)
    }
}
