package com.example.ui.screens.particles

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.ui.components.SelectablePill
import com.example.ui.screens.sim3d.drawStarfield
import com.example.ui.screens.sim3d.generateStarfield
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObservatoryOutline
import com.example.ui.theme.QuantumViolet
import com.example.ui.theme.StellarAmber

@Composable
fun ParticleFieldScreen(
    modifier: Modifier = Modifier,
) {
    var params by remember { mutableStateOf(ParticleFieldParams()) }
    var isPlaying by remember { mutableStateOf(true) }
    var yaw by remember { mutableFloatStateOf(0.55f) }
    var pitch by remember { mutableFloatStateOf(0.36f) }
    var zoom by remember { mutableFloatStateOf(1.0f) }
    var simTime by remember { mutableFloatStateOf(0f) }
    var frameTick by remember { mutableIntStateOf(0) }
    var telemetry by remember { mutableStateOf(ParticleTelemetry()) }

    val simulation = remember { ParticleFieldSimulation(seed = 2026) }
    val stars = remember { generateStarfield(count = 120, seed = 13) }

    val accent = if (params.mode == FieldMode.GRAVITY) StellarAmber else QuantumViolet

    LaunchedEffect(params.mode, params.gravityConfig, params.quantumState) {
        simulation.rebuild(params, simTime)
        telemetry = simulation.step(0.016f, simTime, params)
        frameTick++
    }

    LaunchedEffect(params.particleCount) {
        simulation.resizeIfNeeded(params, simTime)
    }

    LaunchedEffect(isPlaying, params) {
        if (!isPlaying) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.045f)
                    simTime += dt * params.speedScale
                    if (params.autoOrbit) {
                        yaw += dt * 0.16f
                    }
                    telemetry = simulation.step(dt, simTime, params)
                    frameTick++
                }
                lastNanos = nanos
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp),
        ) {
            Text(
                text = "REAL-TIME 3D PARTICLE ENGINE",
                style = MaterialTheme.typography.labelMedium,
                color = accent,
            )
            Text(
                text = params.mode.label,
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        // Field Mode Switcher: Quantum vs Gravitational
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SelectablePill(
                label = "Quantum Field",
                selected = params.mode == FieldMode.QUANTUM,
                onClick = { params = params.copy(mode = FieldMode.QUANTUM) },
                accentColor = QuantumViolet,
                modifier = Modifier
                    .weight(1f)
                    .testTag("field_mode_quantum"),
            )
            SelectablePill(
                label = "Gravitational Field",
                selected = params.mode == FieldMode.GRAVITY,
                onClick = { params = params.copy(mode = FieldMode.GRAVITY) },
                accentColor = StellarAmber,
                modifier = Modifier
                    .weight(1f)
                    .testTag("field_mode_gravity"),
            )
        }

        // Sub-configuration Presets
        if (params.mode == FieldMode.GRAVITY) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(GravityConfig.entries) { cfg ->
                    SelectablePill(
                        label = cfg.label,
                        selected = params.gravityConfig == cfg,
                        onClick = { params = params.copy(gravityConfig = cfg) },
                        accentColor = StellarAmber,
                        modifier = Modifier.testTag("gravity_cfg_${cfg.name.lowercase()}"),
                    )
                }
            }
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(QuantumStateMode.entries) { st ->
                    SelectablePill(
                        label = st.label,
                        selected = params.quantumState == st,
                        onClick = { params = params.copy(quantumState = st) },
                        accentColor = QuantumViolet,
                        modifier = Modifier.testTag("quantum_state_${st.name.lowercase()}"),
                    )
                }
            }
        }

        // Interactive 3D Particle Viewport
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(360.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.radialGradient(
                        if (params.mode == FieldMode.GRAVITY) {
                            listOf(Color(0xFF1F1622), Color(0xFF060810))
                        } else {
                            listOf(Color(0xFF131232), Color(0xFF050811))
                        }
                    )
                )
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        yaw += dragAmount.x * 0.009f
                        pitch = (pitch + dragAmount.y * 0.009f).coerceIn(-1.25f, 1.25f)
                        frameTick++
                    }
                }
                .testTag("particle_field_3d_canvas"),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Consume frameTick so Compose redraws on each simulation frame
                val tick = frameTick
                if (tick >= 0) {
                    drawStarfield(stars, yaw)
                    drawParticleField3D(
                        simulation = simulation,
                        params = params,
                        time = simTime,
                        yaw = yaw,
                        pitch = pitch,
                        zoom = zoom,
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
                        text = "Drag to orbit 3D",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Play/Pause & Reset Camera Buttons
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
                            pitch = 0.36f
                            zoom = 1.0f
                            simulation.rebuild(params, simTime)
                            frameTick++
                        },
                        modifier = Modifier.testTag("particle_reset_button"),
                    ) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = "Respawn particles and reset camera",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)),
                ) {
                    IconButton(
                        onClick = { isPlaying = !isPlaying },
                        modifier = Modifier.testTag("particle_play_pause_button"),
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause simulation" else "Play simulation",
                            tint = accent,
                        )
                    }
                }
            }

            // Telemetry HUD
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp),
                shape = RoundedCornerShape(10.dp),
                color = Color(0xB8070B14),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        text = "${telemetry.activeCount} pts · ${telemetry.fieldEnergyLabel}",
                        fontFamily = JetBrainsMonoFamily,
                        color = accent,
                        style = MaterialTheme.typography.labelSmall,
                    )
                    Text(
                        text = if (params.mode == FieldMode.GRAVITY) {
                            "⟨v⟩ = ${"%.2f".format(telemetry.meanSpeed)} · ${params.mode.equation}"
                        } else {
                            "φ = ${"%.2f".format(telemetry.wavePhaseRad)} rad · ⟨v⟩=${"%.2f".format(telemetry.meanSpeed)}"
                        },
                        fontFamily = JetBrainsMonoFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }

        // Primary Interactive Action Buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = {
                    simulation.triggerPulse(params)
                    frameTick++
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp)
                    .testTag("particle_pulse_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = Color(0xFF070B14),
                ),
            ) {
                Icon(
                    imageVector = if (params.mode == FieldMode.GRAVITY) Icons.Rounded.Bolt else Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (params.mode == FieldMode.GRAVITY) "Gravity Pulse" else "Collapse Wave",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            OutlinedButton(
                onClick = {
                    simulation.rebuild(params, simTime)
                    frameTick++
                },
                modifier = Modifier
                    .heightIn(min = 50.dp)
                    .testTag("particle_respawn_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, ObservatoryOutline),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Respawn")
            }
        }

        // Controls Deck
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
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "FIELD PARAMETERS",
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                )

                FieldSlider(
                    label = "Particles (${params.particleCount})",
                    value = params.particleCount.toFloat(),
                    range = 160f..600f,
                    accent = accent,
                    onChange = { params = params.copy(particleCount = (it / 20f).toInt() * 20) },
                )

                FieldSlider(
                    label = if (params.mode == FieldMode.GRAVITY) {
                        "Gravity Strength G·M (${"%.2f".format(params.fieldStrength)}×)"
                    } else {
                        "Wave Coupling / Frequency (${"%.2f".format(params.fieldStrength)}×)"
                    },
                    value = params.fieldStrength,
                    range = 0.4f..2.2f,
                    accent = accent,
                    onChange = { params = params.copy(fieldStrength = it) },
                )

                FieldSlider(
                    label = "Time / Energy Speed (${"%.2f".format(params.speedScale)}×)",
                    value = params.speedScale,
                    range = 0.25f..2.0f,
                    accent = accent,
                    onChange = { params = params.copy(speedScale = it) },
                )

                FieldSlider(
                    label = "Motion Trails & Glow (${(params.trailIntensity * 100).toInt()}%)",
                    value = params.trailIntensity,
                    range = 0.0f..1.0f,
                    accent = accent,
                    onChange = { params = params.copy(trailIntensity = it) },
                )

                FieldSlider(
                    label = "Camera Zoom (${"%.2f".format(zoom)}×)",
                    value = zoom,
                    range = 0.65f..1.65f,
                    accent = MaterialTheme.colorScheme.onSurfaceVariant,
                    onChange = { zoom = it },
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (params.mode == FieldMode.GRAVITY) {
                            "Show 3D Gravity Vectors g(r)"
                        } else {
                            "Show Probability Current J(r)"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = params.showVectors,
                        onCheckedChange = { params = params.copy(showVectors = it) },
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Auto-Orbit 3D Camera",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = params.autoOrbit,
                        onCheckedChange = { params = params.copy(autoOrbit = it) },
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = accent.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = params.mode.equation,
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelMedium,
                            color = accent,
                        )
                        Text(
                            text = if (params.mode == FieldMode.GRAVITY) {
                                "Particles follow softened Newtonian gravity around moving attractors. Color maps kinetic + potential energy from cool cyan (slow outer orbits) to incandescent amber (slingshot perihelion). Trigger Gravity Pulse to inject a radial shockwave."
                            } else {
                                "Particles sample the 3D hydrogen probability cloud |ψ(r,θ,φ)|² and drift along phase currents. Hue encodes the complex wavefunction phase arg(Ψ). Tap Collapse Wave to simulate a localized quantum measurement."
                            },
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
private fun FieldSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onChange: (Float) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = ObservatoryOutline,
            ),
        )
    }
}
