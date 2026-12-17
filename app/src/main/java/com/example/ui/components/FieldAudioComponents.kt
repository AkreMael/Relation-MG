package com.example.ui.components

import android.content.Context
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.detectLinkPlatformLabel
import com.example.data.normalizeExternalUrl
import com.example.ui.theme.LocalRelationColors
import java.util.Locale

val LocalFieldSpeechHandler = staticCompositionLocalOf<(String) -> Unit> { {} }

class FieldSpeechController(context: Context) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var isReady = false
    private var isDisposed = false
    private var pendingText: String? = null

    fun speak(rawText: String) {
        val text = rawText.trim()
        if (text.isBlank() || isDisposed) return
        if (tts == null) {
            pendingText = text
            runCatching {
                tts = TextToSpeech(appContext) { status ->
                    if (isDisposed) {
                        runCatching {
                            tts?.stop()
                            tts?.shutdown()
                        }
                        tts = null
                        return@TextToSpeech
                    }
                    if (status == TextToSpeech.SUCCESS) {
                        val engine = tts ?: return@TextToSpeech
                        runCatching {
                            val langRes = engine.setLanguage(Locale.FRENCH)
                            if (langRes == TextToSpeech.LANG_MISSING_DATA ||
                                langRes == TextToSpeech.LANG_NOT_SUPPORTED
                            ) {
                                engine.language = Locale.getDefault()
                            }
                            engine.setSpeechRate(0.98f)
                        }
                        isReady = true
                        pendingText?.let { queued ->
                            pendingText = null
                            runCatching {
                                engine.speak(
                                    queued,
                                    TextToSpeech.QUEUE_FLUSH,
                                    null,
                                    "relation_mg_field_${System.currentTimeMillis()}"
                                )
                            }
                        }
                    } else {
                        isReady = false
                        pendingText = null
                    }
                }
            }.onFailure {
                tts = null
                isReady = false
                pendingText = null
            }
            return
        }

        if (isReady) {
            runCatching {
                tts?.speak(
                    text,
                    TextToSpeech.QUEUE_FLUSH,
                    null,
                    "relation_mg_field_${System.currentTimeMillis()}"
                )
            }
        } else {
            pendingText = text
        }
    }

    fun shutdown() {
        isDisposed = true
        pendingText = null
        isReady = false
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }
}

@Composable
fun ProvideFieldSpeech(
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val controller = remember(context.applicationContext) {
        FieldSpeechController(context)
    }
    DisposableEffect(controller) {
        onDispose { controller.shutdown() }
    }
    CompositionLocalProvider(
        LocalFieldSpeechHandler provides { text -> controller.speak(text) },
        content = content
    )
}

@Composable
fun SmallWhiteAudioIcon(
    spokenText: String,
    modifier: Modifier = Modifier,
    testTag: String? = null,
    badgeColor: Color = Color(0xBD1F242B)
) {
    val speechHandler = LocalFieldSpeechHandler.current
    val cleanSpoken = spokenText.trim()
    val cdText = stringResource(R.string.cd_read_field_aloud, cleanSpoken.ifBlank { "champ" })
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .size(22.dp)
            .clip(CircleShape)
            .background(badgeColor)
            .semantics { contentDescription = cdText }
            .clickable(
                enabled = cleanSpoken.isNotEmpty(),
                role = Role.Button,
                onClickLabel = cdText
            ) {
                speechHandler(cleanSpoken)
            }
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(13.dp)
        )
    }
}

@Composable
fun OptionalLabel(
    text: String,
    spokenText: String = text,
    modifier: Modifier = Modifier,
    isBig: Boolean = false,
    audioTestTag: String? = null
) {
    val colors = LocalRelationColors.current
    val isNightBlue = LocalIsNightBlueFormBackdrop.current
    val labelColor = if (isNightBlue) colors.pureWhite else colors.inkBlack
    val fontSize = if (isBig) 18.5.sp else 15.5.sp
    val lineHeight = if (isBig) 24.sp else 21.sp
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = "$text ${stringResource(R.string.optional_field_suffix)}",
            color = labelColor,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = fontSize,
                lineHeight = lineHeight
            ),
            modifier = Modifier.weight(1f, fill = false)
        )
        SmallWhiteAudioIcon(
            spokenText = spokenText,
            testTag = audioTestTag
        )
    }
}

@Composable
fun ExternalLinksDetailSection(
    locationLink: String,
    socialLink: String,
    onOpenUrl: (String) -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalRelationColors.current
    val normalizedLocation = remember(locationLink) { normalizeExternalUrl(locationLink) }
    val normalizedSocial = remember(socialLink) { normalizeExternalUrl(socialLink) }
    if (normalizedLocation == null && normalizedSocial == null) return

    val socialLabel = remember(normalizedSocial) {
        normalizedSocial?.let { detectLinkPlatformLabel(it) }.orEmpty()
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        if (normalizedLocation != null) {
            Surface(
                onClick = { onOpenUrl(normalizedLocation) },
                shape = RoundedCornerShape(12.dp),
                color = colors.greenPrimary.copy(alpha = 0.11f),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("${testTagPrefix}_location_link_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = colors.greenPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = stringResource(R.string.detail_view_location),
                            color = colors.greenDark,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = colors.greenDark,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }

        if (normalizedSocial != null) {
            OutlinedButton(
                onClick = { onOpenUrl(normalizedSocial) },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = colors.boutiqueBlue
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("${testTagPrefix}_social_link_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Language,
                    contentDescription = null,
                    tint = colors.boutiqueBlue,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = socialLabel.ifBlank { stringResource(R.string.detail_visit_link) },
                    color = colors.boutiqueBlue,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    tint = colors.boutiqueBlue,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
