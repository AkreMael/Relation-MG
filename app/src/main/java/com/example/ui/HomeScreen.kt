@file:OptIn(ExperimentalFoundationApi::class)

package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.example.R
import com.example.data.BoostAdPlatform
import com.example.data.Conversation
import com.example.data.ImageCompressionHelper
import com.example.data.MenuImageSlot
import com.example.data.ModerationStatus
import com.example.data.PartnerPublicProfile
import com.example.data.ProfessionalStudyProfile
import com.example.data.PublicationBoostPayload
import com.example.data.PublicationWhatsappSharePayload
import com.example.data.ServiceProvider
import com.example.data.WorkerProviderTargetType
import com.example.data.isExpired
import com.example.data.rememberCurrentEpochMs
import com.example.data.toWhatsappSharePayload
import com.example.ui.components.BackPillButton
import com.example.ui.components.DeleteProviderConfirmationDialog
import com.example.ui.components.ExpiredPublicationDeleteConfirmationDialog
import com.example.ui.components.IndependentPhotoPreviewWindow
import com.example.ui.components.LocalIsNightBlueFormBackdrop
import com.example.ui.components.MenuTitleAudioPlayer
import com.example.ui.components.OptionalLabel
import com.example.ui.components.OptionalPartnerSelectorSection
import com.example.ui.components.PageBackdropStyle
import com.example.ui.components.PageContainer
import com.example.ui.components.PeachDropdownField
import com.example.ui.components.PeachTextField
import com.example.ui.components.PhotoDropzoneAndGrid
import com.example.ui.components.PhotoPreviewRequest
import com.example.ui.components.ProfessionalStudyMenuBanner
import com.example.ui.components.ProviderDetailSheet
import com.example.ui.components.ProviderPresentationCard
import com.example.ui.components.ProviderSearchBar
import com.example.ui.components.PublicationExpiredOwnerOverlay
import com.example.ui.components.PublicationExpiredPublicOverlay
import com.example.ui.components.RequiredLabel
import com.example.ui.components.ResubmitBanner
import com.example.ui.components.SmallWhiteAudioIcon
import com.example.ui.components.UserModerationStatusCard
import com.example.ui.components.nightBlueFormGradientBrush
import com.example.ui.theme.LocalRelationColors
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private enum class RevealDirection {
    FADE_UP,
    FROM_LEFT,
    SCALE_FADE
}

@Stable
private class ViewportBoundsState {
    var top by mutableFloatStateOf(0f)
    var bottom by mutableFloatStateOf(0f)
}

@Composable
private fun ScrollRevealBox(
    viewportBounds: ViewportBoundsState,
    direction: RevealDirection,
    modifier: Modifier = Modifier,
    initiallyVisible: Boolean = false,
    forceVisible: Boolean = false,
    content: @Composable () -> Unit
) {
    var isVisible by remember { mutableStateOf(initiallyVisible || forceVisible) }
    var itemTopPx by remember { mutableFloatStateOf(0f) }
    var itemBottomPx by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val slideLeftOffsetPx = remember(density) { with(density) { -24.dp.toPx() } }
    val slideUpOffsetPx = remember(density) { with(density) { 16.dp.toPx() } }

    fun evaluateVisibility(top: Float, bottom: Float, vBottom: Float) {
        if (isVisible) return
        if (vBottom > 0f && bottom > top && top < vBottom + 48f) {
            isVisible = true
        }
    }

    LaunchedEffect(forceVisible) {
        if (forceVisible) {
            isVisible = true
        }
    }

    LaunchedEffect(viewportBounds.top, viewportBounds.bottom) {
        evaluateVisibility(itemTopPx, itemBottomPx, viewportBounds.bottom)
    }

    // Safety fallback: never leave any section stuck invisible if layout callback timing was skipped
    LaunchedEffect(Unit) {
        delay(350L)
        if (!isVisible && (viewportBounds.bottom <= viewportBounds.top || itemTopPx < viewportBounds.bottom + 80f)) {
            isVisible = true
        }
    }

    val progress by animateFloatAsState(
        targetValue = if (isVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "scroll_reveal_progress"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                val top = coords.positionInRoot().y
                val bottom = top + coords.size.height
                itemTopPx = top
                itemBottomPx = bottom
                evaluateVisibility(top, bottom, viewportBounds.bottom)
            }
            .graphicsLayer {
                alpha = progress
                val inverse = 1f - progress
                when (direction) {
                    RevealDirection.FROM_LEFT -> {
                        translationX = slideLeftOffsetPx * inverse
                    }
                    RevealDirection.FADE_UP -> {
                        translationY = slideUpOffsetPx * inverse
                    }
                    RevealDirection.SCALE_FADE -> {
                        val s = 0.97f + (0.03f * progress)
                        scaleX = s
                        scaleY = s
                        translationY = (slideUpOffsetPx * 0.6f) * inverse
                    }
                }
            }
    ) {
        content()
    }
}

@Composable
private fun AnimatedClickableApercuBanner(
    onClick: () -> Unit,
    testTag: String,
    customBannerBase64: String? = null,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val maxShakePx = remember(density) { with(density) { 4.dp.toPx() } }
    val shakeX = remember { Animatable(0f) }
    val shakeRot = remember { Animatable(0f) }
    val popScale = remember { Animatable(1f) }
    val customBitmap = remember(customBannerBase64) {
        if (!customBannerBase64.isNullOrBlank()) {
            ImageCompressionHelper.decodeBase64ToBitmap(customBannerBase64)?.asImageBitmap()
        } else {
            null
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(5000L)
            launch {
                popScale.animateTo(1.022f, animationSpec = tween(140, easing = FastOutSlowInEasing))
                popScale.animateTo(1f, animationSpec = tween(280, easing = FastOutSlowInEasing))
            }
            launch {
                shakeRot.animateTo(-1.2f, tween(70))
                shakeRot.animateTo(1.2f, tween(80))
                shakeRot.animateTo(-0.8f, tween(80))
                shakeRot.animateTo(0.8f, tween(80))
                shakeRot.animateTo(0f, tween(90))
            }
            shakeX.animateTo(-maxShakePx, tween(70))
            shakeX.animateTo(maxShakePx, tween(80))
            shakeX.animateTo(-maxShakePx * 0.6f, tween(80))
            shakeX.animateTo(maxShakePx * 0.6f, tween(80))
            shakeX.animateTo(0f, tween(90))
        }
    }

    val imageModifier = modifier
        .fillMaxWidth()
        .graphicsLayer {
            translationX = shakeX.value
            rotationZ = shakeRot.value
            scaleX = popScale.value
            scaleY = popScale.value
        }
        .clip(RoundedCornerShape(4.dp))
        .clickable(onClick = onClick)
        .testTag(testTag)

    if (customBitmap != null) {
        Image(
            bitmap = customBitmap,
            contentDescription = stringResource(R.string.cd_apercu_banner),
            contentScale = ContentScale.FillWidth,
            modifier = imageModifier
        )
    } else {
        Image(
            painter = painterResource(R.drawable.banner_apercu),
            contentDescription = stringResource(R.string.cd_apercu_banner),
            contentScale = ContentScale.FillWidth,
            modifier = imageModifier
        )
    }
}

private const val HERO_CAROUSEL_VIRTUAL_PAGES = 3_000
private const val HERO_CAROUSEL_AUTO_ADVANCE_MS = 3_500L

@Composable
private fun TopHeroBannerCarousel(
    coverBase64s: List<String?> = listOf(null, null, null),
    modifier: Modifier = Modifier
) {
    val bannerItems = listOf(
        R.drawable.hero_banner_1 to stringResource(R.string.cd_hero_banner_1),
        R.drawable.hero_banner_2 to stringResource(R.string.cd_hero_banner_2),
        R.drawable.hero_banner_3 to stringResource(R.string.cd_hero_banner_3)
    )
    val customCoverBitmaps = remember(coverBase64s) {
        bannerItems.indices.map { idx ->
            val raw = coverBase64s.getOrNull(idx)
            if (!raw.isNullOrBlank()) {
                ImageCompressionHelper.decodeBase64ToBitmap(raw)?.asImageBitmap()
            } else {
                null
            }
        }
    }
    val initialVirtualPage = remember { HERO_CAROUSEL_VIRTUAL_PAGES / 2 } // divisible by 3 -> slide 0
    val pagerState = rememberPagerState(
        initialPage = initialVirtualPage,
        pageCount = { HERO_CAROUSEL_VIRTUAL_PAGES }
    )

    var isUserDragging by remember { mutableStateOf(false) }
    LaunchedEffect(pagerState) {
        pagerState.interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is DragInteraction.Start -> isUserDragging = true
                is DragInteraction.Stop, is DragInteraction.Cancel -> isUserDragging = false
            }
        }
    }

    LaunchedEffect(isUserDragging) {
        if (!isUserDragging) {
            while (true) {
                delay(HERO_CAROUSEL_AUTO_ADVANCE_MS)
                pagerState.animateScrollToPage(
                    page = pagerState.currentPage + 1,
                    animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    val activeSlideIndex = ((pagerState.currentPage % bannerItems.size) + bannerItems.size) % bannerItems.size

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .background(Color(0xFF040A1E))
            .testTag("hero_banner_carousel")
    ) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = true,
            modifier = Modifier.fillMaxSize()
        ) { virtualPage ->
            val slideIndex = ((virtualPage % bannerItems.size) + bannerItems.size) % bannerItems.size
            val (drawableRes, contentDesc) = bannerItems[slideIndex]
            val customBitmap = customCoverBitmaps.getOrNull(slideIndex)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF040A1E))
            ) {
                if (customBitmap != null) {
                    Image(
                        bitmap = customBitmap,
                        contentDescription = contentDesc,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("hero_banner_slide_$slideIndex")
                    )
                } else {
                    Image(
                        painter = painterResource(drawableRes),
                        contentDescription = contentDesc,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("hero_banner_slide_$slideIndex")
                    )
                }
            }
        }

        Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.35f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
                .testTag("hero_banner_dots")
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                repeat(bannerItems.size) { index ->
                    val isSelected = index == activeSlideIndex
                    Box(
                        modifier = Modifier
                            .size(width = if (isSelected) 18.dp else 6.dp, height = 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) Color.White else Color.White.copy(alpha = 0.45f)
                            )
                    )
                }
            }
        }
    }
}

@Composable
fun HomeScreen(
    uiState: FormUiState,
    unreadCount: Int,
    scrollRequests: Flow<FormFieldKey>,
    onNavigateToApercu: () -> Unit,
    onNavigateToInbox: () -> Unit,
    onNavigateToBoutique: () -> Unit,
    onNavigateToPartnersDirectory: () -> Unit = {},
    onOpenProfile: () -> Unit,
    onNomChange: (String) -> Unit,
    onVilleChange: (String) -> Unit,
    onWhatsappChange: (String) -> Unit,
    onDomaineSelect: (String) -> Unit,
    onMetierChange: (String) -> Unit,
    onExperienceSelect: (String) -> Unit,
    onDispoSelect: (String) -> Unit,
    onZoneSelect: (String, String) -> Unit,
    onZoneAutreChange: (String) -> Unit,
    onPresentationChange: (String) -> Unit,
    onPickPhotos: () -> Unit,
    onRemovePhoto: (Int) -> Unit,
    onOpportuniteChange: (String) -> Unit,
    onSubmitClick: (String) -> Unit,
    onLocationLinkChange: (String) -> Unit = {},
    onSocialLinkChange: (String) -> Unit = {},
    onOpenExternalUrl: (String) -> Unit = {},
    onCancelEditRefusedProvider: () -> Unit = {},
    publicPartnersState: StreamUiState<List<PartnerPublicProfile>> = StreamUiState.Success(emptyList()),
    onSelectWorkerPartner: (PartnerPublicProfile) -> Unit = {},
    onClearWorkerPartner: () -> Unit = {},
    currentUserId: String = "",
    excludedPartnerIds: Set<String> = emptySet(),
    providersState: StreamUiState<List<ServiceProvider>> = StreamUiState.Success(emptyList()),
    conversations: List<Conversation> = emptyList(),
    isSendingMessage: Boolean = false,
    myProviders: List<ServiceProvider> = emptyList(),
    publicPartners: List<PartnerPublicProfile> = emptyList(),
    onOpenPartner: (String) -> Unit = {},
    onOpenConversation: (String) -> Unit = {},
    onToggleOnline: (ServiceProvider) -> Unit = {},
    onDeleteProvider: (ServiceProvider) -> Unit = {},
    onSendServiceRequest: (ServiceProvider, String, () -> Unit) -> Unit = { _, _, _ -> },
    onResubmitRefusedProvider: (ServiceProvider) -> Unit = {},
    onNavigateToProfessionalStudy: () -> Unit = {},
    onWorkerRelativeNomChange: (String) -> Unit = {},
    onWorkerRelativeVilleChange: (String) -> Unit = {},
    onWorkerRelativeWhatsappChange: (String) -> Unit = {},
    onOpenSelfWorkerForm: () -> Unit = {},
    onOpenRelativeWorkerForm: () -> Unit = {},
    onCloseWorkerFormPopup: () -> Unit = {},
    onWorkerIncludeWhatsappChange: (Boolean) -> Unit = {},
    onRelativeWhatsappSourceChange: (RelativeWhatsappSource) -> Unit = {},
    onRelativeWhatsappCustomNumberChange: (String) -> Unit = {},
    onCallOwner: (String) -> Unit = {},
    onOpenWhatsapp: (String) -> Unit = {},
    menuImages: Map<MenuImageSlot, String> = emptyMap(),
    onOpenWhatsappWithTitle: ((phone: String, publicationTitle: String) -> Unit)? = null,
    onOpenWhatsappPublication: ((PublicationWhatsappSharePayload) -> Unit)? = null,
    onUpdateProviderDescriptions: ((providerId: String, presentation: String, opportunite: String, onResult: (Boolean) -> Unit) -> Unit)? = null,
    onBoostFeedback: (String) -> Unit = {},
    onOpenBoostForm: ((PublicationBoostPayload, BoostAdPlatform) -> Unit)? = null
) {
    val colors = LocalRelationColors.current
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val viewportBounds = remember { ViewportBoundsState() }
    var showOfferPromoDialog by remember { mutableStateOf(false) }
    var showSelfAlreadyOnlineDialog by remember { mutableStateOf(false) }
    var isChoicesExpanded by rememberSaveable {
        mutableStateOf(
            uiState.isWorkerChoicesExpanded ||
                uiState.isWorkerFormPopupOpen ||
                uiState.invalidFields.isNotEmpty()
        )
    }
    var providerSearchQuery by rememberSaveable { mutableStateOf("") }
    var selectedProvider by remember { mutableStateOf<ServiceProvider?>(null) }
    var editedProviderDescriptions by remember { mutableStateOf<Map<String, Pair<String, String>>>(emptyMap()) }
    var openRequestComposerOnSheet by remember { mutableStateOf(false) }
    var providerPendingDelete by remember { mutableStateOf<ServiceProvider?>(null) }
    var activePhotoPreview by remember { mutableStateOf<PhotoPreviewRequest?>(null) }
    val nowMs = rememberCurrentEpochMs()

    val requesters = remember {
        FormFieldKey.entries.associateWith { BringIntoViewRequester() }
    }

    LaunchedEffect(uiState.editingProviderId, uiState.isWorkerFormPopupOpen) {
        if (uiState.editingProviderId != null || uiState.isWorkerFormPopupOpen) {
            isChoicesExpanded = true
        }
    }

    LaunchedEffect(uiState.invalidFields) {
        if (uiState.invalidFields.isNotEmpty()) {
            isChoicesExpanded = true
        }
    }

    val showScrollToTop by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 280
        }
    }

    val formArrowRotation by animateFloatAsState(
        targetValue = if (isChoicesExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "form_arrow_rotation"
    )

    val domaineOptions = stringArrayResource(R.array.domaine_options).toList()
    val experienceOptions = stringArrayResource(R.array.experience_options).toList()
    val dispoOptions = stringArrayResource(R.array.dispo_options).toList()
    val zoneOptions = stringArrayResource(R.array.zone_options).toList()
    val zoneOtherTrigger = stringResource(R.string.zone_other_trigger)
    val scrollToTopDesc = stringResource(R.string.cd_scroll_to_top)

    PageContainer(
        bottomBackdropRes = R.drawable.bg_orange_menu,
        bottomBackdropAlpha = 0.42f,
        bottomBackdropOverlayBottomAlpha = 0.15f,
        bottomBackdropHeightFraction = 0.52f,
        bottomBackdropTag = "menu_orange_bottom_backdrop",
        backdropStyle = PageBackdropStyle.MENU_BOTTOM_BLUE
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    val top = coords.positionInRoot().y
                    viewportBounds.top = top
                    viewportBounds.bottom = top + coords.size.height
                }
        ) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(bottom = 88.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    .testTag("home_lazy_column")
            ) {
                // Index 0: Hero carousel
                item(key = "home_hero_carousel") {
                    ScrollRevealBox(
                        viewportBounds = viewportBounds,
                        direction = RevealDirection.SCALE_FADE,
                        initiallyVisible = true
                    ) {
                        TopHeroBannerCarousel(
                            coverBase64s = listOf(
                                menuImages[MenuImageSlot.COVER_1],
                                menuImages[MenuImageSlot.COVER_2],
                                menuImages[MenuImageSlot.COVER_3]
                            )
                        )
                    }
                }

                // Index 1: Top bar, title, Aperçu banner, marquee, promo/partnership carousel
                item(key = "home_top_header_and_banners") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))

                        val selfieBitmap = remember(uiState.selfiePhotoBase64) {
                            if (uiState.selfiePhotoBase64.isBlank()) {
                                null
                            } else {
                                ImageCompressionHelper.decodeBase64ToBitmap(uiState.selfiePhotoBase64)
                            }
                        }

                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val isCompactTopRow = maxWidth < 345.dp
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(if (isCompactTopRow) 6.dp else 8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    onClick = onOpenProfile,
                                    shape = CircleShape,
                                    color = colors.pureWhite,
                                    border = BorderStroke(2.dp, colors.pureWhite),
                                    shadowElevation = 4.dp,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("home_profile_button")
                                ) {
                                    if (selfieBitmap != null) {
                                        Image(
                                            bitmap = selfieBitmap.asImageBitmap(),
                                            contentDescription = stringResource(R.string.cd_open_profile),
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                        )
                                    } else {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AccountCircle,
                                                contentDescription = stringResource(R.string.cd_open_profile),
                                                tint = colors.brandOrange,
                                                modifier = Modifier.size(34.dp)
                                            )
                                        }
                                    }
                                }

                                BoutiqueMenuActionButton(
                                    onClick = onNavigateToBoutique,
                                    compact = isCompactTopRow,
                                    modifier = Modifier.weight(1f)
                                )

                                InboxPillButton(
                                    unreadCount = unreadCount,
                                    onClick = onNavigateToInbox,
                                    iconTint = colors.chatIconDark,
                                    showBubbleDots = true,
                                    compact = isCompactTopRow,
                                    modifier = Modifier.testTag("home_inbox_button")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        ScrollRevealBox(
                            viewportBounds = viewportBounds,
                            direction = RevealDirection.FADE_UP,
                            initiallyVisible = true
                        ) {
                            val titleText = buildAnnotatedString {
                                withStyle(SpanStyle(color = colors.pureWhite)) {
                                    append(stringResource(R.string.brand_relation))
                                }
                                append(" ")
                                withStyle(SpanStyle(color = colors.pureBlack)) {
                                    append(stringResource(R.string.brand_mg))
                                }
                            }
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                val titleFontSize = if (maxWidth < 330.dp) 27.sp else 32.sp
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = titleText,
                                        style = MaterialTheme.typography.displayLarge.copy(
                                            fontSize = titleFontSize,
                                            lineHeight = 36.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = (-0.5).sp
                                        ),
                                        maxLines = 1,
                                        modifier = Modifier
                                            .weight(1f, fill = false)
                                            .testTag("home_brand_title")
                                    )
                                    MenuTitleAudioPlayer(
                                        modifier = Modifier.testTag("home_menu_audio_player")
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        ScrollRevealBox(
                            viewportBounds = viewportBounds,
                            direction = RevealDirection.SCALE_FADE,
                            initiallyVisible = true
                        ) {
                            AnimatedClickableApercuBanner(
                                onClick = onNavigateToApercu,
                                testTag = "banner_apercu_top",
                                customBannerBase64 = menuImages[MenuImageSlot.PROVIDERS_BANNER]
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        ScrollRevealBox(
                            viewportBounds = viewportBounds,
                            direction = RevealDirection.FADE_UP,
                            initiallyVisible = true
                        ) {
                            NewsAnnouncementBlock()
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        ScrollRevealBox(
                            viewportBounds = viewportBounds,
                            direction = RevealDirection.SCALE_FADE,
                            initiallyVisible = true
                        ) {
                            OfferAndPartnershipAlternatingBanner(
                                onOpenOfferPromo = { showOfferPromoDialog = true },
                                onOpenPartnersDirectory = onNavigateToPartnersDirectory,
                                customOfferBannerBase64 = menuImages[MenuImageSlot.SPECIAL_OFFER]
                            )
                        }

                        Spacer(modifier = Modifier.height(28.dp))
                    }
                }

                // Index 2: Personal info selector opening 2 choices (Self vs Relative) + Popup registration form
                item(key = "home_collapsible_form_section") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    ) {
                        if (uiState.editingProviderId != null && !uiState.isWorkerFormPopupOpen) {
                            ResubmitBanner(
                                onCancelClick = onCancelEditRefusedProvider,
                                modifier = Modifier.padding(bottom = 16.dp)
                            )
                        }

                        RequiredLabel(
                            text = stringResource(R.string.section_personal_info),
                            isBig = true
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        val headerBorderColor = when {
                            uiState.invalidFields.isNotEmpty() -> colors.errorBorder
                            isChoicesExpanded -> colors.fieldBorderFocus
                            else -> colors.fieldBorderDefault
                        }
                        Surface(
                            onClick = { isChoicesExpanded = !isChoicesExpanded },
                            shape = RoundedCornerShape(12.dp),
                            color = colors.pureWhite,
                            border = BorderStroke(1.2.dp, headerBorderColor),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("home_form_toggle_header")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.emoji_person),
                                    fontSize = 18.sp,
                                    modifier = Modifier.padding(end = 10.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = uiState.nom.ifBlank { stringResource(R.string.placeholder_nom) },
                                        color = if (uiState.nom.isBlank()) colors.fieldPlaceholder else colors.inkBlack,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            lineHeight = 20.sp
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(1.dp))
                                    Text(
                                        text = if (isChoicesExpanded) {
                                            stringResource(R.string.worker_choices_prompt_close)
                                        } else {
                                            stringResource(R.string.worker_choices_prompt_open)
                                        },
                                        color = if (isChoicesExpanded) colors.greenDark else colors.boutiqueBlue,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = stringResource(R.string.cd_form_toggle),
                                    tint = colors.inkBlack,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .graphicsLayer { rotationZ = formArrowRotation }
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = isChoicesExpanded,
                            enter = expandVertically(
                                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
                            ) + fadeIn(animationSpec = tween(durationMillis = 240)),
                            exit = shrinkVertically(
                                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
                            ) + fadeOut(animationSpec = tween(durationMillis = 180))
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 14.dp)
                                    .testTag("home_worker_choice_container")
                            ) {
                                val hasExpiredSelfProvider = remember(myProviders, nowMs) {
                                    myProviders.any { provider ->
                                        !provider.targetType.equals(
                                            WorkerProviderTargetType.RELATIVE,
                                            ignoreCase = true
                                        ) && provider.isExpired(nowMs)
                                    }
                                }
                                val isSelfOnlineConfirmed = uiState.isSelfWorkerOnlineConfirmed && !hasExpiredSelfProvider
                                val isSelfPending = uiState.isSelfWorkerPendingValidation
                                val isSelfRefused = uiState.isSelfWorkerRefused
                                val isSelfButtonEnabled = !isSelfPending

                                Surface(
                                    onClick = {
                                        if (isSelfOnlineConfirmed) {
                                            showSelfAlreadyOnlineDialog = true
                                        } else {
                                            onOpenSelfWorkerForm()
                                        }
                                    },
                                    enabled = isSelfButtonEnabled,
                                    shape = RoundedCornerShape(16.dp),
                                    color = colors.pureWhite,
                                    border = BorderStroke(
                                        width = 1.5.dp,
                                        color = when {
                                            isSelfOnlineConfirmed -> colors.greenPrimary.copy(alpha = 0.55f)
                                            isSelfPending -> colors.pendingAmberText
                                            isSelfRefused -> colors.errorBorder
                                            else -> colors.brandOrange.copy(alpha = 0.65f)
                                        }
                                    ),
                                    shadowElevation = 4.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 52.dp)
                                        .testTag("choice_self_online_button")
                                ) {
                                    if (isSelfOnlineConfirmed) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = colors.greenPrimary,
                                                shadowElevation = 2.dp,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = 44.dp)
                                                    .testTag("self_already_online_badge")
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.worker_self_already_online),
                                                        color = colors.pureWhite,
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                        style = MaterialTheme.typography.titleSmall.copy(
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontSize = 13.5.sp,
                                                            letterSpacing = 0.3.sp
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.brandOrange.copy(alpha = 0.14f))
                                            ) {
                                                Icon(
                                                    imageVector = if (isSelfPending) {
                                                        Icons.Rounded.Schedule
                                                    } else {
                                                        Icons.Rounded.Person
                                                    },
                                                    contentDescription = null,
                                                    tint = if (isSelfPending) {
                                                        colors.pendingAmberText
                                                    } else {
                                                        colors.brandOrange
                                                    },
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }

                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = stringResource(R.string.worker_choice_self),
                                                    color = colors.inkBlack,
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 15.5.sp
                                                    )
                                                )
                                                Spacer(modifier = Modifier.height(3.dp))
                                                when {
                                                    isSelfPending -> {
                                                        Text(
                                                            text = stringResource(R.string.worker_self_pending_badge),
                                                            color = colors.pendingAmberText,
                                                            style = MaterialTheme.typography.labelMedium.copy(
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 13.sp
                                                            ),
                                                            modifier = Modifier.testTag("self_pending_badge")
                                                        )
                                                    }
                                                    isSelfRefused -> {
                                                        Text(
                                                            text = stringResource(R.string.worker_self_refused_hint),
                                                            color = colors.errorText,
                                                            style = MaterialTheme.typography.bodySmall.copy(
                                                                fontWeight = FontWeight.SemiBold,
                                                                fontSize = 12.5.sp
                                                            )
                                                        )
                                                    }
                                                    else -> {
                                                        Text(
                                                            text = stringResource(R.string.worker_choice_self_subtitle),
                                                            color = colors.cardSubtitle,
                                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp)
                                                        )
                                                    }
                                                }
                                            }

                                            if (!isSelfPending) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                    contentDescription = null,
                                                    tint = colors.brandOrange,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Surface(
                                    onClick = onOpenRelativeWorkerForm,
                                    shape = RoundedCornerShape(16.dp),
                                    color = colors.pureWhite,
                                    border = BorderStroke(1.5.dp, colors.brandOrange.copy(alpha = 0.65f)),
                                    shadowElevation = 4.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 52.dp)
                                        .testTag("choice_relative_online_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(colors.brandOrange.copy(alpha = 0.14f))
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.GroupAdd,
                                                contentDescription = null,
                                                tint = colors.brandOrange,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.worker_choice_relative),
                                                color = colors.inkBlack,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 15.5.sp
                                                )
                                            )
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(
                                                text = stringResource(R.string.worker_choice_relative_subtitle),
                                                color = colors.cardSubtitle,
                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp)
                                            )
                                        }

                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = null,
                                            tint = colors.brandOrange,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(22.dp))
                    }
                }

                // Index 3: Menu banner for standalone Mise en ligne professionnelle – Nouvelle étude page
                item(key = "home_professional_study_section") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        ProfessionalStudyMenuBanner(
                            onClick = onNavigateToProfessionalStudy,
                            customBannerBase64 = menuImages[MenuImageSlot.PROFESSIONAL_STUDY]
                        )
                        Spacer(modifier = Modifier.height(28.dp))
                    }
                }

                // Index 4: Inline Online Providers Section Header + Search Bar
                item(key = "home_providers_section_header") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    ) {
                        val heading = buildAnnotatedString {
                            withStyle(SpanStyle(color = colors.pureBlack)) {
                                append(stringResource(R.string.apercu_title_black))
                            }
                            withStyle(SpanStyle(color = colors.pureWhite)) {
                                append(stringResource(R.string.apercu_title_white))
                            }
                        }
                        Text(
                            text = heading,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 25.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            modifier = Modifier.testTag("home_online_providers_section_header")
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.home_providers_section_subtitle),
                            color = colors.inkBlack,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        ProviderSearchBar(
                            searchQuery = providerSearchQuery,
                            onSearchQueryChange = { providerSearchQuery = it },
                            testTag = "home_providers_search_input"
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                // My pending/refused/expired moderation cards (if any)
                val nonPublicMine = myProviders.filter { it.visibility != "public" }
                val expiredMine = myProviders.filter { it.isExpired(nowMs) }
                if (nonPublicMine.isNotEmpty() || expiredMine.isNotEmpty()) {
                    item(key = "home_my_moderation_header") {
                        Text(
                            text = stringResource(R.string.apercu_my_publications_section),
                            color = colors.pureWhite,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.5.sp
                            ),
                            modifier = Modifier
                                .padding(horizontal = 20.dp)
                                .padding(bottom = 10.dp)
                                .testTag("home_my_moderation_header")
                        )
                    }
                    items(nonPublicMine, key = { "home_mine_${it.id}" }) { provider ->
                        val modStatus = ModerationStatus.fromFirestore(
                            provider.moderationStatus,
                            provider.visibility
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .padding(bottom = 14.dp)
                        ) {
                            UserModerationStatusCard(
                                title = listOf(
                                    provider.nom,
                                    provider.metier.ifBlank { provider.domaine }
                                ).filter { it.isNotBlank() }.joinToString(" · "),
                                subtitle = listOf(provider.ville, provider.zone)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" · "),
                                moderationStatus = modStatus,
                                rejectionReason = provider.rejectionReason,
                                rejectionMessage = provider.rejectionMessage,
                                onRetryClick = {
                                    onResubmitRefusedProvider(provider)
                                    isChoicesExpanded = true
                                },
                                onDeleteClick = { providerPendingDelete = provider },
                                testTagPrefix = "home_my_provider_mod_${provider.id}"
                            )
                        }
                    }
                    items(expiredMine, key = { "home_expired_mine_${it.id}" }) { provider ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .padding(bottom = 14.dp)
                        ) {
                            PublicationExpiredOwnerOverlay(
                                onReactivate = {
                                    onResubmitRefusedProvider(provider)
                                    isChoicesExpanded = true
                                },
                                onRetire = { providerPendingDelete = provider },
                                cornerShape = RoundedCornerShape(20.dp),
                                tagSuffix = "home_mine_${provider.id}"
                            ) {
                                ProviderPresentationCard(
                                    provider = provider,
                                    isMine = true,
                                    onOpenPhotoPreview = { _, _ -> },
                                    onRequestDelete = {},
                                    onShowDetails = {},
                                    onChatClick = {},
                                    onToggleOnline = {},
                                    publicPartners = publicPartners,
                                    onOpenPartner = {},
                                    onWhatsappClick = {},
                                    onCallClick = {}
                                )
                            }
                        }
                    }
                }

                // Online validated providers feed
                when (providersState) {
                    is StreamUiState.Loading -> {
                        item(key = "home_providers_loading") {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp)
                            ) {
                                CircularProgressIndicator(color = colors.pureWhite)
                            }
                        }
                    }
                    is StreamUiState.Error -> {
                        item(key = "home_providers_error") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = colors.pureWhite,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                            ) {
                                Text(
                                    text = providersState.message,
                                    color = colors.errorText,
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.padding(24.dp)
                                )
                            }
                        }
                    }
                    is StreamUiState.Success -> {
                        val cleanQuery = providerSearchQuery.trim().lowercase()
                        val displayProviders = providersState.data.map { p ->
                            val localEdit = editedProviderDescriptions[p.id]
                            if (localEdit != null && (p.presentation != localEdit.first || p.opportunite != localEdit.second)) {
                                p.copy(presentation = localEdit.first, opportunite = localEdit.second)
                            } else {
                                p
                            }
                        }
                        val filtered = if (cleanQuery.isEmpty()) {
                            displayProviders
                        } else {
                            displayProviders.filter { p ->
                                p.nom.lowercase().contains(cleanQuery) ||
                                    p.metier.lowercase().contains(cleanQuery) ||
                                    p.domaine.lowercase().contains(cleanQuery) ||
                                    p.ville.lowercase().contains(cleanQuery) ||
                                    p.zone.lowercase().contains(cleanQuery)
                            }
                        }

                        if (filtered.isEmpty()) {
                            item(key = "home_providers_empty_card") {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = colors.pureWhite,
                                    shadowElevation = 4.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp)
                                        .testTag("home_providers_empty_card")
                                ) {
                                    Text(
                                        text = if (providersState.data.isEmpty()) {
                                            stringResource(R.string.apercu_empty)
                                        } else {
                                            stringResource(R.string.apercu_empty_search)
                                        },
                                        color = colors.cardSubtitle,
                                        textAlign = TextAlign.Center,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = FontWeight.Medium
                                        ),
                                        modifier = Modifier.padding(24.dp)
                                    )
                                }
                            }
                        } else {
                            items(filtered, key = { "home_provider_${it.id}" }) { provider ->
                                val isMine = currentUserId.isNotBlank() && provider.ownerUid == currentUserId
                                val isProviderExpired = provider.isExpired(nowMs)
                                val existingConv = remember(conversations, provider.ownerUid, currentUserId) {
                                    if (currentUserId.isBlank()) null
                                    else conversations.firstOrNull { conv ->
                                        provider.ownerUid in conv.participantUids &&
                                            currentUserId in conv.participantUids
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp)
                                        .padding(bottom = 18.dp)
                                ) {
                                    if (isProviderExpired) {
                                        PublicationExpiredPublicOverlay(
                                            cornerShape = RoundedCornerShape(20.dp),
                                            tagSuffix = "home_pub_${provider.id}"
                                        ) {
                                            ProviderPresentationCard(
                                                provider = provider,
                                                isMine = isMine,
                                                onOpenPhotoPreview = { _, _ -> },
                                                onRequestDelete = {},
                                                onShowDetails = {},
                                                onChatClick = {},
                                                onToggleOnline = {},
                                                publicPartners = publicPartners,
                                                onOpenPartner = {},
                                                onWhatsappClick = {},
                                                onCallClick = {}
                                            )
                                        }
                                    } else {
                                        ProviderPresentationCard(
                                            provider = provider,
                                            isMine = isMine,
                                            onOpenPhotoPreview = { pageIdx, anchorBottomOnScreenPx ->
                                                if (provider.photoDataList.isNotEmpty()) {
                                                    activePhotoPreview = PhotoPreviewRequest(
                                                        itemId = provider.id,
                                                        title = provider.nom,
                                                        photos = provider.photoDataList,
                                                        initialPage = pageIdx,
                                                        anchorBottomOnScreenPx = anchorBottomOnScreenPx
                                                    )
                                                }
                                            },
                                            onRequestDelete = {
                                                if (isMine) {
                                                    providerPendingDelete = provider
                                                }
                                            },
                                            onShowDetails = {
                                                openRequestComposerOnSheet = false
                                                selectedProvider = provider
                                            },
                                            onChatClick = {
                                                if (isMine) {
                                                    onNavigateToInbox()
                                                } else if (existingConv != null) {
                                                    onOpenConversation(existingConv.id)
                                                } else {
                                                    openRequestComposerOnSheet = true
                                                    selectedProvider = provider
                                                }
                                            },
                                            onToggleOnline = { onToggleOnline(provider) },
                                            publicPartners = publicPartners,
                                            onOpenPartner = onOpenPartner,
                                            onWhatsappClick = {
                                                if (onOpenWhatsappPublication != null) {
                                                    onOpenWhatsappPublication(provider.toWhatsappSharePayload())
                                                } else {
                                                    val targetPhone = provider.resolvedWhatsappPhone()
                                                    val pubTitle = provider.metier
                                                        .ifBlank { provider.domaine }
                                                        .ifBlank { provider.nom }
                                                    if (onOpenWhatsappWithTitle != null) {
                                                        onOpenWhatsappWithTitle(targetPhone, pubTitle)
                                                    } else {
                                                        onOpenWhatsapp(targetPhone)
                                                    }
                                                }
                                            },
                                            onCallClick = {
                                                onCallOwner(provider.resolvedWhatsappPhone())
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Floating scroll-to-top button visible whenever user scrolls down
            AnimatedVisibility(
                visible = showScrollToTop,
                enter = fadeIn(tween(200)) + scaleIn(tween(200)),
                exit = fadeOut(tween(180)) + scaleOut(tween(180)),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    .padding(end = 18.dp, bottom = 20.dp)
            ) {
                Surface(
                    onClick = {
                        coroutineScope.launch {
                            listState.animateScrollToItem(0)
                        }
                    },
                    shape = CircleShape,
                    color = colors.pureWhite,
                    border = BorderStroke(1.5.dp, colors.brandOrange),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .size(52.dp)
                        .semantics { contentDescription = scrollToTopDesc }
                        .testTag("home_scroll_to_top_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = scrollToTopDesc,
                            tint = colors.brandOrange,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }

            if (uiState.isWorkerFormPopupOpen) {
                WorkerRegistrationPopupDialog(
                    uiState = uiState,
                    scrollRequests = scrollRequests,
                    requesters = requesters,
                    domaineOptions = domaineOptions,
                    experienceOptions = experienceOptions,
                    dispoOptions = dispoOptions,
                    zoneOptions = zoneOptions,
                    zoneOtherTrigger = zoneOtherTrigger,
                    publicPartnersState = publicPartnersState,
                    currentUserId = currentUserId,
                    excludedPartnerIds = excludedPartnerIds,
                    onClose = onCloseWorkerFormPopup,
                    onCancelEditRefusedProvider = onCancelEditRefusedProvider,
                    onWorkerRelativeNomChange = onWorkerRelativeNomChange,
                    onWorkerRelativeVilleChange = onWorkerRelativeVilleChange,
                    onWorkerRelativeWhatsappChange = onWorkerRelativeWhatsappChange,
                    onDomaineSelect = onDomaineSelect,
                    onMetierChange = onMetierChange,
                    onExperienceSelect = onExperienceSelect,
                    onDispoSelect = onDispoSelect,
                    onZoneSelect = onZoneSelect,
                    onZoneAutreChange = onZoneAutreChange,
                    onPresentationChange = onPresentationChange,
                    onPickPhotos = onPickPhotos,
                    onRemovePhoto = onRemovePhoto,
                    onOpportuniteChange = onOpportuniteChange,
                    onLocationLinkChange = onLocationLinkChange,
                    onSocialLinkChange = onSocialLinkChange,
                    onSelectWorkerPartner = onSelectWorkerPartner,
                    onClearWorkerPartner = onClearWorkerPartner,
                    onIncludeWhatsappChange = onWorkerIncludeWhatsappChange,
                    onRelativeWhatsappSourceChange = onRelativeWhatsappSourceChange,
                    onRelativeWhatsappCustomNumberChange = onRelativeWhatsappCustomNumberChange,
                    onSubmitClick = onSubmitClick
                )
            }

            if (showSelfAlreadyOnlineDialog) {
                AlertDialog(
                    onDismissRequest = { showSelfAlreadyOnlineDialog = false },
                    containerColor = colors.pureWhite,
                    titleContentColor = colors.inkBlack,
                    textContentColor = colors.inkBlack,
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = colors.greenPrimary,
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                text = stringResource(R.string.worker_self_already_online),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.ExtraBold
                                )
                            )
                        }
                    },
                    text = {
                        Text(
                            text = stringResource(R.string.worker_self_already_online_dialog_message),
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 16.sp,
                                lineHeight = 22.sp
                            )
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                showSelfAlreadyOnlineDialog = false
                                val publicList = (providersState as? StreamUiState.Success)?.data.orEmpty()
                                val targetProvider = publicList.firstOrNull { p ->
                                    currentUserId.isNotBlank() &&
                                        p.ownerUid == currentUserId &&
                                        !p.targetType.equals("RELATIVE", ignoreCase = true)
                                } ?: myProviders.firstOrNull { p ->
                                    !p.targetType.equals("RELATIVE", ignoreCase = true) &&
                                        p.visibility == "public"
                                } ?: myProviders.firstOrNull { p ->
                                    !p.targetType.equals("RELATIVE", ignoreCase = true)
                                } ?: publicList.firstOrNull { p ->
                                    currentUserId.isNotBlank() && p.ownerUid == currentUserId
                                }
                                if (targetProvider != null) {
                                    openRequestComposerOnSheet = false
                                    selectedProvider = targetProvider
                                } else {
                                    onNavigateToApercu()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.greenPrimary,
                                contentColor = colors.pureWhite
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("self_view_online_button")
                        ) {
                            Text(
                                text = stringResource(R.string.worker_self_view_online_cta),
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = { showSelfAlreadyOnlineDialog = false },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("self_already_online_close_button")
                        ) {
                            Text(
                                text = stringResource(R.string.apercu_detail_close),
                                color = colors.inkBlack,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    },
                    modifier = Modifier.testTag("self_already_online_dialog")
                )
            }

            if (showOfferPromoDialog) {
                OfferPromoDialog(
                    onDismiss = { showOfferPromoDialog = false }
                )
            }

            val pendingDeleteTarget = providerPendingDelete
            if (pendingDeleteTarget != null) {
                if (pendingDeleteTarget.isExpired(nowMs)) {
                    ExpiredPublicationDeleteConfirmationDialog(
                        onConfirmDelete = {
                            providerPendingDelete = null
                            if (selectedProvider?.id == pendingDeleteTarget.id) {
                                selectedProvider = null
                            }
                            if (activePhotoPreview?.itemId == pendingDeleteTarget.id) {
                                activePhotoPreview = null
                            }
                            onDeleteProvider(pendingDeleteTarget)
                        },
                        onDismiss = { providerPendingDelete = null }
                    )
                } else {
                    DeleteProviderConfirmationDialog(
                        onConfirm = {
                            providerPendingDelete = null
                            if (selectedProvider?.id == pendingDeleteTarget.id) {
                                selectedProvider = null
                            }
                            if (activePhotoPreview?.itemId == pendingDeleteTarget.id) {
                                activePhotoPreview = null
                            }
                            onDeleteProvider(pendingDeleteTarget)
                        },
                        onDismiss = { providerPendingDelete = null }
                    )
                }
            }

            val currentDetail = selectedProvider?.let { sel ->
                val live = (providersState as? StreamUiState.Success)?.data?.firstOrNull { it.id == sel.id }
                    ?: myProviders.firstOrNull { it.id == sel.id }
                    ?: sel
                val localEdit = editedProviderDescriptions[live.id]
                if (localEdit != null && (live.presentation != localEdit.first || live.opportunite != localEdit.second)) {
                    live.copy(presentation = localEdit.first, opportunite = localEdit.second)
                } else {
                    live
                }
            }
            if (currentDetail != null && !currentDetail.isExpired(nowMs)) {
                val existingConv = if (currentUserId.isBlank()) null else {
                    conversations.firstOrNull { conv ->
                        currentDetail.ownerUid in conv.participantUids &&
                            currentUserId in conv.participantUids
                    }
                }
                ProviderDetailSheet(
                    provider = currentDetail,
                    isMine = currentUserId.isNotBlank() && currentDetail.ownerUid == currentUserId,
                    existingConversation = existingConv,
                    initialExpandComposer = openRequestComposerOnSheet,
                    isSendingMessage = isSendingMessage,
                    onDismiss = { selectedProvider = null },
                    onToggleOnline = { onToggleOnline(currentDetail) },
                    onOpenExistingChat = { convId ->
                        selectedProvider = null
                        onOpenConversation(convId)
                    },
                    onSendServiceRequest = { text ->
                        onSendServiceRequest(currentDetail, text) {
                            selectedProvider = null
                        }
                    },
                    onOpenPhotoPreview = { pageIdx, anchorBottomOnScreenPx ->
                        if (currentDetail.photoDataList.isNotEmpty()) {
                            activePhotoPreview = PhotoPreviewRequest(
                                itemId = currentDetail.id,
                                title = currentDetail.nom,
                                photos = currentDetail.photoDataList,
                                initialPage = pageIdx,
                                anchorBottomOnScreenPx = anchorBottomOnScreenPx
                            )
                        }
                    },
                    publicPartners = publicPartners,
                    onOpenPartner = onOpenPartner,
                    onOpenExternalUrl = onOpenExternalUrl,
                    onCallOwner = {
                        onCallOwner(currentDetail.resolvedWhatsappPhone())
                    },
                    onOpenWhatsapp = {
                        if (onOpenWhatsappPublication != null) {
                            onOpenWhatsappPublication(currentDetail.toWhatsappSharePayload())
                        } else {
                            val targetPhone = currentDetail.resolvedWhatsappPhone()
                            val pubTitle = currentDetail.metier
                                .ifBlank { currentDetail.domaine }
                                .ifBlank { currentDetail.nom }
                            if (onOpenWhatsappWithTitle != null) {
                                onOpenWhatsappWithTitle(targetPhone, pubTitle)
                            } else {
                                onOpenWhatsapp(targetPhone)
                            }
                        }
                    },
                    onUpdateDescriptions = onUpdateProviderDescriptions?.let { updater ->
                        { newPres, newOpp, onDone ->
                            updater(currentDetail.id, newPres, newOpp) { ok ->
                                if (ok) {
                                    val cleanPres = newPres.trim()
                                    val cleanOpp = newOpp.trim()
                                    editedProviderDescriptions = editedProviderDescriptions +
                                        (currentDetail.id to (cleanPres to cleanOpp))
                                    selectedProvider = currentDetail.copy(
                                        presentation = cleanPres,
                                        opportunite = cleanOpp
                                    )
                                }
                                onDone(ok)
                            }
                        }
                    },
                    onBoostFeedback = onBoostFeedback,
                    onOpenBoostForm = onOpenBoostForm
                )
            }

            val currentPreview = activePhotoPreview
            if (currentPreview != null && currentPreview.photos.isNotEmpty()) {
                IndependentPhotoPreviewWindow(
                    request = currentPreview,
                    onDismiss = { activePhotoPreview = null }
                )
            }
        }
    }
}

@Composable
fun WorkerFormStandaloneScreen(
    uiState: FormUiState,
    scrollRequests: Flow<FormFieldKey>,
    publicPartnersState: StreamUiState<List<PartnerPublicProfile>>,
    currentUserId: String,
    excludedPartnerIds: Set<String>,
    onBack: () -> Unit,
    onCancelEditRefusedProvider: () -> Unit,
    onWorkerRelativeNomChange: (String) -> Unit,
    onWorkerRelativeVilleChange: (String) -> Unit,
    onWorkerRelativeWhatsappChange: (String) -> Unit,
    onDomaineSelect: (String) -> Unit,
    onMetierChange: (String) -> Unit,
    onExperienceSelect: (String) -> Unit,
    onDispoSelect: (String) -> Unit,
    onZoneSelect: (String, String) -> Unit,
    onZoneAutreChange: (String) -> Unit,
    onPresentationChange: (String) -> Unit,
    onPickPhotos: () -> Unit,
    onRemovePhoto: (Int) -> Unit,
    onOpportuniteChange: (String) -> Unit,
    onLocationLinkChange: (String) -> Unit,
    onSocialLinkChange: (String) -> Unit,
    onSelectWorkerPartner: (PartnerPublicProfile) -> Unit,
    onClearWorkerPartner: () -> Unit,
    onIncludeWhatsappChange: (Boolean) -> Unit,
    onRelativeWhatsappSourceChange: (RelativeWhatsappSource) -> Unit = {},
    onRelativeWhatsappCustomNumberChange: (String) -> Unit = {},
    onSubmitClick: (String) -> Unit
) {
    val requesters = remember {
        FormFieldKey.entries.associateWith { BringIntoViewRequester() }
    }
    val domaineOptions = stringArrayResource(R.array.domaine_options).toList()
    val experienceOptions = stringArrayResource(R.array.experience_options).toList()
    val dispoOptions = stringArrayResource(R.array.dispo_options).toList()
    val zoneOptions = stringArrayResource(R.array.zone_options).toList()
    val zoneOtherTrigger = stringResource(R.string.zone_other_trigger)

    BackHandler {
        onBack()
    }

    PageContainer(
        bottomBackdropRes = R.drawable.bg_orange_form,
        bottomBackdropAlpha = 0.24f,
        bottomBackdropOverlayBottomAlpha = 0.28f,
        bottomBackdropHeightFraction = 0.46f,
        bottomBackdropTag = "form_orange_bottom_backdrop",
        backdropStyle = PageBackdropStyle.NIGHT_BLUE_FORM
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            BackPillButton(onClick = onBack)
        }
        if (uiState.isWorkerFormPopupOpen) {
            WorkerRegistrationPopupDialog(
                uiState = uiState,
                scrollRequests = scrollRequests,
                requesters = requesters,
                domaineOptions = domaineOptions,
                experienceOptions = experienceOptions,
                dispoOptions = dispoOptions,
                zoneOptions = zoneOptions,
                zoneOtherTrigger = zoneOtherTrigger,
                publicPartnersState = publicPartnersState,
                currentUserId = currentUserId,
                excludedPartnerIds = excludedPartnerIds,
                onClose = onBack,
                onCancelEditRefusedProvider = onCancelEditRefusedProvider,
                onWorkerRelativeNomChange = onWorkerRelativeNomChange,
                onWorkerRelativeVilleChange = onWorkerRelativeVilleChange,
                onWorkerRelativeWhatsappChange = onWorkerRelativeWhatsappChange,
                onDomaineSelect = onDomaineSelect,
                onMetierChange = onMetierChange,
                onExperienceSelect = onExperienceSelect,
                onDispoSelect = onDispoSelect,
                onZoneSelect = onZoneSelect,
                onZoneAutreChange = onZoneAutreChange,
                onPresentationChange = onPresentationChange,
                onPickPhotos = onPickPhotos,
                onRemovePhoto = onRemovePhoto,
                onOpportuniteChange = onOpportuniteChange,
                onLocationLinkChange = onLocationLinkChange,
                onSocialLinkChange = onSocialLinkChange,
                onSelectWorkerPartner = onSelectWorkerPartner,
                onClearWorkerPartner = onClearWorkerPartner,
                onIncludeWhatsappChange = onIncludeWhatsappChange,
                onRelativeWhatsappSourceChange = onRelativeWhatsappSourceChange,
                onRelativeWhatsappCustomNumberChange = onRelativeWhatsappCustomNumberChange,
                onSubmitClick = onSubmitClick
            )
        }
    }
}

@Composable
internal fun WorkerRegistrationPopupDialog(
    uiState: FormUiState,
    scrollRequests: Flow<FormFieldKey>,
    requesters: Map<FormFieldKey, BringIntoViewRequester>,
    domaineOptions: List<String>,
    experienceOptions: List<String>,
    dispoOptions: List<String>,
    zoneOptions: List<String>,
    zoneOtherTrigger: String,
    publicPartnersState: StreamUiState<List<PartnerPublicProfile>>,
    currentUserId: String,
    excludedPartnerIds: Set<String>,
    onClose: () -> Unit,
    onCancelEditRefusedProvider: () -> Unit,
    onWorkerRelativeNomChange: (String) -> Unit,
    onWorkerRelativeVilleChange: (String) -> Unit,
    onWorkerRelativeWhatsappChange: (String) -> Unit,
    onDomaineSelect: (String) -> Unit,
    onMetierChange: (String) -> Unit,
    onExperienceSelect: (String) -> Unit,
    onDispoSelect: (String) -> Unit,
    onZoneSelect: (String, String) -> Unit,
    onZoneAutreChange: (String) -> Unit,
    onPresentationChange: (String) -> Unit,
    onPickPhotos: () -> Unit,
    onRemovePhoto: (Int) -> Unit,
    onOpportuniteChange: (String) -> Unit,
    onLocationLinkChange: (String) -> Unit,
    onSocialLinkChange: (String) -> Unit,
    onSelectWorkerPartner: (PartnerPublicProfile) -> Unit,
    onClearWorkerPartner: () -> Unit,
    onIncludeWhatsappChange: (Boolean) -> Unit,
    onRelativeWhatsappSourceChange: (RelativeWhatsappSource) -> Unit = {},
    onRelativeWhatsappCustomNumberChange: (String) -> Unit = {},
    onSubmitClick: (String) -> Unit
) {
    val colors = LocalRelationColors.current
    val isSelfMode = uiState.workerListingTarget == WorkerListingTarget.SELF
    val popupScrollState = rememberScrollState()
    val isSelfBlockedNew = isSelfMode &&
        uiState.isSelfWorkerLockedForNewSubmission &&
        uiState.editingProviderId.isNullOrBlank()

    LaunchedEffect(scrollRequests) {
        scrollRequests.collectLatest { fieldKey ->
            requesters[fieldKey]?.bringIntoView()
        }
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val currentDialogView = LocalView.current
        androidx.compose.runtime.SideEffect {
            val window = (currentDialogView.parent as? DialogWindowProvider)?.window
            window?.setBackgroundDrawable(
                android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT)
            )
        }
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.formNightBlueTop,
            border = BorderStroke(1.2.dp, colors.formNightBlueBottom.copy(alpha = 0.65f)),
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .widthIn(max = 600.dp)
                .testTag("home_worker_form_popup_dialog")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(nightBlueFormGradientBrush(colors))
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .fillMaxHeight(0.45f)
                        .clipToBounds()
                ) {
                    Image(
                        painter = painterResource(R.drawable.bg_orange_form),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.BottomCenter,
                        alpha = 0.24f,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to colors.formNightBlueMid,
                                    0.44f to colors.formNightBlueMid.copy(alpha = 0.6f),
                                    1.0f to colors.formNightBlueBottom.copy(alpha = 0.28f)
                                )
                            )
                    )
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    // Header bar
                    Surface(
                        color = colors.formNightBlueTop.copy(alpha = 0.85f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(colors.pureWhite.copy(alpha = 0.16f))
                            ) {
                                Icon(
                                    imageVector = if (isSelfMode) Icons.Rounded.Person else Icons.Rounded.GroupAdd,
                                    contentDescription = null,
                                    tint = colors.pureWhite,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isSelfMode) {
                                        stringResource(R.string.worker_choice_self)
                                    } else {
                                        stringResource(R.string.worker_choice_relative)
                                    },
                                    color = colors.pureWhite,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.5.sp
                                    ),
                                    modifier = Modifier.testTag("worker_popup_title")
                                )
                                Text(
                                    text = if (isSelfMode) {
                                        stringResource(R.string.worker_choice_self_subtitle)
                                    } else {
                                        stringResource(R.string.worker_choice_relative_subtitle)
                                    },
                                    color = colors.pureWhite.copy(alpha = 0.8f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp)
                                )
                            }
                            IconButton(
                                onClick = onClose,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("home_worker_popup_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.worker_popup_close_cd),
                                    tint = colors.pureWhite,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = colors.pureWhite.copy(alpha = 0.16f))

                    // Scrollable registration form inside popup
                    CompositionLocalProvider(LocalIsNightBlueFormBackdrop provides true) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(popupScrollState)
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("home_form_expanded_content")
                        ) {
                            if (uiState.editingProviderId != null) {
                                ResubmitBanner(
                                    onCancelClick = onCancelEditRefusedProvider,
                                    modifier = Modifier.padding(bottom = 14.dp)
                                )
                            }

                            RequiredLabel(
                                text = stringResource(R.string.section_personal_info),
                                isBig = false
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            if (isSelfMode) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = colors.pureWhite,
                                    border = BorderStroke(1.dp, colors.fieldBorderDefault),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("worker_self_locked_notice")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = colors.fieldBorderFocus,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.worker_self_locked_notice),
                                            color = colors.inkBlack,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 12.5.sp,
                                                lineHeight = 17.sp
                                            )
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))

                                PeachTextField(
                                    value = uiState.nom,
                                    onValueChange = {},
                                    placeholder = stringResource(R.string.placeholder_nom),
                                    leadingEmoji = stringResource(R.string.emoji_person),
                                    isError = FormFieldKey.NOM in uiState.invalidFields,
                                    errorMessage = stringResource(R.string.err_nom),
                                    enabled = false,
                                    audioSpokenText = stringResource(R.string.placeholder_nom),
                                    audioTestTag = "home_audio_nom",
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                    testTag = "input_nom",
                                    modifier = Modifier.bringIntoViewRequester(requesters.getValue(FormFieldKey.NOM))
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                PeachTextField(
                                    value = uiState.ville,
                                    onValueChange = {},
                                    placeholder = stringResource(R.string.placeholder_ville),
                                    leadingEmoji = stringResource(R.string.emoji_city),
                                    isError = FormFieldKey.VILLE in uiState.invalidFields,
                                    errorMessage = stringResource(R.string.err_ville),
                                    enabled = false,
                                    audioSpokenText = stringResource(R.string.placeholder_ville),
                                    audioTestTag = "home_audio_ville",
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                    enableCitySuggestions = true,
                                    testTag = "input_ville",
                                    modifier = Modifier.bringIntoViewRequester(requesters.getValue(FormFieldKey.VILLE))
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                PeachTextField(
                                    value = uiState.whatsapp,
                                    onValueChange = {},
                                    placeholder = stringResource(R.string.placeholder_whatsapp),
                                    leadingEmoji = stringResource(R.string.emoji_phone),
                                    isError = FormFieldKey.WHATSAPP in uiState.invalidFields,
                                    errorMessage = stringResource(R.string.err_whatsapp),
                                    enabled = false,
                                    audioSpokenText = stringResource(R.string.placeholder_whatsapp),
                                    audioTestTag = "home_audio_whatsapp",
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    testTag = "input_whatsapp",
                                    modifier = Modifier.bringIntoViewRequester(requesters.getValue(FormFieldKey.WHATSAPP))
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = colors.pureWhite,
                                    border = BorderStroke(1.dp, colors.fieldBorderDefault),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("worker_relative_notice")
                                ) {
                                    Text(
                                        text = stringResource(R.string.worker_relative_section_notice),
                                        color = colors.inkBlack,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.5.sp,
                                            lineHeight = 17.sp
                                        ),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))

                                PeachTextField(
                                    value = uiState.workerRelativeNom,
                                    onValueChange = onWorkerRelativeNomChange,
                                    placeholder = stringResource(R.string.worker_relative_placeholder_nom),
                                    leadingEmoji = stringResource(R.string.emoji_person),
                                    isError = FormFieldKey.NOM in uiState.invalidFields,
                                    errorMessage = stringResource(R.string.err_nom),
                                    enabled = true,
                                    audioSpokenText = stringResource(R.string.worker_relative_placeholder_nom),
                                    audioTestTag = "home_audio_nom",
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                    testTag = "input_nom",
                                    modifier = Modifier.bringIntoViewRequester(requesters.getValue(FormFieldKey.NOM))
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                PeachTextField(
                                    value = uiState.workerRelativeVille,
                                    onValueChange = onWorkerRelativeVilleChange,
                                    placeholder = stringResource(R.string.worker_relative_placeholder_ville),
                                    leadingEmoji = stringResource(R.string.emoji_city),
                                    isError = FormFieldKey.VILLE in uiState.invalidFields,
                                    errorMessage = stringResource(R.string.err_ville),
                                    enabled = true,
                                    audioSpokenText = stringResource(R.string.worker_relative_placeholder_ville),
                                    audioTestTag = "home_audio_ville",
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                    enableCitySuggestions = true,
                                    testTag = "input_ville",
                                    modifier = Modifier.bringIntoViewRequester(requesters.getValue(FormFieldKey.VILLE))
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                PeachTextField(
                                    value = uiState.workerRelativeWhatsapp,
                                    onValueChange = onWorkerRelativeWhatsappChange,
                                    placeholder = stringResource(R.string.worker_relative_placeholder_whatsapp),
                                    leadingEmoji = stringResource(R.string.emoji_phone),
                                    isError = FormFieldKey.WHATSAPP in uiState.invalidFields,
                                    errorMessage = stringResource(R.string.err_whatsapp),
                                    enabled = true,
                                    audioSpokenText = stringResource(R.string.worker_relative_placeholder_whatsapp),
                                    audioTestTag = "home_audio_whatsapp",
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    testTag = "input_whatsapp",
                                    modifier = Modifier.bringIntoViewRequester(requesters.getValue(FormFieldKey.WHATSAPP))
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // 2. Activité professionnelle
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bringIntoViewRequester(requesters.getValue(FormFieldKey.DOMAINE))
                            ) {
                                RequiredLabel(text = stringResource(R.string.label_domaine))
                                Spacer(modifier = Modifier.height(8.dp))
                                PeachDropdownField(
                                    selectedValue = uiState.domaine,
                                    placeholder = stringResource(R.string.placeholder_domaine),
                                    options = domaineOptions,
                                    onOptionSelected = onDomaineSelect,
                                    isError = FormFieldKey.DOMAINE in uiState.invalidFields,
                                    errorMessage = stringResource(R.string.err_domaine),
                                    testTag = "select_domaine"
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bringIntoViewRequester(requesters.getValue(FormFieldKey.METIER))
                            ) {
                                RequiredLabel(text = stringResource(R.string.label_metier))
                                Spacer(modifier = Modifier.height(8.dp))
                                PeachTextField(
                                    value = uiState.metier,
                                    onValueChange = onMetierChange,
                                    placeholder = stringResource(R.string.placeholder_metier),
                                    isError = FormFieldKey.METIER in uiState.invalidFields,
                                    errorMessage = stringResource(R.string.err_metier),
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Sentences
                                    ),
                                    enableFrenchCorrection = true,
                                    testTag = "input_metier"
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // 3. Disponibilité et zone
                            Column(modifier = Modifier.fillMaxWidth()) {
                                RequiredLabel(text = stringResource(R.string.label_dispo))
                                Spacer(modifier = Modifier.height(8.dp))
                                PeachDropdownField(
                                    selectedValue = uiState.dispo,
                                    options = dispoOptions,
                                    onOptionSelected = onDispoSelect,
                                    testTag = "select_dispo"
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bringIntoViewRequester(requesters.getValue(FormFieldKey.ZONE_AUTRE))
                            ) {
                                RequiredLabel(text = stringResource(R.string.label_zone))
                                Spacer(modifier = Modifier.height(8.dp))
                                PeachDropdownField(
                                    selectedValue = uiState.zone,
                                    options = zoneOptions,
                                    onOptionSelected = { onZoneSelect(it, zoneOtherTrigger) },
                                    testTag = "select_zone"
                                )
                                if (uiState.zone == zoneOtherTrigger) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    PeachTextField(
                                        value = uiState.zoneAutre,
                                        onValueChange = onZoneAutreChange,
                                        placeholder = stringResource(R.string.placeholder_zone_autre),
                                        isError = FormFieldKey.ZONE_AUTRE in uiState.invalidFields,
                                        errorMessage = stringResource(R.string.err_zone_autre),
                                        audioSpokenText = stringResource(R.string.placeholder_zone_autre),
                                        audioTestTag = "home_audio_zone_autre",
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Sentences
                                        ),
                                        enableCitySuggestions = true,
                                        enableFrenchCorrection = true,
                                        testTag = "input_zone_autre"
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // 4. Présentation
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bringIntoViewRequester(requesters.getValue(FormFieldKey.PRESENTATION))
                            ) {
                                RequiredLabel(text = stringResource(R.string.label_presentation))
                                Spacer(modifier = Modifier.height(8.dp))
                                PeachTextField(
                                    value = uiState.presentation,
                                    onValueChange = onPresentationChange,
                                    placeholder = stringResource(R.string.placeholder_presentation),
                                    isMultiline = true,
                                    isError = FormFieldKey.PRESENTATION in uiState.invalidFields,
                                    errorMessage = stringResource(R.string.err_presentation),
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Sentences
                                    ),
                                    enableFrenchCorrection = true,
                                    testTag = "input_presentation"
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bringIntoViewRequester(requesters.getValue(FormFieldKey.PHOTOS))
                            ) {
                                RequiredLabel(text = stringResource(R.string.label_photos))
                                Spacer(modifier = Modifier.height(8.dp))
                                PhotoDropzoneAndGrid(
                                    photos = uiState.photos,
                                    onPickPhotos = onPickPhotos,
                                    onRemovePhoto = onRemovePhoto,
                                    isError = FormFieldKey.PHOTOS in uiState.invalidFields,
                                    errorMessage = stringResource(R.string.err_photos)
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            OptionalLabel(
                                text = stringResource(R.string.label_location_link),
                                spokenText = stringResource(R.string.label_location_link),
                                audioTestTag = "home_audio_location_link"
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            PeachTextField(
                                value = uiState.locationLink,
                                onValueChange = onLocationLinkChange,
                                placeholder = stringResource(R.string.placeholder_location_link),
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.None,
                                    keyboardType = KeyboardType.Uri
                                ),
                                testTag = "home_input_location_link"
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            OptionalLabel(
                                text = stringResource(R.string.label_social_link),
                                spokenText = stringResource(R.string.label_social_link),
                                audioTestTag = "home_audio_social_link"
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            PeachTextField(
                                value = uiState.socialLink,
                                onValueChange = onSocialLinkChange,
                                placeholder = stringResource(R.string.placeholder_social_link),
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.None,
                                    keyboardType = KeyboardType.Uri
                                ),
                                testTag = "home_input_social_link"
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            OptionalPartnerSelectorSection(
                                publicPartnersState = publicPartnersState,
                                selectedPartnerId = uiState.selectedPartnerId,
                                selectedPartnerName = uiState.selectedPartnerName,
                                selectedPartnerLogo = uiState.selectedPartnerLogo,
                                onSelectPartner = onSelectWorkerPartner,
                                onClearPartner = onClearWorkerPartner,
                                currentUserId = currentUserId,
                                excludedPartnerIds = excludedPartnerIds,
                                useWhiteCardChrome = false,
                                testTagPrefix = "worker"
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            val isRelativeWhatsappError = FormFieldKey.RELATIVE_WHATSAPP in uiState.invalidFields
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = colors.pureWhite,
                                border = if (isRelativeWhatsappError) {
                                    BorderStroke(1.5.dp, colors.errorBorder)
                                } else {
                                    null
                                },
                                shadowElevation = 3.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bringIntoViewRequester(requesters.getValue(FormFieldKey.RELATIVE_WHATSAPP))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clickable { onIncludeWhatsappChange(!uiState.includeWhatsapp) }
                                    ) {
                                        Checkbox(
                                            checked = uiState.includeWhatsapp,
                                            onCheckedChange = onIncludeWhatsappChange,
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = colors.whatsappGreen,
                                                uncheckedColor = colors.inkBlack,
                                                checkmarkColor = colors.pureWhite
                                            ),
                                            modifier = Modifier.testTag("worker_whatsapp_checkbox")
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.whatsapp_call_option_checkbox),
                                            color = colors.inkBlack,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = 14.sp,
                                                lineHeight = 19.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        SmallWhiteAudioIcon(
                                            spokenText = stringResource(R.string.whatsapp_call_option_checkbox),
                                            testTag = "worker_audio_whatsapp_option"
                                        )
                                    }
                                    if (isSelfMode) {
                                        if (uiState.whatsapp.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = stringResource(R.string.boutique_whatsapp_account_number, uiState.whatsapp),
                                                color = colors.cardSubtitle,
                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                                                modifier = Modifier.padding(start = 12.dp)
                                            )
                                        }
                                    } else if (uiState.includeWhatsapp) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        HorizontalDivider(color = colors.fieldBorderDefault.copy(alpha = 0.45f))
                                        Spacer(modifier = Modifier.height(10.dp))

                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("relative_whatsapp_choice_section")
                                        ) {
                                            Text(
                                                text = stringResource(R.string.worker_relative_whatsapp_choice_title),
                                                color = colors.inkBlack,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            )

                                            val isMyNumberSelected =
                                                uiState.relativeWhatsappSource == RelativeWhatsappSource.MY_NUMBER
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (isMyNumberSelected) {
                                                    colors.whatsappGreen.copy(alpha = 0.08f)
                                                } else {
                                                    colors.pureWhite
                                                },
                                                border = BorderStroke(
                                                    width = if (isMyNumberSelected) 1.5.dp else 1.dp,
                                                    color = if (isMyNumberSelected) {
                                                        colors.whatsappGreen
                                                    } else {
                                                        colors.fieldBorderDefault
                                                    }
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        onRelativeWhatsappSourceChange(RelativeWhatsappSource.MY_NUMBER)
                                                    }
                                                    .testTag("relative_whatsapp_source_my_number")
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 8.dp, vertical = 8.dp)
                                                ) {
                                                    RadioButton(
                                                        selected = isMyNumberSelected,
                                                        onClick = {
                                                            onRelativeWhatsappSourceChange(
                                                                RelativeWhatsappSource.MY_NUMBER
                                                            )
                                                        },
                                                        colors = RadioButtonDefaults.colors(
                                                            selectedColor = colors.whatsappGreen,
                                                            unselectedColor = colors.cardSubtitle
                                                        )
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = stringResource(
                                                                R.string.worker_relative_whatsapp_my_number
                                                            ),
                                                            color = colors.inkBlack,
                                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                                fontSize = 13.5.sp,
                                                                fontWeight = FontWeight.ExtraBold
                                                            )
                                                        )
                                                        Spacer(modifier = Modifier.height(2.dp))
                                                        Text(
                                                            text = uiState.whatsapp.trim().ifBlank {
                                                                stringResource(
                                                                    R.string.worker_relative_whatsapp_no_account_number
                                                                )
                                                            },
                                                            color = if (uiState.whatsapp.isBlank()) {
                                                                colors.errorText
                                                            } else {
                                                                colors.cardSubtitle
                                                            },
                                                            style = MaterialTheme.typography.bodySmall.copy(
                                                                fontSize = 12.5.sp,
                                                                fontWeight = if (uiState.whatsapp.isNotBlank()) {
                                                                    FontWeight.SemiBold
                                                                } else {
                                                                    FontWeight.Normal
                                                                }
                                                            ),
                                                            modifier = Modifier.testTag("relative_whatsapp_my_number_value")
                                                        )
                                                    }
                                                }
                                            }

                                            val isOtherNumberSelected =
                                                uiState.relativeWhatsappSource == RelativeWhatsappSource.RELATIVE_NUMBER
                                            var isCustomPhoneFocused by remember { mutableStateOf(false) }
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (isOtherNumberSelected) {
                                                    colors.whatsappGreen.copy(alpha = 0.08f)
                                                } else {
                                                    colors.pureWhite
                                                },
                                                border = BorderStroke(
                                                    width = if (isOtherNumberSelected) 1.5.dp else 1.dp,
                                                    color = if (isOtherNumberSelected) {
                                                        colors.whatsappGreen
                                                    } else {
                                                        colors.fieldBorderDefault
                                                    }
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        onRelativeWhatsappSourceChange(
                                                            RelativeWhatsappSource.RELATIVE_NUMBER
                                                        )
                                                    }
                                                    .testTag("relative_whatsapp_source_other_number")
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(
                                                            start = 8.dp,
                                                            end = 10.dp,
                                                            top = 8.dp,
                                                            bottom = if (isOtherNumberSelected) 12.dp else 8.dp
                                                        )
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        RadioButton(
                                                            selected = isOtherNumberSelected,
                                                            onClick = {
                                                                onRelativeWhatsappSourceChange(
                                                                    RelativeWhatsappSource.RELATIVE_NUMBER
                                                                )
                                                            },
                                                            colors = RadioButtonDefaults.colors(
                                                                selectedColor = colors.whatsappGreen,
                                                                unselectedColor = colors.cardSubtitle
                                                            )
                                                        )
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text(
                                                            text = stringResource(
                                                                R.string.worker_relative_whatsapp_other_number
                                                            ),
                                                            color = colors.inkBlack,
                                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                                fontSize = 13.5.sp,
                                                                fontWeight = FontWeight.ExtraBold
                                                            )
                                                        )
                                                    }

                                                    if (isOtherNumberSelected) {
                                                        Spacer(modifier = Modifier.height(6.dp))
                                                        Text(
                                                            text = stringResource(
                                                                R.string.worker_relative_whatsapp_prefix_hint
                                                            ),
                                                            color = colors.cardSubtitle,
                                                            style = MaterialTheme.typography.bodySmall.copy(
                                                                fontSize = 12.sp
                                                            ),
                                                            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
                                                        )
                                                        val inputBorderColor = when {
                                                            isRelativeWhatsappError -> colors.errorBorder
                                                            isCustomPhoneFocused -> colors.fieldBorderFocus
                                                            else -> colors.fieldBorderDefault
                                                        }
                                                        Surface(
                                                            shape = RoundedCornerShape(12.dp),
                                                            color = colors.pureWhite,
                                                            border = BorderStroke(
                                                                width = if (isCustomPhoneFocused || isRelativeWhatsappError) {
                                                                    1.5.dp
                                                                } else {
                                                                    1.dp
                                                                },
                                                                color = inputBorderColor
                                                            ),
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .defaultMinSize(minHeight = 48.dp)
                                                        ) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                                            ) {
                                                                Surface(
                                                                    shape = RoundedCornerShape(8.dp),
                                                                    color = colors.whatsappGreen.copy(alpha = 0.14f)
                                                                ) {
                                                                    Text(
                                                                        text = stringResource(
                                                                            R.string.worker_relative_whatsapp_prefix_ci
                                                                        ),
                                                                        color = colors.greenDark,
                                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                                            fontSize = 15.sp,
                                                                            fontWeight = FontWeight.ExtraBold
                                                                        ),
                                                                        modifier = Modifier
                                                                            .padding(
                                                                                horizontal = 8.dp,
                                                                                vertical = 4.dp
                                                                            )
                                                                            .testTag("relative_whatsapp_prefix_225")
                                                                    )
                                                                }
                                                                Spacer(modifier = Modifier.width(8.dp))
                                                                VerticalDivider(
                                                                    thickness = 1.dp,
                                                                    color = colors.fieldBorderDefault,
                                                                    modifier = Modifier.height(22.dp)
                                                                )
                                                                Spacer(modifier = Modifier.width(10.dp))
                                                                Box(modifier = Modifier.weight(1f)) {
                                                                    if (uiState.relativeWhatsappCustomNumber.isEmpty()) {
                                                                        Text(
                                                                            text = stringResource(
                                                                                R.string.worker_relative_whatsapp_other_placeholder
                                                                            ),
                                                                            color = colors.fieldPlaceholder,
                                                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                                                fontSize = 15.sp
                                                                            )
                                                                        )
                                                                    }
                                                                    BasicTextField(
                                                                        value = uiState.relativeWhatsappCustomNumber,
                                                                        onValueChange = onRelativeWhatsappCustomNumberChange,
                                                                        singleLine = true,
                                                                        keyboardOptions = KeyboardOptions(
                                                                            keyboardType = KeyboardType.Phone
                                                                        ),
                                                                        cursorBrush = SolidColor(colors.inkBlack),
                                                                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                                                                            color = colors.inkBlack,
                                                                            fontSize = 15.5.sp,
                                                                            fontWeight = FontWeight.Medium
                                                                        ),
                                                                        modifier = Modifier
                                                                            .fillMaxWidth()
                                                                            .onFocusChanged {
                                                                                isCustomPhoneFocused = it.isFocused
                                                                            }
                                                                            .testTag("relative_whatsapp_custom_input")
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }

                                            if (isRelativeWhatsappError) {
                                                Text(
                                                    text = if (isMyNumberSelected) {
                                                        stringResource(R.string.worker_relative_whatsapp_err_account)
                                                    } else {
                                                        stringResource(R.string.worker_relative_whatsapp_err_custom)
                                                    },
                                                    color = colors.errorText,
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontSize = 12.5.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    ),
                                                    modifier = Modifier
                                                        .padding(start = 4.dp, top = 2.dp)
                                                        .testTag("relative_whatsapp_error_text")
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            Button(
                                onClick = { onSubmitClick(zoneOtherTrigger) },
                                enabled = !isSelfBlockedNew,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.greenDark,
                                    contentColor = colors.pureWhite
                                ),
                                elevation = ButtonDefaults.buttonElevation(
                                    defaultElevation = 6.dp,
                                    pressedElevation = 2.dp
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("submit_tarif_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.btn_tarif_format, uiState.workerFeeCfa),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp
                                    ),
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = stringResource(R.string.cd_submit_arrow),
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BoutiqueMenuActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val colors = LocalRelationColors.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("home_boutique_button")
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.pureWhite,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (compact) 7.dp else 10.dp,
                        vertical = if (compact) 6.dp else 7.dp
                    )
            ) {
                BoutiqueMenuCartWithCheckIcon(
                    modifier = Modifier
                        .size(if (compact) 30.dp else 34.dp)
                        .testTag("home_boutique_cart_icon")
                )
                Spacer(modifier = Modifier.width(if (compact) 5.dp else 7.dp))
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = stringResource(R.string.home_btn_boutique_title),
                        color = colors.inkBlack,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = if (compact) 13.5.sp else 15.5.sp,
                            lineHeight = if (compact) 15.sp else 17.sp,
                            letterSpacing = 0.2.sp
                        )
                    )
                    Text(
                        text = stringResource(R.string.home_btn_boutique_subtitle),
                        color = colors.inkBlack,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = if (compact) 8.sp else 9.sp,
                            lineHeight = if (compact) 9.5.sp else 11.sp,
                            letterSpacing = 0.15.sp
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun BoutiqueMenuCartWithCheckIcon(
    modifier: Modifier = Modifier
) {
    val colors = LocalRelationColors.current
    val cartDescription = stringResource(R.string.cd_boutique_cart_icon)
    Canvas(
        modifier = modifier.semantics {
            contentDescription = cartDescription
        }
    ) {
        val w = size.width
        val h = size.height

        // Yellow / amber parcel box inside the basket
        drawRoundRect(
            color = colors.boutiqueCartBoxYellow,
            topLeft = Offset(w * 0.31f, h * 0.18f),
            size = Size(w * 0.36f, h * 0.37f),
            cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
        )
        // Right shaded side & top flap of parcel box for subtle 3D depth
        drawRoundRect(
            color = colors.boutiqueCartBoxAmber,
            topLeft = Offset(w * 0.56f, h * 0.18f),
            size = Size(w * 0.11f, h * 0.37f),
            cornerRadius = CornerRadius(w * 0.02f, w * 0.02f)
        )
        drawLine(
            color = colors.boutiqueCartBoxAmber,
            start = Offset(w * 0.33f, h * 0.27f),
            end = Offset(w * 0.55f, h * 0.27f),
            strokeWidth = (w * 0.028f).coerceAtLeast(1f)
        )

        val cartStroke = Stroke(
            width = (w * 0.048f).coerceAtLeast(1.5f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        val gridStroke = (w * 0.030f).coerceAtLeast(1f)

        // Pink shopping cart handle + side stem
        val handlePath = Path().apply {
            moveTo(w * 0.08f, h * 0.16f)
            lineTo(w * 0.19f, h * 0.19f)
            lineTo(w * 0.29f, h * 0.56f)
        }
        drawPath(path = handlePath, color = colors.boutiqueCartPink, style = cartStroke)
        drawCircle(
            color = colors.boutiqueCartPink,
            radius = w * 0.032f,
            center = Offset(w * 0.075f, h * 0.16f)
        )

        // Pink basket trapezoid frame
        val basketPath = Path().apply {
            moveTo(w * 0.23f, h * 0.31f)
            lineTo(w * 0.78f, h * 0.31f)
            lineTo(w * 0.71f, h * 0.57f)
            lineTo(w * 0.29f, h * 0.57f)
            close()
        }
        drawPath(path = basketPath, color = colors.boutiqueCartPink, style = cartStroke)

        // Basket horizontal wireframe bars
        drawLine(
            color = colors.boutiqueCartPink,
            start = Offset(w * 0.255f, h * 0.40f),
            end = Offset(w * 0.755f, h * 0.40f),
            strokeWidth = gridStroke
        )
        drawLine(
            color = colors.boutiqueCartPink,
            start = Offset(w * 0.275f, h * 0.49f),
            end = Offset(w * 0.73f, h * 0.49f),
            strokeWidth = gridStroke
        )

        // Basket vertical wireframe ribs
        drawLine(
            color = colors.boutiqueCartPink,
            start = Offset(w * 0.38f, h * 0.31f),
            end = Offset(w * 0.40f, h * 0.57f),
            strokeWidth = gridStroke
        )
        drawLine(
            color = colors.boutiqueCartPink,
            start = Offset(w * 0.51f, h * 0.31f),
            end = Offset(w * 0.51f, h * 0.57f),
            strokeWidth = gridStroke
        )
        drawLine(
            color = colors.boutiqueCartPink,
            start = Offset(w * 0.64f, h * 0.31f),
            end = Offset(w * 0.62f, h * 0.57f),
            strokeWidth = gridStroke
        )

        // Lower chassis bar connecting basket to wheels
        val chassisPath = Path().apply {
            moveTo(w * 0.29f, h * 0.57f)
            lineTo(w * 0.26f, h * 0.67f)
            lineTo(w * 0.69f, h * 0.67f)
        }
        drawPath(path = chassisPath, color = colors.boutiqueCartPink, style = cartStroke)

        // Cart wheels
        val wheelCenters = listOf(
            Offset(w * 0.31f, h * 0.78f),
            Offset(w * 0.63f, h * 0.78f)
        )
        wheelCenters.forEach { center ->
            drawCircle(
                color = colors.cardSubtitle,
                radius = w * 0.072f,
                center = center
            )
            drawCircle(
                color = colors.pureWhite,
                radius = w * 0.026f,
                center = center
            )
        }

        // Green circular checkmark badge at top-right of the cart
        val badgeCenter = Offset(w * 0.76f, h * 0.21f)
        val badgeRadius = w * 0.165f
        drawCircle(
            color = colors.pureWhite,
            radius = badgeRadius + w * 0.028f,
            center = badgeCenter
        )
        drawCircle(
            color = colors.boutiqueCartCheckGreen,
            radius = badgeRadius,
            center = badgeCenter
        )
        val checkPath = Path().apply {
            moveTo(badgeCenter.x - badgeRadius * 0.44f, badgeCenter.y + badgeRadius * 0.04f)
            lineTo(badgeCenter.x - badgeRadius * 0.12f, badgeCenter.y + badgeRadius * 0.36f)
            lineTo(badgeCenter.x + badgeRadius * 0.46f, badgeCenter.y - badgeRadius * 0.30f)
        }
        drawPath(
            path = checkPath,
            color = colors.pureWhite,
            style = Stroke(
                width = (w * 0.048f).coerceAtLeast(1.4f),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

@Composable
private fun NewsAnnouncementBlock() {
    val colors = LocalRelationColors.current
    val bodyStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = 17.sp,
        lineHeight = 28.sp,
        color = colors.inkBlack
    )

    val line1 = stringResource(R.string.news_line_1)
    val line2Prefix = stringResource(R.string.news_line_2_prefix)
    val brandRelation = stringResource(R.string.brand_relation)
    val brandMg = stringResource(R.string.brand_mg)
    val brandMgDot = stringResource(R.string.brand_mg_dot)
    val line3Prefix = stringResource(R.string.news_line_3_prefix)
    val oldPrice = stringResource(R.string.news_price_old)
    val line4 = stringResource(R.string.news_line_4)
    val emojiPerson = stringResource(R.string.emoji_person)
    val brandLaTeamDe = stringResource(R.string.brand_la_team_de)
    val brandBabi = stringResource(R.string.brand_babi)
    val line5Sep = stringResource(R.string.news_line_5_sep)
    val newPrice = stringResource(R.string.news_price_new)
    val line6 = stringResource(R.string.news_line_6)
    val line7Prefix = stringResource(R.string.news_line_7_prefix)
    val line7Suffix = stringResource(R.string.news_line_7_suffix)
    val line8Prefix = stringResource(R.string.news_line_8_prefix)
    val line8Flag = stringResource(R.string.news_line_8_flag)

    val marqueeText = buildAnnotatedString {
        append(line1)
        append("   ·   ")
        append(line2Prefix)
        withStyle(SpanStyle(color = colors.pureBlack, fontWeight = FontWeight.Bold)) {
            append(brandRelation)
        }
        append(" ")
        withStyle(SpanStyle(color = colors.pureWhite, fontWeight = FontWeight.Bold)) {
            append(brandMgDot)
        }
        append("   ·   ")
        append(line3Prefix)
        withStyle(
            SpanStyle(
                background = colors.pureWhite,
                color = colors.brandOrange,
                fontWeight = FontWeight.SemiBold
            )
        ) {
            append(" $oldPrice ")
        }
        append("  ")
        append(line4)
        append("  ")
        append(emojiPerson)
        withStyle(SpanStyle(color = colors.pureBlack, fontWeight = FontWeight.Bold)) {
            append(brandLaTeamDe)
        }
        withStyle(SpanStyle(color = colors.pureWhite, fontWeight = FontWeight.Bold)) {
            append(brandBabi)
        }
        append(line5Sep)
        withStyle(
            SpanStyle(
                background = colors.greenHighlight,
                color = colors.pureWhite,
                fontWeight = FontWeight.SemiBold
            )
        ) {
            append(" $newPrice ")
        }
        append("   ·   ")
        append(line6)
        append(" ")
        append(line7Prefix)
        withStyle(SpanStyle(color = colors.pureBlack, fontWeight = FontWeight.Bold)) {
            append(brandRelation)
        }
        append(" ")
        withStyle(SpanStyle(color = colors.pureWhite, fontWeight = FontWeight.Bold)) {
            append(brandMg)
        }
        append(line7Suffix)
        append("   ·   ")
        append(line8Prefix)
        withStyle(SpanStyle(color = colors.pureBlack, fontWeight = FontWeight.Bold)) {
            append(brandRelation)
        }
        append(" ")
        withStyle(SpanStyle(color = colors.pureWhite, fontWeight = FontWeight.Bold)) {
            append(brandMg)
        }
        append(line8Flag)
        append("   ")
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = marqueeText,
            style = bodyStyle,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .fillMaxWidth()
                .clipToBounds()
                .basicMarquee(
                    iterations = Int.MAX_VALUE,
                    repeatDelayMillis = 0,
                    initialDelayMillis = 0,
                    spacing = MarqueeSpacing(48.dp),
                    velocity = 54.dp
                )
                .testTag("news_announcement_marquee")
        )
        Spacer(modifier = Modifier.height(6.dp))
        AnimatedColoredGlowLine(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("menu_animated_color_line")
        )
    }
}

@Composable
private fun AnimatedColoredGlowLine(
    modifier: Modifier = Modifier
) {
    val colors = LocalRelationColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "menu_colored_glow_line")
    val phase = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "glow_line_phase"
    )
    val sweepColors = remember(colors) {
        listOf(
            Color(0xFF101010),
            colors.brandOrange,
            colors.pureWhite,
            colors.greenPrimary,
            colors.boutiqueBlue,
            Color(0xFF101010)
        )
    }

    Canvas(modifier = modifier.height(6.dp)) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val shiftX = phase.value * w
        val brush = Brush.linearGradient(
            colors = sweepColors,
            start = Offset(shiftX, 0f),
            end = Offset(shiftX + w, 0f),
            tileMode = TileMode.Repeated
        )
        drawRoundRect(
            brush = brush,
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = CornerRadius(h / 2f, h / 2f),
            alpha = 0.28f
        )
        val coreHeight = (h * 0.52f).coerceAtLeast(2.dp.toPx())
        val coreTop = (h - coreHeight) / 2f
        drawRoundRect(
            brush = brush,
            topLeft = Offset(0f, coreTop),
            size = Size(w, coreHeight),
            cornerRadius = CornerRadius(coreHeight / 2f, coreHeight / 2f),
            alpha = 0.96f
        )
    }
}

internal object OfferCountdownCalculator {
    val OFFER_EXPIRATION_UTC_MILLIS: Long by lazy {
        Calendar.getInstance(TimeZone.getTimeZone("Africa/Abidjan")).apply {
            clear()
            set(2027, Calendar.JUNE, 3, 23, 59, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    fun formatCountdown(
        nowMillis: Long,
        targetMillis: Long = OFFER_EXPIRATION_UTC_MILLIS
    ): String? {
        val remainingMillis = targetMillis - nowMillis
        if (remainingMillis <= 0L) return null
        val totalMinutes = remainingMillis / 60_000L
        val days = totalMinutes / (24L * 60L)
        val hours = (totalMinutes % (24L * 60L)) / 60L
        val minutes = totalMinutes % 60L
        val daysFormatted = days.toString().padStart(2, '0')
        return String.format(Locale.US, "%s : %02d : %02d", daysFormatted, hours, minutes)
    }
}

@Composable
private fun OfferPromoDialog(
    onDismiss: () -> Unit
) {
    val colors = LocalRelationColors.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val countdownDisplay = OfferCountdownCalculator.formatCountdown(nowMillis)
    val oldPrice = stringResource(R.string.news_price_old)
    val newPrice = stringResource(R.string.news_price_new)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val currentDialogView = LocalView.current
        androidx.compose.runtime.SideEffect {
            val window = (currentDialogView.parent as? DialogWindowProvider)?.window
            window?.setBackgroundDrawable(
                android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT)
            )
        }
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.pureWhite,
            border = BorderStroke(1.5.dp, colors.brandOrange.copy(alpha = 0.35f)),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .widthIn(max = 520.dp)
                .testTag("offer_promo_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(colors.brandOrange.copy(alpha = 0.14f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalOffer,
                            contentDescription = null,
                            tint = colors.brandOrange,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.offer_modal_title),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            lineHeight = 23.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = colors.inkBlack,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(R.string.offer_modal_p1),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 15.sp,
                        lineHeight = 22.sp
                    ),
                    color = colors.inkBlack
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = buildAnnotatedString {
                        append(stringResource(R.string.offer_modal_p2_prefix))
                        withStyle(
                            SpanStyle(
                                color = colors.cardSubtitle,
                                textDecoration = TextDecoration.LineThrough,
                                fontWeight = FontWeight.SemiBold
                            )
                        ) {
                            append(oldPrice)
                        }
                        append(stringResource(R.string.offer_modal_p2_middle))
                        withStyle(
                            SpanStyle(
                                color = colors.greenDark,
                                fontWeight = FontWeight.ExtraBold
                            )
                        ) {
                            append(newPrice)
                        }
                        append(stringResource(R.string.offer_modal_p2_suffix))
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 15.sp,
                        lineHeight = 22.sp
                    ),
                    color = colors.inkBlack
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.offer_modal_p3),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colors.inkBlack
                )

                Spacer(modifier = Modifier.height(18.dp))

                HorizontalDivider(color = colors.peachBorder.copy(alpha = 0.7f))

                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (countdownDisplay != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = colors.brandOrange,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.offer_modal_timer_caption),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.4.sp
                                ),
                                color = colors.cardSubtitle
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = countdownDisplay,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 30.sp,
                                lineHeight = 36.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = colors.brandOrange,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("offer_countdown_text")
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.offer_modal_expired),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 17.sp,
                                lineHeight = 23.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = colors.errorText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("offer_countdown_text")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.greenDark,
                        contentColor = colors.pureWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("offer_dialog_close_button")
                ) {
                    Text(
                        text = stringResource(R.string.offer_modal_close),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

private const val ALTERNATING_BANNER_INTERVAL_MS = 5000L

@Composable
private fun OfferAndPartnershipAlternatingBanner(
    onOpenOfferPromo: () -> Unit,
    onOpenPartnersDirectory: () -> Unit,
    customOfferBannerBase64: String? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalRelationColors.current
    val customOfferBitmap = remember(customOfferBannerBase64) {
        if (!customOfferBannerBase64.isNullOrBlank()) {
            ImageCompressionHelper.decodeBase64ToBitmap(customOfferBannerBase64)?.asImageBitmap()
        } else {
            null
        }
    }
    val initialVirtualPage = remember {
        val mid = Int.MAX_VALUE / 2
        mid - (mid % 2)
    }
    val pagerState = rememberPagerState(
        initialPage = initialVirtualPage,
        pageCount = { Int.MAX_VALUE }
    )

    var isUserDragging by remember { mutableStateOf(false) }
    LaunchedEffect(pagerState) {
        pagerState.interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is DragInteraction.Start -> isUserDragging = true
                is DragInteraction.Stop, is DragInteraction.Cancel -> isUserDragging = false
            }
        }
    }

    LaunchedEffect(isUserDragging) {
        if (!isUserDragging) {
            while (true) {
                delay(ALTERNATING_BANNER_INTERVAL_MS)
                pagerState.animateScrollToPage(
                    page = pagerState.currentPage + 1,
                    animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    val activeSlideIndex = ((pagerState.currentPage % 2) + 2) % 2

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .testTag("alternating_promo_partnership_carousel")
    ) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = true,
            modifier = Modifier.fillMaxWidth()
        ) { virtualPage ->
            when (((virtualPage % 2) + 2) % 2) {
                0 -> {
                    if (customOfferBitmap != null) {
                        Image(
                            bitmap = customOfferBitmap,
                            contentDescription = stringResource(R.string.cd_offer_banner),
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenOfferPromo() }
                                .testTag("banner_offer_promo")
                        )
                    } else {
                        Image(
                            painter = painterResource(R.drawable.offer_promo),
                            contentDescription = stringResource(R.string.cd_offer_banner),
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenOfferPromo() }
                                .testTag("banner_offer_promo")
                        )
                    }
                }
                else -> {
                    Surface(
                        onClick = onOpenPartnersDirectory,
                        shape = RoundedCornerShape(18.dp),
                        color = colors.boutiqueNavy,
                        shadowElevation = 6.dp,
                        border = BorderStroke(1.5.dp, colors.pureWhite.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 148.dp)
                            .testTag("banner_partnership_offers")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    androidx.compose.ui.graphics.Brush.linearGradient(
                                        colors = listOf(
                                            colors.boutiqueBgTop,
                                            colors.boutiqueBlue,
                                            colors.greenDark
                                        )
                                    )
                                )
                                .padding(horizontal = 18.dp, vertical = 18.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.brandOrange,
                                    border = BorderStroke(2.dp, colors.pureWhite),
                                    modifier = Modifier.size(56.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Handshake,
                                            contentDescription = null,
                                            tint = colors.pureWhite,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.home_banner_partnership_title),
                                        color = colors.pureWhite,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 15.5.sp,
                                            lineHeight = 20.sp
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = stringResource(R.string.home_banner_partnership_subtitle),
                                        color = colors.pureWhite.copy(alpha = 0.88f),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 12.5.sp,
                                            lineHeight = 17.sp
                                        ),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Surface(
                                        shape = CircleShape,
                                        color = colors.brandOrange
                                    ) {
                                        Text(
                                            text = stringResource(R.string.home_banner_partnership_cta),
                                            color = colors.pureWhite,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 12.sp
                                            ),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.testTag("alternating_banner_dots")
        ) {
            repeat(2) { idx ->
                val selected = idx == activeSlideIndex
                Box(
                    modifier = Modifier
                        .size(width = if (selected) 20.dp else 7.dp, height = 7.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected) colors.pureWhite else colors.pureWhite.copy(alpha = 0.45f)
                        )
                )
            }
        }
    }
}
