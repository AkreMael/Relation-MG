package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class RelationColors(
    val brandOrange: Color = BrandOrange,
    val brandOrangeOuter: Color = BrandOrangeOuter,
    val peachFill: Color = PeachFill,
    val peachPressed: Color = PeachPressed,
    val peachBorder: Color = PeachBorder,
    val peachFocusBorder: Color = PeachFocusBorder,
    val peachPlaceholder: Color = PeachPlaceholder,
    val requiredBadgeBg: Color = RequiredBadgeBg,
    val dropzoneBorder: Color = DropzoneBorder,
    val dropzoneIconTint: Color = DropzoneIconTint,
    val dropzoneText: Color = DropzoneText,
    val dropzoneNote: Color = DropzoneNote,
    val thumbRemoveBg: Color = ThumbRemoveBg,
    val inkBlack: Color = InkBlack,
    val pureBlack: Color = PureBlack,
    val pureWhite: Color = PureWhite,
    val amountBoxBlack: Color = AmountBoxBlack,
    val greenPrimary: Color = GreenPrimary,
    val greenDark: Color = GreenDark,
    val greenHighlight: Color = GreenHighlight,
    val errorBorder: Color = ErrorBorder,
    val errorText: Color = ErrorText,
    val cardSubtitle: Color = CardSubtitle,
    val secureNote: Color = SecureNote,
    val recapLabel: Color = RecapLabel,
    val recapDivider: Color = RecapDivider,
    val backButtonPressed: Color = BackButtonPressed,
    val searchBarBg: Color = SearchBarBg,
    val chatBeigeBg: Color = ChatBeigeBg,
    val chatBubbleSentBg: Color = ChatBubbleSentBg,
    val chatInputBorder: Color = ChatInputBorder,
    val chatIconDark: Color = ChatIconDark,
    val locationPinRed: Color = LocationPinRed,
    val offlineBadgeBg: Color = OfflineBadgeBg,
    val boutiqueBlue: Color = BoutiqueBlue,
    val boutiqueBlueLight: Color = BoutiqueBlueLight,
    val boutiqueNavy: Color = BoutiqueNavy,
    val boutiqueBgTop: Color = BoutiqueBgTop,
    val boutiqueBgMid: Color = BoutiqueBgMid,
    val boutiqueBgBottom: Color = BoutiqueBgBottom,
    val megaphonePurple: Color = MegaphonePurple,
    val megaphonePurpleDark: Color = MegaphonePurpleDark,
    val megaphoneMetal: Color = MegaphoneMetal,
    val megaphoneMetalDark: Color = MegaphoneMetalDark,
    val megaphoneSparkOrange: Color = MegaphoneSparkOrange,
    val whatsappGreen: Color = WhatsappGreen,
    val priceGold: Color = PriceGold,
    val validatedGray: Color = ValidatedGray,
    val refusalRedBg: Color = RefusalRedBg,
    val pendingAmberBg: Color = PendingAmberBg,
    val pendingAmberText: Color = PendingAmberText,
    val boutiqueCartPink: Color = BoutiqueCartPink,
    val boutiqueCartBoxYellow: Color = BoutiqueCartBoxYellow,
    val boutiqueCartBoxAmber: Color = BoutiqueCartBoxAmber,
    val boutiqueCartCheckGreen: Color = BoutiqueCartCheckGreen,
    val menuLuminousBlueTop: Color = MenuLuminousBlueTop,
    val menuLuminousBlueMid: Color = MenuLuminousBlueMid,
    val menuLuminousWhiteBottom: Color = MenuLuminousWhiteBottom,
    val formNightBlueOuter: Color = FormNightBlueOuter,
    val formNightBlueTop: Color = FormNightBlueTop,
    val formNightBlueMid: Color = FormNightBlueMid,
    val formNightBlueBottom: Color = FormNightBlueBottom,
    val formErrorTextLight: Color = FormErrorTextLight,
    val fieldWhitePressed: Color = FieldWhitePressed,
    val fieldBorderDefault: Color = FieldBorderDefault,
    val fieldBorderFocus: Color = FieldBorderFocus,
    val fieldPlaceholder: Color = FieldPlaceholder,
    val dropzoneWhiteBorder: Color = DropzoneWhiteBorder,
    val dropzoneWhiteIcon: Color = DropzoneWhiteIcon,
    val dropzoneWhiteText: Color = DropzoneWhiteText,
    val dropzoneWhiteNote: Color = DropzoneWhiteNote
)

val LocalRelationColors = staticCompositionLocalOf { RelationColors() }

private val BrandLightColorScheme = lightColorScheme(
    primary = GreenPrimary,
    onPrimary = PureWhite,
    secondary = PeachFill,
    onSecondary = InkBlack,
    tertiary = GreenHighlight,
    onTertiary = PureWhite,
    background = BrandOrange,
    onBackground = InkBlack,
    surface = PureWhite,
    onSurface = InkBlack,
    surfaceVariant = PeachFill,
    onSurfaceVariant = DropzoneText,
    outline = PeachBorder,
    error = ErrorBorder,
    onError = PureWhite
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun RelationMgTheme(
    content: @Composable () -> Unit
) {
    val relationColors = RelationColors()
    CompositionLocalProvider(LocalRelationColors provides relationColors) {
        MaterialTheme(
            colorScheme = BrandLightColorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
