package com.example.ui.screens.avatar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.AvatarMood
import com.example.data.AvatarStyle
import com.example.data.PhysicsCharacter
import com.example.ui.screens.sim3d.drawStarfield
import com.example.ui.screens.sim3d.generateStarfield
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObservatoryOutline
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun CharacterAvatarStage(
    character: PhysicsCharacter,
    avatarStyle: AvatarStyle,
    mood: AvatarMood,
    audioLevel: Float,
    displayName: String = character.name,
    accentColor: Color = character.primaryColor,
    animationSpeed: Float = 1.0f,
    glowIntensity: Float = 1.0f,
    autoRotate3D: Boolean = true,
    stageHeight: Dp = 260.dp,
    onToggleStyle: (AvatarStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    var time by remember { mutableFloatStateOf(0f) }
    var yaw by remember(character.id) { mutableFloatStateOf(0.45f) }
    var pitch by remember(character.id) { mutableFloatStateOf(0.28f) }
    val stars = remember { generateStarfield(count = 75, seed = 99) }

    LaunchedEffect(animationSpeed, autoRotate3D, mood) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    time += dt * animationSpeed
                    if (autoRotate3D) {
                        val spinSpeed = when (mood) {
                            AvatarMood.SPEAKING -> 0.55f
                            AvatarMood.THINKING -> 0.90f
                            AvatarMood.LISTENING -> 0.42f
                            AvatarMood.IDLE -> 0.22f
                        }
                        yaw += dt * spinSpeed * animationSpeed
                    }
                }
                lastNanos = nanos
            }
        }
    }

    val statusLabel = when (mood) {
        AvatarMood.IDLE -> "Ready"
        AvatarMood.LISTENING -> "Listening…"
        AvatarMood.THINKING -> "Thinking…"
        AvatarMood.SPEAKING -> "Speaking"
    }
    val statusColor = when (mood) {
        AvatarMood.LISTENING -> Color(0xFF34D399)
        AvatarMood.THINKING -> Color(0xFFFBBF24)
        AvatarMood.SPEAKING -> accentColor
        AvatarMood.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(stageHeight)
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = (0.16f * glowIntensity).coerceIn(0.05f, 0.35f)),
                        Color(0xFF0A1224),
                        Color(0xFF050810),
                    )
                )
            )
            .pointerInput(avatarStyle, character.id) {
                if (avatarStyle == AvatarStyle.MODE_3D) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        yaw += drag.x * 0.009f
                        pitch = (pitch + drag.y * 0.009f).coerceIn(-1.2f, 1.2f)
                    }
                }
            }
            .testTag("character_avatar_stage"),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawStarfield(stars, yaw * 0.6f)
            if (avatarStyle == AvatarStyle.MODE_2D) {
                drawAvatar2D(character, mood, time, audioLevel, accentColor, glowIntensity)
            } else {
                drawAvatar3D(character, mood, time, yaw, pitch, audioLevel, accentColor, glowIntensity)
            }
        }

        // Top-left status & character badge
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp),
            shape = RoundedCornerShape(12.dp),
            color = Color(0xB3070B14),
            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "$displayName · $statusLabel",
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor,
                )
            }
        }

        // Top-right 2D / 3D toggle pill
        Surface(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp),
            shape = RoundedCornerShape(14.dp),
            color = Color(0xCC070B14),
            border = BorderStroke(1.dp, ObservatoryOutline),
        ) {
            Row(modifier = Modifier.padding(2.dp)) {
                StyleSwitchChip(
                    label = "2D",
                    icon = Icons.Rounded.AutoAwesome,
                    selected = avatarStyle == AvatarStyle.MODE_2D,
                    accent = accentColor,
                    onClick = { onToggleStyle(AvatarStyle.MODE_2D) },
                    modifier = Modifier.testTag("avatar_mode_2d"),
                )
                StyleSwitchChip(
                    label = "3D",
                    icon = Icons.Rounded.ViewInAr,
                    selected = avatarStyle == AvatarStyle.MODE_3D,
                    accent = accentColor,
                    onClick = { onToggleStyle(AvatarStyle.MODE_3D) },
                    modifier = Modifier.testTag("avatar_mode_3d"),
                )
            }
        }

        // Bottom live acoustic spectrum bar visualizer
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Canvas(
                modifier = Modifier
                    .width(156.dp)
                    .height(22.dp)
            ) {
                val barCount = 19
                val gap = 3.dp.toPx()
                val barW = (size.width - gap * (barCount - 1)) / barCount
                for (i in 0 until barCount) {
                    val distCenter = abs(i - (barCount - 1) / 2f) / ((barCount - 1) / 2f)
                    val envelope = (1f - distCenter * 0.72f)
                    val dynamic = when (mood) {
                        AvatarMood.SPEAKING -> 0.25f + 0.75f * abs(sin(time * 10.5f + i * 0.65f))
                        AvatarMood.LISTENING -> (0.2f + audioLevel * 0.9f) * (0.55f + 0.45f * abs(sin(time * 8f + i * 0.8f)))
                        AvatarMood.THINKING -> 0.22f + 0.25f * abs(sin(time * 4.5f - i * 0.4f))
                        AvatarMood.IDLE -> 0.12f + 0.08f * abs(sin(time * 2f + i * 0.5f))
                    }
                    val bh = (size.height * envelope * dynamic).coerceIn(3.dp.toPx(), size.height)
                    val x = i * (barW + gap)
                    drawRoundRect(
                        color = statusColor.copy(alpha = 0.5f + 0.5f * dynamic),
                        topLeft = Offset(x, (size.height - bh) / 2f),
                        size = Size(barW, bh),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                    )
                }
            }
            if (avatarStyle == AvatarStyle.MODE_3D) {
                Text(
                    text = "Drag to rotate 3D avatar",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                )
            }
        }
    }
}

@Composable
private fun StyleSwitchChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accent.copy(alpha = 0.26f) else Color.Transparent,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = "$label avatar mode",
                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
