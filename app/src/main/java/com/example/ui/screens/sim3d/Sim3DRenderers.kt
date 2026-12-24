package com.example.ui.screens.sim3d

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

// 1. KEPLERIAN 3D ORBITAL MECHANICS
fun DrawScope.drawKeplerOrbits3D(
    time: Float,
    yaw: Float,
    pitch: Float,
    zoom: Float,
    massParam: Float,       // 0.4 .. 2.2
    eccentricity: Float,    // 0.0 .. 0.65
) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val baseScale = minOf(size.width, size.height) * 0.24f

    // Reference equatorial grid ring
    for (ring in 1..3) {
        val r = ring * 0.85f
        val path = Path()
        val segs = 48
        for (i in 0..segs) {
            val a = (i.toFloat() / segs) * 2f * PI.toFloat()
            val pt = rotateAndProject(Vec3(cos(a) * r, 0f, sin(a) * r), yaw, pitch, zoom, center, baseScale)
            if (i == 0) path.moveTo(pt.screen.x, pt.screen.y) else path.lineTo(pt.screen.x, pt.screen.y)
        }
        drawPath(path, Color(0xFF1F3354).copy(alpha = 0.5f), style = Stroke(1.2f))
    }

    data class Body(val a: Float, val inc: Float, val eccScale: Float, val color: Color, val r: Float, val speedMul: Float)
    val bodies = listOf(
        Body(0.95f, 0.12f, 0.6f, Color(0xFF38BDF8), 9f, 1.8f),
        Body(1.55f, -0.22f, 1.0f, Color(0xFF34D399), 13f, 1.0f),
        Body(2.25f, 0.34f, 1.25f, Color(0xFFA78BFA), 11f, 0.58f),
    )

    val drawList = mutableListOf<Pair<Float, () -> Unit>>()

    // Draw orbits
    for (b in bodies) {
        val e = (eccentricity * b.eccScale).coerceIn(0f, 0.72f)
        val semiB = b.a * sqrt(1f - e * e)
        val focusOffset = b.a * e
        val path = Path()
        for (i in 0..72) {
            val theta = (i.toFloat() / 72f) * 2f * PI.toFloat()
            val lx = cos(theta) * b.a - focusOffset
            val lz = sin(theta) * semiB
            val ly = lz * sin(b.inc)
            val lzRot = lz * cos(b.inc)
            val pt = rotateAndProject(Vec3(lx, ly, lzRot), yaw, pitch, zoom, center, baseScale)
            if (i == 0) path.moveTo(pt.screen.x, pt.screen.y) else path.lineTo(pt.screen.x, pt.screen.y)
        }
        drawPath(path, b.color.copy(alpha = 0.38f), style = Stroke(2f))

        // Kepler's 2nd law: faster near perihelion (r smaller)
        val angle = time * b.speedMul * sqrt(massParam) / b.a.let { it * 0.7f }
        val rNow = b.a * (1f - e * e) / (1f + e * cos(angle))
        val lx = cos(angle) * rNow
        val lz = sin(angle) * rNow
        val ly = lz * sin(b.inc)
        val lzRot = lz * cos(b.inc)
        val planetPos = Vec3(lx, ly, lzRot)
        val projected = rotateAndProject(planetPos, yaw, pitch, zoom, center, baseScale)

        // Tangent velocity vector indicator
        val dAngle = 0.08f
        val rNext = b.a * (1f - e * e) / (1f + e * cos(angle + dAngle))
        val nx = cos(angle + dAngle) * rNext
        val nz = sin(angle + dAngle) * rNext
        val nextPos = Vec3(nx, nz * sin(b.inc), nz * cos(b.inc))
        val nextProj = rotateAndProject(nextPos, yaw, pitch, zoom, center, baseScale)
        val vDir = Offset(nextProj.screen.x - projected.screen.x, nextProj.screen.y - projected.screen.y)
        val vLen = sqrt(vDir.x * vDir.x + vDir.y * vDir.y).coerceAtLeast(0.01f)
        val vArrowEnd = Offset(
            projected.screen.x + vDir.x / vLen * (22f + 16f / (rNow / b.a)),
            projected.screen.y + vDir.y / vLen * (22f + 16f / (rNow / b.a)),
        )

        drawList += projected.depth to {
            drawLine(
                color = b.color.copy(alpha = 0.75f),
                start = projected.screen,
                end = vArrowEnd,
                strokeWidth = 2.4f,
                cap = StrokeCap.Round,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, b.color, b.color.copy(alpha = 0f)),
                    center = projected.screen,
                    radius = b.r * projected.scale * 1.9f,
                ),
                radius = b.r * projected.scale * 1.9f,
                center = projected.screen,
            )
            drawCircle(
                color = b.color,
                radius = b.r * projected.scale * 0.7f,
                center = projected.screen,
            )
        }
    }

    // Central star
    val starProj = rotateAndProject(Vec3(0f, 0f, 0f), yaw, pitch, zoom, center, baseScale)
    val starRadius = (26f + massParam * 14f) * starProj.scale
    drawList += starProj.depth to {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFF7D6),
                    Color(0xFFF59E0B),
                    Color(0xFFF59E0B).copy(alpha = 0.18f),
                    Color.Transparent,
                ),
                center = starProj.screen,
                radius = starRadius * 2.1f,
            ),
            radius = starRadius * 2.1f,
            center = starProj.screen,
        )
        drawCircle(
            color = Color(0xFFFFF3C4),
            radius = starRadius * 0.55f,
            center = starProj.screen,
        )
    }

    drawList.sortedByDescending { it.first }.forEach { it.second() }
}

// 2. 3D SPACETIME CURVATURE WELL (Flamm's Paraboloid)
fun DrawScope.drawSpacetimeWell3D(
    time: Float,
    yaw: Float,
    pitch: Float,
    zoom: Float,
    massDepth: Float,   // 0.4 .. 2.2
    gridDensity: Int = 18,
) {
    val center = Offset(size.width / 2f, size.height * 0.45f)
    val baseScale = minOf(size.width, size.height) * 0.25f
    val span = 2.4f

    fun wellY(x: Float, z: Float): Float {
        val r = sqrt(x * x + z * z)
        return -massDepth * 1.15f / (r * 0.95f + 0.52f) + 0.35f
    }

    val half = gridDensity / 2
    // X-parallel grid lines
    for (iz in -half..half) {
        val z = (iz.toFloat() / half) * span
        val path = Path()
        for (ix in -half..half) {
            val x = (ix.toFloat() / half) * span
            val y = wellY(x, z)
            val pt = rotateAndProject(Vec3(x, y, z), yaw, pitch, zoom, center, baseScale)
            if (ix == -half) path.moveTo(pt.screen.x, pt.screen.y) else path.lineTo(pt.screen.x, pt.screen.y)
        }
        val distRatio = (1f - abs(iz).toFloat() / half).coerceIn(0f, 1f)
        val strokeColor = if (distRatio > 0.6f) {
            Color(0xFF38BDF8).copy(alpha = 0.28f + distRatio * 0.45f)
        } else {
            Color(0xFF1D4E89).copy(alpha = 0.25f + distRatio * 0.3f)
        }
        drawPath(path, strokeColor, style = Stroke(1.5f))
    }

    // Z-parallel grid lines
    for (ix in -half..half) {
        val x = (ix.toFloat() / half) * span
        val path = Path()
        for (iz in -half..half) {
            val z = (iz.toFloat() / half) * span
            val y = wellY(x, z)
            val pt = rotateAndProject(Vec3(x, y, z), yaw, pitch, zoom, center, baseScale)
            if (iz == -half) path.moveTo(pt.screen.x, pt.screen.y) else path.lineTo(pt.screen.x, pt.screen.y)
        }
        val distRatio = (1f - abs(ix).toFloat() / half).coerceIn(0f, 1f)
        val strokeColor = Color(0xFF38BDF8).copy(alpha = 0.18f + distRatio * 0.42f)
        drawPath(path, strokeColor, style = Stroke(1.5f))
    }

    // Light-bending geodesic rays curving past the mass
    for (offsetIdx in listOf(-0.85f, 0.85f)) {
        val rayPath = Path()
        for (step in 0..48) {
            val u = -span + (step.toFloat() / 48f) * span * 2f
            val bend = (massDepth * 0.42f) / (u * u + 0.65f)
            val z = offsetIdx - offsetIdx * bend * 0.65f
            val y = wellY(u, z) + 0.16f
            val pt = rotateAndProject(Vec3(u, y, z), yaw, pitch, zoom, center, baseScale)
            if (step == 0) rayPath.moveTo(pt.screen.x, pt.screen.y) else rayPath.lineTo(pt.screen.x, pt.screen.y)
        }
        drawPath(rayPath, Color(0xFFFBBF24).copy(alpha = 0.8f), style = Stroke(2.2f))
    }

    // Massive central sphere hovering inside the funnel
    val massCenter = rotateAndProject(Vec3(0f, 0.2f - massDepth * 0.1f, 0f), yaw, pitch, zoom, center, baseScale)
    val mr = (18f + massDepth * 14f) * massCenter.scale
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFFFFF0B8), Color(0xFFF59E0B), Color(0xFF78350F), Color.Transparent),
            center = massCenter.screen,
            radius = mr * 1.45f,
        ),
        radius = mr * 1.45f,
        center = massCenter.screen,
    )
    drawCircle(color = Color(0xFFFBBF24), radius = mr * 0.68f, center = massCenter.screen)

    // Orbiting test particle following the curved surface
    val orbitR = 1.25f
    val ox = cos(time * 1.15f) * orbitR
    val oz = sin(time * 1.15f) * orbitR
    val oy = wellY(ox, oz) + 0.08f
    val oProj = rotateAndProject(Vec3(ox, oy, oz), yaw, pitch, zoom, center, baseScale)
    drawCircle(color = Color(0xFF34D399), radius = 9f * oProj.scale, center = oProj.screen)
    drawCircle(color = Color.White, radius = 4f * oProj.scale, center = oProj.screen)
}

// 3. 3D QUANTUM ATOMIC ORBITALS (s, p, and d wave cloud)
fun DrawScope.drawQuantumOrbital3D(
    time: Float,
    yaw: Float,
    pitch: Float,
    zoom: Float,
    orbitalLevel: Int,   // 1 = 1s, 2 = 2p, 3 = 3d
    waveIntensity: Float,
) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val baseScale = minOf(size.width, size.height) * 0.28f

    val points = mutableListOf<Triple<ProjectedPoint, Color, Float>>()

    // Deterministic spherical probability cloud sampling
    val count = 320
    val goldenAngle = 2.3999632f
    for (i in 0 until count) {
        val t = (i.toFloat() + 0.5f) / count
        val cosTheta = 1f - 2f * t
        val sinTheta = sqrt((1f - cosTheta * cosTheta).coerceAtLeast(0f))
        val phi = goldenAngle * i + time * 0.45f

        val phase = sin(time * 2.1f + i * 0.13f) * 0.08f * waveIntensity
        val (r, color) = when (orbitalLevel) {
            1 -> {
                // 1s spherical Gaussian shell
                val shell = 0.95f + 0.45f * sin(i * 1.7f) + phase
                shell to Color(0xFF38BDF8)
            }
            2 -> {
                // 2p dumbbell lobes Y_1^0 ∝ cos(theta)
                val amp = abs(cosTheta)
                val shell = 0.35f + 1.45f * amp + phase
                val c = if (cosTheta >= 0) Color(0xFF38BDF8) else Color(0xFFF59E0B)
                shell to c
            }
            else -> {
                // 3d clover / torus-lobe Y_2^0 ∝ 3cos²θ − 1
                val y20 = 0.5f * (3f * cosTheta * cosTheta - 1f)
                val shell = 0.25f + 1.65f * abs(y20) + phase
                val c = if (y20 >= 0) Color(0xFFA78BFA) else Color(0xFF34D399)
                shell to c
            }
        }

        val x = r * sinTheta * cos(phi)
        val y = r * cosTheta
        val z = r * sinTheta * sin(phi)
        val proj = rotateAndProject(Vec3(x, y, z), yaw, pitch, zoom, center, baseScale)
        val alpha = ((1.2f - (proj.depth - 3.6f) * 0.25f) * (0.45f + 0.35f * waveIntensity)).coerceIn(0.15f, 0.9f)
        points += Triple(proj, color.copy(alpha = alpha), (3.2f + (r * 1.4f)) * proj.scale)
    }

    // Add Bohr-de Broglie standing wave ring around nucleus
    val ringPath = Path()
    val lobes = orbitalLevel + 2
    for (i in 0..96) {
        val a = (i.toFloat() / 96f) * 2f * PI.toFloat()
        val r = 1.6f + 0.14f * waveIntensity * sin(lobes * a - time * 3.5f)
        val pt = rotateAndProject(Vec3(cos(a) * r, 0f, sin(a) * r), yaw, pitch, zoom, center, baseScale)
        if (i == 0) ringPath.moveTo(pt.screen.x, pt.screen.y) else ringPath.lineTo(pt.screen.x, pt.screen.y)
    }
    drawPath(ringPath, Color(0xFFE2E8F0).copy(alpha = 0.32f), style = Stroke(1.6f))

    points.sortByDescending { it.first.depth }
    val nucProj = rotateAndProject(Vec3(0f, 0f, 0f), yaw, pitch, zoom, center, baseScale)

    var drewNucleus = false
    for ((proj, color, rad) in points) {
        if (!drewNucleus && proj.depth < nucProj.depth) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color.White, Color(0xFFF59E0B), Color.Transparent),
                    center = nucProj.screen,
                    radius = 22f * nucProj.scale,
                ),
                radius = 22f * nucProj.scale,
                center = nucProj.screen,
            )
            drewNucleus = true
        }
        drawCircle(color = color, radius = rad, center = proj.screen)
    }
    if (!drewNucleus) {
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color.White, Color(0xFFF59E0B), Color.Transparent),
                center = nucProj.screen,
                radius = 22f * nucProj.scale,
            ),
            radius = 22f * nucProj.scale,
            center = nucProj.screen,
        )
    }
}

// 4. 3D ELECTROMAGNETIC WAVE PROPAGATION (E ⊥ B ⊥ c)
fun DrawScope.drawEmWave3D(
    time: Float,
    yaw: Float,
    pitch: Float,
    zoom: Float,
    frequency: Float,   // 0.6 .. 2.4
    amplitude: Float,   // 0.3 .. 1.3
) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val baseScale = minOf(size.width, size.height) * 0.25f

    // Propagation axis (c direction)
    val axisStart = rotateAndProject(Vec3(-2.4f, 0f, 0f), yaw, pitch, zoom, center, baseScale)
    val axisEnd = rotateAndProject(Vec3(2.4f, 0f, 0f), yaw, pitch, zoom, center, baseScale)
    drawLine(Color(0xFF64748B), axisStart.screen, axisEnd.screen, strokeWidth = 2.4f)

    val ePath = Path()
    val bPath = Path()
    val samples = 64
    for (i in 0..samples) {
        val x = -2.2f + (i.toFloat() / samples) * 4.4f
        val valWave = sin(x * frequency * 2.2f - time * frequency * 3.0f) * amplitude
        val eProj = rotateAndProject(Vec3(x, valWave, 0f), yaw, pitch, zoom, center, baseScale)
        val bProj = rotateAndProject(Vec3(x, 0f, valWave), yaw, pitch, zoom, center, baseScale)

        if (i == 0) {
            ePath.moveTo(eProj.screen.x, eProj.screen.y)
            bPath.moveTo(bProj.screen.x, bProj.screen.y)
        } else {
            ePath.lineTo(eProj.screen.x, eProj.screen.y)
            bPath.lineTo(bProj.screen.x, bProj.screen.y)
        }

        if (i % 3 == 0) {
            val basePt = rotateAndProject(Vec3(x, 0f, 0f), yaw, pitch, zoom, center, baseScale)
            drawLine(
                color = Color(0xFF38BDF8).copy(alpha = 0.65f),
                start = basePt.screen,
                end = eProj.screen,
                strokeWidth = 2f,
            )
            drawLine(
                color = Color(0xFFF59E0B).copy(alpha = 0.65f),
                start = basePt.screen,
                end = bProj.screen,
                strokeWidth = 2f,
            )
        }
    }

    drawPath(bPath, Color(0xFFF59E0B), style = Stroke(3.6f, cap = StrokeCap.Round))
    drawPath(ePath, Color(0xFF38BDF8), style = Stroke(3.6f, cap = StrokeCap.Round))
}

// 5. 3D RELATIVISTIC BLACK HOLE & DOPPLER-BEAMED ACCRETION DISK
fun DrawScope.drawBlackHoleDisk3D(
    time: Float,
    yaw: Float,
    pitch: Float,
    zoom: Float,
    spinFactor: Float,   // 0.4 .. 2.2
    diskDensity: Float,  // 0.4 .. 1.4
) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val baseScale = minOf(size.width, size.height) * 0.25f

    data class DiskParticle(val pos: Vec3, val color: Color, val radius: Float)
    val back = mutableListOf<Pair<Float, DiskParticle>>()
    val front = mutableListOf<Pair<Float, DiskParticle>>()

    val bhProj = rotateAndProject(Vec3(0f, 0f, 0f), yaw, pitch, zoom, center, baseScale)
    val horizonRadius = 62f * bhProj.scale

    val count = (280 * diskDensity).toInt().coerceIn(100, 420)
    for (i in 0 until count) {
        val frac = (i % 40) / 40f
        val r = 0.92f + frac * 1.45f
        val angularSpeed = (2.1f * spinFactor) / (r * sqrt(r))
        val angle = (i * 0.6180339f * 2f * PI.toFloat()) + time * angularSpeed
        val yJitter = sin(i * 12.3f) * 0.045f * (1f + frac)

        val x = cos(angle) * r
        val z = sin(angle) * r
        val proj = rotateAndProject(Vec3(x, yJitter, z), yaw, pitch, zoom, center, baseScale)

        // Approximate Doppler beaming (approaching left side brighter/whiter-cyan, receding right side deeper amber-red)
        val doppler = (-sin(angle + yaw)).coerceIn(-1f, 1f)
        val heat = exp(-frac * 1.3f)
        val baseColor = if (doppler > 0f) {
            Color(
                red = (0.98f - doppler * 0.25f).coerceIn(0f, 1f),
                green = (0.76f + doppler * 0.20f * heat).coerceIn(0f, 1f),
                blue = (0.35f + doppler * 0.55f * heat).coerceIn(0f, 1f),
                alpha = (0.45f + 0.45f * heat + 0.1f * doppler).coerceIn(0.25f, 0.98f),
            )
        } else {
            Color(
                red = (0.95f + doppler * 0.22f).coerceIn(0.45f, 1f),
                green = (0.55f + doppler * 0.35f).coerceIn(0.12f, 0.9f),
                blue = (0.14f + doppler * 0.10f).coerceIn(0.02f, 0.4f),
                alpha = (0.38f + 0.35f * heat + 0.18f * doppler).coerceIn(0.15f, 0.85f),
            )
        }

        val item = proj.depth to DiskParticle(Vec3(x, yJitter, z), baseColor, (3.6f + heat * 4.5f) * proj.scale)
        if (proj.depth > bhProj.depth) back += item else front += item
    }

    // Back half of accretion disk
    back.sortedByDescending { it.first }.forEach { (_, p) ->
        val proj = rotateAndProject(p.pos, yaw, pitch, zoom, center, baseScale)
        drawCircle(p.color, p.radius, proj.screen)
    }

    // Gravitational lensing halo warped above & below the event horizon
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.Black,
                Color.Black,
                Color(0xFF38BDF8).copy(alpha = 0.65f),
                Color(0xFFF59E0B).copy(alpha = 0.52f),
                Color(0xFFB45309).copy(alpha = 0.18f),
                Color.Transparent,
            ),
            center = bhProj.screen,
            radius = horizonRadius * 1.9f,
        ),
        radius = horizonRadius * 1.9f,
        center = bhProj.screen,
    )

    // Bent photon ring arc
    drawCircle(
        color = Color(0xFFBAE6FD).copy(alpha = 0.72f),
        radius = horizonRadius * 1.07f,
        center = bhProj.screen,
        style = Stroke(2.2f),
    )

    // Pure black event horizon shadow
    drawCircle(color = Color(0xFF010205), radius = horizonRadius, center = bhProj.screen)

    // Front half of accretion disk
    front.sortedByDescending { it.first }.forEach { (_, p) ->
        val proj = rotateAndProject(p.pos, yaw, pitch, zoom, center, baseScale)
        drawCircle(p.color, p.radius, proj.screen)
    }
}
