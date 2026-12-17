package com.example.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ImageCompressionHelper {

    private const val MAX_DIMENSION_PX = 720
    const val BANNER_MAX_DIMENSION_PX = 1080
    const val DEFAULT_MAX_BASE64_LENGTH = 220_000
    const val PROFILE_MAX_BASE64_LENGTH = 160_000
    const val BANNER_MAX_BASE64_LENGTH = 280_000

    fun createCameraCaptureUri(context: Context, prefix: String = "capture"): Uri {
        val cameraDir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File.createTempFile("${prefix}_", ".jpg", cameraDir)
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    suspend fun compressUriToBase64(
        context: Context,
        uri: Uri,
        maxBase64Length: Int = DEFAULT_MAX_BASE64_LENGTH,
        maxDimensionPx: Int = MAX_DIMENSION_PX
    ): String? = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }

        val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimensionPx)
        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: return@withContext null

        val rotated = rotateAccordingToExif(context, uri, decoded)
        if (rotated != decoded) {
            decoded.recycle()
        }

        var working = scaleBitmapIfNeeded(rotated, maxDimensionPx)
        if (working != rotated) {
            rotated.recycle()
        }

        var quality = 78
        var encoded: String
        do {
            val out = ByteArrayOutputStream()
            working.compress(Bitmap.CompressFormat.JPEG, quality, out)
            encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            quality -= 10
        } while (encoded.length > maxBase64Length && quality >= 28)

        while (encoded.length > maxBase64Length && working.width > 360 && working.height > 200) {
            val smallerW = (working.width * 0.78f).toInt().coerceAtLeast(320)
            val smallerH = (working.height * 0.78f).toInt().coerceAtLeast(180)
            val downscaled = Bitmap.createScaledBitmap(working, smallerW, smallerH, true)
            working.recycle()
            working = downscaled
            val out = ByteArrayOutputStream()
            working.compress(Bitmap.CompressFormat.JPEG, 46, out)
            encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        }

        working.recycle()
        encoded
    }

    fun decodeBase64ToBitmap(base64: String): Bitmap? {
        return runCatching {
            val clean = if (base64.contains(",")) base64.substringAfter(",") else base64
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    suspend fun writeBase64PhotosToCacheUris(
        context: Context,
        base64List: List<String>,
        prefix: String = "resubmit"
    ): List<Pair<Uri, Long>> = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "resubmit_photos").apply { mkdirs() }
        base64List.mapIndexedNotNull { index, rawBase64 ->
            runCatching {
                val clean = if (rawBase64.contains(",")) rawBase64.substringAfter(",") else rawBase64
                if (clean.isBlank()) return@runCatching null
                val bytes = Base64.decode(clean, Base64.DEFAULT)
                if (bytes.isEmpty()) return@runCatching null
                val file = File(dir, "${prefix}_${index}_${System.currentTimeMillis()}.jpg")
                file.writeBytes(bytes)
                Uri.fromFile(file) to bytes.size.toLong()
            }.getOrNull()
        }
    }

    fun createWhatsappShareImageUri(
        context: Context,
        rawBase64: String,
        prefix: String = "whatsapp_pub"
    ): Uri? {
        val clean = if (rawBase64.contains(",")) rawBase64.substringAfter(",") else rawBase64
        if (clean.isBlank()) return null
        return runCatching {
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            if (bytes.isEmpty()) return@runCatching null
            val shareDir = File(context.cacheDir, "whatsapp_shares").apply { mkdirs() }
            val cutoffMs = System.currentTimeMillis() - 10 * 60 * 1000L
            shareDir.listFiles()?.forEach { oldFile ->
                if (oldFile.isFile && oldFile.lastModified() < cutoffMs) {
                    runCatching { oldFile.delete() }
                }
            }
            val outFile = File(shareDir, "${prefix}_${System.currentTimeMillis()}.jpg")
            val isJpeg = bytes.size >= 2 &&
                bytes[0] == 0xFF.toByte() &&
                bytes[1] == 0xD8.toByte()
            if (isJpeg) {
                outFile.writeBytes(bytes)
            } else {
                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    ?: return@runCatching null
                try {
                    outFile.outputStream().use { stream ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, stream)
                    }
                } finally {
                    bitmap.recycle()
                }
            }
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
        }.getOrNull()
    }

    fun saveWhatsappShareImageToGallery(
        context: Context,
        imageUri: Uri,
        title: String = "publication"
    ): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return runCatching {
            val resolver = context.contentResolver
            val sanitizedTitle = title
                .replace(Regex("[^A-Za-z0-9_-]+"), "_")
                .trim('_')
                .take(28)
                .ifBlank { "publication" }
            val displayName = "RELATION_MG_${sanitizedTitle}_${System.currentTimeMillis()}.jpg"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/RELATION MG")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            val savedUri = resolver.insert(collection, values) ?: return@runCatching null
            try {
                resolver.openInputStream(imageUri)?.use { input ->
                    resolver.openOutputStream(savedUri)?.use { output ->
                        input.copyTo(output)
                    }
                }
                val doneValues = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                resolver.update(savedUri, doneValues, null, null)
                savedUri
            } catch (t: Throwable) {
                runCatching { resolver.delete(savedUri, null, null) }
                throw t
            }
        }.getOrNull()
    }

    private fun rotateAccordingToExif(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
        val orientation = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            else -> return bitmap
        }
        return runCatching {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }.getOrDefault(bitmap)
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        if (width > maxDim || height > maxDim) {
            val halfWidth = width / 2
            val halfHeight = height / 2
            while ((halfWidth / inSampleSize) >= maxDim && (halfHeight / inSampleSize) >= maxDim) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun scaleBitmapIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDim && height <= maxDim) return bitmap
        val ratio = minOf(maxDim.toFloat() / width, maxDim.toFloat() / height)
        val newW = (width * ratio).toInt().coerceAtLeast(1)
        val newH = (height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}
