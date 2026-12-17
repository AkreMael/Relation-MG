package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties

object AppUpdateStorageMode {
    const val DIRECT_URL = "DIRECT_URL"
    const val FIREBASE_STORAGE = "FIREBASE_STORAGE"
}

@Keep
@IgnoreExtraProperties
data class AppUpdateConfig(
    val latestVersionCode: Long = 0L,
    val latestVersionName: String = "",
    val apkDownloadUrl: String = "",
    val releaseNotes: String = "",
    val mandatory: Boolean = false,
    val apkStorageMode: String = "",
    val apkStoragePath: String = "",
    val apkReleaseId: String = "",
    val apkFileName: String = "",
    val apkFileSizeBytes: Long = 0L,
    val apkSha256: String = "",
    val updatedByUid: String = "",
    val updatedAt: Timestamp? = null
) {
    fun hasDownloadableApk(): Boolean {
        return apkDownloadUrl.trim().startsWith("https://", ignoreCase = true)
    }

    fun isNewerThan(installedVersionCode: Long): Boolean {
        return latestVersionCode > installedVersionCode && hasDownloadableApk()
    }
}

data class StagedAdminApk(
    val fileName: String,
    val packageName: String,
    val versionCode: Long,
    val versionName: String,
    val fileSizeBytes: Long,
    val sha256: String,
    val localTempPath: String
)

enum class AppUpdateStatus {
    CHECKING,
    UP_TO_DATE,
    AVAILABLE,
    DOWNLOADING,
    READY_TO_INSTALL,
    NEEDS_UNKNOWN_SOURCES_PERMISSION,
    ERROR
}

data class AppUpdateUiState(
    val installedVersionCode: Long = 1L,
    val installedVersionName: String = "1.0",
    val latestVersionCode: Long = 0L,
    val latestVersionName: String = "",
    val apkDownloadUrl: String = "",
    val releaseNotes: String = "",
    val apkStorageMode: String = "",
    val apkStoragePath: String = "",
    val apkReleaseId: String = "",
    val apkFileName: String = "",
    val apkFileSizeBytes: Long = 0L,
    val apkSha256: String = "",
    val status: AppUpdateStatus = AppUpdateStatus.UP_TO_DATE,
    val downloadProgress: Int = 0,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val downloadedApkPath: String = "",
    val isUploadingApk: Boolean = false,
    val apkUploadProgress: Int = 0,
    val apkUploadTransferredBytes: Long = 0L,
    val apkUploadTotalBytes: Long = 0L,
    val apkUploadStatusText: String = "",
    val errorMessage: String? = null
) {
    val hasDownloadableApk: Boolean
        get() = apkDownloadUrl.trim().startsWith("https://", ignoreCase = true)

    val isUpdateAvailable: Boolean
        get() = latestVersionCode > installedVersionCode && hasDownloadableApk
}
