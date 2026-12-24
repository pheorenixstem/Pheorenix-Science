package com.example.gammabruster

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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DeepSeekModel
import com.example.data.MissingDeepSeekKeyException
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObservatoryOutline
import com.example.ui.theme.StellarAmber
import com.example.ui.theme.SupernovaRose
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Drop-in wrapper that embeds Gamma Bruster into ANY Jetpack Compose screen or app.
 */
@Composable
fun GammaBrusterOverlay(
    config: GammaBrusterConfig = GammaBrusterConfig(),
    engine: GammaBrusterEngine = remember { DeepSeekGammaBrusterEngine() },
    showTriggerButton: Boolean = true,
    isSheetOpenExternal: Boolean? = null,
    onSheetOpenChange: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var internalOpen by remember { mutableStateOf(false) }
    val sheetOpen = isSheetOpenExternal ?: internalOpen
    val setSheetOpen: (Boolean) -> Unit = { open ->
        internalOpen = open
        onSheetOpenChange?.invoke(open)
    }

    Box(modifier = modifier.fillMaxSize()) {
        content()

        if (showTriggerButton) {
            GammaBrusterTriggerButton(
                config = config,
                onClick = { setSheetOpen(true) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 16.dp, bottom = 16.dp),
            )
        }
    }

    if (sheetOpen) {
        GammaBrusterChatSheet(
            config = config,
            engine = engine,
            onDismiss = { setSheetOpen(false) },
        )
    }
}

/**
 * Compact floating Gamma Bruster trigger button usable as a Scaffold FAB or overlay orb.
 */
@Composable
fun GammaBrusterTriggerButton(
    config: GammaBrusterConfig = GammaBrusterConfig(),
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color(0xFF0B1426),
        shadowElevation = 10.dp,
        border = BorderStroke(
            1.5.dp,
            Brush.linearGradient(listOf(config.accentColor, config.secondaryAccent)),
        ),
        modifier = modifier
            .size(54.dp)
            .testTag("gamma_bruster_fab"),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        listOf(
                            config.secondaryAccent.copy(alpha = 0.28f),
                            config.accentColor.copy(alpha = 0.14f),
                            Color.Transparent,
                        )
                    )
                ),
        ) {
            GammaEmblem(
                primary = config.accentColor,
                secondary = config.secondaryAccent,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}

@Composable
fun GammaEmblem(
    primary: Color,
    secondary: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.12f
        val path = Path().apply {
            moveTo(w * 0.18f, h * 0.22f)
            quadraticTo(w * 0.42f, h * 0.42f, w * 0.50f, h * 0.72f)
            quadraticTo(w * 0.54f, h * 0.90f, w * 0.44f, h * 0.90f)
            quadraticTo(w * 0.36f, h * 0.90f, w * 0.42f, h * 0.70f)
            quadraticTo(w * 0.56f, h * 0.42f, w * 0.84f, h * 0.20f)
        }
        drawPath(
            path = path,
            brush = Brush.linearGradient(
                colors = listOf(primary, secondary),
                start = Offset(0f, 0f),
                end = Offset(w, h),
            ),
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawCircle(
            color = primary,
            radius = stroke * 0.55f,
            center = Offset(w * 0.84f, h * 0.20f),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GammaBrusterChatSheet(
    config: GammaBrusterConfig,
    engine: GammaBrusterEngine,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val listState = rememberLazyListState()

    var selectedModel by remember { mutableStateOf(config.defaultModel) }
    var messages by remember { mutableStateOf<List<GammaChatMessage>>(emptyList()) }
    var pendingAttachments by remember { mutableStateOf<List<GammaAttachment>>(emptyList()) }
    var pinnedAttachments by remember { mutableStateOf<List<GammaAttachment>>(emptyList()) }
    var inspectedAttachment by remember { mutableStateOf<GammaAttachment?>(null) }
    var inputText by remember { mutableStateOf("") }
    var activeJob by remember { mutableStateOf<Job?>(null) }
    var showEmbedGuide by remember { mutableStateOf(false) }

    val isStreaming = activeJob?.isActive == true
    val isConfigured = remember(engine) { engine.isConfigured() }

    val attachmentController = rememberGammaAttachmentController(
        accentColor = config.accentColor,
        secondaryAccent = config.secondaryAccent,
        onAttachmentsAdded = { added ->
            val unique = added.filter { a -> pendingAttachments.none { it.id == a.id } }
            pendingAttachments = (pendingAttachments + unique).take(6)
        },
    )

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()?.trim().orEmpty()
            if (spoken.isNotEmpty()) {
                inputText = if (inputText.isBlank()) spoken else "$inputText $spoken"
            }
        }
    }

    val launchSpeech = {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to ${config.botName}")
        }
        runCatching { speechLauncher.launch(intent) }.onFailure {
            Toast.makeText(context, "Voice dictation is unavailable on this device.", Toast.LENGTH_SHORT).show()
        }
        Unit
    }

    val audioPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            launchSpeech()
        } else {
            Toast.makeText(context, "Microphone permission is required for voice input.", Toast.LENGTH_SHORT).show()
        }
    }

    fun sendMessage(rawText: String, overrideAttachments: List<GammaAttachment>? = null) {
        val attachmentsToSend = overrideAttachments ?: pendingAttachments
        val trimmed = rawText.trim()
        if ((trimmed.isEmpty() && attachmentsToSend.isEmpty()) || isStreaming) return
        val promptContent = trimmed.ifEmpty { "Summarize and analyze the attached file(s)." }
        inputText = ""
        if (overrideAttachments == null) {
            pendingAttachments = emptyList()
        }

        val userMsg = GammaChatMessage(
            role = GammaMessageRole.USER,
            content = promptContent,
            attachments = attachmentsToSend,
        )
        val assistantMsgId = java.util.UUID.randomUUID().toString()
        val placeholder = GammaChatMessage(
            id = assistantMsgId,
            role = GammaMessageRole.ASSISTANT,
            content = "",
            modelLabel = selectedModel.label,
            isStreaming = true,
        )
        val historyForApi = messages + userMsg
        messages = historyForApi + placeholder

        activeJob = scope.launch {
            try {
                val (finalReasoning, finalContent) = engine.streamChat(
                    history = historyForApi,
                    config = config,
                    model = selectedModel,
                    pinnedAttachments = pinnedAttachments,
                ) { r, c ->
                    messages = messages.map { m ->
                        if (m.id == assistantMsgId) {
                            m.copy(reasoning = r, content = c, isStreaming = true)
                        } else m
                    }
                }
                messages = messages.map { m ->
                    if (m.id == assistantMsgId) {
                        m.copy(
                            reasoning = finalReasoning,
                            content = finalContent,
                            isStreaming = false,
                        )
                    } else m
                }
            } catch (e: CancellationException) {
                messages = messages.map { m ->
                    if (m.id == assistantMsgId) m.copy(isStreaming = false) else m
                }
                throw e
            } catch (e: MissingDeepSeekKeyException) {
                messages = messages.map { m ->
                    if (m.id == assistantMsgId) {
                        m.copy(
                            content = e.message ?: "Add DEEPSEEK_API_KEY in the AI Studio Secrets panel.",
                            isStreaming = false,
                            isError = true,
                        )
                    } else m
                }
            } catch (e: Exception) {
                messages = messages.map { m ->
                    if (m.id == assistantMsgId) {
                        m.copy(
                            content = e.localizedMessage ?: "Gamma Bruster could not complete the request.",
                            isStreaming = false,
                            isError = true,
                        )
                    } else m
                }
            } finally {
                activeJob = null
            }
        }
    }

    fun regenerateLast() {
        if (isStreaming) return
        val lastUserIdx = messages.indexOfLast { it.role == GammaMessageRole.USER }
        if (lastUserIdx < 0) return
        val lastUser = messages[lastUserIdx]
        messages = messages.take(lastUserIdx)
        sendMessage(lastUser.content, overrideAttachments = lastUser.attachments)
    }

    LaunchedEffect(messages.size, messages.lastOrNull()?.content?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    inspectedAttachment?.let { att ->
        GammaAttachmentPreviewDialog(
            attachment = att,
            accentColor = config.accentColor,
            onTogglePin = {
                val updated = att.copy(isPinned = !att.isPinned)
                if (updated.isPinned) {
                    pendingAttachments = pendingAttachments.filterNot { it.id == att.id }
                    if (pinnedAttachments.none { it.id == att.id }) {
                        pinnedAttachments = (pinnedAttachments + updated).take(4)
                    }
                } else {
                    pinnedAttachments = pinnedAttachments.filterNot { it.id == att.id }
                    if (pendingAttachments.none { it.id == att.id }) {
                        pendingAttachments = (pendingAttachments + updated).take(6)
                    }
                }
                inspectedAttachment = updated
            },
            onRemove = {
                pendingAttachments = pendingAttachments.filterNot { it.id == att.id }
                pinnedAttachments = pinnedAttachments.filterNot { it.id == att.id }
                inspectedAttachment = null
            },
            onDismiss = { inspectedAttachment = null },
        )
    }

    if (showEmbedGuide) {
        GammaBrusterEmbedDialog(
            config = config,
            onDismiss = { showEmbedGuide = false },
            onCopySnippet = { snippet ->
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("Gamma Bruster Snippet", snippet))
                Toast.makeText(context, "Integration snippet copied", Toast.LENGTH_SHORT).show()
            },
        )
    }

    ModalBottomSheet(
        onDismissRequest = {
            activeJob?.cancel()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = Color(0xFF0A101D),
        modifier = Modifier.testTag("gamma_bruster_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 420.dp, max = 660.dp)
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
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
                    Surface(
                        shape = CircleShape,
                        color = config.accentColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, config.accentColor.copy(alpha = 0.55f)),
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            GammaEmblem(
                                primary = config.accentColor,
                                secondary = config.secondaryAccent,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = config.botName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = config.secondaryAccent.copy(alpha = 0.2f),
                            ) {
                                Text(
                                    text = "DEEPSEEK",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = config.secondaryAccent,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = config.hostContextLabel?.let { "Linked to: $it" } ?: config.tagline,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (config.enableIntegrationGuide) {
                    IconButton(
                        onClick = { showEmbedGuide = true },
                        modifier = Modifier.size(48.dp).testTag("gamma_embed_guide_button"),
                    ) {
                        Icon(
                            Icons.Rounded.Code,
                            contentDescription = "How to embed Gamma Bruster in any app",
                            tint = config.accentColor,
                        )
                    }
                }
                if (messages.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            val transcript = formatGammaTranscript(config, messages)
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "${config.botName} Transcript")
                                putExtra(Intent.EXTRA_TEXT, transcript)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(shareIntent, "Export chat transcript"))
                            }
                        },
                        modifier = Modifier.size(48.dp).testTag("gamma_export_chat_button"),
                    ) {
                        Icon(
                            Icons.Rounded.Share,
                            contentDescription = "Export or share conversation",
                            tint = config.accentColor,
                        )
                    }
                    IconButton(
                        onClick = {
                            activeJob?.cancel()
                            messages = emptyList()
                        },
                        modifier = Modifier.size(48.dp).testTag("gamma_clear_chat_button"),
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Clear conversation",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // DeepSeek Model selector
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(DeepSeekModel.entries) { model ->
                    val selected = selectedModel == model
                    Surface(
                        onClick = { selectedModel = model },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) config.secondaryAccent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            1.dp,
                            if (selected) config.secondaryAccent else ObservatoryOutline,
                        ),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp),
                        ) {
                            Text(
                                text = "${model.label} · ${model.subtitle}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) config.secondaryAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (!isConfigured) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StellarAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, StellarAmber.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Key, contentDescription = null, tint = StellarAmber, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Add DEEPSEEK_API_KEY in the AI Studio Secrets panel to activate live Gamma Bruster responses.",
                            style = MaterialTheme.typography.labelSmall,
                            color = StellarAmber,
                        )
                    }
                }
            }

            HorizontalDivider(color = ObservatoryOutline.copy(alpha = 0.5f))

            // Messages list or empty starter state
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
            ) {
                if (messages.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Ask ${config.botName} anything — powered by the DeepSeek Engine and built to plug into any app.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            config.starterPrompts.forEach { starter ->
                                Surface(
                                    onClick = { sendMessage(starter) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, config.accentColor.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.CenterStart,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    ) {
                                        Text(
                                            text = starter,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = config.accentColor,
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(messages.indices.toList(), key = { messages[it].id }) { index ->
                        val msg = messages[index]
                        val isLastAssistant = !isStreaming &&
                            msg.role == GammaMessageRole.ASSISTANT &&
                            index == messages.lastIndex
                        GammaMessageBubble(
                            msg = msg,
                            accent = config.accentColor,
                            secondary = config.secondaryAccent,
                            showRegenerate = isLastAssistant,
                            onRegenerate = { regenerateLast() },
                            onCopy = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText(config.botName, msg.content))
                                Toast.makeText(context, "Copied response", Toast.LENGTH_SHORT).show()
                            },
                        )
                    }
                }
            }

            // Quick upload shortcuts when empty or files attached
            val visibleAttachments = pinnedAttachments + pendingAttachments
            if (visibleAttachments.isEmpty() && messages.isEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        QuickUploadPill(
                            label = "Upload Files",
                            accent = config.accentColor,
                            icon = { Icon(Icons.Rounded.Add, contentDescription = null, tint = config.accentColor, modifier = Modifier.size(16.dp)) },
                            onClick = attachmentController.launchDeviceFiles,
                            testTag = "gamma_quick_upload_files",
                        )
                    }
                    item {
                        QuickUploadPill(
                            label = "Google Drive",
                            accent = Color(0xFF34A853),
                            icon = { GoogleDriveEmblem(modifier = Modifier.size(15.dp)) },
                            onClick = attachmentController.launchGoogleDrive,
                            testTag = "gamma_quick_google_drive",
                        )
                    }
                    item {
                        QuickUploadPill(
                            label = "OneDrive",
                            accent = Color(0xFF0078D4),
                            icon = { OneDriveEmblem(modifier = Modifier.size(17.dp)) },
                            onClick = attachmentController.launchOneDrive,
                            testTag = "gamma_quick_onedrive",
                        )
                    }
                }
            } else if (visibleAttachments.isNotEmpty() && inputText.isBlank()) {
                val fileActions = listOf("Summarize attached file(s)", "Extract key equations", "Key takeaways & gaps")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(fileActions) { action ->
                        Surface(
                            onClick = { sendMessage(action) },
                            shape = RoundedCornerShape(10.dp),
                            color = config.accentColor.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, config.accentColor.copy(alpha = 0.4f)),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Text(action, style = MaterialTheme.typography.labelSmall, color = config.accentColor)
                            }
                        }
                    }
                }
            }

            // Attached files chip tray
            GammaAttachmentChipRow(
                attachments = visibleAttachments,
                accentColor = config.accentColor,
                isImporting = attachmentController.isImporting(),
                onInspect = { inspectedAttachment = it },
                onRemove = { att ->
                    pendingAttachments = pendingAttachments.filterNot { it.id == att.id }
                    pinnedAttachments = pinnedAttachments.filterNot { it.id == att.id }
                },
            )

            // Input bar: Attach (+) + Text + Voice Mic + Send/Stop
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    onClick = attachmentController.openSheet,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        if (visibleAttachments.isNotEmpty()) config.accentColor else ObservatoryOutline,
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("gamma_bruster_attach_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Attach files from device, Google Drive, or OneDrive",
                            tint = config.accentColor,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            text = if (pendingAttachments.isNotEmpty()) "Ask about attached file(s)…" else "Ask ${config.botName}…",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    maxLines = 3,
                    shape = RoundedCornerShape(16.dp),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO,
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) launchSpeech() else audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            modifier = Modifier.size(48.dp).testTag("gamma_bruster_mic_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = "Voice dictation",
                                tint = config.secondaryAccent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        focusedBorderColor = config.accentColor,
                        unfocusedBorderColor = ObservatoryOutline,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("gamma_bruster_input"),
                )
                Surface(
                    onClick = {
                        if (isStreaming) {
                            activeJob?.cancel()
                            activeJob = null
                        } else {
                            sendMessage(inputText)
                        }
                    },
                    shape = CircleShape,
                    color = if (isStreaming) SupernovaRose else config.accentColor,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("gamma_bruster_send_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isStreaming) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.Send,
                            contentDescription = if (isStreaming) "Stop generation" else "Send message",
                            tint = Color(0xFF06131E),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickUploadPill(
    label: String,
    accent: Color,
    testTag: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = Modifier.heightIn(min = 48.dp).testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            icon()
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun GammaMessageBubble(
    msg: GammaChatMessage,
    accent: Color,
    secondary: Color,
    showRegenerate: Boolean,
    onRegenerate: () -> Unit,
    onCopy: () -> Unit,
) {
    val isUser = msg.role == GammaMessageRole.USER
    var showThinking by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 16.dp,
            ),
            color = when {
                msg.isError -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                isUser -> accent.copy(alpha = 0.18f)
                else -> MaterialTheme.colorScheme.surfaceContainer
            },
            border = BorderStroke(
                1.dp,
                when {
                    msg.isError -> SupernovaRose.copy(alpha = 0.6f)
                    isUser -> accent.copy(alpha = 0.45f)
                    else -> ObservatoryOutline
                },
            ),
            modifier = Modifier.widthIn(max = 310.dp),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (isUser && msg.attachments.isNotEmpty()) {
                    GammaMessageAttachmentBadges(
                        attachments = msg.attachments,
                        accentColor = accent,
                    )
                }

                if (!isUser && msg.reasoning.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showThinking = !showThinking }
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (msg.isStreaming && msg.content.isEmpty()) "Thinking…" else "DeepSeek Reasoning",
                            style = MaterialTheme.typography.labelSmall,
                            color = secondary,
                        )
                        Icon(
                            imageVector = if (showThinking) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "Toggle reasoning trace",
                            tint = secondary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    AnimatedVisibility(visible = showThinking) {
                        Text(
                            text = msg.reasoning,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF070C16), RoundedCornerShape(8.dp))
                                .padding(8.dp),
                        )
                    }
                }

                Text(
                    text = when {
                        msg.content.isNotEmpty() -> msg.content
                        msg.isStreaming -> "Thinking…"
                        else -> ""
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (msg.isError) SupernovaRose else MaterialTheme.colorScheme.onSurface,
                )

                if (!isUser && msg.content.isNotBlank() && !msg.isStreaming && !msg.isError) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Gamma Bruster · ${msg.modelLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            fontSize = 10.sp,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (showRegenerate) {
                                IconButton(onClick = onRegenerate, modifier = Modifier.size(48.dp)) {
                                    Icon(
                                        Icons.Rounded.Refresh,
                                        contentDescription = "Regenerate response",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            IconButton(onClick = onCopy, modifier = Modifier.size(48.dp)) {
                                Icon(
                                    Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy response",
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
}

@Composable
private fun GammaBrusterEmbedDialog(
    config: GammaBrusterConfig,
    onDismiss: () -> Unit,
    onCopySnippet: (String) -> Unit,
) {
    val snippet = """
        GammaBrusterOverlay(
            config = GammaBrusterConfig(
                botName = "${config.botName}",
                systemPrompt = "Your app instructions",
                hostContextLabel = "Current Screen",
            )
        ) {
            YourAppRoot()
        }
    """.trimIndent()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Embed Gamma Bruster") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Wrap any Jetpack Compose screen with GammaBrusterOverlay to add the DeepSeek-powered AI chatbot — including Upload Files, Google Drive, Microsoft OneDrive, Photo Picker, HTTPS Web URL import, Voice Dictation, Pinned Context, and Chat Export.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF060A12),
                    border = BorderStroke(1.dp, ObservatoryOutline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = snippet,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        color = config.accentColor,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onCopySnippet(snippet) }) {
                Text("Copy Snippet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}
