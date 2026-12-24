package com.example.ui.screens.particles

import androidx.compose.ui.graphics.Color
import com.example.ui.screens.sim3d.Vec3
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.QuantumViolet
import com.example.ui.theme.StellarAmber
import com.example.ui.theme.SupernovaRose
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class ParticleFieldSimulation(seed: Int = 2026) {
    private val rng = Random(seed)
    val particles: MutableList<Particle3D> = ArrayList(640)
    var attractors: List<Attractor3D> = emptyList()
        private set
    var shockwaveRadius: Float = -1f
        private set
    var shockwaveAlpha: Float = 0f
        private set
    var collapsePoint: Vec3? = null
        private set
    private var collapseTimer: Float = 0f

    fun rebuild(params: ParticleFieldParams, time: Float) {
        particles.clear()
        shockwaveRadius = -1f
        shockwaveAlpha = 0f
        collapsePoint = null
        collapseTimer = 0f
        updateAttractors(params, time)

        repeat(params.particleCount) { idx ->
            particles += if (params.mode == FieldMode.GRAVITY) {
                spawnGravityParticle(idx, params.particleCount, params.fieldStrength)
            } else {
                spawnQuantumParticle(params.quantumState)
            }
        }
    }

    fun resizeIfNeeded(params: ParticleFieldParams, time: Float) {
        val target = params.particleCount
        updateAttractors(params, time)
        if (particles.size < target) {
            repeat(target - particles.size) { idx ->
                particles += if (params.mode == FieldMode.GRAVITY) {
                    spawnGravityParticle(idx, target, params.fieldStrength)
                } else {
                    spawnQuantumParticle(params.quantumState)
                }
            }
        } else if (particles.size > target) {
            while (particles.size > target) {
                particles.removeAt(particles.lastIndex)
            }
        }
    }

    fun triggerPulse(params: ParticleFieldParams) {
        shockwaveRadius = 0.08f
        shockwaveAlpha = 1.0f
        if (params.mode == FieldMode.GRAVITY) {
            for (p in particles) {
                val r = sqrt(p.x * p.x + p.y * p.y + p.z * p.z).coerceAtLeast(0.25f)
                val impulse = (1.15f / (0.6f + r)) * params.fieldStrength.coerceIn(0.6f, 1.8f)
                p.vx += (p.x / r) * impulse
                p.vy += (p.y / r) * impulse * 0.65f
                p.vz += (p.z / r) * impulse
            }
        } else {
            // Quantum measurement collapse toward a random high-probability point
            val angle = rng.nextFloat() * (2f * PI.toFloat())
            val rad = 0.55f + rng.nextFloat() * 0.45f
            val target = Vec3(
                x = cos(angle) * rad,
                y = (rng.nextFloat() - 0.5f) * 0.9f,
                z = sin(angle) * rad,
            )
            collapsePoint = target
            collapseTimer = 1.35f
            for (p in particles) {
                p.vx += (target.x - p.x) * 3.8f
                p.vy += (target.y - p.y) * 3.8f
                p.vz += (target.z - p.z) * 3.8f
                p.phase += rng.nextFloat() * 1.4f
            }
        }
    }

    fun step(dtRaw: Float, time: Float, params: ParticleFieldParams): ParticleTelemetry {
        val dt = (dtRaw * params.speedScale).coerceIn(0.001f, 0.045f)
        updateAttractors(params, time)

        if (shockwaveAlpha > 0f) {
            shockwaveRadius += dt * 2.4f
            shockwaveAlpha = (shockwaveAlpha - dt * 0.72f).coerceAtLeast(0f)
        }
        if (collapseTimer > 0f) {
            collapseTimer = (collapseTimer - dt).coerceAtLeast(0f)
            if (collapseTimer == 0f) collapsePoint = null
        }

        var speedSum = 0f
        if (params.mode == FieldMode.GRAVITY) {
            val softeningSq = 0.085f
            val gScale = 1.35f * params.fieldStrength
            for (p in particles) {
                p.prevX = p.x
                p.prevY = p.y
                p.prevZ = p.z

                var ax = 0f
                var ay = 0f
                var az = 0f
                var potential = 0f
                for (att in attractors) {
                    val dx = att.x - p.x
                    val dy = att.y - p.y
                    val dz = att.z - p.z
                    val distSq = dx * dx + dy * dy + dz * dz + softeningSq
                    val invDist = 1f / sqrt(distSq)
                    val invDist3 = invDist * invDist * invDist
                    val accel = gScale * att.mass * invDist3
                    ax += dx * accel
                    ay += dy * accel
                    az += dz * accel
                    potential -= gScale * att.mass * invDist
                }

                // Gentle restoring damping if particle escapes far outside viewport
                val rSq = p.x * p.x + p.y * p.y + p.z * p.z
                if (rSq > 16f) {
                    ax -= p.x * 0.45f
                    ay -= p.y * 0.45f
                    az -= p.z * 0.45f
                }

                p.vx = (p.vx + ax * dt).coerceIn(-5.5f, 5.5f)
                p.vy = (p.vy + ay * dt).coerceIn(-5.5f, 5.5f)
                p.vz = (p.vz + az * dt).coerceIn(-5.5f, 5.5f)
                p.x += p.vx * dt
                p.y += p.vy * dt
                p.z += p.vz * dt

                val speed = sqrt(p.vx * p.vx + p.vy * p.vy + p.vz * p.vz)
                p.energy = speed * 0.65f + abs(potential) * 0.08f
                speedSum += speed

                // Respawn if swallowed deep inside singularity or far flung
                if (rSq > 25f || speed > 5.45f) {
                    val fresh = spawnGravityParticle(rng.nextInt(params.particleCount), params.particleCount, params.fieldStrength)
                    p.x = fresh.x; p.y = fresh.y; p.z = fresh.z
                    p.prevX = fresh.x; p.prevY = fresh.y; p.prevZ = fresh.z
                    p.vx = fresh.vx; p.vy = fresh.vy; p.vz = fresh.vz
                }
            }
        } else {
            val omega = (1.65f * params.fieldStrength).coerceIn(0.4f, 4.2f)
            val cp = collapsePoint
            for (p in particles) {
                p.prevX = p.x
                p.prevY = p.y
                p.prevZ = p.z

                // Bohmian-like phase swirl around symmetry axis modulated by wavefunction mode
                val angularSpeed = when (params.quantumState) {
                    QuantumStateMode.S1 -> omega * 0.55f / (0.45f + p.homeRadius)
                    QuantumStateMode.P2 -> omega * (0.75f + 0.35f * cos(p.baseTheta))
                    QuantumStateMode.D3 -> omega * (0.6f + 0.55f * sin(2f * p.baseTheta))
                    QuantumStateMode.SUPERPOSITION -> omega * (0.75f + 0.55f * sin(time * 1.4f + p.homeRadius * 2.1f))
                }
                val newPhi = p.basePhi + angularSpeed * dt
                p.basePhi = newPhi

                val breathe = when (params.quantumState) {
                    QuantumStateMode.SUPERPOSITION -> 1f + 0.20f * sin(time * 2.2f + p.baseTheta * 2f)
                    else -> 1f + 0.09f * sin(time * 1.5f + p.homeRadius * 3f)
                }

                val targetR = p.homeRadius * breathe * (0.85f + 0.15f * params.fieldStrength)
                val sinT = sin(p.baseTheta)
                val cosT = cos(p.baseTheta)

                val tx: Float
                val ty: Float
                val tz: Float
                if (cp != null && collapseTimer > 0.35f) {
                    val pull = 0.22f
                    tx = cp.x + (p.x - cp.x) * pull
                    ty = cp.y + (p.y - cp.y) * pull
                    tz = cp.z + (p.z - cp.z) * pull
                } else {
                    tx = targetR * sinT * cos(newPhi)
                    ty = targetR * cosT
                    tz = targetR * sinT * sin(newPhi)
                }

                val stiffness = if (cp != null) 4.2f else 5.5f
                p.vx = (p.vx + (tx - p.x) * stiffness * dt) * 0.88f
                p.vy = (p.vy + (ty - p.y) * stiffness * dt) * 0.88f
                p.vz = (p.vz + (tz - p.z) * stiffness * dt) * 0.88f

                p.x += p.vx * dt
                p.y += p.vy * dt
                p.z += p.vz * dt

                p.phase = (p.phase + omega * dt + angularSpeed * 0.25f * dt) % (2f * PI.toFloat())
                val probDensity = evaluateWaveIntensity(p.x, p.y, p.z, params.quantumState, time)
                p.energy = probDensity.coerceIn(0f, 1.5f)
                speedSum += sqrt(p.vx * p.vx + p.vy * p.vy + p.vz * p.vz)
            }
        }

        val count = particles.size.coerceAtLeast(1)
        return ParticleTelemetry(
            activeCount = particles.size,
            meanSpeed = speedSum / count,
            fieldEnergyLabel = if (params.mode == FieldMode.GRAVITY) {
                "M=${"%.1f".format(attractors.sumOf { it.mass.toDouble() })}"
            } else {
                params.quantumState.readout
            },
            wavePhaseRad = (time * params.fieldStrength) % (2f * PI.toFloat()),
        )
    }

    fun sampleGravityVector(pos: Vec3, strength: Float): Vec3 {
        var ax = 0f
        var ay = 0f
        var az = 0f
        val softeningSq = 0.22f
        val gScale = 1.2f * strength
        for (att in attractors) {
            val dx = att.x - pos.x
            val dy = att.y - pos.y
            val dz = att.z - pos.z
            val d2 = dx * dx + dy * dy + dz * dz + softeningSq
            val invD = 1f / sqrt(d2)
            val f = gScale * att.mass * invD * invD * invD
            ax += dx * f
            ay += dy * f
            az += dz * f
        }
        return Vec3(ax, ay, az)
    }

    fun sampleQuantumFluxVector(pos: Vec3, state: QuantumStateMode, time: Float, strength: Float): Vec3 {
        val r = sqrt(pos.x * pos.x + pos.y * pos.y + pos.z * pos.z).coerceAtLeast(0.25f)
        // Azimuthal probability current J_phi ~ sin(theta) / r plus radial interference oscillation
        val swirl = (0.75f * strength) / (0.6f + r * 0.7f)
        val radialPulse = when (state) {
            QuantumStateMode.SUPERPOSITION -> 0.45f * sin(time * 2.2f - r * 2.6f)
            QuantumStateMode.D3 -> 0.28f * cos(time * 1.7f + pos.y * 2.0f)
            else -> 0.14f * sin(time * 1.4f - r * 2.0f)
        }
        val jx = (-pos.z / r) * swirl + (pos.x / r) * radialPulse
        val jz = (pos.x / r) * swirl + (pos.z / r) * radialPulse
        val jy = if (state == QuantumStateMode.P2 || state == QuantumStateMode.SUPERPOSITION) {
            0.22f * cos(time * 1.9f + atan2(pos.z, pos.x))
        } else {
            0f
        }
        return Vec3(jx, jy, jz)
    }

    private fun updateAttractors(params: ParticleFieldParams, time: Float) {
        attractors = when (params.mode) {
            FieldMode.QUANTUM -> listOf(
                Attractor3D(0f, 0f, 0f, mass = 1.0f, color = Color(0xFFE0F2FE), radius = 5.5f)
            )
            FieldMode.GRAVITY -> when (params.gravityConfig) {
                GravityConfig.SINGLE_WELL -> listOf(
                    Attractor3D(0f, 0f, 0f, mass = 2.6f, color = StellarAmber, radius = 11f)
                )
                GravityConfig.BINARY_STARS -> {
                    val omega = time * 0.85f * params.speedScale.coerceAtLeast(0.2f)
                    val sep = 0.72f
                    listOf(
                        Attractor3D(cos(omega) * sep, 0f, sin(omega) * sep, mass = 1.55f, color = Color(0xFF38BDF8), radius = 8.5f),
                        Attractor3D(-cos(omega) * sep, 0f, -sin(omega) * sep, mass = 1.35f, color = StellarAmber, radius = 8.0f),
                    )
                }
                GravityConfig.TRIPLE_CLUSTER -> {
                    val omega = time * 0.65f * params.speedScale.coerceAtLeast(0.2f)
                    val sep = 0.92f
                    listOf(
                        Attractor3D(cos(omega) * sep, sin(omega * 0.7f) * 0.25f, sin(omega) * sep, mass = 1.15f, color = StellarAmber, radius = 7.5f),
                        Attractor3D(cos(omega + 2.094f) * sep, -sin(omega * 0.7f) * 0.22f, sin(omega + 2.094f) * sep, mass = 1.10f, color = Color(0xFF38BDF8), radius = 7.2f),
                        Attractor3D(cos(omega + 4.189f) * sep, sin(omega * 0.5f) * 0.18f, sin(omega + 4.189f) * sep, mass = 1.05f, color = SupernovaRose, radius = 7.0f),
                    )
                }
            }
        }
    }

    private fun spawnGravityParticle(index: Int, total: Int, strength: Float): Particle3D {
        val phi = rng.nextFloat() * 2f * PI.toFloat()
        val ringT = index.toFloat() / total.coerceAtLeast(1)
        val radius = 0.95f + ringT * 1.45f + (rng.nextFloat() - 0.5f) * 0.28f
        val height = (rng.nextFloat() - 0.5f) * 0.42f
        val x = cos(phi) * radius
        val z = sin(phi) * radius

        val totalMass = attractors.sumOf { it.mass.toDouble() }.toFloat().coerceAtLeast(1.0f)
        val circularSpeed = sqrt((1.35f * strength * totalMass) / radius.coerceAtLeast(0.4f)) *
            (0.88f + rng.nextFloat() * 0.26f)
        val vx = -sin(phi) * circularSpeed
        val vz = cos(phi) * circularSpeed
        val vy = (rng.nextFloat() - 0.5f) * 0.18f

        return Particle3D(
            x = x, y = height, z = z,
            vx = vx, vy = vy, vz = vz,
            phase = phi,
            homeRadius = radius,
            basePhi = phi,
        )
    }

    private fun spawnQuantumParticle(state: QuantumStateMode): Particle3D {
        // Rejection-sampled spherical coordinates matching |ψ_nlm|^2 angular lobes
        var r = 0.8f
        var theta = 0f
        var phi = 0f
        var sign = 1f

        for (attempt in 0 until 24) {
            val u = rng.nextFloat()
            val candidateR = 0.22f + u * u * 1.78f
            val candidateTheta = acos((rng.nextFloat() * 2f - 1f).coerceIn(-1f, 1f))
            val candidatePhi = rng.nextFloat() * 2f * PI.toFloat()

            val (prob, psiSign) = when (state) {
                QuantumStateMode.S1 -> {
                    val radial = exp(-candidateR * 1.65f)
                    (radial * 2.2f).coerceIn(0f, 1f) to 1f
                }
                QuantumStateMode.P2 -> {
                    val ang = abs(cos(candidateTheta))
                    val radial = candidateR * exp(-candidateR * 1.15f) * 2.1f
                    (ang * ang * radial).coerceIn(0f, 1f) to (if (cos(candidateTheta) >= 0f) 1f else -1f)
                }
                QuantumStateMode.D3 -> {
                    val ang = abs(3f * cos(candidateTheta) * cos(candidateTheta) - 1f) * 0.5f
                    val radial = candidateR * candidateR * exp(-candidateR * 1.05f) * 1.65f
                    val lobeSign = if (3f * cos(candidateTheta) * cos(candidateTheta) - 1f >= 0f) 1f else -1f
                    (ang * ang * radial).coerceIn(0f, 1f) to lobeSign
                }
                QuantumStateMode.SUPERPOSITION -> {
                    val c = cos(candidateTheta)
                    val s = sin(candidateTheta)
                    val mix = abs(c * 0.7f + (3f * c * c - 1f) * 0.35f + s * cos(2f * candidatePhi) * 0.35f)
                    val radial = candidateR * exp(-candidateR * 0.98f) * 2.0f
                    (mix * radial).coerceIn(0f, 1f) to (if (mix >= 0.5f) 1f else -1f)
                }
            }

            r = candidateR
            theta = candidateTheta
            phi = candidatePhi
            sign = psiSign
            if (rng.nextFloat() <= prob) break
        }

        val x = r * sin(theta) * cos(phi)
        val y = r * cos(theta)
        val z = r * sin(theta) * sin(phi)
        return Particle3D(
            x = x, y = y, z = z,
            vx = 0f, vy = 0f, vz = 0f,
            phase = phi + (if (sign > 0f) 0f else PI.toFloat()),
            homeRadius = r,
            baseTheta = theta,
            basePhi = phi,
            sign = sign,
        )
    }

    private fun evaluateWaveIntensity(
        x: Float,
        y: Float,
        z: Float,
        state: QuantumStateMode,
        time: Float,
    ): Float {
        val r = sqrt(x * x + y * y + z * z).coerceAtLeast(0.05f)
        val cosT = (y / r).coerceIn(-1f, 1f)
        return when (state) {
            QuantumStateMode.S1 -> exp(-r * 1.2f)
            QuantumStateMode.P2 -> abs(cosT) * r * exp(-r * 0.85f) * 1.8f
            QuantumStateMode.D3 -> abs(3f * cosT * cosT - 1f) * 0.45f * r * exp(-r * 0.8f) * 1.6f
            QuantumStateMode.SUPERPOSITION -> {
                val wave = 0.55f + 0.45f * sin(time * 2.2f - r * 2.5f + cosT * 2.1f)
                wave * exp(-r * 0.55f) * 1.35f
            }
        }
    }
}

fun phaseToColor(phaseRad: Float, energy: Float): Color {
    val norm = (((phaseRad % (2f * PI.toFloat())) + (2f * PI.toFloat())) % (2f * PI.toFloat())) / (2f * PI.toFloat())
    val palette = when {
        norm < 0.25f -> lerpColor(QuantumViolet, Color(0xFF38BDF8), norm / 0.25f)
        norm < 0.50f -> lerpColor(Color(0xFF38BDF8), AuroraEmerald, (norm - 0.25f) / 0.25f)
        norm < 0.75f -> lerpColor(AuroraEmerald, StellarAmber, (norm - 0.50f) / 0.25f)
        else -> lerpColor(StellarAmber, QuantumViolet, (norm - 0.75f) / 0.25f)
    }
    val bright = (energy * 0.35f).coerceIn(0f, 0.4f)
    return lerpColor(palette, Color.White, bright)
}

fun gravityEnergyToColor(energy: Float): Color {
    val t = (energy / 2.8f).coerceIn(0f, 1f)
    return when {
        t < 0.45f -> lerpColor(Color(0xFF38BDF8), QuantumViolet, t / 0.45f)
        t < 0.78f -> lerpColor(QuantumViolet, StellarAmber, (t - 0.45f) / 0.33f)
        else -> lerpColor(StellarAmber, Color(0xFFFFF1D0), (t - 0.78f) / 0.22f)
    }
}

private fun lerpColor(a: Color, b: Color, tRaw: Float): Color {
    val t = tRaw.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * t,
        green = a.green + (b.green - a.green) * t,
        blue = a.blue + (b.blue - a.blue) * t,
        alpha = a.alpha + (b.alpha - a.alpha) * t,
    )
}
