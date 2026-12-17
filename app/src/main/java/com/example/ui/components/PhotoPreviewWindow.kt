package com.example.ui.components

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.ViewGroup
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.example.R
import com.example.data.ImageCompressionHelper
import com.example.ui.theme.LocalRelationColors

data class PhotoPreviewRequest(
    val itemId: String,
    val title: String,
    val photos: List<String>,
    val initialPage: Int,
    val anchorBottomOnScreenPx: Int = 0
)

@Composable
fun IndependentPhotoPreviewWindow(
    request: PhotoPreviewRequest,
    onDismiss: () -> Unit
) {
    val colors = LocalRelationColors.current
    val backdropInteraction = remember { MutableInteractionSource() }
    val photoInteraction = remember { MutableInteractionSource() }
    val hasMultiple = request.photos.size > 1
    val pagerState: PagerState? = if (hasMultiple) {
        rememberPagerState(
            initialPage = request.initialPage.coerceIn(0, request.photos.lastIndex),
            pageCount = { request.photos.size }
        )
    } else {
        null
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val currentDialogView = LocalView.current
        SideEffect {
            val window = (currentDialogView.parent as? DialogWindowProvider)?.window
            window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            window?.setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        BoxWithConstraints(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(colors.pureBlack.copy(alpha = 0.65f))
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("photo_preview_window")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = backdropInteraction,
                        indication = null,
                        onClick = onDismiss
                    )
            )

            val previewHeightDp = (maxHeight * 0.68f).coerceIn(200.dp, 540.dp)

            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth(0.80f)
                    .widthIn(max = 390.dp)
                    .height(previewHeightDp)
                    .background(colors.pureBlack.copy(alpha = 0.88f))
            ) {
                if (pagerState != null) {
                    HorizontalPager(
                        state = pagerState,
                        userScrollEnabled = true,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("photo_preview_pager")
                    ) { page ->
                        PreviewPhotoItem(
                            encodedPhoto = request.photos[page],
                            title = request.title,
                            interactionSource = photoInteraction,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("enlarged_photo_${request.itemId}_$page")
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 10.dp)
                    ) {
                        repeat(request.photos.size) { idx ->
                            val active = pagerState.currentPage == idx
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (active) colors.pureWhite
                                        else colors.pureWhite.copy(alpha = 0.45f)
                                    )
                            )
                        }
                    }
                } else {
                    PreviewPhotoItem(
                        encodedPhoto = request.photos.first(),
                        title = request.title,
                        interactionSource = photoInteraction,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("enlarged_photo_${request.itemId}_0")
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp)
                        .size(48.dp)
                        .testTag("photo_preview_close_button")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(colors.pureBlack.copy(alpha = 0.35f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close_photo_preview),
                            tint = colors.pureWhite,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewPhotoItem(
    encodedPhoto: String,
    title: String,
    interactionSource: MutableInteractionSource,
    modifier: Modifier = Modifier
) {
    val colors = LocalRelationColors.current
    val bitmap = remember(encodedPhoto) {
        ImageCompressionHelper.decodeBase64ToBitmap(encodedPhoto)?.asImageBitmap()
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = {}
        )
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = stringResource(R.string.cd_enlarged_photo, title),
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = title,
                tint = colors.pureWhite,
                modifier = Modifier.size(72.dp)
            )
        }
    }
}
