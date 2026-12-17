package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppUpdateStatus
import com.example.data.AppUpdateUiState
import com.example.ui.components.BackPillButton
import com.example.ui.theme.LocalRelationColors

@Composable
fun AppUpdateScreen(
    appUpdateState: AppUpdateUiState,
    onBack: () -> Unit,
    onRetryDownload: () -> Unit,
    onInstallClick: () -> Unit,
    onOpenUnknownSourcesSettings: () -> Unit
) {
    val colors = LocalRelationColors.current
    BackHandler(onBack = onBack)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(colors.greenPrimary, colors.greenDark)
                )
            )
            .testTag("app_update_green_screen")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BackPillButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("app_update_back_button")
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                Surface(
                    shape = CircleShape,
                    color = colors.pureWhite.copy(alpha = 0.2f),
                    border = BorderStroke(2.dp, colors.pureWhite.copy(alpha = 0.55f)),
                    modifier = Modifier.size(88.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when (appUpdateState.status) {
                                AppUpdateStatus.READY_TO_INSTALL -> Icons.Rounded.InstallMobile
                                AppUpdateStatus.UP_TO_DATE -> Icons.Rounded.CheckCircle
                                AppUpdateStatus.ERROR -> Icons.Rounded.ErrorOutline
                                AppUpdateStatus.NEEDS_UNKNOWN_SOURCES_PERMISSION -> Icons.Rounded.Settings
                                else -> Icons.Rounded.SystemUpdate
                            },
                            contentDescription = null,
                            tint = colors.pureWhite,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(R.string.app_update_section_title),
                    color = colors.pureWhite,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 22.sp
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = buildString {
                        append("Installée : v${appUpdateState.installedVersionName}")
                        if (appUpdateState.latestVersionName.isNotBlank()) {
                            append("  ·  Disponible : v${appUpdateState.latestVersionName}")
                        }
                    },
                    color = colors.pureWhite.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                )

                if (appUpdateState.releaseNotes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.pureWhite.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, colors.pureWhite.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = appUpdateState.releaseNotes,
                            color = colors.pureWhite,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Main green progress & install card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colors.greenDark.copy(alpha = 0.48f),
                    border = BorderStroke(1.5.dp, colors.pureWhite.copy(alpha = 0.42f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp)
                    ) {
                        when (appUpdateState.status) {
                            AppUpdateStatus.CHECKING,
                            AppUpdateStatus.AVAILABLE,
                            AppUpdateStatus.DOWNLOADING -> {
                                Icon(
                                    imageVector = Icons.Rounded.DownloadForOffline,
                                    contentDescription = null,
                                    tint = colors.pureWhite,
                                    modifier = Modifier.size(34.dp)
                                )
                                Text(
                                    text = stringResource(R.string.app_update_downloading),
                                    color = colors.pureWhite,
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp
                                    ),
                                    modifier = Modifier.testTag("app_update_downloading_text")
                                )

                                val clampedProgress = appUpdateState.downloadProgress.coerceIn(0, 100)
                                LinearProgressIndicator(
                                    progress = { clampedProgress / 100f },
                                    color = colors.pureWhite,
                                    trackColor = colors.pureWhite.copy(alpha = 0.25f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(12.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .testTag("app_update_progress_bar")
                                )

                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (appUpdateState.totalBytes > 0L) {
                                            "${formatMegabytes(appUpdateState.downloadedBytes)} / ${formatMegabytes(appUpdateState.totalBytes)}"
                                        } else {
                                            "Préparation du fichier APK…"
                                        },
                                        color = colors.pureWhite.copy(alpha = 0.88f),
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp)
                                    )
                                    Text(
                                        text = "$clampedProgress %",
                                        color = colors.pureWhite,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 18.sp
                                        ),
                                        modifier = Modifier.testTag("app_update_progress_percent")
                                    )
                                }
                            }

                            AppUpdateStatus.READY_TO_INSTALL -> {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = colors.pureWhite,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = "Téléchargement terminé à 100 %",
                                    color = colors.pureWhite,
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.5.sp
                                    )
                                )
                                LinearProgressIndicator(
                                    progress = { 1f },
                                    color = colors.pureWhite,
                                    trackColor = colors.pureWhite.copy(alpha = 0.25f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .testTag("app_update_progress_bar")
                                )
                                Text(
                                    text = "100 %",
                                    color = colors.pureWhite,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp
                                    ),
                                    modifier = Modifier.testTag("app_update_progress_percent")
                                )

                                Button(
                                    onClick = onInstallClick,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.pureWhite,
                                        contentColor = colors.greenDark
                                    ),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("app_update_install_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.InstallMobile,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.app_update_install_button),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.5.sp
                                        )
                                    )
                                }
                            }

                            AppUpdateStatus.NEEDS_UNKNOWN_SOURCES_PERMISSION -> {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = colors.pureWhite.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, colors.pureWhite.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("app_update_unknown_sources_card")
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(14.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Settings,
                                                contentDescription = null,
                                                tint = colors.pureWhite,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.app_update_unknown_sources_title),
                                                color = colors.pureWhite,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 15.sp
                                                )
                                            )
                                        }
                                        Text(
                                            text = stringResource(R.string.app_update_unknown_sources_desc),
                                            color = colors.pureWhite.copy(alpha = 0.94f),
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = 13.5.sp,
                                                lineHeight = 19.sp
                                            )
                                        )
                                    }
                                }

                                Button(
                                    onClick = onOpenUnknownSourcesSettings,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.pureWhite,
                                        contentColor = colors.greenDark
                                    ),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("app_update_open_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.app_update_open_settings_button),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.sp
                                        )
                                    )
                                }

                                OutlinedButton(
                                    onClick = onInstallClick,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.5.dp, colors.pureWhite),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = colors.pureWhite
                                    ),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("app_update_install_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.InstallMobile,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.app_update_install_button),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.sp
                                        )
                                    )
                                }
                            }

                            AppUpdateStatus.ERROR -> {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = colors.pureWhite,
                                    modifier = Modifier.size(34.dp)
                                )
                                Text(
                                    text = appUpdateState.errorMessage
                                        ?: "Impossible de télécharger la mise à jour.",
                                    color = colors.pureWhite,
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.5.sp
                                    ),
                                    modifier = Modifier.testTag("app_update_error_text")
                                )
                                Button(
                                    onClick = onRetryDownload,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.pureWhite,
                                        contentColor = colors.greenDark
                                    ),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("app_update_retry_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.app_update_retry_button),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.sp
                                        )
                                    )
                                }
                            }

                            AppUpdateStatus.UP_TO_DATE -> {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = colors.pureWhite,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = stringResource(R.string.app_update_up_to_date),
                                    color = colors.pureWhite,
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 17.sp
                                    ),
                                    modifier = Modifier.testTag("app_update_up_to_date_screen_text")
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.pureWhite.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, colors.pureWhite.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_update_data_safe_note")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = colors.pureWhite,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.app_update_data_safe_note),
                            color = colors.pureWhite,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.5.sp,
                                lineHeight = 17.sp
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

private fun formatMegabytes(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return String.format(java.util.Locale.FRANCE, "%.1f Mo", mb)
}
