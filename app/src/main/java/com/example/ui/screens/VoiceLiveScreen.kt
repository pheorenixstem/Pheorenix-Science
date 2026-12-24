package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AvatarMood
import com.example.data.BUILTIN_BOT_PRESETS
import com.example.data.LanguageOption
import com.example.data.LiveSessionMode
import com.example.data.VoiceCatalog
import com.example.ui.VoiceViewModel
import com.example.ui.components.BotCustomizationSheet
import com.example.ui.components.LanguageSelectorPill
import com.example.ui.components.SelectablePill
import com.example.ui.screens.avatar.CharacterAvatarStage
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.ObservatoryOutline
import com.example.ui.theme.SupernovaRose

@Composable
fun VoiceLiveScreen(
    language: LanguageOption,
    onOpenLanguageSheet: () -> Unit,
    voiceViewModel: VoiceViewModel = viewModel(),
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val sessionMode by voiceViewModel.sessionMode.collectAsStateWithLifecycle()
    val avatarStyle by voiceViewModel.avatarStyle.collectAsStateWithLifecycle()
    val character by voiceViewModel.selectedCharacter.collectAsStateWithLifecycle()
    val voiceProfile by voiceViewModel.selectedVoice.collectAsStateWithLifecycle()
    val selectedSystemVoice by voiceViewModel.selectedSystemVoice.collectAsStateWithLifecycle()
    val systemVoices by voiceViewModel.systemVoices.collectAsStateWithLifecycle()
    val mood by voiceViewModel.avatarMood.collectAsStateWithLifecycle()
    val audioLevel by voiceViewModel.audioLevel.collectAsStateWithLifecycle()
    val partialTranscript by voiceViewModel.partialTranscript.collectAsStateWithLifecycle()
    val streamingReply by voiceViewModel.streamingReply.collectAsStateWithLifecycle()
    val messages by voiceViewModel.messages.collectAsStateWithLifecycle()
    val errorBanner by voiceViewModel.errorBanner.collectAsStateWithLifecycle()
    val isLiveActive by voiceViewModel.isLiveActive.collectAsStateWithLifecycle()
    val isMuted by voiceViewModel.isMuted.collectAsStateWithLifecycle()
    val customization by voiceViewModel.customization.collectAsStateWithLifecycle()
    val savedPresets by voiceViewModel.savedPresets.collectAsStateWithLifecycle()
    val showCustomizeSheet by voiceViewModel.showCustomizeSheet.collectAsStateWithLifecycle()

    val displayName = customization.effectiveName(character)
    val accentColor = customization.effectiveAccent(character)
    val quickPrompts = remember(customization.customQuickPrompts, character.id) {
        (customization.customQuickPrompts + character.quickPrompts).distinct()
    }
    val allPresets = remember(savedPresets) {
        savedPresets + BUILTIN_BOT_PRESETS
    }

    var typedInput by remember { mutableStateOf("") }
    var showSystemVoices by remember { mutableStateOf(false) }
    var pendingLiveStart by remember { mutableStateOf(false) }

    LaunchedEffect(language) {
        voiceViewModel.syncLanguage(language)
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            if (pendingLiveStart) {
                voiceViewModel.startLiveSession(language)
            } else {
                voiceViewModel.startListening(language)
            }
        }
        pendingLiveStart = false
    }

    fun requestMicAndRun(startLive: Boolean) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            if (startLive) voiceViewModel.startLiveSession(language)
            else voiceViewModel.startListening(language)
        } else {
            pendingLiveStart = startLive
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header + Customize + Language pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (sessionMode == LiveSessionMode.LIVE) "HANDS-FREE LIVE STUDIO" else "VOICE & AVATAR STUDIO",
                    style = MaterialTheme.typography.labelMedium,
                    color = accentColor,
                )
                Text(
                    text = if (sessionMode == LiveSessionMode.LIVE) "Live Mode" else "Voice Mode",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = accentColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)),
                ) {
                    IconButton(
                        onClick = { voiceViewModel.openCustomizeSheet(true) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("open_customize_bot_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Customize bot preferences",
                            tint = accentColor,
                        )
                    }
                }
                LanguageSelectorPill(
                    language = language,
                    onClick = onOpenLanguageSheet,
                )
            }
        }

        // Mode switcher: Voice vs Live
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SelectablePill(
                label = "Voice Studio",
                selected = sessionMode == LiveSessionMode.VOICE,
                onClick = { voiceViewModel.setSessionMode(LiveSessionMode.VOICE) },
                accentColor = accentColor,
                modifier = Modifier
                    .weight(1f)
                    .testTag("mode_voice_pill"),
            )
            SelectablePill(
                label = "Live Mode",
                selected = sessionMode == LiveSessionMode.LIVE,
                onClick = { voiceViewModel.setSessionMode(LiveSessionMode.LIVE) },
                accentColor = AuroraEmerald,
                modifier = Modifier
                    .weight(1f)
                    .testTag("mode_live_pill"),
            )
        }

        // Active Bot Preferences Summary + One-Tap Presets Strip
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                onClick = { voiceViewModel.openCustomizeSheet(true) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .heightIn(min = 48.dp)
                    .testTag("active_persona_summary"),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "${customization.tone.label} · ${customization.depth.label} · ${customization.length.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (customization.autoSpeakReplies) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            contentDescription = null,
                            tint = if (customization.autoSpeakReplies) AuroraEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = if (customization.autoSpeakReplies) "Auto" else "Silent",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (customization.autoSpeakReplies) AuroraEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(allPresets, key = { it.id }) { preset ->
                    val isActive = customization.tone == preset.settings.tone &&
                        customization.depth == preset.settings.depth &&
                        customization.length == preset.settings.length &&
                        customization.customAccentHex == preset.settings.customAccentHex
                    val chipAccent = if (preset.settings.customAccentHex != 0L) {
                        Color(preset.settings.customAccentHex)
                    } else {
                        accentColor
                    }
                    SelectablePill(
                        label = preset.name,
                        selected = isActive,
                        onClick = { voiceViewModel.applyPreset(preset) },
                        accentColor = chipAccent,
                        modifier = Modifier.testTag("quick_preset_${preset.id}"),
                    )
                }
            }
        }

        // Animated 2D / 3D Avatar Stage
        CharacterAvatarStage(
            character = character,
            avatarStyle = avatarStyle,
            mood = mood,
            audioLevel = audioLevel,
            displayName = displayName,
            accentColor = accentColor,
            animationSpeed = customization.avatarAnimSpeed,
            glowIntensity = customization.avatarGlowIntensity,
            autoRotate3D = customization.autoRotate3D,
            stageHeight = if (sessionMode == LiveSessionMode.LIVE) 320.dp else 250.dp,
            onToggleStyle = voiceViewModel::setAvatarStyle,
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        // Live Caption / Partial Speech / Error Banner
        AnimatedVisibility(
            visible = errorBanner != null ||
                (customization.showLiveCaptions && (partialTranscript.isNotBlank() || streamingReply.isNotBlank())),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                color = if (errorBanner != null) {
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                border = BorderStroke(
                    1.dp,
                    if (errorBanner != null) SupernovaRose else accentColor.copy(alpha = 0.5f),
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = when {
                            errorBanner != null -> errorBanner.orEmpty()
                            partialTranscript.isNotBlank() -> "You: $partialTranscript"
                            else -> streamingReply
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (errorBanner != null) SupernovaRose else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    if (errorBanner != null) {
                        IconButton(onClick = voiceViewModel::dismissError) {
                            Icon(Icons.Rounded.Close, contentDescription = "Dismiss message")
                        }
                    }
                }
            }
        }

        // Primary Controls (Dedicated for Live Mode vs Voice Mode)
        if (sessionMode == LiveSessionMode.LIVE) {
            LiveControlBar(
                isLiveActive = isLiveActive,
                isMuted = isMuted,
                mood = mood,
                accentColor = accentColor,
                onStartLive = { requestMicAndRun(startLive = true) },
                onEndLive = voiceViewModel::stopLiveSession,
                onToggleMute = voiceViewModel::toggleMute,
                onInterrupt = voiceViewModel::interruptSpeaking,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        // Character Selector Strip
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "CHARACTERS & AVATARS",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(VoiceCatalog.characters, key = { it.id }) { item ->
                    val selected = item.id == character.id
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { voiceViewModel.selectCharacter(item) }
                            .testTag("character_${item.id}"),
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) item.primaryColor.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, if (selected) item.primaryColor else ObservatoryOutline),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(item.primaryColor.copy(alpha = 0.85f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = item.name.take(1),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFF070B14),
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Column {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) item.primaryColor else MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = item.role,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Multiple Voice Models Selector
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, ObservatoryOutline),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            Icons.Rounded.RecordVoiceOver,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Voice Models",
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                    OutlinedButton(
                        onClick = voiceViewModel::previewCurrentVoice,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("preview_voice_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)),
                    ) {
                        Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Preview")
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(VoiceCatalog.voiceModels, key = { it.id }) { profile ->
                        val selected = profile.id == voiceProfile.id && selectedSystemVoice == null
                        val accent = Color(profile.accentHex)
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 50.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { voiceViewModel.selectVoiceProfile(profile) }
                                .testTag("voice_profile_${profile.id}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, if (selected) accent else ObservatoryOutline),
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text(
                                    text = profile.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = profile.tagline,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                if (systemVoices.isNotEmpty()) {
                    Text(
                        text = if (showSystemVoices) "Hide device voice engines ▲" else "Browse ${systemVoices.size} device voice engines ▼",
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showSystemVoices = !showSystemVoices }
                            .padding(vertical = 12.dp, horizontal = 4.dp),
                    )
                    AnimatedVisibility(visible = showSystemVoices) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(systemVoices, key = { it.name }) { sv ->
                                val selected = sv.name == selectedSystemVoice
                                SelectablePill(
                                    label = sv.label,
                                    selected = selected,
                                    onClick = { voiceViewModel.selectSystemVoice(sv.name) },
                                    accentColor = accentColor,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Character + Custom Prompts
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(quickPrompts) { prompt ->
                val isCustom = prompt in customization.customQuickPrompts
                Surface(
                    onClick = { voiceViewModel.sendMessage(prompt, language) },
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = if (isCustom) accentColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, if (isCustom) accentColor.copy(alpha = 0.55f) else ObservatoryOutline),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = prompt,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isCustom) accentColor else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        // Input Composer (Mic + Text fallback)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = if (mood == AvatarMood.LISTENING) AuroraEmerald else accentColor,
            ) {
                IconButton(
                    onClick = {
                        if (mood == AvatarMood.LISTENING) {
                            voiceViewModel.stopListening()
                        } else {
                            requestMicAndRun(startLive = false)
                        }
                    },
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("voice_mic_button"),
                ) {
                    Icon(
                        imageVector = if (mood == AvatarMood.LISTENING) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = if (mood == AvatarMood.LISTENING) "Stop listening" else "Speak to character",
                        tint = Color(0xFF06131E),
                    )
                }
            }

            OutlinedTextField(
                value = typedInput,
                onValueChange = { typedInput = it },
                placeholder = { Text("Ask $displayName anything…") },
                singleLine = true,
                shape = RoundedCornerShape(26.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        val txt = typedInput.trim()
                        if (txt.isNotEmpty()) {
                            voiceViewModel.sendMessage(txt, language)
                            typedInput = ""
                        }
                    }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    focusedBorderColor = accentColor,
                    unfocusedBorderColor = ObservatoryOutline,
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("voice_text_input"),
            )

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, ObservatoryOutline),
            ) {
                IconButton(
                    onClick = {
                        val txt = typedInput.trim()
                        if (txt.isNotEmpty()) {
                            voiceViewModel.sendMessage(txt, language)
                            typedInput = ""
                        }
                    },
                    enabled = typedInput.isNotBlank(),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("voice_send_button"),
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send message",
                        tint = if (typedInput.isNotBlank()) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Conversation Transcript
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "CONVERSATION TRANSCRIPT",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            IconButton(onClick = voiceViewModel::clearConversation) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "Clear conversation",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            messages.asReversed().forEach { msg ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (msg.isUser) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    border = BorderStroke(
                        1.dp,
                        if (msg.isUser) accentColor.copy(alpha = 0.35f) else ObservatoryOutline,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (msg.isUser) "You" else "$displayName · ${msg.voiceLabel ?: voiceProfile.name}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (msg.isUser) MaterialTheme.colorScheme.primary else accentColor,
                            )
                            if (!msg.isUser) {
                                IconButton(
                                    onClick = { voiceViewModel.replayText(msg.text) },
                                ) {
                                    Icon(
                                        Icons.Rounded.PlayArrow,
                                        contentDescription = "Replay voice response",
                                        tint = accentColor,
                                    )
                                }
                            }
                        }
                        Text(
                            text = msg.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }

    if (showCustomizeSheet) {
        BotCustomizationSheet(
            character = character,
            current = customization,
            savedPresets = savedPresets,
            onSave = voiceViewModel::saveCustomization,
            onPreviewVoice = voiceViewModel::previewCustomVoice,
            onSavePreset = voiceViewModel::savePreset,
            onDeletePreset = voiceViewModel::deletePreset,
            onReset = voiceViewModel::resetCustomization,
            onDismiss = { voiceViewModel.openCustomizeSheet(false) },
        )
    }
}

@Composable
private fun LiveControlBar(
    isLiveActive: Boolean,
    isMuted: Boolean,
    mood: AvatarMood,
    accentColor: Color,
    onStartLive: () -> Unit,
    onEndLive: () -> Unit,
    onToggleMute: () -> Unit,
    onInterrupt: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!isLiveActive) {
            Button(
                onClick = onStartLive,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .testTag("start_live_session_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AuroraEmerald,
                    contentColor = Color(0xFF042117),
                ),
            ) {
                Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Start Live Voice Session", style = MaterialTheme.typography.titleSmall)
            }
        } else {
            OutlinedButton(
                onClick = onToggleMute,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .testTag("live_mute_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, if (isMuted) SupernovaRose else ObservatoryOutline),
            ) {
                Icon(
                    if (isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                    contentDescription = null,
                    tint = if (isMuted) SupernovaRose else AuroraEmerald,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(if (isMuted) "Muted" else "Mute")
            }

            if (mood == AvatarMood.SPEAKING) {
                OutlinedButton(
                    onClick = onInterrupt,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .testTag("live_interrupt_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, accentColor),
                ) {
                    Icon(Icons.Rounded.Stop, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Interrupt")
                }
            }

            Button(
                onClick = onEndLive,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .testTag("live_end_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SupernovaRose,
                    contentColor = Color(0xFF2E0711),
                ),
            ) {
                Icon(Icons.Rounded.CallEnd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("End")
            }
        }
    }
}
