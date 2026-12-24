package com.example.ui.screens.sim3d

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class Vec3(val x: Float, val y: Float, val z: Float)

data class ProjectedPoint(
    val screen: Offset,
    val depth: Float,
    val scale: Float,
)

data class Star3D(val pos: Vec3, val brightness: Float, val radius: Float)

fun generateStarfield(count: Int = 110, seed: Int = 42): List<Star3D> {
    val rng = Random(seed)
    return List(count) {
        Star3D(
            pos = Vec3(
                x = (rng.nextFloat() * 2f - 1f) * 3.8f,
                y = (rng.nextFloat() * 2f - 1f) * 3.0f,
                z = rng.nextFloat() * 3.5f + 0.5f,
            ),
            brightness = rng.nextFloat() * 0.6f + 0.25f,
            radius = rng.nextFloat() * 1.4f + 0.6f,
        )
    }
}

fun rotateAndProject(
    p: Vec3,
    yaw: Float,
    pitch: Float,
    zoom: Float,
    center: Offset,
    baseScale: Float,
    cameraDist: Float = 5.4f,
): ProjectedPoint {
    val cy = cos(yaw)
    val sy = sin(yaw)
    val cp = cos(pitch)
    val sp = sin(pitch)

    // Rotate around Y axis (yaw)
    val x1 = p.x * cy + p.z * sy
    val z1 = -p.x * sy + p.z * cy

    // Rotate around X axis (pitch)
    val y2 = p.y * cp - z1 * sp
    val z2 = p.y * sp + z1 * cp

    val depth = (cameraDist + z2).coerceAtLeast(0.4f)
    val perspective = (cameraDist / depth) * zoom
    val sx = center.x + x1 * baseScale * perspective
    val syScreen = center.y - y2 * baseScale * perspective
    return ProjectedPoint(
        screen = Offset(sx, syScreen),
        depth = depth,
        scale = perspective,
    )
}

fun DrawScope.drawStarfield(stars: List<Star3D>, yaw: Float) {
    val w = size.width
    val h = size.height
    for (st in stars) {
        val px = (((st.pos.x + yaw * 0.35f + 4f) % 8f + 8f) % 8f / 8f) * w
        val py = ((st.pos.y + 3f) / 6f) * h
        drawCircle(
            color = Color(0xFFDCE8FF).copy(alpha = st.brightness),
            radius = st.radius,
            center = Offset(px, py),
        )
    }
}
