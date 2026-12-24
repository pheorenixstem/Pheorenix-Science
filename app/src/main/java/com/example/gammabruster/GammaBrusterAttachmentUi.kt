package com.example.gammabruster

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObservatoryOutline
import com.example.ui.theme.SupernovaRose
import kotlinx.coroutines.launch

@Stable
class GammaAttachmentController(
    val openSheet: () -> Unit,
    val launchDeviceFiles: () -> Unit,
    val launchGoogleDrive: () -> Unit,
    val launchOneDrive: () -> Unit,
    val launchPhotoPicker: () -> Unit,
    val openWebUrlDialog: () -> Unit,
    val openPasteNoteDialog: () -> Unit,
    val isImporting: () -> Boolean,
)

/**
 * Reusable zero-permission attachment controller that works on any Jetpack Compose screen.
 * Handles: Upload Files (SAF), Upload from Google Drive, Upload from Microsoft OneDrive,
 * Photo Library (PickVisualMedia), Import Web URL (HTTPS), and Paste Note / Equations.
 */
@Composable
fun rememberGammaAttachmentController(
    accentColor: Color = Color(0xFF38BDF8),
    secondaryAccent: Color = Color(0xFFA78BFA),
    onAttachmentsAdded: (List<GammaAttachment>) -> Unit,
): GammaAttachmentController {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showSheet by remember { mutableStateOf(false) }
    var showWebDialog by remember { mutableStateOf(false) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var isImporting by remember { mutableStateOf(false) }

    fun importUris(uris: List<Uri>, source: AttachmentSource) {
        if (uris.isEmpty()) return
        isImporting = true
        scope.launch {
            try {
                val loaded = uris.map { uri ->
                    readAttachmentFromUri(context, uri, source)
                }
                onAttachmentsAdded(loaded)
                val summary = if (loaded.size == 1) {
                    "Attached ${loaded.first().displayName}"
                } else {
                    "Attached ${loaded.size} files"
                }
                Toast.makeText(context, summary, Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(
                    context,
                    e.localizedMessage ?: "Could not read selected file.",
                    Toast.LENGTH_SHORT,
                ).show()
            } finally {
                isImporting = false
            }
        }
    }

    val deviceFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        importUris(uris, AttachmentSource.DEVICE_FILE)
    }

    val cloudDocLauncher = rememberLauncherForActivityResult(
        contract = CloudDocumentPickerContract(),
    ) { uris ->
        importUris(uris, AttachmentSource.DEVICE_FILE)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5),
    ) { uris ->
        importUris(uris, AttachmentSource.PHOTO_LIBRARY)
    }

    val launchDeviceFiles = {
        showSheet = false
        runCatching {
            deviceFileLauncher.launch(arrayOf("*/*"))
        }.onFailure {
            Toast.makeText(context, "No document picker available on this device.", Toast.LENGTH_SHORT).show()
        }
        Unit
    }

    val launchGoogleDrive = {
        showSheet = false
        val driveInstalled = isPackageInstalled(context, GOOGLE_DRIVE_PACKAGE)
        if (!driveInstalled) {
            Toast.makeText(
                context,
                "Google Drive app not detected — choose Drive from the system picker menu.",
                Toast.LENGTH_LONG,
            ).show()
        }
        runCatching {
            cloudDocLauncher.launch(
                CloudPickerRequest(
                    provider = AttachmentSource.GOOGLE_DRIVE,
                    preferTargetedPackage = driveInstalled,
                )
            )
        }.onFailure {
            runCatching { deviceFileLauncher.launch(arrayOf("*/*")) }
        }
        Unit
    }

    val launchOneDrive = {
        showSheet = false
        val oneDriveInstalled = isPackageInstalled(context, ONEDRIVE_PACKAGE)
        if (!oneDriveInstalled) {
            Toast.makeText(
                context,
                "Microsoft OneDrive app not detected — choose OneDrive from the picker menu.",
                Toast.LENGTH_LONG,
            ).show()
        }
        runCatching {
            cloudDocLauncher.launch(
                CloudPickerRequest(
                    provider = AttachmentSource.ONEDRIVE,
                    preferTargetedPackage = oneDriveInstalled,
                )
            )
        }.onFailure {
            runCatching { deviceFileLauncher.launch(arrayOf("*/*")) }
        }
        Unit
    }

    val launchPhotoPicker = {
        showSheet = false
        runCatching {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }.onFailure {
            Toast.makeText(context, "Photo picker unavailable on this device.", Toast.LENGTH_SHORT).show()
        }
        Unit
    }

    val controller = remember(accentColor, secondaryAccent) {
        GammaAttachmentController(
            openSheet = { showSheet = true },
            launchDeviceFiles = launchDeviceFiles,
            launchGoogleDrive = launchGoogleDrive,
            launchOneDrive = launchOneDrive,
            launchPhotoPicker = launchPhotoPicker,
            openWebUrlDialog = {
                showSheet = false
                showWebDialog = true
            },
            openPasteNoteDialog = {
                showSheet = false
                showNoteDialog = true
            },
            isImporting = { isImporting },
        )
    }

    if (showSheet) {
        GammaAttachmentSheet(
            accentColor = accentColor,
            secondaryAccent = secondaryAccent,
            driveInstalled = remember(context) { isPackageInstalled(context, GOOGLE_DRIVE_PACKAGE) },
            oneDriveInstalled = remember(context) { isPackageInstalled(context, ONEDRIVE_PACKAGE) },
            onUploadFiles = launchDeviceFiles,
            onUploadGoogleDrive = launchGoogleDrive,
            onUploadOneDrive = launchOneDrive,
            onUploadPhotos = launchPhotoPicker,
            onImportWebUrl = {
                showSheet = false
                showWebDialog = true
            },
            onPasteNote = {
                showSheet = false
                showNoteDialog = true
            },
            onDismiss = { showSheet = false },
        )
    }

    if (showWebDialog) {
        GammaWebUrlDialog(
            accentColor = accentColor,
            onAttach = { attachment ->
                showWebDialog = false
                onAttachmentsAdded(listOf(attachment))
                Toast.makeText(context, "Imported ${attachment.displayName}", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showWebDialog = false },
        )
    }

    if (showNoteDialog) {
        GammaPasteNoteDialog(
            accentColor = accentColor,
            onAttach = { attachment ->
                showNoteDialog = false
                onAttachmentsAdded(listOf(attachment))
                Toast.makeText(context, "Attached ${attachment.displayName}", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showNoteDialog = false },
        )
    }

    return controller
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GammaAttachmentSheet(
    accentColor: Color,
    secondaryAccent: Color,
    driveInstalled: Boolean,
    oneDriveInstalled: Boolean,
    onUploadFiles: () -> Unit,
    onUploadGoogleDrive: () -> Unit,
    onUploadOneDrive: () -> Unit,
    onUploadPhotos: () -> Unit,
    onImportWebUrl: () -> Unit,
    onPasteNote: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0A101D),
        modifier = Modifier.testTag("gamma_attachment_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Add Context & Files",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "PDF, DOCX, PPTX, XLSX, CSV, TXT, TeX, code, images, or HTTPS links",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accentColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = "Zero-Perm",
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor,
                            fontSize = 10.sp,
                        )
                    }
                }
            }

            // Primary sources: Upload Files, Google Drive, Microsoft OneDrive
            AttachmentOptionCard(
                title = "Upload Files",
                subtitle = "Select documents, CSV data, code, PDFs, or notes from this device",
                accent = accentColor,
                testTag = "attach_upload_files",
                iconContent = {
                    Icon(
                        Icons.Rounded.UploadFile,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp),
                    )
                },
                onClick = onUploadFiles,
            )

            AttachmentOptionCard(
                title = "Upload from Google Drive",
                subtitle = if (driveInstalled) {
                    "Pick directly from Google Drive cloud storage"
                } else {
                    "Opens system picker — choose Drive from sources menu"
                },
                badge = if (driveInstalled) "Connected" else "System Picker",
                accent = Color(0xFF34A853),
                testTag = "attach_google_drive",
                iconContent = {
                    GoogleDriveEmblem(modifier = Modifier.size(22.dp))
                },
                onClick = onUploadGoogleDrive,
            )

            AttachmentOptionCard(
                title = "Upload from Microsoft OneDrive",
                subtitle = if (oneDriveInstalled) {
                    "Pick directly from Microsoft OneDrive cloud storage"
                } else {
                    "Opens system picker — choose OneDrive from sources menu"
                },
                badge = if (oneDriveInstalled) "Connected" else "System Picker",
                accent = Color(0xFF0078D4),
                testTag = "attach_onedrive",
                iconContent = {
                    OneDriveEmblem(modifier = Modifier.size(24.dp))
                },
                onClick = onUploadOneDrive,
            )

            HorizontalDivider(color = ObservatoryOutline.copy(alpha = 0.5f))

            Text(
                text = "MORE INPUT SOURCES",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CompactSourceTile(
                    label = "Photos",
                    accent = secondaryAccent,
                    modifier = Modifier.weight(1f).testTag("attach_photos"),
                    icon = Icons.Rounded.Image,
                    onClick = onUploadPhotos,
                )
                CompactSourceTile(
                    label = "Web URL",
                    accent = Color(0xFF22D3EE),
                    modifier = Modifier.weight(1f).testTag("attach_web_url"),
                    icon = Icons.Rounded.Language,
                    onClick = onImportWebUrl,
                )
                CompactSourceTile(
                    label = "Paste Note",
                    accent = Color(0xFFFBBF24),
                    modifier = Modifier.weight(1f).testTag("attach_paste_note"),
                    icon = Icons.Rounded.EditNote,
                    onClick = onPasteNote,
                )
            }
        }
    }
}

@Composable
private fun AttachmentOptionCard(
    title: String,
    subtitle: String,
    accent: Color,
    testTag: String,
    badge: String? = null,
    iconContent: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.14f),
                modifier = Modifier.size(42.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    iconContent()
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (badge != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = accent.copy(alpha = 0.18f),
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                fontSize = 9.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CompactSourceTile(
    label: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, ObservatoryOutline),
        modifier = modifier.heightIn(min = 64.dp),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(22.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun GammaAttachmentChipRow(
    attachments: List<GammaAttachment>,
    accentColor: Color,
    onInspect: (GammaAttachment) -> Unit,
    onRemove: (GammaAttachment) -> Unit,
    isImporting: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    if (attachments.isEmpty() && !isImporting) return

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = contentPadding,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isImporting) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = accentColor,
                        )
                        Text(
                            text = "Reading file…",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        items(attachments, key = { it.id }) { att ->
            val chipAccent = when (att.source) {
                AttachmentSource.GOOGLE_DRIVE -> Color(0xFF34A853)
                AttachmentSource.ONEDRIVE -> Color(0xFF0078D4)
                AttachmentSource.PHOTO_LIBRARY -> Color(0xFFA78BFA)
                AttachmentSource.WEB_LINK -> Color(0xFF22D3EE)
                AttachmentSource.PASTED_NOTE -> Color(0xFFFBBF24)
                AttachmentSource.DEVICE_FILE -> accentColor
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = chipAccent.copy(alpha = 0.12f),
                border = BorderStroke(
                    1.dp,
                    if (att.isPinned) chipAccent else chipAccent.copy(alpha = 0.4f),
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable { onInspect(att) },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 10.dp),
                ) {
                    AttachmentSourceIcon(source = att.source, tint = chipAccent, sizeDp = 16)
                    Spacer(Modifier.width(6.dp))
                    Column(modifier = Modifier.widthIn(max = 150.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            if (att.isPinned) {
                                Icon(
                                    Icons.Rounded.PushPin,
                                    contentDescription = "Pinned",
                                    tint = chipAccent,
                                    modifier = Modifier.size(11.dp),
                                )
                            }
                            Text(
                                text = att.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = buildString {
                                append(att.source.shortLabel)
                                if (att.isReadableText) {
                                    append(" · ${att.extractedText.length} chars")
                                } else if (att.sizeBytes > 0) {
                                    append(" · ${formatFileSize(att.sizeBytes)}")
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp,
                            maxLines = 1,
                        )
                    }
                    IconButton(
                        onClick = { onRemove(att) },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Remove ${att.displayName}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GammaMessageAttachmentBadges(
    attachments: List<GammaAttachment>,
    accentColor: Color,
) {
    if (attachments.isEmpty()) return
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(attachments, key = { it.id }) { att ->
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF071020),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    AttachmentSourceIcon(source = att.source, tint = accentColor, sizeDp = 12)
                    Text(
                        text = att.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 140.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun GammaAttachmentPreviewDialog(
    attachment: GammaAttachment,
    accentColor: Color,
    onTogglePin: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AttachmentSourceIcon(source = attachment.source, tint = accentColor, sizeDp = 20)
                Text(
                    text = attachment.displayName,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = buildString {
                        append("Source: ${attachment.source.label}")
                        if (attachment.sizeBytes > 0) append(" · ${formatFileSize(attachment.sizeBytes)}")
                        append("\nType: ${attachment.mimeType}")
                        attachment.imageDimensions?.let { append("\nResolution: $it") }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF060A12),
                    border = BorderStroke(1.dp, ObservatoryOutline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = when {
                            attachment.extractedText.isNotBlank() -> attachment.extractedText.take(2000) +
                                if (attachment.extractedText.length > 2000) "\n\n… (truncated preview)" else ""
                            attachment.note.isNotBlank() -> attachment.note
                            else -> "Binary attachment ready to share metadata with Gamma Bruster."
                        },
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(10.dp),
                    )
                }
                OutlinedButton(
                    onClick = onTogglePin,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f)),
                ) {
                    Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(16.dp), tint = accentColor)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (attachment.isPinned) "Unpin from follow-up turns" else "Pin as persistent chat context",
                        color = accentColor,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        },
        dismissButton = {
            TextButton(onClick = onRemove) {
                Text("Remove", color = SupernovaRose)
            }
        },
    )
}

@Composable
private fun GammaWebUrlDialog(
    accentColor: Color,
    onAttach: (GammaAttachment) -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var urlText by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        title = { Text("Import HTTPS Web URL") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Fetch readable text from an HTTPS article, documentation page, or paper abstract.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = urlText,
                    onValueChange = {
                        urlText = it
                        errorMsg = null
                    },
                    placeholder = { Text("https://arxiv.org/abs/...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = ObservatoryOutline,
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("gamma_web_url_input"),
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = SupernovaRose,
                    )
                }
                if (isLoading) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = accentColor)
                        Text("Fetching page…", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = urlText.isNotBlank() && !isLoading,
                onClick = {
                    isLoading = true
                    errorMsg = null
                    scope.launch {
                        try {
                            val attachment = fetchWebAttachment(urlText)
                            onAttach(attachment)
                        } catch (e: Exception) {
                            errorMsg = e.localizedMessage ?: "Failed to load URL."
                        } finally {
                            isLoading = false
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color(0xFF06131E)),
            ) {
                Text("Import")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isLoading) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun GammaPasteNoteDialog(
    accentColor: Color,
    onAttach: (GammaAttachment) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Paste Note or Equations") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("gamma_note_title_input"),
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Text, lab data, CSV, or equations") },
                    minLines = 4,
                    maxLines = 8,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("gamma_note_body_input"),
                )
            }
        },
        confirmButton = {
            Button(
                enabled = body.isNotBlank(),
                onClick = {
                    val cleanTitle = title.trim().ifBlank { "Pasted Note" }
                    val cleanBody = body.trim()
                    onAttach(
                        GammaAttachment(
                            displayName = cleanTitle,
                            mimeType = "text/plain",
                            sizeBytes = cleanBody.toByteArray().size.toLong(),
                            source = AttachmentSource.PASTED_NOTE,
                            extractedText = cleanBody,
                            isReadableText = true,
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color(0xFF06131E)),
            ) {
                Text("Attach")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
fun AttachmentSourceIcon(
    source: AttachmentSource,
    tint: Color,
    sizeDp: Int,
) {
    when (source) {
        AttachmentSource.GOOGLE_DRIVE -> GoogleDriveEmblem(modifier = Modifier.size(sizeDp.dp))
        AttachmentSource.ONEDRIVE -> OneDriveEmblem(modifier = Modifier.size((sizeDp + 2).dp))
        AttachmentSource.PHOTO_LIBRARY -> Icon(Icons.Rounded.Image, contentDescription = null, tint = tint, modifier = Modifier.size(sizeDp.dp))
        AttachmentSource.WEB_LINK -> Icon(Icons.Rounded.Language, contentDescription = null, tint = tint, modifier = Modifier.size(sizeDp.dp))
        AttachmentSource.PASTED_NOTE -> Icon(Icons.Rounded.EditNote, contentDescription = null, tint = tint, modifier = Modifier.size(sizeDp.dp))
        AttachmentSource.DEVICE_FILE -> Icon(Icons.Rounded.Description, contentDescription = null, tint = tint, modifier = Modifier.size(sizeDp.dp))
    }
}

/** Crisp custom Canvas emblem for Google Drive */
@Composable
fun GoogleDriveEmblem(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Top-right Yellow arm
        val yellow = Path().apply {
            moveTo(w * 0.36f, h * 0.12f)
            lineTo(w * 0.64f, h * 0.12f)
            lineTo(w * 0.94f, h * 0.66f)
            lineTo(w * 0.66f, h * 0.66f)
            close()
        }
        drawPath(yellow, color = Color(0xFFFBBC05))

        // Left Green arm
        val green = Path().apply {
            moveTo(w * 0.36f, h * 0.12f)
            lineTo(w * 0.50f, h * 0.37f)
            lineTo(w * 0.21f, h * 0.88f)
            lineTo(w * 0.06f, h * 0.64f)
            close()
        }
        drawPath(green, color = Color(0xFF34A853))

        // Bottom Blue base
        val blue = Path().apply {
            moveTo(w * 0.33f, h * 0.66f)
            lineTo(w * 0.94f, h * 0.66f)
            lineTo(w * 0.80f, h * 0.88f)
            lineTo(w * 0.21f, h * 0.88f)
            close()
        }
        drawPath(blue, color = Color(0xFF4285F4))
    }
}

/** Crisp custom Canvas emblem for Microsoft OneDrive */
@Composable
fun OneDriveEmblem(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Back deep blue cloud lobe
        drawCircle(
            color = Color(0xFF0364B8),
            radius = h * 0.28f,
            center = Offset(w * 0.35f, h * 0.56f),
        )
        // Upper mid blue cloud lobe
        drawCircle(
            color = Color(0xFF0078D4),
            radius = h * 0.31f,
            center = Offset(w * 0.56f, h * 0.44f),
        )
        // Right bright cyan-blue cloud lobe
        drawCircle(
            color = Color(0xFF28A8EA),
            radius = h * 0.24f,
            center = Offset(w * 0.74f, h * 0.62f),
        )
        // Base rounded bar
        drawRoundRect(
            color = Color(0xFF1490DF),
            topLeft = Offset(w * 0.14f, h * 0.58f),
            size = Size(w * 0.74f, h * 0.28f),
            cornerRadius = CornerRadius(h * 0.14f, h * 0.14f),
        )
    }
}
