package com.example

import com.example.data.AppUpdateConfig
import com.example.data.AppUpdateManager
import com.example.data.AppUpdateStorageMode
import com.example.data.AppUpdateUiState
import com.example.ui.QrCodeBitmapHelper
import com.sun.net.httpserver.HttpServer
import java.io.File
import java.io.FileOutputStream
import java.net.InetSocketAddress
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AppUpdateQrAndApkUnitTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun createZip(name: String, vararg entries: String): File {
        val file = tempFolder.newFile(name)
        ZipOutputStream(FileOutputStream(file)).use { zos ->
            entries.forEach { entryName ->
                zos.putNextEntry(ZipEntry(entryName))
                zos.write("test-content-$entryName".toByteArray())
                zos.closeEntry()
            }
        }
        return file
    }

    private fun createLargeValidApk(name: String, payloadSizeBytes: Int): File {
        val file = tempFolder.newFile(name)
        ZipOutputStream(FileOutputStream(file)).use { zos ->
            zos.setLevel(Deflater.NO_COMPRESSION)
            zos.putNextEntry(ZipEntry("AndroidManifest.xml"))
            zos.write("manifest-binary-placeholder".toByteArray())
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("classes.dex"))
            zos.write("dex\n039\u0000placeholder".toByteArray())
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("assets/payload.bin"))
            val chunk = ByteArray(1024 * 1024) { idx -> (idx % 251).toByte() }
            var remaining = payloadSizeBytes
            while (remaining > 0) {
                val toWrite = minOf(remaining, chunk.size)
                zos.write(chunk, 0, toWrite)
                remaining -= toWrite
            }
            zos.closeEntry()
        }
        return file
    }

    @Test
    fun `validateSimpleInstallableApkZip accepts standalone APK and rejects AAB split or incomplete archives`() {
        val standaloneApk = createZip(
            "standalone.apk",
            "AndroidManifest.xml",
            "classes.dex",
            "resources.arsc"
        )
        assertNull(AppUpdateManager.validateSimpleInstallableApkZip(standaloneApk))

        val aabBundle = createZip(
            "bundle.aab",
            "BundleConfig.pb",
            "base/manifest/AndroidManifest.xml",
            "base/dex/classes.dex"
        )
        assertNotNull(AppUpdateManager.validateSimpleInstallableApkZip(aabBundle))

        val splitBundle = createZip(
            "bundle.xapk",
            "AndroidManifest.xml",
            "classes.dex",
            "base.apk",
            "config.arm64_v8a.apk"
        )
        assertNotNull(AppUpdateManager.validateSimpleInstallableApkZip(splitBundle))

        val missingDex = createZip(
            "incomplete.apk",
            "AndroidManifest.xml"
        )
        assertNotNull(AppUpdateManager.validateSimpleInstallableApkZip(missingDex))
    }

    @Test
    fun `qr matrix encodes permanent Storage APK URL and models detect downloadable APK`() {
        val permanentStorageUrl =
            "https://firebasestorage.googleapis.com/v0/b/gen-lang-client-0547617253.firebasestorage.app/o/app_releases%2Fapk_5_1700000000000%2Frelation_mg_v1.5.apk?alt=media&token=permanent-token"

        val matrix = QrCodeBitmapHelper.encodeQrMatrix(permanentStorageUrl, sizePx = 256)
        assertNotNull(matrix)
        assertEquals(256, matrix!!.width)
        assertEquals(256, matrix.height)
        assertNull(QrCodeBitmapHelper.encodeQrMatrix("   ", sizePx = 256))

        val storageConfig = AppUpdateConfig(
            latestVersionCode = 5L,
            latestVersionName = "1.5.0",
            apkDownloadUrl = permanentStorageUrl,
            apkStorageMode = AppUpdateStorageMode.FIREBASE_STORAGE,
            apkStoragePath = "app_releases/apk_5_1700000000000/relation_mg_v1.5.apk",
            apkReleaseId = "apk_5_1700000000000",
            apkFileName = "relation_mg_v1.5.apk",
            apkFileSizeBytes = 58L * 1024L * 1024L
        )
        assertTrue(storageConfig.hasDownloadableApk())
        assertFalse(AppUpdateConfig().hasDownloadableApk())

        val uiStateSameVersion = AppUpdateUiState(
            installedVersionCode = 5L,
            latestVersionCode = 5L,
            apkDownloadUrl = permanentStorageUrl,
            apkStorageMode = AppUpdateStorageMode.FIREBASE_STORAGE,
            apkStoragePath = "app_releases/apk_5_1700000000000/relation_mg_v1.5.apk",
            apkReleaseId = "apk_5_1700000000000",
            apkFileSizeBytes = 58L * 1024L * 1024L
        )
        assertTrue(uiStateSameVersion.hasDownloadableApk)
    }

    @Test
    fun `resumable upload, remote verification, download and SHA-256 succeed for APK larger than 55 MB`() {
        val largePayloadBytes = 58 * 1024 * 1024
        val sourceApk = createLargeValidApk("relation_mg_58mb.apk", largePayloadBytes)
        assertTrue(
            "Generated APK must exceed 55 MB (actual=${sourceApk.length()})",
            sourceApk.length() > 55L * 1024L * 1024L
        )
        assertNull(AppUpdateManager.validateSimpleInstallableApkZip(sourceApk))
        val expectedSha = AppUpdateManager.computeFileSha256(sourceApk)
        val hostedFile = tempFolder.newFile("hosted_remote.apk")
        val downloadedFile = tempFolder.newFile("downloaded_client.apk")

        var hostedSize = 0L
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        try {
            server.createContext("/upload/session") { exchange ->
                if (!exchange.requestMethod.equals("PUT", ignoreCase = true)) {
                    exchange.sendResponseHeaders(405, -1)
                    exchange.close()
                    return@createContext
                }
                val range = exchange.requestHeaders.getFirst("Content-Range").orEmpty()
                // bytes start-end/total
                val span = range.removePrefix("bytes ").trim()
                val bounds = span.substringBefore('/').split('-')
                val start = bounds[0].toLong()
                val end = bounds[1].toLong()
                val total = span.substringAfter('/').toLong()
                val body = exchange.requestBody.readBytes()
                assertEquals((end - start + 1L).toInt(), body.size)

                java.io.RandomAccessFile(hostedFile, "rw").use { raf ->
                    raf.seek(start)
                    raf.write(body)
                }
                hostedSize = maxOf(hostedSize, end + 1L)

                if (end + 1L < total) {
                    exchange.responseHeaders.add("Range", "bytes=0-$end")
                    exchange.sendResponseHeaders(308, -1)
                } else {
                    exchange.sendResponseHeaders(200, -1)
                }
                exchange.close()
            }

            server.createContext("/apk/relation_mg_58mb.apk") { exchange ->
                if (!hostedFile.exists() || hostedFile.length() == 0L) {
                    exchange.sendResponseHeaders(404, -1)
                    exchange.close()
                    return@createContext
                }
                val fileLength = hostedFile.length()
                val rangeHeader = exchange.requestHeaders.getFirst("Range")
                if (rangeHeader != null && rangeHeader.startsWith("bytes=0-3")) {
                    val headerBytes = ByteArray(4)
                    hostedFile.inputStream().use { it.read(headerBytes) }
                    exchange.responseHeaders.add("Content-Type", "application/vnd.android.package-archive")
                    exchange.responseHeaders.add("Content-Range", "bytes 0-3/$fileLength")
                    exchange.sendResponseHeaders(206, 4L)
                    exchange.responseBody.use { it.write(headerBytes) }
                } else {
                    exchange.responseHeaders.add("Content-Type", "application/vnd.android.package-archive")
                    exchange.sendResponseHeaders(200, fileLength)
                    exchange.responseBody.use { out ->
                        hostedFile.inputStream().use { it.copyTo(out) }
                    }
                }
                exchange.close()
            }

            server.createContext("/apk/missing.apk") { exchange ->
                exchange.sendResponseHeaders(404, -1)
                exchange.close()
            }

            server.start()
            val port = server.address.port

            runBlocking {
                val uploadProgress = mutableListOf<Int>()
                val uploadRes = AppUpdateManager.uploadFileToResumableSession(
                    sessionUrl = "http://127.0.0.1:$port/upload/session",
                    sourceFile = sourceApk,
                    chunkSizeBytes = 2 * 1024 * 1024,
                    allowCleartextForTests = true
                ) { pct, _, _ ->
                    uploadProgress.add(pct)
                }
                assertTrue("Resumable upload failed: ${uploadRes.exceptionOrNull()}", uploadRes.isSuccess)
                assertEquals(100, uploadProgress.last())
                assertTrue(uploadProgress.size >= 25) // >= 25 chunks of 2 MiB for 58 MiB
                assertEquals(sourceApk.length(), hostedFile.length())

                val verifyOk = AppUpdateManager.verifyHostedApkReachable(
                    urlString = "http://127.0.0.1:$port/apk/relation_mg_58mb.apk",
                    expectedSizeBytes = sourceApk.length(),
                    allowCleartextForTests = true
                )
                assertTrue("Hosted APK verification failed: ${verifyOk.exceptionOrNull()}", verifyOk.isSuccess)
                assertEquals(sourceApk.length(), verifyOk.getOrThrow())

                val verifyMissing = AppUpdateManager.verifyHostedApkReachable(
                    urlString = "http://127.0.0.1:$port/apk/missing.apk",
                    expectedSizeBytes = sourceApk.length(),
                    allowCleartextForTests = true
                )
                assertTrue("Missing remote APK must fail verification", verifyMissing.isFailure)

                val dlProgress = mutableListOf<Int>()
                val dlRes = AppUpdateManager.downloadApk(
                    urlString = "http://127.0.0.1:$port/apk/relation_mg_58mb.apk",
                    targetFile = downloadedFile,
                    expectedSha256 = expectedSha,
                    allowCleartextForTests = true
                ) { pct, _, _ ->
                    dlProgress.add(pct)
                }
                assertTrue("APK download failed: ${dlRes.exceptionOrNull()}", dlRes.isSuccess)
                assertEquals(100, dlProgress.last())
                assertEquals(sourceApk.length(), downloadedFile.length())
                assertEquals(expectedSha, AppUpdateManager.computeFileSha256(downloadedFile))
            }
        } finally {
            server.stop(0)
        }
    }
}
