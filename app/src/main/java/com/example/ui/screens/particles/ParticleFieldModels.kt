package com.example.ui.screens.particles

import androidx.compose.ui.graphics.Color
import com.example.ui.screens.sim3d.Vec3

enum class FieldMode(val label: String, val equation: String) {
    GRAVITY("Gravitational Field", "a = −GM·r / (r² + ε²)^(3/2)"),
    QUANTUM("Quantum Field", "iℏ ∂Ψ/∂t = −(ℏ²/2m)∇²Ψ + VΨ"),
}

enum class GravityConfig(val label: String) {
    SINGLE_WELL("Single Well"),
    BINARY_STARS("Binary Orbit"),
    TRIPLE_CLUSTER("Triple Cluster"),
}

enum class QuantumStateMode(val label: String, val readout: String) {
    S1("1s Ground", "n=1 · l=0 · m=0"),
    P2("2p Dipole", "n=2 · l=1 · m=0"),
    D3("3d Clover", "n=3 · l=2 · m=0"),
    SUPERPOSITION("Superposition", "ψ = (ψ₂p + e^(iωt)ψ₃d)/√2"),
}

data class Attractor3D(
    val x: Float,
    val y: Float,
    val z: Float,
    val mass: Float,
    val color: Color,
    val radius: Float,
)

class Particle3D(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var prevX: Float = x,
    var prevY: Float = y,
    var prevZ: Float = z,
    var phase: Float = 0f,
    var homeRadius: Float = 1f,
    var baseTheta: Float = 0f,
    var basePhi: Float = 0f,
    var sign: Float = 1f,
    var energy: Float = 0f,
) {
    fun position(): Vec3 = Vec3(x, y, z)
    fun prevPosition(): Vec3 = Vec3(prevX, prevY, prevZ)
}

data class ParticleFieldParams(
    val mode: FieldMode = FieldMode.QUANTUM,
    val gravityConfig: GravityConfig = GravityConfig.BINARY_STARS,
    val quantumState: QuantumStateMode = QuantumStateMode.SUPERPOSITION,
    val particleCount: Int = 360,
    val fieldStrength: Float = 1.2f,
    val speedScale: Float = 1.0f,
    val trailIntensity: Float = 0.72f,
    val showVectors: Boolean = true,
    val autoOrbit: Boolean = true,
)

data class ParticleTelemetry(
    val activeCount: Int = 0,
    val meanSpeed: Float = 0f,
    val fieldEnergyLabel: String = "⟨E⟩",
    val wavePhaseRad: Float = 0f,
)
