package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.HomeWork
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.RoomService
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ImageCompressionHelper
import com.example.data.detectLinkPlatformLabel
import com.example.data.normalizeExternalUrl
import com.example.ui.theme.LocalRelationColors
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val CategoryBadgeYellow = Color(0xFFFACC15)
private val CategoryBadgeText = Color(0xFF111111)

const val PUBLICATION_CAROUSEL_AUTO_ADVANCE_MS = 3_000L
private const val PUBLICATION_CAROUSEL_VIRTUAL_PAGES = 12_000

@Composable
fun rememberPublicationCarouselPagerState(imageCount: Int): PagerState {
    val safeCount = imageCount.coerceAtLeast(1)
    val initialVirtualPage = remember(safeCount) {
        if (safeCount <= 1) {
            0
        } else {
            val mid = PUBLICATION_CAROUSEL_VIRTUAL_PAGES / 2
            mid - (mid % safeCount)
        }
    }
    return key(safeCount) {
        rememberPagerState(
            initialPage = initialVirtualPage,
            pageCount = { if (safeCount <= 1) safeCount else PUBLICATION_CAROUSEL_VIRTUAL_PAGES }
        )
    }
}

fun publicationCarouselSlideIndex(virtualPage: Int, imageCount: Int): Int {
    if (imageCount <= 1) return 0
    return ((virtualPage % imageCount) + imageCount) % imageCount
}

@Composable
fun AutoScrollPublicationPagerEffect(
    pagerState: PagerState,
    imageCount: Int,
    intervalMs: Long = PUBLICATION_CAROUSEL_AUTO_ADVANCE_MS
) {
    if (imageCount <= 1) return

    var isUserDragging by remember(pagerState) { mutableStateOf(false) }

    LaunchedEffect(pagerState) {
        pagerState.interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is DragInteraction.Start -> isUserDragging = true
                is DragInteraction.Stop, is DragInteraction.Cancel -> isUserDragging = false
            }
        }
    }

    LaunchedEffect(pagerState, imageCount, isUserDragging) {
        if (!isUserDragging) {
            while (true) {
                delay(intervalMs)
                if (!pagerState.isScrollInProgress) {
                    val nextPage = if (pagerState.currentPage + 1 < pagerState.pageCount) {
                        pagerState.currentPage + 1
                    } else {
                        val mid = PUBLICATION_CAROUSEL_VIRTUAL_PAGES / 2
                        mid - (mid % imageCount)
                    }
                    pagerState.animateScrollToPage(
                        page = nextPage,
                        animationSpec = tween(
                            durationMillis = 450,
                            easing = FastOutSlowInEasing
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun PublicationCategoryBadgePill(
    label: String,
    modifier: Modifier = Modifier
) {
    if (label.isBlank()) return
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = CategoryBadgeYellow,
        shadowElevation = 2.dp,
        modifier = modifier
    ) {
        Text(
            text = label,
            color = CategoryBadgeText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp
            ),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun PublicationDetailPhotoCarousel(
    photos: List<String>,
    contentDescription: String,
    categoryBadgeLabel: String,
    onOpenPhotoPreview: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
    photoHeight: Dp = 215.dp,
    topRightBadge: (@Composable () -> Unit)? = null,
    photoTestTagPrefix: String? = null
) {
    val colors = LocalRelationColors.current
    if (photos.isEmpty()) return

    val hasMultiple = photos.size > 1
    val pagerState = if (hasMultiple) rememberPublicationCarouselPagerState(photos.size) else null
    val hostView = LocalView.current
    val photoBottomOnScreenPxState = remember { androidx.compose.runtime.mutableIntStateOf(0) }

    if (pagerState != null) {
        AutoScrollPublicationPagerEffect(
            pagerState = pagerState,
            imageCount = photos.size
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(photoHeight)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.searchBarBg)
            .onGloballyPositioned { coords ->
                val scr = IntArray(2)
                val win = IntArray(2)
                hostView.getLocationOnScreen(scr)
                hostView.getLocationInWindow(win)
                val windowOriginOnScreenY = scr[1] - win[1]
                photoBottomOnScreenPxState.intValue =
                    coords.boundsInWindow().bottom.roundToInt() + windowOriginOnScreenY
            }
    ) {
        if (pagerState != null) {
            val pagerTag = if (photoTestTagPrefix != null) {
                "${photoTestTagPrefix}_pager"
            } else {
                "publication_detail_photo_pager"
            }
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = true,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag(pagerTag)
            ) { virtualPage ->
                val slideIndex = publicationCarouselSlideIndex(virtualPage, photos.size)
                val encoded = photos[slideIndex]
                val bitmap = remember(encoded) {
                    ImageCompressionHelper.decodeBase64ToBitmap(encoded)?.asImageBitmap()
                }
                if (bitmap != null) {
                    val baseModifier = Modifier
                        .fillMaxSize()
                        .clickable {
                            onOpenPhotoPreview(slideIndex, photoBottomOnScreenPxState.intValue)
                        }
                    Image(
                        bitmap = bitmap,
                        contentDescription = contentDescription,
                        contentScale = ContentScale.Crop,
                        modifier = if (photoTestTagPrefix != null) {
                            baseModifier.testTag("${photoTestTagPrefix}_$slideIndex")
                        } else {
                            baseModifier
                        }
                    )
                }
            }
        } else {
            val encoded = photos.first()
            val bitmap = remember(encoded) {
                ImageCompressionHelper.decodeBase64ToBitmap(encoded)?.asImageBitmap()
            }
            if (bitmap != null) {
                val baseModifier = Modifier
                    .fillMaxSize()
                    .clickable { onOpenPhotoPreview(0, photoBottomOnScreenPxState.intValue) }
                Image(
                    bitmap = bitmap,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = if (photoTestTagPrefix != null) {
                        baseModifier.testTag("${photoTestTagPrefix}_0")
                    } else {
                        baseModifier
                    }
                )
            }
        }

        if (categoryBadgeLabel.isNotBlank()) {
            PublicationCategoryBadgePill(
                label = categoryBadgeLabel,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            )
        }

        if (topRightBadge != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            ) {
                topRightBadge()
            }
        }

        if (pagerState != null) {
            val activeSlideIndex = publicationCarouselSlideIndex(pagerState.currentPage, photos.size)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp)
            ) {
                repeat(photos.size) { idx ->
                    val isActive = activeSlideIndex == idx
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                if (isActive) Color(0xFF93C5FD)
                                else Color(0xFFE879F9).copy(alpha = 0.72f)
                            )
                    )
                }
            }
        }
    }
}

@Composable
fun PublicationDetailHeaderBlock(
    title: String,
    modifier: Modifier = Modifier,
    categoryBadgeWhenNoPhoto: String = "",
    pricePrefix: String = "",
    priceValue: String = "",
    priceTestTag: String? = null,
    highlightSubtitle: String = "",
    ownerName: String = "",
    trailingHeaderAction: (@Composable () -> Unit)? = null
) {
    val colors = LocalRelationColors.current
    Column(
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        if (categoryBadgeWhenNoPhoto.isNotBlank()) {
            PublicationCategoryBadgePill(
                label = categoryBadgeWhenNoPhoto,
                modifier = Modifier.padding(bottom = 3.dp)
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = title,
                color = colors.boutiqueNavy,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    lineHeight = 25.sp
                ),
                modifier = Modifier.weight(1f)
            )
            if (trailingHeaderAction != null) {
                trailingHeaderAction()
            }
        }

        if (priceValue.isNotBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (pricePrefix.isNotBlank()) {
                    Text(
                        text = pricePrefix,
                        color = colors.cardSubtitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            lineHeight = 22.sp
                        )
                    )
                }
                val priceModifier = if (priceTestTag != null) {
                    Modifier.testTag(priceTestTag)
                } else {
                    Modifier
                }
                Text(
                    text = priceValue,
                    color = colors.brandOrange,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        lineHeight = 22.sp
                    ),
                    modifier = priceModifier
                )
            }
        }

        if (highlightSubtitle.isNotBlank()) {
            Text(
                text = highlightSubtitle,
                color = colors.brandOrange,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    lineHeight = 20.sp
                )
            )
        }

        if (ownerName.isNotBlank()) {
            Text(
                text = ownerName,
                color = colors.cardSubtitle,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    lineHeight = 18.sp
                )
            )
        }
    }
}

@Composable
fun PublicationDetailIconRow(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    if (value.isBlank()) return
    val colors = LocalRelationColors.current
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp)
        )
        Text(
            text = buildAnnotatedString {
                if (label.isNotBlank()) {
                    withStyle(SpanStyle(color = colors.inkBlack, fontWeight = FontWeight.Bold)) {
                        append(label)
                        append(" : ")
                    }
                }
                withStyle(SpanStyle(color = colors.inkBlack, fontWeight = FontWeight.Medium)) {
                    append(value)
                }
            },
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 13.5.sp,
                lineHeight = 19.sp
            )
        )
    }
}

@Composable
fun PublicationDetailIconSection(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    body: String,
    modifier: Modifier = Modifier
) {
    if (body.isBlank()) return
    val colors = LocalRelationColors.current
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (title.endsWith(":")) title else "$title :",
                color = colors.inkBlack,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    lineHeight = 18.sp
                )
            )
        }
        Text(
            text = body,
            color = Color(0xFF1F2937),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 13.5.sp,
                lineHeight = 19.sp
            )
        )
    }
}

@Composable
fun rememberExtraDetailIconAndTint(key: String): Pair<ImageVector, Color> {
    val colors = LocalRelationColors.current
    val normalized = key.lowercase()
    return when {
        normalized.contains("localisation") ||
            normalized.contains("lieu") ||
            normalized.contains("adresse") ||
            normalized.contains("quartier") ||
            normalized.contains("ville") -> Icons.Rounded.LocationOn to colors.locationPinRed
        normalized.contains("service") ||
            normalized.contains("équipement") ||
            normalized.contains("equipement") ||
            normalized.contains("commodit") -> Icons.Rounded.RoomService to colors.brandOrange
        normalized.contains("caract") ||
            normalized.contains("détail") ||
            normalized.contains("detail") ||
            normalized.contains("surface") ||
            normalized.contains("superficie") ||
            normalized.contains("chambre") ||
            normalized.contains("pièce") ||
            normalized.contains("piece") ||
            normalized.contains("capacit") -> Icons.Rounded.Tune to colors.boutiqueBlue
        normalized.contains("type") ||
            normalized.contains("bien") ||
            normalized.contains("modèle") ||
            normalized.contains("modele") -> Icons.Rounded.HomeWork to colors.boutiqueBlue
        normalized.contains("tarif") ||
            normalized.contains("prix") ||
            normalized.contains("budget") -> Icons.Rounded.Payments to colors.brandOrange
        normalized.contains("horaire") ||
            normalized.contains("dispo") ||
            normalized.contains("durée") ||
            normalized.contains("duree") -> Icons.Rounded.Schedule to colors.greenPrimary
        normalized.contains("marque") ||
            normalized.contains("état") ||
            normalized.contains("etat") -> Icons.Rounded.CheckCircle to colors.greenPrimary
        normalized.contains("compét") ||
            normalized.contains("outil") ||
            normalized.contains("matériel") -> Icons.Rounded.Build to colors.boutiqueNavy
        else -> Icons.Rounded.Info to colors.boutiqueBlue
    }
}

@Composable
fun PublicationContactIconsRow(
    showMessage: Boolean,
    onMessageClick: () -> Unit,
    showCallAndWhatsapp: Boolean,
    onCallClick: () -> Unit,
    onWhatsappClick: () -> Unit,
    websiteUrl: String?,
    locationUrl: String?,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
    messageTestTag: String = "detail_contact_message_button",
    callTestTag: String = "detail_contact_call_button",
    whatsappTestTag: String = "detail_contact_whatsapp_button",
    websiteTestTag: String = "detail_contact_website_button",
    locationTestTag: String = "detail_contact_location_button",
    messageContentDescription: String = stringResource(R.string.cd_contact_message),
    callContentDescription: String = stringResource(R.string.cd_contact_call),
    whatsappContentDescription: String = stringResource(R.string.cd_contact_whatsapp)
) {
    val colors = LocalRelationColors.current
    val normalizedWebsite = remember(websiteUrl) {
        websiteUrl?.let { normalizeExternalUrl(it) }
    }
    val normalizedLocation = remember(locationUrl) {
        locationUrl?.let { normalizeExternalUrl(it) }
    }
    val websiteLabel = remember(normalizedWebsite) {
        normalizedWebsite?.let { detectLinkPlatformLabel(it) }.orEmpty()
    }

    val hasAnyAction = showMessage ||
        showCallAndWhatsapp ||
        normalizedWebsite != null ||
        normalizedLocation != null
    if (!hasAnyAction) return

    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        modifier = modifier.fillMaxWidth()
    ) {
        if (showMessage) {
            ContactCircleActionItem(
                caption = stringResource(R.string.contact_caption_message),
                contentDescription = messageContentDescription,
                onClick = onMessageClick,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .testTag(messageTestTag)
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.pureBlack,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Email,
                            contentDescription = messageContentDescription,
                            tint = colors.pureWhite,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        if (showCallAndWhatsapp) {
            ContactCircleActionItem(
                caption = stringResource(R.string.contact_caption_call),
                contentDescription = callContentDescription,
                onClick = onCallClick,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .testTag(callTestTag)
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.pureBlack,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = callContentDescription,
                            tint = colors.pureWhite,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            ContactCircleActionItem(
                caption = stringResource(R.string.contact_caption_whatsapp),
                contentDescription = whatsappContentDescription,
                onClick = onWhatsappClick,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .testTag(whatsappTestTag)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.whatsappGreen,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.size(28.dp)) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val r = size.minDimension * 0.40f
                            val tailPath = Path().apply {
                                moveTo(cx - r * 0.72f, cy + r * 0.65f)
                                lineTo(cx - r * 0.96f, cy + r * 1.02f)
                                lineTo(cx - r * 0.34f, cy + r * 0.90f)
                            }
                            drawCircle(
                                color = Color.White,
                                radius = r,
                                center = androidx.compose.ui.geometry.Offset(cx, cy),
                                style = Stroke(width = 2.2.dp.toPx())
                            )
                            drawPath(
                                path = tailPath,
                                color = Color.White,
                                style = Stroke(
                                    width = 2.2.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = whatsappContentDescription,
                            tint = colors.pureWhite,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }

        if (normalizedWebsite != null) {
            ContactCircleActionItem(
                caption = stringResource(R.string.contact_caption_internet),
                contentDescription = websiteLabel.ifBlank {
                    stringResource(R.string.detail_visit_link)
                },
                onClick = { onOpenUrl(normalizedWebsite) },
                modifier = Modifier
                    .weight(1f, fill = false)
                    .testTag(websiteTestTag)
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.pureBlack,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = websiteLabel.ifBlank {
                                stringResource(R.string.detail_visit_link)
                            },
                            tint = colors.pureWhite,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                }
            }
        }

        if (normalizedLocation != null) {
            val locationCd = stringResource(R.string.detail_view_location)
            ContactCircleActionItem(
                caption = stringResource(R.string.contact_caption_location),
                contentDescription = locationCd,
                onClick = { onOpenUrl(normalizedLocation) },
                modifier = Modifier
                    .weight(1f, fill = false)
                    .testTag(locationTestTag)
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.pureBlack,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = locationCd,
                            tint = colors.pureWhite,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactCircleActionItem(
    caption: String,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconBox: @Composable () -> Unit
) {
    val colors = LocalRelationColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier
            .widthIn(min = 54.dp, max = 74.dp)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 2.dp)
    ) {
        iconBox()
        Text(
            text = caption,
            color = colors.inkBlack,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )
        )
    }
}
