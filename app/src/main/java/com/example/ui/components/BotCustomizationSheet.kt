package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AvatarStyle
import com.example.data.BOT_ACCENT_SWATCHES
import com.example.data.BUILTIN_BOT_PRESETS
import com.example.data.BotCustomization
import com.example.data.BotDepth
import com.example.data.BotLength
import com.example.data.BotPreset
import com.example.data.BotTone
import com.example.data.PhysicsCharacter
import com.example.ui.theme.ObservatoryOutline

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BotCustomizationSheet(
    character: PhysicsCharacter,
    current: BotCustomization,
    savedPresets: List<BotPreset> = emptyList(),
    onSave: (BotCustomization) -> Unit,
    onPreviewVoice: ((BotCustomization) -> Unit)? = null,
    onSavePreset: ((String, BotCustomization) -> Unit)? = null,
    onDeletePreset: ((String) -> Unit)? = null,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember(current) { mutableStateOf(current) }
    var presetNameInput by remember { mutableStateOf("") }
    var showSavePresetRow by remember { mutableStateOf(false) }
    var newPromptInput by remember { mutableStateOf("") }
    val accent = draft.effectiveAccent(character)
    val previewName = draft.effectiveName(character)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(26.dp),
                    )
                    Column {
                        Text(
                            text = "Customize Bot",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "Tailor presets, identity, voice, prompts & visuals",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (onSavePreset != null) {
                    OutlinedButton(
                        onClick = { showSavePresetRow = !showSavePresetRow },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("toggle_save_preset_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                    ) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp), tint = accent)
                        Spacer(Modifier.width(6.dp))
                        Text("Save", color = accent)
                    }
                }
            }

            // Live Preview Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = accent.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(accent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = previewName.take(1).uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color(0xFF070B14),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = previewName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${draft.tone.label} · ${draft.depth.label} · ${draft.length.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Save as Named Profile Inline Row
            if (showSavePresetRow && onSavePreset != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = presetNameInput,
                        onValueChange = { presetNameInput = it },
                        label = { Text("Profile name") },
                        placeholder = { Text("e.g., Exam Prep Coach") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("preset_name_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent,
                            unfocusedBorderColor = ObservatoryOutline,
                        ),
                    )
                    Button(
                        onClick = {
                            val name = presetNameInput.trim()
                            if (name.isNotEmpty()) {
                                onSavePreset(name, draft)
                                presetNameInput = ""
                                showSavePresetRow = false
                            }
                        },
                        enabled = presetNameInput.isNotBlank(),
                        modifier = Modifier
                            .heightIn(min = 52.dp)
                            .testTag("confirm_save_preset_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = Color(0xFF070B14),
                        ),
                    ) {
                        Text("Add")
                    }
                }
            }

            // 0. Quick Presets & My Saved Profiles
            SheetSectionHeader("PRESETS & MY PROFILES")
            if (savedPresets.isNotEmpty()) {
                Text(
                    text = "Saved Profiles",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(savedPresets, key = { it.id }) { preset ->
                        val pAccent = if (preset.settings.customAccentHex != 0L) {
                            Color(preset.settings.customAccentHex)
                        } else {
                            accent
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, pAccent.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { draft = preset.settings }
                                .testTag("user_preset_${preset.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Column {
                                    Text(
                                        text = preset.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = pAccent,
                                    )
                                    Text(
                                        text = preset.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (onDeletePreset != null) {
                                    IconButton(
                                        onClick = { onDeletePreset(preset.id) },
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Delete ${preset.name}",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(BUILTIN_BOT_PRESETS, key = { it.id }) { preset ->
                    val pAccent = if (preset.settings.customAccentHex != 0L) {
                        Color(preset.settings.customAccentHex)
                    } else {
                        character.primaryColor
                    }
                    Surface(
                        onClick = { draft = preset.settings },
                        shape = RoundedCornerShape(14.dp),
                        color = pAccent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, pAccent.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .heightIn(min = 52.dp)
                            .testTag("builtin_preset_${preset.id}"),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text(
                                text = preset.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = pAccent,
                            )
                            Text(
                                text = preset.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = ObservatoryOutline.copy(alpha = 0.5f))

            // 1. Identity & Custom Greeting
            SheetSectionHeader("IDENTITY")
            OutlinedTextField(
                value = draft.customName,
                onValueChange = { draft = draft.copy(customName = it) },
                label = { Text("Bot display name") },
                placeholder = { Text(character.name) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_bot_name_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = ObservatoryOutline,
                ),
            )
            OutlinedTextField(
                value = draft.customGreeting,
                onValueChange = { draft = draft.copy(customGreeting = it) },
                label = { Text("Custom greeting") },
                placeholder = { Text(character.greeting) },
                minLines = 2,
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_bot_greeting_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = ObservatoryOutline,
                ),
            )

            // Accent Color Swatches
            Text(
                text = "Avatar & UI Accent Color",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ColorSwatchCircle(
                    color = character.primaryColor,
                    selected = draft.customAccentHex == 0L,
                    contentDesc = "Default character color",
                    onClick = { draft = draft.copy(customAccentHex = 0L) },
                )
                BOT_ACCENT_SWATCHES.forEach { (name, hex) ->
                    ColorSwatchCircle(
                        color = Color(hex),
                        selected = draft.customAccentHex == hex,
                        contentDesc = name,
                        onClick = { draft = draft.copy(customAccentHex = hex) },
                    )
                }
            }

            HorizontalDivider(color = ObservatoryOutline.copy(alpha = 0.5f))

            // 2. Personality & Teaching Style
            SheetSectionHeader("PERSONALITY & TONE")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BotTone.entries.forEach { tone ->
                    SelectablePill(
                        label = tone.label,
                        selected = draft.tone == tone,
                        onClick = { draft = draft.copy(tone = tone) },
                        accentColor = accent,
                    )
                }
            }

            Text(
                text = "Explanation Depth",
                style = MaterialTheme.typography.labelLarge,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BotDepth.entries.forEach { d ->
                    SelectablePill(
                        label = d.label,
                        selected = draft.depth == d,
                        onClick = { draft = draft.copy(depth = d) },
                        accentColor = accent,
                    )
                }
            }

            Text(
                text = "Response Length",
                style = MaterialTheme.typography.labelLarge,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BotLength.entries.forEach { len ->
                    SelectablePill(
                        label = len.label,
                        selected = draft.length == len,
                        onClick = { draft = draft.copy(length = len) },
                        accentColor = accent,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            ToggleRow("Include real-world analogies", draft.includeAnalogies) {
                draft = draft.copy(includeAnalogies = it)
            }
            ToggleRow("Mention key equations in replies", draft.includeEquations) {
                draft = draft.copy(includeEquations = it)
            }
            ToggleRow("Ask occasional mini quiz checks", draft.quizOccasionally) {
                draft = draft.copy(quizOccasionally = it)
            }
            ToggleRow("Apply persona to Problem Solver (DeepSeek)", draft.applyToSolver) {
                draft = draft.copy(applyToSolver = it)
            }

            OutlinedTextField(
                value = draft.customInstructions,
                onValueChange = { draft = draft.copy(customInstructions = it) },
                label = { Text("Custom instructions") },
                placeholder = { Text("e.g., Relate examples to music and spaceflight, call me Captain…") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_bot_instructions_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = ObservatoryOutline,
                ),
            )

            HorizontalDivider(color = ObservatoryOutline.copy(alpha = 0.5f))

            // 3. Custom Quick Prompts
            SheetSectionHeader("CUSTOM QUICK PROMPTS")
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = newPromptInput,
                    onValueChange = { newPromptInput = it },
                    label = { Text("Add starter prompt chip") },
                    placeholder = { Text("e.g., Quiz me on thermodynamics") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("custom_quick_prompt_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = ObservatoryOutline,
                    ),
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (newPromptInput.isNotBlank()) accent else MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    IconButton(
                        onClick = {
                            val txt = newPromptInput.trim()
                            if (txt.isNotEmpty() && txt !in draft.customQuickPrompts) {
                                draft = draft.copy(customQuickPrompts = (draft.customQuickPrompts + txt).take(8))
                                newPromptInput = ""
                            }
                        },
                        enabled = newPromptInput.isNotBlank(),
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("add_custom_prompt_button"),
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = "Add quick prompt",
                            tint = if (newPromptInput.isNotBlank()) Color(0xFF070B14) else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (draft.customQuickPrompts.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    draft.customQuickPrompts.forEach { promptText ->
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = accent.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 12.dp, end = 2.dp),
                            ) {
                                Text(
                                    text = promptText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                IconButton(
                                    onClick = {
                                        draft = draft.copy(
                                            customQuickPrompts = draft.customQuickPrompts - promptText,
                                        )
                                    },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Remove prompt",
                                        tint = accent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = ObservatoryOutline.copy(alpha = 0.5f))

            // 4. Voice Tuning
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SheetSectionHeader("VOICE & SPEECH")
                if (onPreviewVoice != null) {
                    OutlinedButton(
                        onClick = { onPreviewVoice(draft) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("custom_voice_test_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                    ) {
                        Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Test")
                    }
                }
            }

            ToggleRow("Auto-speak character replies", draft.autoSpeakReplies) {
                draft = draft.copy(autoSpeakReplies = it)
            }
            ToggleRow("Show live captions banner", draft.showLiveCaptions) {
                draft = draft.copy(showLiveCaptions = it)
            }

            LabeledSlider(
                label = "Voice Pitch (${"%.2f".format(draft.pitchMultiplier)}×)",
                value = draft.pitchMultiplier,
                range = 0.70f..1.40f,
                accent = accent,
                onChange = { draft = draft.copy(pitchMultiplier = it) },
            )
            LabeledSlider(
                label = "Speech Speed (${"%.2f".format(draft.speechRateMultiplier)}×)",
                value = draft.speechRateMultiplier,
                range = 0.70f..1.40f,
                accent = accent,
                onChange = { draft = draft.copy(speechRateMultiplier = it) },
            )

            HorizontalDivider(color = ObservatoryOutline.copy(alpha = 0.5f))

            // 5. Avatar Visuals
            SheetSectionHeader("2D & 3D AVATAR VISUALS")
            Text(
                text = "Default Avatar Mode",
                style = MaterialTheme.typography.labelLarge,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectablePill(
                    label = "2D Hologram",
                    selected = draft.defaultAvatarStyle == AvatarStyle.MODE_2D,
                    onClick = { draft = draft.copy(defaultAvatarStyle = AvatarStyle.MODE_2D) },
                    accentColor = accent,
                    modifier = Modifier.weight(1f),
                )
                SelectablePill(
                    label = "3D Avatar",
                    selected = draft.defaultAvatarStyle == AvatarStyle.MODE_3D,
                    onClick = { draft = draft.copy(defaultAvatarStyle = AvatarStyle.MODE_3D) },
                    accentColor = accent,
                    modifier = Modifier.weight(1f),
                )
            }
            ToggleRow("Auto-rotate 3D hologram", draft.autoRotate3D) {
                draft = draft.copy(autoRotate3D = it)
            }
            LabeledSlider(
                label = "Animation Speed (${"%.2f".format(draft.avatarAnimSpeed)}×)",
                value = draft.avatarAnimSpeed,
                range = 0.40f..2.00f,
                accent = accent,
                onChange = { draft = draft.copy(avatarAnimSpeed = it) },
            )
            LabeledSlider(
                label = "Aura Glow Intensity (${"%.2f".format(draft.avatarGlowIntensity)}×)",
                value = draft.avatarGlowIntensity,
                range = 0.30f..1.40f,
                accent = accent,
                onChange = { draft = draft.copy(avatarGlowIntensity = it) },
            )

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        onReset()
                        onDismiss()
                    },
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .testTag("reset_bot_prefs_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ObservatoryOutline),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Reset")
                }
                Button(
                    onClick = {
                        onSave(draft)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .testTag("save_bot_prefs_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color(0xFF070B14),
                    ),
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Preferences")
                }
            }
        }
    }
}

@Composable
private fun SheetSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun ColorSwatchCircle(
    color: Color,
    selected: Boolean,
    contentDesc: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(38.dp)
            .clip(CircleShape)
            .background(color)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Surface(
                shape = CircleShape,
                color = Color(0xCC070B14),
                modifier = Modifier.size(22.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = "$contentDesc selected",
                        tint = color,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun LabeledSlider(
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
