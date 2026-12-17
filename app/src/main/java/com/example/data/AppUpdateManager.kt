package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import com.example.BuildConfig
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale
import java.util.zip.ZipFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

object AppUpdateManager {

    private const val CONNECT_TIMEOUT_MS = 20_000
    private const val READ_TIMEOUT_MS = 60_000
    private const val MAX_REDIRECTS = 5
    private const val BUFFER_SIZE = 32 * 1024
    const val MAX_SELECTABLE_APK_BYTES = 250L * 1024L * 1024L
    const val RESUMABLE_CHUNK_BYTES = 2 * 1024 * 1024 // 2 MiB (multiple of GCS 256 KiB)

    fun getInstalledVersionInfo(context: Context): Pair<Long, String> {
        return runCatching {
            val pkgInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            val code = PackageInfoCompat.getLongVersionCode(pkgInfo)
            val name = pkgInfo.versionName?.takeIf { it.isNotBlank() } ?: BuildConfig.VERSION_NAME
            code to name
        }.getOrElse {
            BuildConfig.VERSION_CODE.toLong() to BuildConfig.VERSION_NAME
        }
    }

    fun isNewerVersion(
        installedVersionCode: Long,
        remoteVersionCode: Long,
        apkDownloadUrl: String
    ): Boolean {
        val cleanUrl = apkDownloadUrl.trim()
        return remoteVersionCode > installedVersionCode &&
            cleanUrl.startsWith("https://", ignoreCase = true)
    }

    fun buildCloudFunctionApkDownloadUrl(projectId: String, releaseId: String): String {
        val cleanProject = projectId.trim()
        val cleanRelease = releaseId.trim()
        if (cleanProject.isBlank() || cleanRelease.isBlank()) return ""
        return "https://europe-west1-$cleanProject.cloudfunctions.net/downloadRelationMgApk?release=$cleanRelease"
    }

    fun formatApkFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 Ko"
        val kb = bytes / 1024.0
        return if (kb < 1024.0) {
            String.format(Locale.FRANCE, "%.0f Ko", kb)
        } else {
            val mb = kb / 1024.0
            String.format(Locale.FRANCE, "%.1f Mo", mb)
        }
    }

    fun getUpdateApkFile(context: Context): File {
        val updatesDir = File(context.cacheDir, "updates")
        if (!updatesDir.exists()) {
            updatesDir.mkdirs()
        }
        return File(updatesDir, "relation_mg_update.apk")
    }

    fun getStagedAdminApkFile(context: Context): File {
        val updatesDir = File(context.cacheDir, "updates")
        if (!updatesDir.exists()) {
            updatesDir.mkdirs()
        }
        return File(updatesDir, "staged_admin_upload.apk")
    }

    fun clearCachedUpdateApk(context: Context) {
        runCatching {
            val f = getUpdateApkFile(context)
            if (f.exists()) f.delete()
        }
    }

    fun computeFileSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(BUFFER_SIZE)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                digest.update(buf, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        if (uri.scheme.equals("file", ignoreCase = true)) {
            return File(uri.path.orEmpty()).name
        }
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)?.trim().orEmpty()
                        if (name.isNotBlank()) return name
                    }
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.trim().orEmpty()
    }

    suspend fun inspectSelectableApk(
        context: Context,
        uri: Uri
    ): Result<StagedAdminApk> = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val rawName = resolveDisplayName(appContext, uri)
        val cleanName = rawName.ifBlank { "application.apk" }
        val lowerName = cleanName.lowercase(Locale.ROOT)
        if (!lowerName.endsWith(".apk")) {
            return@withContext Result.failure(
                IllegalArgumentException("Veuillez sélectionner uniquement un fichier APK simple et installable (.apk).")
            )
        }

        val stagedFile = getStagedAdminApkFile(appContext)
        if (stagedFile.exists()) {
            stagedFile.delete()
        }

        return@withContext try {
            val digest = MessageDigest.getInstance("SHA-256")
            var totalCopied = 0L
            val openedStream = appContext.contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(
                    IOException("Impossible de lire le fichier APK sélectionné.")
                )
            openedStream.use { input ->
                FileOutputStream(stagedFile).use { output ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    while (true) {
                        coroutineContext.ensureActive()
                        val read = input.read(buffer)
                        if (read <= 0) break
                        totalCopied += read
                        if (totalCopied > MAX_SELECTABLE_APK_BYTES) {
                            throw IOException("L'APK dépasse la taille maximale autorisée (${MAX_SELECTABLE_APK_BYTES / (1024 * 1024)} Mo).")
                        }
                        digest.update(buffer, 0, read)
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            }

            if (totalCopied < 1024L || !isValidApkZipFile(stagedFile)) {
                stagedFile.delete()
                return@withContext Result.failure(
                    IllegalArgumentException("Le fichier sélectionné n'est pas un APK Android valide (.apk).")
                )
            }

            val structureError = validateSimpleInstallableApkZip(stagedFile)
            if (structureError != null) {
                stagedFile.delete()
                return@withContext Result.failure(IllegalArgumentException(structureError))
            }

            val pkgInfo = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    appContext.packageManager.getPackageArchiveInfo(
                        stagedFile.absolutePath,
                        PackageManager.PackageInfoFlags.of(PackageManager.GET_ACTIVITIES.toLong())
                    )
                } else {
                    @Suppress("DEPRECATION")
                    appContext.packageManager.getPackageArchiveInfo(
                        stagedFile.absolutePath,
                        PackageManager.GET_ACTIVITIES
                    )
                }
            }.getOrNull()

            if (pkgInfo == null || pkgInfo.packageName.isNullOrBlank() || pkgInfo.applicationInfo == null) {
                stagedFile.delete()
                return@withContext Result.failure(
                    IllegalArgumentException("Ce fichier .apk n'est pas installable ou est corrompu.")
                )
            }
            if (!pkgInfo.splitNames.isNullOrEmpty()) {
                stagedFile.delete()
                return@withContext Result.failure(
                    IllegalArgumentException("Les APK fractionnés (split APK) ne sont pas pris en charge. Choisissez un APK simple et installable (.apk).")
                )
            }

            val parsedVersionCode = PackageInfoCompat.getLongVersionCode(pkgInfo).coerceAtLeast(1L)
            val parsedVersionName = pkgInfo.versionName?.trim().takeIf { !it.isNullOrBlank() } ?: "1.0"
            val sha256 = digest.digest().joinToString("") { "%02x".format(it) }

            Result.success(
                StagedAdminApk(
                    fileName = cleanName.take(180),
                    packageName = pkgInfo.packageName.orEmpty(),
                    versionCode = parsedVersionCode,
                    versionName = parsedVersionName.take(40),
                    fileSizeBytes = totalCopied,
                    sha256 = sha256,
                    localTempPath = stagedFile.absolutePath
                )
            )
        } catch (e: CancellationException) {
            stagedFile.delete()
            throw e
        } catch (e: Exception) {
            stagedFile.delete()
            Result.failure(e)
        }
    }

    internal fun validateSimpleInstallableApkZip(file: File): String? {
        return runCatching {
            ZipFile(file).use { zip ->
                val entries = zip.entries()
                var hasManifest = false
                var hasDex = false
                var hasNestedApk = false
                var hasAabManifest = false
                while (entries.hasMoreElements()) {
                    val name = entries.nextElement().name
                    if (name == "AndroidManifest.xml") hasManifest = true
                    if (name.startsWith("classes") && name.endsWith(".dex")) hasDex = true
                    if (name.endsWith(".apk", ignoreCase = true)) hasNestedApk = true
                    if (name == "base/manifest/AndroidManifest.xml") hasAabManifest = true
                }
                when {
                    hasAabManifest -> "Les fichiers App Bundle (.aab) ne sont pas acceptés. Choisissez un APK simple (.apk)."
                    hasNestedApk -> "Les archives multi-APK (.apks/.xapk) ne sont pas acceptées. Choisissez un APK simple (.apk)."
                    !hasManifest || !hasDex -> "Ce fichier n'est pas un APK Android simple et installable."
                    else -> null
                }
            }
        }.getOrElse {
            "Impossible d'analyser ce fichier .apk."
        }
    }

    fun buildInstallApkUri(context: Context, apkFile: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
        } else {
            true
        }
    }

    fun createUnknownSourcesSettingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            )
        } else {
            Intent(
                Settings.ACTION_SECURITY_SETTINGS
            )
        }
    }

    fun createInstallApkIntent(context: Context, apkFile: File): Intent {
        val apkUri = buildInstallApkUri(context, apkFile)
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    suspend fun verifyHostedApkReachable(
        urlString: String,
        expectedSizeBytes: Long = 0L,
        allowCleartextForTests: Boolean = false
    ): Result<Long> = withContext(Dispatchers.IO) {
        val cleanUrl = urlString.trim()
        val isAllowedScheme = cleanUrl.startsWith("https://", ignoreCase = true) ||
            (allowCleartextForTests && cleanUrl.startsWith("http://127.0.0.1"))
        if (!isAllowedScheme) {
            return@withContext Result.failure(
                IllegalArgumentException("Le lien de téléchargement permanent doit utiliser HTTPS.")
            )
        }

        var connection: HttpURLConnection? = null
        val outcome: Result<Long> = try {
            var currentUrl = cleanUrl
            var redirectCount = 0
            var verifiedSize: Long? = null
            while (verifiedSize == null) {
                coroutineContext.ensureActive()
                val parsedUrl = URL(currentUrl)
                val conn = (parsedUrl.openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    requestMethod = "GET"
                    setRequestProperty("Range", "bytes=0-3")
                    setRequestProperty("User-Agent", "RelationMG-Android-Updater/1.0")
                    setRequestProperty("Accept", "application/vnd.android.package-archive, application/octet-stream, */*")
                }
                connection = conn
                conn.connect()

                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location")?.trim().orEmpty()
                    conn.disconnect()
                    if (location.isBlank() || redirectCount >= MAX_REDIRECTS) {
                        throw IOException("Redirection invalide lors de la vérification du fichier hébergé ($code).")
                    }
                    val resolved = URL(parsedUrl, location).toString()
                    val resolvedAllowed = resolved.startsWith("https://", ignoreCase = true) ||
                        (allowCleartextForTests && resolved.startsWith("http://127.0.0.1"))
                    if (!resolvedAllowed) {
                        throw IOException("Redirection non sécurisée refusée.")
                    }
                    currentUrl = resolved
                    redirectCount++
                    continue
                }

                if (code != HttpURLConnection.HTTP_PARTIAL && code != HttpURLConnection.HTTP_OK) {
                    throw IOException("L'APK hébergé n'est pas accessible en téléchargement public (HTTP $code).")
                }

                val header = ByteArray(4)
                var totalRead = 0
                conn.inputStream.use { input ->
                    while (totalRead < 4) {
                        val n = input.read(header, totalRead, 4 - totalRead)
                        if (n <= 0) break
                        totalRead += n
                    }
                }
                if (totalRead < 2 || header[0] != 0x50.toByte() || header[1] != 0x4B.toByte()) {
                    throw IOException("Le fichier hébergé ne correspond pas à une archive APK valide.")
                }

                val contentRange = conn.getHeaderField("Content-Range").orEmpty()
                val reportedFromRange = contentRange.substringAfter('/', "").toLongOrNull() ?: 0L
                val reportedTotal = when {
                    reportedFromRange > 0L -> reportedFromRange
                    code == HttpURLConnection.HTTP_OK && conn.contentLengthLong > 0L -> conn.contentLengthLong
                    else -> 0L
                }
                if (expectedSizeBytes > 0L && reportedTotal > 0L && reportedTotal != expectedSizeBytes) {
                    throw IOException("La taille de l'APK hébergé ($reportedTotal octets) ne correspond pas au fichier envoyé ($expectedSizeBytes octets).")
                }
                verifiedSize = reportedTotal.coerceAtLeast(expectedSizeBytes)
            }
            Result.success(verifiedSize)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            runCatching { connection?.disconnect() }
        }
        return@withContext outcome
    }

    suspend fun uploadFileToResumableSession(
        sessionUrl: String,
        sourceFile: File,
        contentType: String = "application/vnd.android.package-archive",
        chunkSizeBytes: Int = RESUMABLE_CHUNK_BYTES,
        allowCleartextForTests: Boolean = false,
        onProgress: (percent: Int, uploadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanUrl = sessionUrl.trim()
        val isAllowedScheme = cleanUrl.startsWith("https://", ignoreCase = true) ||
            (allowCleartextForTests && cleanUrl.startsWith("http://127.0.0.1"))
        if (!isAllowedScheme) {
            return@withContext Result.failure(IllegalArgumentException("L'URL de session reprenable doit utiliser HTTPS."))
        }
        if (!sourceFile.exists() || sourceFile.length() <= 0L) {
            return@withContext Result.failure(IOException("Fichier APK source introuvable."))
        }
        val totalBytes = sourceFile.length()
        val safeChunkSize = chunkSizeBytes.coerceAtLeast(256 * 1024)

        try {
            var offset = 0L
            var retries = 0
            onProgress(0, 0L, totalBytes)

            sourceFile.inputStream().use { _ -> }
            java.io.RandomAccessFile(sourceFile, "r").use { raf ->
                while (offset < totalBytes) {
                    coroutineContext.ensureActive()
                    val remaining = totalBytes - offset
                    val len = minOf(safeChunkSize.toLong(), remaining).toInt()
                    val chunk = ByteArray(len)
                    raf.seek(offset)
                    raf.readFully(chunk)

                    val end = offset + len - 1L
                    var conn: HttpURLConnection? = null
                    try {
                        val parsed = URL(cleanUrl)
                        conn = (parsed.openConnection() as HttpURLConnection).apply {
                            connectTimeout = CONNECT_TIMEOUT_MS
                            readTimeout = READ_TIMEOUT_MS
                            requestMethod = "PUT"
                            doOutput = true
                            setFixedLengthStreamingMode(len)
                            setRequestProperty("Content-Type", contentType)
                            setRequestProperty("Content-Range", "bytes $offset-$end/$totalBytes")
                        }
                        conn.outputStream.use { os ->
                            os.write(chunk)
                            os.flush()
                        }

                        val code = conn.responseCode
                        when (code) {
                            200, 201 -> {
                                offset = totalBytes
                                retries = 0
                                onProgress(100, totalBytes, totalBytes)
                            }
                            308 -> {
                                val rangeHeader = conn.getHeaderField("Range").orEmpty()
                                val committedEnd = rangeHeader.substringAfter('-', "").toLongOrNull()
                                val nextOffset = if (committedEnd != null && committedEnd >= offset) {
                                    committedEnd + 1L
                                } else {
                                    offset + len
                                }
                                offset = nextOffset.coerceAtMost(totalBytes)
                                retries = 0
                                val pct = ((offset * 100L) / totalBytes).toInt().coerceIn(1, 99)
                                onProgress(pct, offset, totalBytes)
                            }
                            in 500..599, 408, 429 -> {
                                if (retries >= 4) {
                                    throw IOException("Échec du téléversement reprenable (HTTP $code).")
                                }
                                retries++
                            }
                            else -> {
                                throw IOException("Échec du téléversement reprenable (HTTP $code).")
                            }
                        }
                    } catch (io: IOException) {
                        if (retries >= 4) throw io
                        retries++
                    } finally {
                        runCatching { conn?.disconnect() }
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun downloadApk(
        urlString: String,
        targetFile: File,
        expectedSha256: String = "",
        allowCleartextForTests: Boolean = false,
        onProgress: (percent: Int, downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val cleanUrl = urlString.trim()
        val isAllowedScheme = cleanUrl.startsWith("https://", ignoreCase = true) ||
            (allowCleartextForTests && cleanUrl.startsWith("http://127.0.0.1"))
        if (!isAllowedScheme) {
            return@withContext Result.failure(
                IllegalArgumentException("Le lien de téléchargement doit utiliser HTTPS.")
            )
        }

        val parentDir = targetFile.parentFile
        if (parentDir != null && !parentDir.exists()) {
            parentDir.mkdirs()
        }
        val tempFile = File(parentDir, "${targetFile.name}.part")
        if (tempFile.exists()) {
            tempFile.delete()
        }

        var connection: HttpURLConnection? = null
        val outcome: Result<File> = try {
            var currentUrl = cleanUrl
            var redirectCount = 0
            var completedFile: File? = null

            while (completedFile == null) {
                coroutineContext.ensureActive()
                val parsedUrl = URL(currentUrl)
                val conn = (parsedUrl.openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "RelationMG-Android-Updater/1.0")
                    setRequestProperty("Accept", "application/vnd.android.package-archive, application/octet-stream, */*")
                }
                connection = conn
                conn.connect()

                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location")?.trim().orEmpty()
                    conn.disconnect()
                    if (location.isBlank() || redirectCount >= MAX_REDIRECTS) {
                        throw IOException("Redirection invalide lors du téléchargement ($code).")
                    }
                    val resolved = URL(parsedUrl, location).toString()
                    val resolvedAllowed = resolved.startsWith("https://", ignoreCase = true) ||
                        (allowCleartextForTests && resolved.startsWith("http://127.0.0.1"))
                    if (!resolvedAllowed) {
                        throw IOException("Redirection non sécurisée refusée.")
                    }
                    currentUrl = resolved
                    redirectCount++
                    continue
                }

                if (code !in 200..299) {
                    throw IOException("Échec du téléchargement (code HTTP $code).")
                }

                val totalBytes = conn.contentLengthLong.coerceAtLeast(0L)
                var downloadedBytes = 0L
                var lastReportedPercent = -1

                onProgress(0, 0L, totalBytes)

                conn.inputStream.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(BUFFER_SIZE)
                        while (true) {
                            coroutineContext.ensureActive()
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloadedBytes += read
                            val percent = if (totalBytes > 0L) {
                                ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 99)
                            } else {
                                (1 + ((downloadedBytes / 65_536L).toInt())).coerceAtMost(95)
                            }
                            if (percent != lastReportedPercent) {
                                lastReportedPercent = percent
                                onProgress(percent, downloadedBytes, totalBytes)
                            }
                        }
                        output.flush()
                    }
                }

                if (!isValidApkZipFile(tempFile)) {
                    tempFile.delete()
                    throw IOException("Le fichier téléchargé n'est pas un paquet APK Android valide.")
                }
                val zipErr = validateSimpleInstallableApkZip(tempFile)
                if (zipErr != null) {
                    tempFile.delete()
                    throw IOException(zipErr)
                }
                if (expectedSha256.isNotBlank()) {
                    val actualSha = computeFileSha256(tempFile)
                    if (!actualSha.equals(expectedSha256, ignoreCase = true)) {
                        tempFile.delete()
                        throw IOException("Vérification de l'intégrité de l'APK échouée.")
                    }
                }

                if (targetFile.exists()) {
                    targetFile.delete()
                }
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }

                onProgress(100, downloadedBytes, totalBytes.coerceAtLeast(downloadedBytes))
                completedFile = targetFile
            }
            Result.success(completedFile)
        } catch (e: CancellationException) {
            tempFile.delete()
            throw e
        } catch (e: Exception) {
            tempFile.delete()
            Result.failure(e)
        } finally {
            runCatching { connection?.disconnect() }
        }
        return@withContext outcome
    }

    fun isValidApkZipFile(file: File): Boolean {
        if (!file.exists() || file.length() < 4L) return false
        return runCatching {
            file.inputStream().use { stream ->
                val b0 = stream.read()
                val b1 = stream.read()
                b0 == 0x50 && b1 == 0x4B // 'PK' ZIP/APK signature
            }
        }.getOrDefault(false)
    }
}
