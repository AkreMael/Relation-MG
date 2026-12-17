package com.example.data

import android.content.ActivityNotFoundException
import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Base64
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface CvReadResult {
    data class Success(
        val fileName: String,
        val mimeType: String,
        val base64Data: String,
        val sizeBytes: Long
    ) : CvReadResult

    data object InvalidFormat : CvReadResult
    data object TooLarge : CvReadResult
    data object ReadError : CvReadResult
}

object CvStorageHelper {

    const val MAX_RAW_PDF_BYTES = 560_000
    const val MAX_IMAGE_CV_BASE64_LENGTH = 360_000
    const val MAX_PDF_CV_BASE64_LENGTH = 760_000

    suspend fun readCvAttachmentFromUri(
        context: Context,
        uri: Uri
    ): CvReadResult = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val (displayName, reportedSize) = queryDisplayMeta(resolver, uri)
        val mime = resolveMimeType(resolver, uri, displayName)
            ?: return@withContext CvReadResult.InvalidFormat

        when {
            mime == "application/pdf" -> {
                if (reportedSize > MAX_RAW_PDF_BYTES) {
                    return@withContext CvReadResult.TooLarge
                }
                val bytes = readStreamUpTo(resolver, uri, MAX_RAW_PDF_BYTES + 1)
                    ?: return@withContext CvReadResult.ReadError
                if (bytes.isEmpty()) return@withContext CvReadResult.ReadError
                if (bytes.size > MAX_RAW_PDF_BYTES) return@withContext CvReadResult.TooLarge
                val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
                if (encoded.length > MAX_PDF_CV_BASE64_LENGTH) {
                    return@withContext CvReadResult.TooLarge
                }
                val safeName = ensureExtension(
                    sanitizeFileName(displayName.ifBlank { "CV_RelationMG.pdf" }),
                    ".pdf"
                )
                CvReadResult.Success(
                    fileName = safeName,
                    mimeType = "application/pdf",
                    base64Data = encoded,
                    sizeBytes = bytes.size.toLong()
                )
            }
            mime.startsWith("image/") -> {
                val compressed = ImageCompressionHelper.compressUriToBase64(
                    context = context.applicationContext,
                    uri = uri,
                    maxBase64Length = MAX_IMAGE_CV_BASE64_LENGTH
                ) ?: return@withContext CvReadResult.ReadError
                val decodedSize = runCatching {
                    Base64.decode(compressed, Base64.NO_WRAP).size.toLong()
                }.getOrDefault((compressed.length * 3L) / 4L)
                val baseNoExt = displayName.substringBeforeLast('.', displayName)
                    .ifBlank { "CV_RelationMG" }
                val safeName = ensureExtension(sanitizeFileName(baseNoExt), ".jpg")
                CvReadResult.Success(
                    fileName = safeName,
                    mimeType = "image/jpeg",
                    base64Data = compressed,
                    sizeBytes = decodedSize
                )
            }
            else -> CvReadResult.InvalidFormat
        }
    }

    suspend fun saveAndOpenCvFile(
        context: Context,
        fileName: String,
        mimeType: String,
        base64Data: String,
        onSavedAndOpened: (String) -> Unit,
        onSavedNoViewer: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val prepared = withContext(Dispatchers.IO) {
            runCatching {
                val clean = if (base64Data.contains(",")) base64Data.substringAfter(",") else base64Data
                val bytes = Base64.decode(clean, Base64.DEFAULT)
                if (bytes.isEmpty()) error("Fichier CV vide")

                val resolvedMime = when {
                    mimeType.equals("application/pdf", ignoreCase = true) -> "application/pdf"
                    mimeType.startsWith("image/", ignoreCase = true) -> mimeType.lowercase()
                    fileName.endsWith(".pdf", ignoreCase = true) -> "application/pdf"
                    else -> "image/jpeg"
                }
                val ext = when (resolvedMime) {
                    "application/pdf" -> ".pdf"
                    "image/png" -> ".png"
                    "image/webp" -> ".webp"
                    else -> ".jpg"
                }
                val safeName = ensureExtension(
                    sanitizeFileName(fileName.ifBlank { "CV_RelationMG$ext" }),
                    ext
                )

                val cacheDir = File(context.cacheDir, "cv_downloads").apply { mkdirs() }
                val cacheFile = File(cacheDir, safeName)
                cacheFile.writeBytes(bytes)

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    runCatching {
                        val values = ContentValues().apply {
                            put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                            put(MediaStore.Downloads.MIME_TYPE, resolvedMime)
                            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/RelationMG")
                            put(MediaStore.Downloads.IS_PENDING, 1)
                        }
                        val resolver = context.contentResolver
                        val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        if (itemUri != null) {
                            resolver.openOutputStream(itemUri)?.use { out ->
                                out.write(bytes)
                            }
                            values.clear()
                            values.put(MediaStore.Downloads.IS_PENDING, 0)
                            resolver.update(itemUri, values, null, null)
                        }
                    }
                }

                val shareUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    cacheFile
                )
                Triple(safeName, resolvedMime, shareUri)
            }
        }

        prepared.fold(
            onSuccess = { (safeName, resolvedMime, shareUri) ->
                val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(shareUri, resolvedMime)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                try {
                    context.startActivity(viewIntent)
                    onSavedAndOpened(safeName)
                } catch (_: ActivityNotFoundException) {
                    onSavedNoViewer(safeName)
                } catch (_: Exception) {
                    onSavedNoViewer(safeName)
                }
            },
            onFailure = { err ->
                onError(err.localizedMessage ?: "Impossible de télécharger ce CV.")
            }
        )
    }

    private fun resolveMimeType(
        resolver: ContentResolver,
        uri: Uri,
        displayName: String
    ): String? {
        val direct = resolver.getType(uri)?.trim()?.lowercase()
        if (!direct.isNullOrBlank() && (direct == "application/pdf" || direct.startsWith("image/"))) {
            return direct
        }
        val lowerName = displayName.ifBlank { uri.lastPathSegment.orEmpty() }.lowercase()
        return when {
            lowerName.endsWith(".pdf") -> "application/pdf"
            lowerName.endsWith(".png") -> "image/png"
            lowerName.endsWith(".webp") -> "image/webp"
            lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg") -> "image/jpeg"
            else -> null
        }
    }

    private fun queryDisplayMeta(resolver: ContentResolver, uri: Uri): Pair<String, Long> {
        var name = uri.lastPathSegment?.substringAfterLast('/') ?: "CV"
        var size = -1L
        runCatching {
            resolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                        name = cursor.getString(nameIdx)
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        size = cursor.getLong(sizeIdx)
                    }
                }
            }
        }
        return name to size
    }

    private fun readStreamUpTo(
        resolver: ContentResolver,
        uri: Uri,
        maxBytes: Int
    ): ByteArray? {
        return runCatching {
            resolver.openInputStream(uri)?.use { input ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    total += read
                    out.write(buffer, 0, read)
                    if (total >= maxBytes) break
                }
                out.toByteArray()
            }
        }.getOrNull()
    }

    private fun sanitizeFileName(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9._\\- ]"), "_")
        return cleaned.ifBlank { "CV_RelationMG" }.take(140)
    }

    private fun ensureExtension(name: String, extension: String): String {
        return if (name.endsWith(extension, ignoreCase = true)) name
        else {
            val stem = name.substringBeforeLast('.').ifBlank { "CV_RelationMG" }
            val maxStemLen = (140 - extension.length).coerceAtLeast(1)
            "${stem.take(maxStemLen)}$extension"
        }
    }
}
