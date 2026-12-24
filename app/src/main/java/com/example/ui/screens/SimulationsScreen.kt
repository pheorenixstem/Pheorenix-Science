package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.SimType
import com.example.ui.components.SelectablePill
import com.example.ui.screens.particles.ParticleFieldScreen
import com.example.ui.screens.sim3d.drawBlackHoleDisk3D
import com.example.ui.screens.sim3d.drawEmWave3D
import com.example.ui.screens.sim3d.drawKeplerOrbits3D
import com.example.ui.screens.sim3d.drawQuantumOrbital3D
import com.example.ui.screens.sim3d.drawSpacetimeWell3D
import com.example.ui.screens.sim3d.drawStarfield
import com.example.ui.screens.sim3d.generateStarfield
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObservatoryOutline
import com.example.ui.theme.QuantumViolet
import com.example.ui.theme.StellarAmber
import kotlin.math.sqrt

@Composable
fun SimulationsScreen(
    selectedSim: SimType,
    onSelectSim: (SimType) -> Unit,
    modifier: Modifier = Modifier,
) {
    var yaw by remember(selectedSim) { mutableFloatStateOf(0.55f) }
    var pitch by remember(selectedSim) { mutableFloatStateOf(0.42f) }
    var zoom by remember(selectedSim) { mutableFloatStateOf(1.0f) }
    var labSubTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Particle Field, 1 = Lab Models
    var isPlaying by remember { mutableStateOf(true) }
    var simTime by remember { mutableFloatStateOf(0f) }

    // Per-simulation physical parameters
    var paramA by remember(selectedSim) {
        mutableFloatStateOf(
            when (selectedSim) {
                SimType.ORBITS -> 1.0f       // Central star mass
                SimType.SPACETIME -> 1.25f   // Mass well depth
                SimType.QUANTUM_ORBITAL -> 1.0f // Wave intensity
                SimType.EM_WAVE -> 1.2f      // Frequency
                SimType.BLACK_HOLE -> 1.15f  // Spin factor
            }
        )
    }
    var paramB by remember(selectedSim) {
        mutableFloatStateOf(
            when (selectedSim) {
                SimType.ORBITS -> 0.25f      // Eccentricity
                SimType.SPACETIME -> 1.0f    // Zoom / grid
                SimType.QUANTUM_ORBITAL -> 1.0f
                SimType.EM_WAVE -> 0.85f     // Amplitude
                SimType.BLACK_HOLE -> 1.0f   // Disk density
            }
        )
    }
    var orbitalLevel by remember { mutableIntStateOf(2) } // 1=1s, 2=2p, 3=3d

    val stars = remember { generateStarfield(count = 100, seed = 7) }

    LaunchedEffect(isPlaying, labSubTab) {
        if (!isPlaying || labSubTab != 1) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    simTime += dt
                    yaw += dt * 0.14f // Gentle turntable drift
                }
                lastNanos = nanos
            }
        }
    }

    val simAccent = when (selectedSim) {
        SimType.ORBITS -> MaterialTheme.colorScheme.primary
        SimType.SPACETIME -> StellarAmber
        SimType.QUANTUM_ORBITAL -> QuantumViolet
        SimType.EM_WAVE -> MaterialTheme.colorScheme.primary
        SimType.BLACK_HOLE -> StellarAmber
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 10.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SelectablePill(
                label = "Particle Field",
                selected = labSubTab == 0,
                onClick = { labSubTab = 0 },
                accentColor = QuantumViolet,
                modifier = Modifier
                    .weight(1f)
                    .testTag("lab_subtab_particles"),
            )
            SelectablePill(
                label = "Lab Models",
                selected = labSubTab == 1,
                onClick = { labSubTab = 1 },
                accentColor = StellarAmber,
                modifier = Modifier
                    .weight(1f)
                    .testTag("lab_subtab_models"),
            )
        }

        if (labSubTab == 0) {
            ParticleFieldScreen(modifier = Modifier.weight(1f))
        } else {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
        // Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 6.dp),
        ) {
            Text(
                text = "INTERACTIVE 3D LAB",
                style = MaterialTheme.typography.labelMedium,
                color = simAccent,
            )
            Text(
                text = selectedSim.title,
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        // Simulation selector strip
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(SimType.entries) { sim ->
                SelectablePill(
                    label = sim.shortTitle,
                    selected = selectedSim == sim,
                    onClick = { onSelectSim(sim) },
                    accentColor = when (sim) {
                        SimType.SPACETIME, SimType.BLACK_HOLE -> StellarAmber
                        SimType.QUANTUM_ORBITAL -> QuantumViolet
                        else -> MaterialTheme.colorScheme.primary
                    },
                )
            }
        }

        // 3D Viewport Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(340.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFF0E1B33), Color(0xFF050810))
                    )
                )
                .pointerInput(selectedSim) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        yaw += dragAmount.x * 0.0085f
                        pitch = (pitch + dragAmount.y * 0.0085f).coerceIn(-1.25f, 1.25f)
                    }
                }
                .testTag("sim_3d_canvas"),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawStarfield(stars, yaw)
                when (selectedSim) {
                    SimType.ORBITS -> drawKeplerOrbits3D(
                        time = simTime,
                        yaw = yaw,
                        pitch = pitch,
                        zoom = zoom,
                        massParam = paramA,
                        eccentricity = paramB,
                    )
                    SimType.SPACETIME -> drawSpacetimeWell3D(
                        time = simTime,
                        yaw = yaw,
                        pitch = pitch,
                        zoom = zoom,
                        massDepth = paramA,
                    )
                    SimType.QUANTUM_ORBITAL -> drawQuantumOrbital3D(
                        time = simTime,
                        yaw = yaw,
                        pitch = pitch,
                        zoom = zoom,
                        orbitalLevel = orbitalLevel,
                        waveIntensity = paramA,
                    )
                    SimType.EM_WAVE -> drawEmWave3D(
                        time = simTime,
                        yaw = yaw,
                        pitch = pitch,
                        zoom = zoom,
                        frequency = paramA,
                        amplitude = paramB,
                    )
                    SimType.BLACK_HOLE -> drawBlackHoleDisk3D(
                        time = simTime,
                        yaw = yaw,
                        pitch = pitch,
                        zoom = zoom,
                        spinFactor = paramA,
                        diskDensity = paramB,
                    )
                }
            }

            // Drag hint pill
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp),
                shape = RoundedCornerShape(10.dp),
                color = Color(0x990B1120),
                border = BorderStroke(1.dp, ObservatoryOutline.copy(alpha = 0.6f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Rounded.TouchApp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        "Drag to orbit 3D",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Play/Pause & Reset controls
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xBB0B1120),
                    border = BorderStroke(1.dp, ObservatoryOutline),
                ) {
                    IconButton(
                        onClick = {
                            yaw = 0.55f
                            pitch = 0.42f
                            zoom = 1.0f
                        },
                        modifier = Modifier.testTag("sim_reset_button"),
                    ) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = "Reset camera",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = simAccent.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, simAccent.copy(alpha = 0.7f)),
                ) {
                    IconButton(
                        onClick = { isPlaying = !isPlaying },
                        modifier = Modifier.testTag("sim_play_pause_button"),
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause simulation" else "Play simulation",
                            tint = simAccent,
                        )
                    }
                }
            }

            // Live physics readout HUD
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp),
                shape = RoundedCornerShape(10.dp),
                color = Color(0xB3070B14),
            ) {
                val readout = when (selectedSim) {
                    SimType.ORBITS -> "M=${"%.2f".format(paramA)} M☉ · e=${"%.2f".format(paramB)} · v∝√M/r"
                    SimType.SPACETIME -> "Φ(r) = −GM/r · M=${"%.2f".format(paramA)}×"
                    SimType.QUANTUM_ORBITAL -> when (orbitalLevel) {
                        1 -> "State 1s · l=0 · m=0"
                        2 -> "State 2p · l=1 · m=0"
                        else -> "State 3d · l=2 · m=0"
                    }
                    SimType.EM_WAVE -> "c = f·λ · f=${"%.1f".format(paramA)} Hz · E⊥B"
                    SimType.BLACK_HOLE -> "r_s=${"%.2f".format(paramA * 2.95f)} km · Doppler"
                }
                Text(
                    text = readout,
                    fontFamily = JetBrainsMonoFamily,
                    color = simAccent,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }

        // Control Sliders Deck
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, ObservatoryOutline),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (selectedSim == SimType.QUANTUM_ORBITAL) {
                    Text(
                        text = "QUANTUM ORBITAL STATE",
                        style = MaterialTheme.typography.labelMedium,
                        color = QuantumViolet,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1 to "1s Sphere", 2 to "2p Dumbbell", 3 to "3d Clover").forEach { (lvl, label) ->
                            SelectablePill(
                                label = label,
                                selected = orbitalLevel == lvl,
                                onClick = { orbitalLevel = lvl },
                                accentColor = QuantumViolet,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                val labelA = when (selectedSim) {
                    SimType.ORBITS -> "Central Star Mass (${"%.2f".format(paramA)} M☉)"
                    SimType.SPACETIME -> "Curvature Mass Depth (${"%.2f".format(paramA)}×)"
                    SimType.QUANTUM_ORBITAL -> "Wave Amplitude (${"%.2f".format(paramA)}×)"
                    SimType.EM_WAVE -> "Frequency f (${"%.2f".format(paramA)} Hz)"
                    SimType.BLACK_HOLE -> "Spin / Accretion Speed (${"%.2f".format(paramA)}×)"
                }
                SimSlider(
                    label = labelA,
                    value = paramA,
                    range = 0.4f..2.2f,
                    accent = simAccent,
                    onValueChange = { paramA = it },
                )

                if (selectedSim != SimType.QUANTUM_ORBITAL && selectedSim != SimType.SPACETIME) {
                    val (labelB, rangeB) = when (selectedSim) {
                        SimType.ORBITS -> "Orbital Eccentricity e (${"%.2f".format(paramB)})" to (0.0f..0.65f)
                        SimType.EM_WAVE -> "Field Amplitude (${"%.2f".format(paramB)})" to (0.3f..1.25f)
                        else -> "Disk Particle Density (${"%.2f".format(paramB)}×)" to (0.4f..1.4f)
                    }
                    SimSlider(
                        label = labelB,
                        value = paramB,
                        range = rangeB,
                        accent = simAccent,
                        onValueChange = { paramB = it },
                    )
                }

                SimSlider(
                    label = "Camera Zoom (${"%.2f".format(zoom)}×)",
                    value = zoom,
                    range = 0.65f..1.55f,
                    accent = MaterialTheme.colorScheme.onSurfaceVariant,
                    onValueChange = { zoom = it },
                )

                Text(
                    text = simPhysicsNote(selectedSim),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        }
        }
    }
}

@Composable
private fun SimSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onValueChange: (Float) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = ObservatoryOutline,
            ),
        )
    }
}

private fun simPhysicsNote(sim: SimType): String = when (sim) {
    SimType.ORBITS -> "Planets speed up near perihelion to conserve angular momentum (Kepler's 2nd Law). Higher star mass accelerates orbital velocity as v ∝ √(M/r)."
    SimType.SPACETIME -> "Massive bodies warp the spacetime metric around them. Yellow rays show gravitational lensing geodesics bending past the curved funnel."
    SimType.QUANTUM_ORBITAL -> "Points depict probability density |ψ(r,θ,φ)|² for hydrogen eigenfunctions. Opposite colors represent opposite wavefunction phase signs."
    SimType.EM_WAVE -> "Electric field E (cyan) oscillates perpendicular to magnetic field B (amber), both orthogonal to the light propagation direction c."
    SimType.BLACK_HOLE -> "Approaching plasma is Doppler-beamed brighter and bluer while receding gas dims and redshifts. The cyan arc marks the warped photon ring."
}
