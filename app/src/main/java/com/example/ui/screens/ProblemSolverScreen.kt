package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BotCustomization
import com.example.data.DeepSeekModel
import com.example.data.LanguageOption
import com.example.data.ProblemSolverUiState
import com.example.data.SAMPLE_COMPLEX_PROBLEMS
import com.example.data.SolvedProblemRecord
import com.example.gammabruster.GammaAttachment
import com.example.gammabruster.GammaAttachmentChipRow
import com.example.gammabruster.GammaAttachmentPreviewDialog
import com.example.gammabruster.GoogleDriveEmblem
import com.example.gammabruster.OneDriveEmblem
import com.example.gammabruster.rememberGammaAttachmentController
import com.example.ui.components.LanguageSelectorPill
import com.example.ui.components.SmallTagBadge
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObservatoryOutline
import com.example.ui.theme.QuantumViolet
import com.example.ui.theme.QuantumVioletContainer
import com.example.ui.theme.StellarAmber
import com.example.ui.theme.StellarAmberContainer

@Composable
fun ProblemSolverScreen(
    prompt: String,
    selectedModel: DeepSeekModel,
    language: LanguageOption,
    apiKeyConfigured: Boolean,
    solverState: ProblemSolverUiState,
    history: List<SolvedProblemRecord>,
    botCustomization: BotCustomization = BotCustomization(),
    attachments: List<GammaAttachment> = emptyList(),
    onAddAttachments: (List<GammaAttachment>) -> Unit = {},
    onRemoveAttachment: (String) -> Unit = {},
    onToggleAttachmentPin: (String) -> Unit = {},
    onOpenCustomize: () -> Unit = {},
    onPromptChange: (String) -> Unit,
    onSelectModel: (DeepSeekModel) -> Unit,
    onOpenLanguageSheet: () -> Unit,
    onSolve: () -> Unit,
    onCancel: () -> Unit,
    onLoadHistoryItem: (SolvedProblemRecord) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showReasoning by remember { mutableStateOf(true) }
    var inspectedAttachment by remember { mutableStateOf<GammaAttachment?>(null) }
    val isStreaming = solverState is ProblemSolverUiState.Streaming

    val attachmentController = rememberGammaAttachmentController(
        accentColor = Color(0xFF38BDF8),
        secondaryAccent = QuantumViolet,
        onAttachmentsAdded = onAddAttachments,
    )

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotEmpty()) {
                onPromptChange(if (prompt.isBlank()) spoken else "$prompt $spoken")
            }
        }
    }

    val launchSpeech = {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Dictate your problem")
        }
        runCatching { speechLauncher.launch(intent) }.onFailure {
            Toast.makeText(context, "Voice dictation is unavailable on this device.", Toast.LENGTH_SHORT).show()
        }
        Unit
    }

    val audioPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) launchSpeech() else {
            Toast.makeText(context, "Microphone permission is required for voice dictation.", Toast.LENGTH_SHORT).show()
        }
    }

    inspectedAttachment?.let { att ->
        GammaAttachmentPreviewDialog(
            attachment = att,
            accentColor = QuantumViolet,
            onTogglePin = {
                onToggleAttachmentPin(att.id)
                inspectedAttachment = att.copy(isPinned = !att.isPinned)
            },
            onRemove = {
                onRemoveAttachment(att.id)
                inspectedAttachment = null
            },
            onDismiss = { inspectedAttachment = null },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header with DeepSeek branding badge + language selector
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
                    text = "GAMMA BRUSTER · DEEPSEEK ENGINE",
                    style = MaterialTheme.typography.labelMedium,
                    color = QuantumViolet,
                )
                Text(
                    text = "Problem Solver",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Multi-step derivations & chain-of-thought proof",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = QuantumViolet.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, QuantumViolet.copy(alpha = 0.5f)),
                ) {
                    IconButton(
                        onClick = onOpenCustomize,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("solver_customize_bot_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Customize bot persona",
                            tint = QuantumViolet,
                        )
                    }
                }
                LanguageSelectorPill(
                    language = language,
                    onClick = onOpenLanguageSheet,
                )
            }
        }

        // Active Bot Persona Banner (links to customization sheet)
        Surface(
            onClick = onOpenCustomize,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .heightIn(min = 48.dp)
                .testTag("solver_persona_summary"),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(
                1.dp,
                if (botCustomization.applyToSolver) QuantumViolet.copy(alpha = 0.45f) else ObservatoryOutline,
            ),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = if (botCustomization.applyToSolver) QuantumViolet else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = if (botCustomization.applyToSolver) {
                        "Persona: ${botCustomization.tone.label} · ${botCustomization.depth.label}"
                    } else {
                        "Default solver persona (tap to customize)"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "Customize",
                    style = MaterialTheme.typography.labelSmall,
                    color = QuantumViolet,
                )
            }
        }

        // Missing API key notice (directing user to AI Studio Secrets panel — no in-app key input)
        if (!apiKeyConfigured || solverState is ProblemSolverUiState.MissingApiKey) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("deepseek_missing_key_banner"),
                shape = RoundedCornerShape(18.dp),
                color = StellarAmberContainer.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, StellarAmber.copy(alpha = 0.65f)),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Key,
                        contentDescription = null,
                        tint = StellarAmber,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Configure DEEPSEEK_API_KEY",
                            style = MaterialTheme.typography.titleSmall,
                            color = StellarAmber,
                        )
                        Text(
                            text = "Add your DeepSeek API key as DEEPSEEK_API_KEY in the AI Studio Secrets panel, then rebuild to unlock live open-source reasoning.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        // Model selector row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(DeepSeekModel.entries) { model ->
                val selected = model == selectedModel
                Surface(
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectModel(model) }
                        .testTag("deepseek_model_${model.name.lowercase()}"),
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) QuantumVioletContainer else MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        if (selected) QuantumViolet else ObservatoryOutline,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = model.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) QuantumViolet else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = model.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Sample complex problems
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "EXAMPLE CHALLENGES",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(SAMPLE_COMPLEX_PROBLEMS) { (title, body) ->
                    Surface(
                        onClick = { onPromptChange(body) },
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, ObservatoryOutline),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }

        // Problem Input Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, QuantumViolet.copy(alpha = 0.45f)),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = prompt,
                    onValueChange = onPromptChange,
                    placeholder = {
                        Text("Enter a complex physics, astrophysics, or calculus problem…")
                    },
                    minLines = 4,
                    maxLines = 8,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        focusedBorderColor = QuantumViolet,
                        unfocusedBorderColor = ObservatoryOutline,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("deepseek_prompt_input"),
                )

                // Upload sources row: Upload Files, Google Drive, OneDrive, More
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    item {
                        Surface(
                            onClick = attachmentController.launchDeviceFiles,
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, ObservatoryOutline),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("solver_upload_files"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(Icons.Rounded.AttachFile, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(16.dp))
                                Text("Upload Files", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                    item {
                        Surface(
                            onClick = attachmentController.launchGoogleDrive,
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, Color(0xFF34A853).copy(alpha = 0.5f)),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("solver_upload_drive"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                GoogleDriveEmblem(modifier = Modifier.size(14.dp))
                                Text("Google Drive", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                    item {
                        Surface(
                            onClick = attachmentController.launchOneDrive,
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, Color(0xFF0078D4).copy(alpha = 0.5f)),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("solver_upload_onedrive"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                OneDriveEmblem(modifier = Modifier.size(16.dp))
                                Text("OneDrive", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                    item {
                        Surface(
                            onClick = attachmentController.openSheet,
                            shape = RoundedCornerShape(10.dp),
                            color = QuantumViolet.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, QuantumViolet.copy(alpha = 0.45f)),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("solver_more_sources"),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Text("More…", style = MaterialTheme.typography.labelSmall, color = QuantumViolet)
                            }
                        }
                    }
                }

                GammaAttachmentChipRow(
                    attachments = attachments,
                    accentColor = QuantumViolet,
                    isImporting = attachmentController.isImporting(),
                    onInspect = { inspectedAttachment = it },
                    onRemove = { onRemoveAttachment(it.id) },
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        IconButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO,
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) launchSpeech() else audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            modifier = Modifier.size(48.dp).testTag("solver_mic_button"),
                        ) {
                            Icon(
                                Icons.Rounded.Mic,
                                contentDescription = "Voice dictation",
                                tint = QuantumViolet,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Text(
                            text = "Answers in ${language.nativeName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (isStreaming) {
                        OutlinedButton(
                            onClick = onCancel,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("deepseek_stop_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error,
                            ),
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Stop")
                        }
                    } else {
                        Button(
                            onClick = onSolve,
                            enabled = prompt.isNotBlank() || attachments.isNotEmpty(),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("deepseek_solve_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = QuantumViolet,
                                contentColor = Color(0xFF160B33),
                            ),
                        ) {
                            Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Solve with ${selectedModel.label}")
                        }
                    }
                }
            }
        }

        // Live Reasoning Trace & Final Solution Cards
        when (solverState) {
            is ProblemSolverUiState.Idle, is ProblemSolverUiState.MissingApiKey -> Unit
            is ProblemSolverUiState.Error -> {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                            )
                            Text(
                                "DeepSeek Solver Error",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        Text(
                            text = solverState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Button(
                            onClick = onSolve,
                            modifier = Modifier.heightIn(min = 48.dp),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text("Retry")
                        }
                    }
                }
            }
            is ProblemSolverUiState.Streaming, is ProblemSolverUiState.Success -> {
                val reasoning = if (solverState is ProblemSolverUiState.Streaming) {
                    solverState.reasoning
                } else {
                    (solverState as ProblemSolverUiState.Success).reasoning
                }
                val solution = if (solverState is ProblemSolverUiState.Streaming) {
                    solverState.solution
                } else {
                    (solverState as ProblemSolverUiState.Success).solution
                }
                val modelLabel = if (solverState is ProblemSolverUiState.Streaming) {
                    solverState.modelLabel
                } else {
                    (solverState as ProblemSolverUiState.Success).modelLabel
                }
                val duration = (solverState as? ProblemSolverUiState.Success)?.durationSeconds

                // Collapsible Reasoning Trace (Chain of Thought)
                if (reasoning.isNotBlank() || solverState is ProblemSolverUiState.Streaming) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, QuantumViolet.copy(alpha = 0.4f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { showReasoning = !showReasoning }
                                    .padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (solverState is ProblemSolverUiState.Streaming && solution.isBlank()) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = QuantumViolet,
                                        )
                                    } else {
                                        Icon(
                                            Icons.Rounded.Psychology,
                                            contentDescription = null,
                                            tint = QuantumViolet,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Text(
                                        text = if (solverState is ProblemSolverUiState.Streaming && solution.isBlank()) {
                                            "Thinking ($modelLabel)…"
                                        } else {
                                            "Reasoning Trace · $modelLabel"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = QuantumViolet,
                                    )
                                }
                                Icon(
                                    imageVector = if (showReasoning) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = if (showReasoning) "Collapse reasoning" else "Expand reasoning",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            AnimatedVisibility(
                                visible = showReasoning,
                                enter = expandVertically(),
                                exit = shrinkVertically(),
                            ) {
                                Text(
                                    text = reasoning.ifBlank { "Analyzing problem structure and governing equations…" },
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 12.5.sp,
                                    lineHeight = 19.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }

                // Final Rigorous Solution Card
                if (solution.isNotBlank()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(
                            width = 1.dp,
                            brush = Brush.horizontalGradient(
                                listOf(AuroraEmerald.copy(alpha = 0.6f), ObservatoryOutline)
                            ),
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = AuroraEmerald,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "Verified Derivation",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = AuroraEmerald,
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (duration != null) {
                                        SmallTagBadge(
                                            label = "${"%.1f".format(duration)}s",
                                            tint = AuroraEmerald,
                                            containerColor = Color(0xFF0A3326),
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("Physica Solution", solution))
                                            Toast.makeText(context, "Solution copied", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.testTag("copy_solution_button"),
                                    ) {
                                        Icon(
                                            Icons.Rounded.ContentCopy,
                                            contentDescription = "Copy solution",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = ObservatoryOutline.copy(alpha = 0.5f))
                            Text(
                                text = solution,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }

        // Session History
        if (history.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "RECENT SOLUTIONS",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                IconButton(onClick = onClearHistory) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Clear solved history",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                history.forEach { rec ->
                    Surface(
                        onClick = { onLoadHistoryItem(rec) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, ObservatoryOutline),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                SmallTagBadge(
                                    label = "${rec.modelLabel} · ${rec.languageName}",
                                    tint = QuantumViolet,
                                    containerColor = QuantumVioletContainer,
                                )
                                Text(
                                    text = "${"%.1f".format(rec.durationSeconds)}s",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = rec.problem,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
