package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.FrenchTextCorrectionHelper
import com.example.data.FrenchTextSuggestion
import com.example.data.IvorianCityCatalog
import com.example.data.hasCfaIndicator
import com.example.ui.SelectedPhoto
import com.example.ui.theme.LocalRelationColors

class CfaAmountVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        if (raw.isBlank() || hasCfaIndicator(raw)) {
            return TransformedText(text, OffsetMapping.Identity)
        }
        val suffix = if (raw.last().isWhitespace()) "CFA" else " CFA"
        val transformed = AnnotatedString(raw + suffix)
        val rawLen = raw.length
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                return offset.coerceIn(0, rawLen)
            }

            override fun transformedToOriginal(offset: Int): Int {
                return offset.coerceIn(0, rawLen)
            }
        }
        return TransformedText(transformed, mapping)
    }
}

enum class PageBackdropStyle {
    DEFAULT_ORANGE,
    MENU_BOTTOM_BLUE,
    NIGHT_BLUE_FORM
}

val LocalIsNightBlueFormBackdrop = compositionLocalOf { false }

fun nightBlueFormGradientBrush(colors: com.example.ui.theme.RelationColors): Brush {
    return Brush.linearGradient(
        colors = listOf(
            colors.formNightBlueTop,
            colors.formNightBlueMid,
            colors.formNightBlueBottom
        )
    )
}

fun menuBottomLuminousBlueBrush(colors: com.example.ui.theme.RelationColors): Brush {
    return Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to colors.menuLuminousBlueTop,
            0.46f to colors.menuLuminousBlueMid,
            1.0f to colors.menuLuminousWhiteBottom
        )
    )
}

@Composable
fun appWhiteOutlinedTextFieldColors(): TextFieldColors {
    val colors = LocalRelationColors.current
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.pureWhite,
        unfocusedContainerColor = colors.pureWhite,
        disabledContainerColor = colors.pureWhite,
        errorContainerColor = colors.pureWhite,
        focusedTextColor = colors.inkBlack,
        unfocusedTextColor = colors.inkBlack,
        disabledTextColor = colors.inkBlack.copy(alpha = 0.78f),
        errorTextColor = colors.inkBlack,
        cursorColor = colors.inkBlack,
        focusedBorderColor = colors.fieldBorderFocus,
        unfocusedBorderColor = colors.fieldBorderDefault,
        errorBorderColor = colors.errorBorder,
        focusedLabelColor = colors.fieldBorderFocus,
        unfocusedLabelColor = colors.fieldPlaceholder,
        focusedPlaceholderColor = colors.fieldPlaceholder,
        unfocusedPlaceholderColor = colors.fieldPlaceholder
    )
}

@Composable
fun PageContainer(
    modifier: Modifier = Modifier,
    @DrawableRes bottomBackdropRes: Int? = null,
    bottomBackdropAlpha: Float = 0.24f,
    bottomBackdropOverlayBottomAlpha: Float = 0.26f,
    bottomBackdropHeightFraction: Float = 0.46f,
    bottomBackdropTag: String = "page_bottom_backdrop",
    backdropStyle: PageBackdropStyle = PageBackdropStyle.DEFAULT_ORANGE,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalRelationColors.current
    val outerColor = when (backdropStyle) {
        PageBackdropStyle.NIGHT_BLUE_FORM -> colors.formNightBlueOuter
        PageBackdropStyle.MENU_BOTTOM_BLUE -> colors.menuLuminousBlueTop
        PageBackdropStyle.DEFAULT_ORANGE -> colors.brandOrangeOuter
    }
    val innerBackgroundModifier = when (backdropStyle) {
        PageBackdropStyle.NIGHT_BLUE_FORM -> Modifier.background(nightBlueFormGradientBrush(colors))
        PageBackdropStyle.MENU_BOTTOM_BLUE -> Modifier.background(menuBottomLuminousBlueBrush(colors))
        PageBackdropStyle.DEFAULT_ORANGE -> Modifier.background(colors.brandOrange)
    }

    val effectiveBackdropRes = bottomBackdropRes ?: when (backdropStyle) {
        PageBackdropStyle.DEFAULT_ORANGE -> com.example.R.drawable.bg_orange_menu
        else -> null
    }
    val effectiveBackdropAlpha = if (bottomBackdropRes != null) bottomBackdropAlpha else 0.34f
    val effectiveOverlayBottomAlpha = if (bottomBackdropRes != null) bottomBackdropOverlayBottomAlpha else 0.16f
    val effectiveHeightFraction = if (bottomBackdropRes != null) bottomBackdropHeightFraction else 0.52f

    CompositionLocalProvider(
        LocalIsNightBlueFormBackdrop provides (backdropStyle == PageBackdropStyle.NIGHT_BLUE_FORM)
    ) {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .background(outerColor)
        ) {
            val isWide = maxWidth >= 700.dp
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (isWide) {
                            when (backdropStyle) {
                                PageBackdropStyle.MENU_BOTTOM_BLUE -> Modifier.background(menuBottomLuminousBlueBrush(colors))
                                else -> Modifier.background(outerColor)
                            }
                        } else {
                            innerBackgroundModifier
                        }
                    ),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxSize()
                        .then(
                            if (isWide) {
                                Modifier.shadow(20.dp)
                            } else {
                                Modifier
                            }
                        )
                        .then(innerBackgroundModifier)
                ) {
                    if (backdropStyle == PageBackdropStyle.MENU_BOTTOM_BLUE) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .fillMaxHeight(effectiveHeightFraction)
                                .heightIn(max = 460.dp)
                                .clipToBounds()
                                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                                .drawWithContent {
                                    drawContent()
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            0.0f to Color.Transparent,
                                            0.28f to Color.Black,
                                            1.0f to Color.Black
                                        ),
                                        blendMode = BlendMode.DstIn
                                    )
                                }
                        ) {
                            if (effectiveBackdropRes != null) {
                                Image(
                                    painter = painterResource(effectiveBackdropRes),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    alignment = Alignment.BottomCenter,
                                    alpha = (effectiveBackdropAlpha * 0.72f).coerceIn(0.18f, 0.36f),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag(bottomBackdropTag)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            0.0f to Color.Transparent,
                                            0.56f to colors.menuLuminousBlueMid.copy(alpha = 0.16f),
                                            1.0f to colors.menuLuminousWhiteBottom.copy(alpha = 0.38f)
                                        )
                                    )
                            )
                        }
                    } else if (effectiveBackdropRes != null) {
                        val scrimBrush = if (backdropStyle == PageBackdropStyle.NIGHT_BLUE_FORM) {
                            Brush.verticalGradient(
                                0.0f to colors.formNightBlueMid,
                                0.44f to colors.formNightBlueMid.copy(alpha = 0.62f),
                                1.0f to colors.formNightBlueBottom.copy(alpha = effectiveOverlayBottomAlpha)
                            )
                        } else {
                            Brush.verticalGradient(
                                0.0f to colors.brandOrange.copy(alpha = 0.45f),
                                0.45f to colors.brandOrange.copy(alpha = 0.28f),
                                1.0f to colors.brandOrange.copy(alpha = effectiveOverlayBottomAlpha)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .fillMaxHeight(effectiveHeightFraction)
                                .heightIn(max = 460.dp)
                                .clipToBounds()
                                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                                .drawWithContent {
                                    drawContent()
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            0.0f to Color.Transparent,
                                            0.28f to Color.Black,
                                            1.0f to Color.Black
                                        ),
                                        blendMode = BlendMode.DstIn
                                    )
                                }
                        ) {
                            Image(
                                painter = painterResource(effectiveBackdropRes),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.BottomCenter,
                                alpha = effectiveBackdropAlpha,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag(bottomBackdropTag)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(scrimBrush)
                            )
                        }
                    }
                    content()
                }
            }
        }
    }
}

@Composable
fun BackPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val colors = LocalRelationColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag("back_button")
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (isPressed) colors.backButtonPressed else colors.pureWhite,
            shadowElevation = 3.dp
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(
                    horizontal = if (compact) 10.dp else 12.dp,
                    vertical = 6.dp
                )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    tint = colors.inkBlack,
                    modifier = Modifier.size(if (compact) 15.dp else 16.dp)
                )
                Spacer(modifier = Modifier.width(if (compact) 4.dp else 6.dp))
                Text(
                    text = stringResource(R.string.btn_back),
                    color = colors.inkBlack,
                    maxLines = 1,
                    softWrap = false,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = if (compact) 12.5.sp else 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

@Composable
fun RequiredLabel(
    text: String,
    isBig: Boolean = false,
    modifier: Modifier = Modifier,
    showAudioIcon: Boolean = true,
    spokenText: String = text,
    audioTestTag: String? = null
) {
    val colors = LocalRelationColors.current
    val isNightBlue = LocalIsNightBlueFormBackdrop.current
    val labelTextColor = if (isNightBlue) colors.pureWhite else colors.inkBlack
    val badgeBgColor = if (isNightBlue) colors.pureWhite.copy(alpha = 0.22f) else colors.requiredBadgeBg
    val fontSize = if (isBig) 19.5.sp else 16.sp
    val lineHeight = if (isBig) 25.sp else 21.sp
    val starId = "req_star"

    val annotated = remember(text) {
        buildAnnotatedString {
            append(text)
            append(" ")
            appendInlineContent(starId, "*")
        }
    }

    val inlineContent = remember(fontSize, colors, isNightBlue) {
        mapOf(
            starId to InlineTextContent(
                Placeholder(
                    width = 20.sp,
                    height = 20.sp,
                    placeholderVerticalAlign = PlaceholderVerticalAlign.Center
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(badgeBgColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "*",
                        color = labelTextColor,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        lineHeight = 13.sp
                    )
                }
            }
        )
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = annotated,
            inlineContent = inlineContent,
            color = labelTextColor,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = fontSize,
                lineHeight = lineHeight
            ),
            modifier = Modifier.weight(1f, fill = false)
        )
        if (showAudioIcon) {
            SmallWhiteAudioIcon(
                spokenText = spokenText,
                testTag = audioTestTag
            )
        }
    }
}

@Composable
fun PeachTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    testTag: String,
    modifier: Modifier = Modifier,
    leadingEmoji: String? = null,
    isMultiline: Boolean = false,
    isError: Boolean = false,
    errorMessage: String? = null,
    enabled: Boolean = true,
    showCfaSuffix: Boolean = false,
    audioSpokenText: String? = null,
    audioTestTag: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    enableCitySuggestions: Boolean = false,
    enableFrenchCorrection: Boolean = false
) {
    val colors = LocalRelationColors.current
    val isNightBlue = LocalIsNightBlueFormBackdrop.current
    val focusManager = LocalFocusManager.current
    var isFocused by remember { mutableStateOf(false) }
    var lastSelectedCity by remember(testTag) { mutableStateOf<String?>(null) }
    val cfaTransformation = remember(showCfaSuffix) {
        if (showCfaSuffix) CfaAmountVisualTransformation() else VisualTransformation.None
    }
    val effectiveKeyboardOptions = remember(keyboardOptions, enableFrenchCorrection, enableCitySuggestions) {
        when {
            keyboardOptions.autoCorrectEnabled != null -> keyboardOptions
            enableFrenchCorrection -> keyboardOptions.copy(autoCorrectEnabled = true)
            enableCitySuggestions -> keyboardOptions.copy(autoCorrectEnabled = false)
            else -> keyboardOptions
        }
    }

    val borderColor = when {
        isError -> colors.errorBorder
        isFocused -> colors.fieldBorderFocus
        else -> colors.fieldBorderDefault
    }
    val borderWidth = if (isFocused || isError) 1.5.dp else 1.dp
    val shape = RoundedCornerShape(12.dp)

    Column(modifier = modifier.fillMaxWidth()) {
        Surface(
            shape = shape,
            color = colors.pureWhite,
            border = BorderStroke(borderWidth, borderColor),
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = if (isMultiline) 104.dp else 48.dp)
        ) {
            Row(
                verticalAlignment = if (isMultiline) Alignment.Top else Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = if (leadingEmoji != null) 12.dp else 14.dp,
                        end = if (!audioSpokenText.isNullOrBlank()) 10.dp else 14.dp,
                        top = if (isMultiline) 11.dp else 10.dp,
                        bottom = if (isMultiline) 11.dp else 10.dp
                    )
            ) {
                if (leadingEmoji != null) {
                    Text(
                        text = leadingEmoji,
                        fontSize = 18.sp,
                        modifier = Modifier.padding(end = 10.dp, top = if (isMultiline) 1.dp else 0.dp)
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty() && placeholder.isNotEmpty()) {
                        Text(
                            text = placeholder,
                            color = colors.fieldPlaceholder,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 15.5.sp,
                                lineHeight = 21.sp
                            )
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = { updated ->
                            if (enableCitySuggestions && updated != lastSelectedCity) {
                                lastSelectedCity = null
                            }
                            onValueChange(updated)
                        },
                        enabled = enabled,
                        singleLine = !isMultiline,
                        keyboardOptions = effectiveKeyboardOptions,
                        visualTransformation = cfaTransformation,
                        cursorBrush = SolidColor(colors.inkBlack),
                        textStyle = TextStyle(
                            fontFamily = MaterialTheme.typography.bodyLarge.fontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 15.5.sp,
                            lineHeight = 21.sp,
                            color = colors.inkBlack
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = if (isMultiline) 80.dp else 22.dp)
                            .onFocusChanged { focusState ->
                                isFocused = focusState.isFocused
                            }
                            .testTag(testTag)
                    )
                }
                if (showCfaSuffix && value.isEmpty()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.boutiqueBlue.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = "CFA",
                            color = colors.boutiqueBlue,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.5.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                if (!audioSpokenText.isNullOrBlank()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    SmallWhiteAudioIcon(
                        spokenText = audioSpokenText,
                        testTag = audioTestTag
                    )
                }
            }
        }
        if (enableCitySuggestions && enabled) {
            CitySuggestionsPanel(
                query = value,
                isVisible = isFocused && value.trim().isNotEmpty() && lastSelectedCity != value,
                onSelectCity = { selectedCity ->
                    lastSelectedCity = selectedCity
                    onValueChange(selectedCity)
                    focusManager.clearFocus()
                },
                onDismiss = {
                    lastSelectedCity = value
                },
                testTagPrefix = testTag
            )
        }
        if (enableFrenchCorrection && enabled) {
            FrenchCorrectionSuggestionBar(
                text = value,
                onApplyText = onValueChange,
                testTagPrefix = testTag
            )
        }
        if (isError && !errorMessage.isNullOrEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = errorMessage,
                color = if (isNightBlue) colors.formErrorTextLight else colors.errorText,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
            )
        }
    }
}

@Composable
fun CitySuggestionsPanel(
    query: String,
    isVisible: Boolean,
    onSelectCity: (String) -> Unit,
    onDismiss: () -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalRelationColors.current
    val suggestions = remember(query, isVisible) {
        if (!isVisible) emptyList() else IvorianCityCatalog.suggestCities(query)
    }

    AnimatedVisibility(
        visible = isVisible && suggestions.isNotEmpty(),
        enter = fadeIn() + slideInVertically { -it / 4 },
        exit = fadeOut() + slideOutVertically { -it / 4 },
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = colors.pureWhite,
            border = BorderStroke(1.2.dp, colors.boutiqueBlue.copy(alpha = 0.35f)),
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .testTag("${testTagPrefix}_city_suggestions_card")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.boutiqueBlue.copy(alpha = 0.08f))
                        .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = colors.boutiqueBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.form_city_suggestions_title),
                            color = colors.boutiqueBlue,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("${testTagPrefix}_city_suggestions_close")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.form_city_suggestions_close),
                            tint = colors.cardSubtitle,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    suggestions.forEachIndexed { index, city ->
                        if (index > 0) {
                            HorizontalDivider(color = colors.recapDivider)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { onSelectCity(city) }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("${testTagPrefix}_city_suggestion_$index")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = colors.brandOrange,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = city,
                                color = colors.inkBlack,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FrenchCorrectionSuggestionBar(
    text: String,
    onApplyText: (String) -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = LocalRelationColors.current
    val currentText by rememberUpdatedState(text)
    val currentOnApplyText by rememberUpdatedState(onApplyText)
    var dismissedSignatures by remember(testTagPrefix) { mutableStateOf<Set<String>>(emptySet()) }
    val allSuggestions = remember(text) {
        FrenchTextCorrectionHelper.analyzeText(text)
    }
    val visibleSuggestions = remember(allSuggestions, dismissedSignatures) {
        allSuggestions.filterNot { suggestion ->
            "${suggestion.originalFragment.lowercase()}->${suggestion.suggestedFragment.lowercase()}" in dismissedSignatures
        }
    }

    AnimatedVisibility(
        visible = visibleSuggestions.isNotEmpty(),
        enter = fadeIn() + slideInVertically { -it / 4 },
        exit = fadeOut() + slideOutVertically { -it / 4 },
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = colors.pureWhite,
            border = BorderStroke(1.dp, colors.boutiqueBlue.copy(alpha = 0.35f)),
            shadowElevation = 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .testTag("${testTagPrefix}_correction_bar")
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Spellcheck,
                            contentDescription = null,
                            tint = colors.boutiqueBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(
                                if (visibleSuggestions.size > 1) R.string.form_corrections_label
                                else R.string.form_correction_label
                            ),
                            color = colors.boutiqueBlue,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    TextButton(
                        onClick = {
                            val newDismissed = visibleSuggestions.map {
                                "${it.originalFragment.lowercase()}->${it.suggestedFragment.lowercase()}"
                            }.toSet()
                            dismissedSignatures = dismissedSignatures + newDismissed
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("${testTagPrefix}_correction_keep_button")
                    ) {
                        Text(
                            text = stringResource(R.string.form_correction_keep_original),
                            color = colors.cardSubtitle,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    visibleSuggestions.forEachIndexed { index, suggestion ->
                        Surface(
                            onClick = {
                                if (!enabled) return@Surface
                                val updated = FrenchTextCorrectionHelper.applySuggestion(currentText, suggestion)
                                currentOnApplyText(updated)
                            },
                            enabled = enabled,
                            shape = RoundedCornerShape(10.dp),
                            color = colors.greenPrimary.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, colors.greenPrimary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("${testTagPrefix}_correction_chip_$index")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = suggestion.originalFragment,
                                    color = colors.cardSubtitle,
                                    fontSize = 12.5.sp,
                                    textDecoration = TextDecoration.LineThrough
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = colors.greenDark,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = suggestion.suggestedFragment,
                                    color = colors.greenDark,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    if (visibleSuggestions.size > 1) {
                        Surface(
                            onClick = {
                                if (!enabled) return@Surface
                                val updated = FrenchTextCorrectionHelper.applyAllSuggestions(currentText, visibleSuggestions)
                                currentOnApplyText(updated)
                            },
                            enabled = enabled,
                            shape = RoundedCornerShape(10.dp),
                            color = colors.boutiqueBlue,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("${testTagPrefix}_correction_apply_all")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoFixHigh,
                                    contentDescription = null,
                                    tint = colors.pureWhite,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = stringResource(R.string.form_correction_apply_all),
                                    color = colors.pureWhite,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeachDropdownField(
    selectedValue: String,
    options: List<String>,
    onOptionSelected: (String) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    isError: Boolean = false,
    errorMessage: String? = null
) {
    val colors = LocalRelationColors.current
    val isNightBlue = LocalIsNightBlueFormBackdrop.current
    var expanded by remember { mutableStateOf(false) }

    val borderColor = when {
        isError -> colors.errorBorder
        expanded -> colors.fieldBorderFocus
        else -> colors.fieldBorderDefault
    }
    val borderWidth = if (expanded || isError) 1.5.dp else 1.dp
    val shape = RoundedCornerShape(12.dp)
    val displayText = selectedValue.ifEmpty { placeholder }
    val textColor = if (selectedValue.isEmpty()) colors.fieldPlaceholder else colors.inkBlack

    Column(modifier = modifier.fillMaxWidth()) {
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded },
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                shape = shape,
                color = colors.pureWhite,
                border = BorderStroke(borderWidth, borderColor),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag(testTag)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = displayText,
                        color = textColor,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 15.5.sp,
                            lineHeight = 21.sp
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.cd_dropdown_arrow),
                        tint = colors.inkBlack,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = colors.pureWhite,
                modifier = Modifier.exposedDropdownSize(matchTextFieldWidth = true)
            ) {
                options.forEachIndexed { idx, option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = option,
                                color = colors.inkBlack,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp)
                            )
                        },
                        onClick = {
                            onOptionSelected(option)
                            expanded = false
                        },
                        modifier = Modifier.testTag("${testTag}_option_$idx")
                    )
                }
            }
        }
        if (isError && !errorMessage.isNullOrEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = errorMessage,
                color = if (isNightBlue) colors.formErrorTextLight else colors.errorText,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
            )
        }
    }
}

@Composable
fun PhotoDropzoneAndGrid(
    photos: List<SelectedPhoto>,
    onPickPhotos: () -> Unit,
    onRemovePhoto: (Int) -> Unit,
    isError: Boolean,
    errorMessage: String,
    modifier: Modifier = Modifier,
    maxPhotos: Int = 3,
    titleText: String = stringResource(R.string.dropzone_title),
    noteText: String = stringResource(R.string.dropzone_note),
    testTagPrefix: String = ""
) {
    val colors = LocalRelationColors.current
    val isNightBlue = LocalIsNightBlueFormBackdrop.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val strokeColor = if (isError) colors.errorBorder else colors.dropzoneWhiteBorder
    val fillColor = if (isPressed) colors.fieldWhitePressed else colors.pureWhite
    val dropzoneTag = if (testTagPrefix.isEmpty()) "photo_dropzone" else "${testTagPrefix}_photo_dropzone"
    val removePrefix = if (testTagPrefix.isEmpty()) "remove_photo_" else "${testTagPrefix}_remove_photo_"

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 136.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(fillColor)
                .drawBehind {
                    val strokePx = 1.5.dp.toPx()
                    val radiusPx = 14.dp.toPx()
                    val dashEffect = if (isError) null else PathEffect.dashPathEffect(
                        floatArrayOf(16f, 10f),
                        0f
                    )
                    drawRoundRect(
                        color = strokeColor,
                        style = Stroke(width = strokePx, pathEffect = dashEffect),
                        cornerRadius = CornerRadius(radiusPx, radiusPx)
                    )
                }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onPickPhotos
                )
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .testTag(dropzoneTag),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = stringResource(R.string.cd_upload_icon),
                        tint = colors.dropzoneWhiteIcon,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = titleText,
                        color = colors.dropzoneWhiteText,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.5.sp,
                            lineHeight = 21.sp
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Text(
                    text = noteText,
                    color = colors.dropzoneWhiteNote,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.5.sp,
                        lineHeight = 18.sp
                    ),
                    textAlign = TextAlign.Center
                )
            }
        }

        if (photos.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                for (slot in 0 until maxPhotos.coerceIn(1, 3)) {
                    val photo = photos.getOrNull(slot)
                    if (photo != null) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.5.dp, colors.fieldBorderDefault, RoundedCornerShape(12.dp))
                                .background(colors.pureWhite)
                        ) {
                            AsyncImage(
                                model = photo.uri,
                                contentDescription = photo.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(48.dp)
                                    .clickable { onRemovePhoto(slot) }
                                    .padding(4.dp)
                                    .testTag("$removePrefix$slot"),
                                contentAlignment = Alignment.TopEnd
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .background(colors.thumbRemoveBg, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(
                                            R.string.cd_remove_photo_format,
                                            photo.displayName
                                        ),
                                        tint = colors.pureWhite,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        if (isError) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = errorMessage,
                color = if (isNightBlue) colors.formErrorTextLight else colors.errorText,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
            )
        }
    }
}

@Composable
fun BottomToast(
    message: String?,
    modifier: Modifier = Modifier
) {
    val colors = LocalRelationColors.current
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
            .padding(horizontal = 20.dp, vertical = 22.dp)
    ) {
        if (message != null) {
            Surface(
                color = colors.inkBlack,
                shape = RoundedCornerShape(14.dp),
                shadowElevation = 8.dp
            ) {
                Text(
                    text = message,
                    color = colors.pureWhite,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp)
                )
            }
        }
    }
}
