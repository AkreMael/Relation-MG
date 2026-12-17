package com.example.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.annotation.RawRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalRelationColors
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

internal val MenuWaveformPattern: List<Float> = listOf(
    0.26f, 0.56f, 0.38f, 0.86f, 0.64f, 0.96f, 0.52f,
    0.24f, 0.34f, 0.78f, 0.54f, 0.92f, 0.60f, 0.30f
)

internal interface MenuAudioBackend {
    val isCurrentlyPlaying: Boolean
    fun start()
    fun pause()
    fun seekToStart()
    fun stopAndRelease()
    fun setOnCompletion(listener: () -> Unit)
    fun setOnError(listener: () -> Unit)
}

private class AndroidMediaPlayerBackend(
    private val mediaPlayer: MediaPlayer
) : MenuAudioBackend {
    override val isCurrentlyPlaying: Boolean
        get() = runCatching { mediaPlayer.isPlaying }.getOrDefault(false)

    override fun start() {
        mediaPlayer.start()
    }

    override fun pause() {
        mediaPlayer.pause()
    }

    override fun seekToStart() {
        mediaPlayer.seekTo(0)
    }

    override fun stopAndRelease() {
        runCatching {
            if (mediaPlayer.isPlaying) {
                mediaPlayer.stop()
            }
        }
        runCatching { mediaPlayer.release() }
    }

    override fun setOnCompletion(listener: () -> Unit) {
        mediaPlayer.setOnCompletionListener { listener() }
    }

    override fun setOnError(listener: () -> Unit) {
        mediaPlayer.setOnErrorListener { _, _, _ ->
            listener()
            true
        }
    }
}

class MenuAudioPlaybackController internal constructor(
    private val createBackend: () -> MenuAudioBackend?
) {
    private var backend: MenuAudioBackend? = null
    private var isPrepared: Boolean = false
    private var isReleased: Boolean = false

    var isPlaying: Boolean by mutableStateOf(false)
        private set

    var hasActiveSession: Boolean by mutableStateOf(false)
        private set

    fun togglePlayback() {
        if (isReleased) return
        val existing = backend
        if (isPlaying && existing != null) {
            runCatching {
                if (existing.isCurrentlyPlaying) {
                    existing.pause()
                }
            }
            isPlaying = false
            return
        }

        val player = existing ?: createAndConfigureBackend() ?: return
        runCatching {
            player.start()
            isPlaying = true
            hasActiveSession = true
        }.onFailure {
            resetPlayer(clearSession = true)
        }
    }

    fun pauseIfPlaying() {
        if (!isPlaying) return
        runCatching {
            backend?.let { player ->
                if (player.isCurrentlyPlaying) {
                    player.pause()
                }
            }
        }
        isPlaying = false
    }

    fun stopAndResetSession() {
        resetPlayer(clearSession = true)
        isPlaying = false
    }

    fun release() {
        isReleased = true
        isPlaying = false
        resetPlayer(clearSession = true)
    }

    private fun createAndConfigureBackend(): MenuAudioBackend? {
        val created = runCatching { createBackend() }.getOrNull() ?: return null
        backend = created
        isPrepared = true
        created.setOnCompletion {
            runCatching {
                if (isPrepared) {
                    created.seekToStart()
                }
            }
            isPlaying = false
            hasActiveSession = false
        }
        created.setOnError {
            resetPlayer(clearSession = true)
            isPlaying = false
        }
        return created
    }

    private fun resetPlayer(clearSession: Boolean) {
        isPrepared = false
        if (clearSession) {
            hasActiveSession = false
        }
        val activeBackend = backend
        backend = null
        activeBackend?.stopAndRelease()
    }
}

object MenuAudioPlayerRegistry {
    private val controllersByResId = mutableMapOf<Int, MenuAudioPlaybackController>()

    fun getOrCreate(
        context: Context,
        @RawRes audioResId: Int = R.raw.relation_mg_menu_audio
    ): MenuAudioPlaybackController {
        val appContext = context.applicationContext
        return synchronized(this) {
            controllersByResId.getOrPut(audioResId) {
                MenuAudioPlaybackController(
                    createBackend = {
                        createRawMediaPlayer(appContext, audioResId)?.let(::AndroidMediaPlayerBackend)
                    }
                )
            }
        }
    }
}

val LocalMenuAudioController = staticCompositionLocalOf<MenuAudioPlaybackController?> { null }

@Composable
fun ProvideMenuAudioPlayback(
    @RawRes audioResId: Int = R.raw.relation_mg_menu_audio,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val controller = remember(context.applicationContext, audioResId) {
        MenuAudioPlayerRegistry.getOrCreate(context, audioResId)
    }
    CompositionLocalProvider(
        LocalMenuAudioController provides controller,
        content = content
    )
}

private fun createRawMediaPlayer(
    context: Context,
    @RawRes audioResId: Int
): MediaPlayer? {
    val appContext = context.applicationContext
    val player = MediaPlayer.create(appContext, audioResId) ?: return null
    runCatching {
        player.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
    }
    return player
}

@Composable
fun MenuTitleAudioPlayer(
    modifier: Modifier = Modifier,
    @RawRes audioResId: Int = R.raw.relation_mg_menu_audio
) {
    val colors = LocalRelationColors.current
    val context = LocalContext.current
    val controller = LocalMenuAudioController.current
        ?: remember(context.applicationContext, audioResId) {
            MenuAudioPlayerRegistry.getOrCreate(context, audioResId)
        }

    val isPlaying = controller.isPlaying
    val foregroundTint by animateColorAsState(
        targetValue = if (isPlaying) colors.pureWhite else colors.pureBlack,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "menu_audio_tint"
    )
    val buttonFillColor by animateColorAsState(
        targetValue = if (isPlaying) colors.pureWhite.copy(alpha = 0.18f) else Color.Transparent,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "menu_audio_fill"
    )

    val cdLabel = stringResource(
        if (isPlaying) R.string.cd_menu_audio_pause else R.string.cd_menu_audio_play
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clip(CircleShape)
                .semantics { contentDescription = cdLabel }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = false, radius = 24.dp),
                    role = Role.Button,
                    onClickLabel = cdLabel
                ) {
                    controller.togglePlayback()
                }
                .testTag("home_menu_audio_play_button")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(buttonFillColor)
                    .border(width = 2.dp, color = foregroundTint, shape = CircleShape)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = foregroundTint,
                    modifier = Modifier.size(23.dp)
                )
            }
        }

        MenuAudioWaveform(
            isPlaying = isPlaying,
            barColor = foregroundTint,
            modifier = Modifier
                .width(54.dp)
                .height(30.dp)
                .padding(vertical = 2.dp)
                .testTag("home_menu_audio_waveform")
        )
    }
}

@Composable
fun FloatingMenuAudioOverlay(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    val controller = LocalMenuAudioController.current ?: return
    val colors = LocalRelationColors.current
    val isPlaying = controller.isPlaying

    val foregroundTint by animateColorAsState(
        targetValue = if (isPlaying) colors.pureWhite else colors.pureBlack,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "floating_menu_audio_tint"
    )
    val pillBackgroundColor by animateColorAsState(
        targetValue = if (isPlaying) Color(0xEB07143A) else colors.pureWhite,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "floating_menu_audio_pill_bg"
    )
    val pillBorderColor by animateColorAsState(
        targetValue = if (isPlaying) colors.pureWhite.copy(alpha = 0.72f) else colors.pureBlack.copy(alpha = 0.85f),
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "floating_menu_audio_pill_border"
    )

    val cdLabel = stringResource(
        if (isPlaying) R.string.cd_menu_audio_pause else R.string.cd_menu_audio_play
    )
    val containerDesc = stringResource(R.string.cd_menu_audio_floating_player)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
    ) {
        val density = LocalDensity.current
        val maxDragUpPx = remember(maxHeight, density) {
            with(density) { (maxHeight - 160.dp).coerceAtLeast(120.dp).toPx() }
        }
        val maxDragLeftPx = remember(maxWidth, density) {
            with(density) { (maxWidth - 130.dp).coerceAtLeast(100.dp).toPx() }
        }
        var dragOffsetX by remember { mutableFloatStateOf(0f) }
        var dragOffsetY by remember { mutableFloatStateOf(0f) }

        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.88f, animationSpec = tween(180)),
            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.88f, animationSpec = tween(150)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 14.dp, bottom = 84.dp)
                .offset { IntOffset(dragOffsetX.roundToInt(), dragOffsetY.roundToInt()) }
                .pointerInput(maxDragLeftPx, maxDragUpPx) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        dragOffsetX = (dragOffsetX + dragAmount.x).coerceIn(-maxDragLeftPx, 0f)
                        dragOffsetY = (dragOffsetY + dragAmount.y).coerceIn(-maxDragUpPx, 48f)
                    }
                }
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = pillBackgroundColor,
                border = BorderStroke(1.5.dp, pillBorderColor),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .semantics { contentDescription = containerDesc }
                    .testTag("floating_menu_audio_pill")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(start = 4.dp, end = 12.dp, top = 2.dp, bottom = 2.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(CircleShape)
                            .semantics { contentDescription = cdLabel }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = false, radius = 24.dp),
                                role = Role.Button,
                                onClickLabel = cdLabel
                            ) {
                                controller.togglePlayback()
                            }
                            .testTag("floating_menu_audio_play_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isPlaying) colors.pureWhite.copy(alpha = 0.16f) else Color.Transparent
                                )
                                .border(width = 1.8.dp, color = foregroundTint, shape = CircleShape)
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = foregroundTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    MenuAudioWaveform(
                        isPlaying = isPlaying,
                        barColor = foregroundTint,
                        modifier = Modifier
                            .width(40.dp)
                            .height(24.dp)
                            .testTag("floating_menu_audio_waveform")
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuAudioWaveform(
    isPlaying: Boolean,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    val phase = if (isPlaying) {
        val infiniteTransition = rememberInfiniteTransition(label = "menu_audio_wave")
        val animatedPhase by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1100, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "menu_audio_wave_phase"
        )
        animatedPhase
    } else {
        0f
    }

    Canvas(modifier = modifier) {
        val barCount = MenuWaveformPattern.size
        if (barCount == 0 || size.width <= 0f || size.height <= 0f) return@Canvas

        val step = size.width / barCount.toFloat()
        val barWidth = (step * 0.56f).coerceAtLeast(1.8.dp.toPx())
        val cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
        val centerY = size.height / 2f

        MenuWaveformPattern.forEachIndexed { index, baseFraction ->
            val modulatedFraction = if (isPlaying) {
                val pulse = 0.72f + 0.28f * sin(phase + index * 0.65f)
                (baseFraction * pulse).coerceIn(0.20f, 1f)
            } else {
                baseFraction
            }
            val barHeight = (size.height * modulatedFraction).coerceAtLeast(barWidth)
            val left = index * step + (step - barWidth) / 2f
            val top = centerY - barHeight / 2f

            drawRoundRect(
                color = barColor,
                topLeft = Offset(left, top),
                size = Size(barWidth, barHeight),
                cornerRadius = cornerRadius
            )
        }
    }
}
