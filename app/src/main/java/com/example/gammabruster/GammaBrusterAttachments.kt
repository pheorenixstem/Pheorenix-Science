package com.example.gammabruster

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.text.Html
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.zip.InflaterInputStream
import java.util.zip.ZipInputStream

const val GOOGLE_DRIVE_PACKAGE = "com.google.android.apps.docs"
const val ONEDRIVE_PACKAGE = "com.microsoft.skydrive"

private const val MAX_FILE_READ_BYTES = 512 * 1024 // 512 KB cap per file
private const val MAX_EXTRACTED_CHARS = 12_000
private const val MAX_WEB_READ_BYTES = 256 * 1024

/**
 * Source from which a Gamma Bruster attachment was imported.
 * All document & media sources use zero-permission Android system pickers (SAF / Photo Picker).
 */
enum class AttachmentSource(val label: String, val shortLabel: String) {
    DEVICE_FILE("Upload Files", "Device"),
    GOOGLE_DRIVE("Google Drive", "Drive"),
    ONEDRIVE("Microsoft OneDrive", "OneDrive"),
    PHOTO_LIBRARY("Photo Library", "Photo"),
    WEB_LINK("Web URL", "Web"),
    PASTED_NOTE("Note / Data", "Note"),
}

@Immutable
data class GammaAttachment(
    val id: String = UUID.randomUUID().toString(),
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long = -1L,
    val source: AttachmentSource,
    val extractedText: String = "",
    val imageDimensions: String? = null,
    val isReadableText: Boolean = false,
    val isPinned: Boolean = false,
    val note: String = "",
    val uriString: String? = null,
) {
    fun toPromptBlock(): String = buildString {
        append("--- Attachment: $displayName [Source: ${source.label}")
        if (sizeBytes > 0) append(", Size: ${formatFileSize(sizeBytes)}")
        append(", Type: $mimeType] ---\n")
        if (imageDimensions != null) {
            append("Image resolution: $imageDimensions\n")
        }
        if (extractedText.isNotBlank()) {
            append(extractedText.take(MAX_EXTRACTED_CHARS))
        } else if (note.isNotBlank()) {
            append(note)
        } else {
            append("(Binary or visual file attached; no plain text could be extracted offline.)")
        }
        append("\n--- End Attachment ---")
    }
}

data class CloudPickerRequest(
    val provider: AttachmentSource,
    val preferTargetedPackage: Boolean = true,
)

/**
 * Zero-permission Storage Access Framework contract with optional initial URI & package hint
 * for Google Drive and Microsoft OneDrive. Supports multi-file selection.
 */
class CloudDocumentPickerContract : ActivityResultContract<CloudPickerRequest, List<Uri>>() {

    override fun createIntent(context: Context, input: CloudPickerRequest): Intent {
        val baseIntent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            putExtra(
                Intent.EXTRA_MIME_TYPES,
                arrayOf(
                    "text/*",
                    "application/pdf",
                    "application/json",
                    "application/xml",
                    "application/csv",
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                    "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    "application/vnd.oasis.opendocument.text",
                    "image/*",
                ),
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        if (input.preferTargetedPackage) {
            when (input.provider) {
                AttachmentSource.GOOGLE_DRIVE -> {
                    if (isPackageInstalled(context, GOOGLE_DRIVE_PACKAGE)) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            baseIntent.putExtra(
                                DocumentsContract.EXTRA_INITIAL_URI,
                                Uri.parse("content://com.google.android.apps.docs.storage/document/"),
                            )
                        }
                        val getContent = Intent(Intent.ACTION_GET_CONTENT).apply {
                            addCategory(Intent.CATEGORY_OPENABLE)
                            type = "*/*"
                            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                            setPackage(GOOGLE_DRIVE_PACKAGE)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        if (getContent.resolveActivity(context.packageManager) != null) {
                            return getContent
                        }
                    }
                }

                AttachmentSource.ONEDRIVE -> {
                    if (isPackageInstalled(context, ONEDRIVE_PACKAGE)) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            baseIntent.putExtra(
                                DocumentsContract.EXTRA_INITIAL_URI,
                                Uri.parse("content://com.microsoft.skydrive.content.StorageAccessProvider/root"),
                            )
                        }
                        val getContent = Intent(Intent.ACTION_GET_CONTENT).apply {
                            addCategory(Intent.CATEGORY_OPENABLE)
                            type = "*/*"
                            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                            setPackage(ONEDRIVE_PACKAGE)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        if (getContent.resolveActivity(context.packageManager) != null) {
                            return getContent
                        }
                    }
                }

                else -> Unit
            }
        }

        return baseIntent
    }

    override fun parseResult(resultCode: Int, intent: Intent?): List<Uri> {
        if (resultCode != Activity.RESULT_OK || intent == null) return emptyList()
        val uris = mutableListOf<Uri>()
        intent.clipData?.let { clip ->
            for (i in 0 until clip.itemCount) {
                clip.getItemAt(i)?.uri?.let { uris.add(it) }
            }
        }
        if (uris.isEmpty()) {
            intent.data?.let { uris.add(it) }
        }
        return uris
    }
}

fun isPackageInstalled(context: Context, packageName: String): Boolean = try {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.packageManager.getPackageInfo(
            packageName,
            PackageManager.PackageInfoFlags.of(0L),
        )
    } else {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(packageName, 0)
    }
    true
} catch (_: Exception) {
    false
}

fun formatFileSize(bytes: Long): String {
    if (bytes < 0L) return "Unknown size"
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
    }
}

suspend fun readAttachmentFromUri(
    context: Context,
    uri: Uri,
    requestedSource: AttachmentSource,
): GammaAttachment = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver
    var displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "document"
    var sizeBytes = -1L

    runCatching {
        resolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                    displayName = cursor.getString(nameIdx)
                }
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                    sizeBytes = cursor.getLong(sizeIdx)
                }
            }
        }
    }

    val mimeType = resolver.getType(uri) ?: inferMimeTypeFromName(displayName)
    val authority = uri.authority.orEmpty().lowercase(Locale.US)
    val resolvedSource = when {
        authority.contains("docs.storage") || authority.contains("google.android.apps.docs") ->
            AttachmentSource.GOOGLE_DRIVE
        authority.contains("skydrive") || authority.contains("onedrive") ->
            AttachmentSource.ONEDRIVE
        else -> requestedSource
    }

    val lowerName = displayName.lowercase(Locale.US)
    var extractedText = ""
    var imageDimensions: String? = null
    var note = ""
    var isReadable = false

    when {
        mimeType.startsWith("image/") -> {
            runCatching {
                resolver.openInputStream(uri)?.use { stream ->
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeStream(stream, null, opts)
                    if (opts.outWidth > 0 && opts.outHeight > 0) {
                        imageDimensions = "${opts.outWidth} × ${opts.outHeight} px"
                    }
                }
            }
            note = "Image attached (${imageDimensions ?: "unknown dimensions"}). DeepSeek text models do not see raw pixels; describe the diagram or equation if you need step-by-step analysis."
        }

        lowerName.endsWith(".docx") ||
            mimeType == "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> {
            extractedText = runCatching {
                resolver.openInputStream(uri)?.use { extractOfficeXmlText(it, "word/document.xml") }.orEmpty()
            }.getOrDefault("")
            isReadable = extractedText.isNotBlank()
            if (!isReadable) note = "DOCX attached, but no readable text was extracted."
        }

        lowerName.endsWith(".pptx") ||
            mimeType == "application/vnd.openxmlformats-officedocument.presentationml.presentation" -> {
            extractedText = runCatching {
                resolver.openInputStream(uri)?.use { extractOfficeXmlText(it, "ppt/slides/slide") }.orEmpty()
            }.getOrDefault("")
            isReadable = extractedText.isNotBlank()
            if (!isReadable) note = "PPTX attached, but no readable slide text was extracted."
        }

        lowerName.endsWith(".xlsx") ||
            mimeType == "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" -> {
            extractedText = runCatching {
                resolver.openInputStream(uri)?.use { extractOfficeXmlText(it, "xl/sharedStrings.xml") }.orEmpty()
            }.getOrDefault("")
            isReadable = extractedText.isNotBlank()
            if (!isReadable) note = "XLSX attached, but no readable cell strings were extracted."
        }

        lowerName.endsWith(".odt") || mimeType == "application/vnd.oasis.opendocument.text" -> {
            extractedText = runCatching {
                resolver.openInputStream(uri)?.use { extractOfficeXmlText(it, "content.xml") }.orEmpty()
            }.getOrDefault("")
            isReadable = extractedText.isNotBlank()
        }

        lowerName.endsWith(".pdf") || mimeType == "application/pdf" -> {
            extractedText = runCatching {
                resolver.openInputStream(uri)?.use { stream ->
                    extractPdfText(readCappedBytes(stream, MAX_FILE_READ_BYTES))
                }.orEmpty()
            }.getOrDefault("")
            isReadable = extractedText.isNotBlank()
            if (!isReadable) {
                note = "PDF attached (compressed, encrypted, or scanned image). No plain text could be extracted locally — try exporting text or pasting key excerpts."
            }
        }

        isLikelyTextFile(mimeType, lowerName) -> {
            extractedText = runCatching {
                resolver.openInputStream(uri)?.use { stream ->
                    String(readCappedBytes(stream, MAX_FILE_READ_BYTES), StandardCharsets.UTF_8)
                        .trim()
                        .take(MAX_EXTRACTED_CHARS)
                }.orEmpty()
            }.getOrDefault("")
            isReadable = extractedText.isNotBlank()
        }

        else -> {
            note = "File attached ($mimeType). DeepSeek text models receive this file's metadata."
        }
    }

    GammaAttachment(
        displayName = displayName,
        mimeType = mimeType,
        sizeBytes = sizeBytes,
        source = resolvedSource,
        extractedText = extractedText,
        imageDimensions = imageDimensions,
        isReadableText = isReadable,
        note = note,
        uriString = uri.toString(),
    )
}

private val webHttpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
}

/**
 * Fetches an HTTPS web page and strips markup to attach readable content into Gamma Bruster.
 * Strictly allows only HTTPS URLs.
 */
suspend fun fetchWebAttachment(rawUrl: String): GammaAttachment = withContext(Dispatchers.IO) {
    val trimmed = rawUrl.trim()
    val normalized = if (trimmed.startsWith("https://", ignoreCase = true)) {
        trimmed
    } else if (trimmed.startsWith("http://", ignoreCase = true)) {
        throw IOException("Only secure HTTPS links are supported.")
    } else {
        "https://$trimmed"
    }

    val uri = Uri.parse(normalized)
    val host = uri.host?.takeIf { it.isNotBlank() }
        ?: throw IOException("Enter a valid HTTPS URL.")
    if (uri.scheme?.lowercase(Locale.US) != "https") {
        throw IOException("Only HTTPS URLs are allowed.")
    }

    val request = Request.Builder()
        .url(normalized)
        .header("User-Agent", "GammaBruster-Android/1.0")
        .build()

    webHttpClient.newCall(request).execute().use { response ->
        if (!response.isSuccessful) {
            throw IOException("Could not load URL (HTTP ${response.code}).")
        }
        val body = response.body ?: throw IOException("Empty response from server.")
        val contentType = response.header("Content-Type").orEmpty().lowercase(Locale.US)
        val rawBytes = readCappedBytes(body.byteStream(), MAX_WEB_READ_BYTES)
        val rawText = String(rawBytes, StandardCharsets.UTF_8)

        val cleaned = if (contentType.contains("html") || rawText.contains("<html", ignoreCase = true)) {
            stripHtmlToPlainText(rawText)
        } else {
            rawText.trim()
        }.take(MAX_EXTRACTED_CHARS)

        if (cleaned.isBlank()) {
            throw IOException("No readable text found on that page.")
        }

        val pageTitle = extractHtmlTitle(rawText)?.takeIf { it.isNotBlank() } ?: host

        GammaAttachment(
            displayName = pageTitle.take(64),
            mimeType = if (contentType.contains("json")) "application/json" else "text/plain",
            sizeBytes = rawBytes.size.toLong(),
            source = AttachmentSource.WEB_LINK,
            extractedText = cleaned,
            isReadableText = true,
            uriString = normalized,
        )
    }
}

private fun extractHtmlTitle(html: String): String? {
    val match = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        .find(html) ?: return null
    return decodeHtmlEntities(match.groupValues[1].trim()).replace(Regex("\\s+"), " ")
}

private fun stripHtmlToPlainText(html: String): String {
    val noScripts = html
        .replace(Regex("<script[^>]*>.*?</script>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
        .replace(Regex("<style[^>]*>.*?</style>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
        .replace(Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL), " ")
        .replace(Regex("<(br|p|div|li|h[1-6]|tr)[^>]*>", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("<[^>]+>"), " ")
    return decodeHtmlEntities(noScripts)
        .replace(Regex("[ \\t\\x0B\\f\\r]+"), " ")
        .replace(Regex("\\n{3,}"), "\n\n")
        .trim()
}

private fun decodeHtmlEntities(text: String): String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        Html.fromHtml(text, Html.FROM_HTML_MODE_LEGACY).toString()
    } else {
        @Suppress("DEPRECATION")
        Html.fromHtml(text).toString()
    }

private fun readCappedBytes(stream: InputStream, maxBytes: Int): ByteArray {
    val buffer = ByteArray(8192)
    val out = ByteArrayOutputStream()
    var total = 0
    while (total < maxBytes) {
        val read = stream.read(buffer, 0, minOf(buffer.size, maxBytes - total))
        if (read <= 0) break
        out.write(buffer, 0, read)
        total += read
    }
    return out.toByteArray()
}

private fun extractOfficeXmlText(inputStream: InputStream, entryPrefix: String): String {
    val result = StringBuilder()
    ZipInputStream(inputStream).use { zip ->
        var entry = zip.nextEntry
        while (entry != null && result.length < MAX_EXTRACTED_CHARS) {
            if (!entry.isDirectory && entry.name.startsWith(entryPrefix) && entry.name.endsWith(".xml")) {
                val bytes = readCappedBytes(zip, MAX_FILE_READ_BYTES)
                val xml = String(bytes, StandardCharsets.UTF_8)
                val text = xml
                    .replace(Regex("</w:p>|</a:p>|</text:p>|</si>"), "\n")
                    .replace(Regex("<[^>]+>"), " ")
                val cleaned = decodeHtmlEntities(text)
                    .replace(Regex("[ \\t]+"), " ")
                    .replace(Regex("\\n{3,}"), "\n\n")
                    .trim()
                if (cleaned.isNotBlank()) {
                    if (result.isNotEmpty()) result.append("\n\n")
                    result.append(cleaned)
                }
            }
            zip.closeEntry()
            entry = zip.nextEntry
        }
    }
    return result.toString().take(MAX_EXTRACTED_CHARS).trim()
}

/**
 * Best-effort offline PDF text extractor covering uncompressed & FlateDecode text streams.
 */
private fun extractPdfText(pdfBytes: ByteArray): String {
    val raw = String(pdfBytes, StandardCharsets.ISO_8859_1)
    val collected = StringBuilder()

    // Try extracting literal strings from direct BT..ET blocks first
    appendPdfTextOperators(raw, collected)

    // Also attempt FlateDecode stream decompression when needed
    if (collected.length < 200) {
        var searchFrom = 0
        while (searchFrom < pdfBytes.size && collected.length < MAX_EXTRACTED_CHARS) {
            val streamIdx = indexOfAscii(pdfBytes, "stream", searchFrom)
            if (streamIdx < 0) break
            var dataStart = streamIdx + 6
            if (dataStart < pdfBytes.size && pdfBytes[dataStart] == '\r'.code.toByte()) dataStart++
            if (dataStart < pdfBytes.size && pdfBytes[dataStart] == '\n'.code.toByte()) dataStart++
            val endIdx = indexOfAscii(pdfBytes, "endstream", dataStart)
            if (endIdx < 0) break

            val slice = pdfBytes.copyOfRange(dataStart, endIdx)
            val inflated = runCatching {
                InflaterInputStream(slice.inputStream()).use { inf ->
                    readCappedBytes(inf, 128 * 1024)
                }
            }.getOrNull()

            if (inflated != null) {
                appendPdfTextOperators(String(inflated, StandardCharsets.ISO_8859_1), collected)
            }
            searchFrom = endIdx + 9
        }
    }

    return collected.toString()
        .replace(Regex("[ \\t]+"), " ")
        .replace(Regex("\\n{3,}"), "\n\n")
        .trim()
        .take(MAX_EXTRACTED_CHARS)
}

private fun appendPdfTextOperators(chunk: String, out: StringBuilder) {
    val btRegex = Regex("BT(.*?)ET", RegexOption.DOT_MATCHES_ALL)
    val parenRegex = Regex("\\(([^()\\\\]*(?:\\\\.[^()\\\\]*)*)\\)")
    for (block in btRegex.findAll(chunk)) {
        val text = block.groupValues[1]
        for (m in parenRegex.findAll(text)) {
            val token = m.groupValues[1]
                .replace("\\(", "(")
                .replace("\\)", ")")
                .replace("\\n", "\n")
                .replace("\\r", " ")
                .replace("\\t", " ")
                .replace("\\\\", "\\")
            if (token.any { it.isLetterOrDigit() }) {
                out.append(token).append(' ')
            }
        }
        out.append('\n')
        if (out.length >= MAX_EXTRACTED_CHARS) return
    }
}

private fun indexOfAscii(haystack: ByteArray, needle: String, startIndex: Int): Int {
    val needleBytes = needle.toByteArray(StandardCharsets.ISO_8859_1)
    val limit = haystack.size - needleBytes.size
    var i = startIndex
    while (i <= limit) {
        var matched = true
        for (j in needleBytes.indices) {
            if (haystack[i + j] != needleBytes[j]) {
                matched = false
                break
            }
        }
        if (matched) return i
        i++
    }
    return -1
}

private fun isLikelyTextFile(mimeType: String, lowerName: String): Boolean {
    if (mimeType.startsWith("text/")) return true
    if (mimeType in setOf("application/json", "application/xml", "application/csv", "application/javascript", "application/x-tex")) {
        return true
    }
    val textExtensions = listOf(
        ".txt", ".md", ".markdown", ".csv", ".tsv", ".json", ".xml", ".yaml", ".yml",
        ".tex", ".bib", ".py", ".kt", ".kts", ".java", ".js", ".ts", ".c", ".cpp", ".h",
        ".hpp", ".cs", ".go", ".rs", ".r", ".m", ".sh", ".sql", ".html", ".htm", ".css",
        ".log", ".ini", ".cfg", ".toml", ".properties", ".gradle", ".svg",
    )
    return textExtensions.any { lowerName.endsWith(it) }
}

private fun inferMimeTypeFromName(name: String): String {
    val lower = name.lowercase(Locale.US)
    return when {
        lower.endsWith(".pdf") -> "application/pdf"
        lower.endsWith(".docx") -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        lower.endsWith(".pptx") -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
        lower.endsWith(".xlsx") -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        lower.endsWith(".csv") -> "text/csv"
        lower.endsWith(".json") -> "application/json"
        lower.endsWith(".md") -> "text/markdown"
        lower.endsWith(".tex") -> "application/x-tex"
        lower.endsWith(".png") -> "image/png"
        lower.endsWith(".jpg") || lower.endsWith(".jpeg") -> "image/jpeg"
        lower.endsWith(".webp") -> "image/webp"
        else -> "text/plain"
    }
}
