package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.HomeWork
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.BoutiqueCategory
import com.example.ui.theme.LocalRelationColors

private data class BoutiqueCategoryGridItem(
    val category: BoutiqueCategory,
    val labelRes: Int,
    val icon: ImageVector,
    val accentColor: Color
)

@Composable
fun BoutiqueCategoryPickerDialog(
    onSelectCategory: (BoutiqueCategory) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalRelationColors.current
    val items = listOf(
        BoutiqueCategoryGridItem(
            category = BoutiqueCategory.AFFICHES,
            labelRes = R.string.boutique_picker_cat_affiches,
            icon = Icons.Rounded.Campaign,
            accentColor = colors.brandOrange
        ),
        BoutiqueCategoryGridItem(
            category = BoutiqueCategory.LOCATION,
            labelRes = R.string.boutique_picker_cat_location,
            icon = Icons.Rounded.VpnKey,
            accentColor = colors.boutiqueBlue
        ),
        BoutiqueCategoryGridItem(
            category = BoutiqueCategory.VENTE,
            labelRes = R.string.boutique_picker_cat_vente,
            icon = Icons.Rounded.ShoppingBag,
            accentColor = colors.greenPrimary
        ),
        BoutiqueCategoryGridItem(
            category = BoutiqueCategory.IMMOBILIER,
            labelRes = R.string.boutique_picker_cat_immobilier,
            icon = Icons.Rounded.HomeWork,
            accentColor = colors.boutiqueNavy
        ),
        BoutiqueCategoryGridItem(
            category = BoutiqueCategory.RESIDENCE,
            labelRes = R.string.boutique_picker_cat_residence,
            icon = Icons.Rounded.Home,
            accentColor = colors.priceGold
        ),
        BoutiqueCategoryGridItem(
            category = BoutiqueCategory.HOTEL,
            labelRes = R.string.boutique_picker_cat_hotel,
            icon = Icons.Rounded.Hotel,
            accentColor = colors.whatsappGreen
        ),
        BoutiqueCategoryGridItem(
            category = BoutiqueCategory.RESTAURANT,
            labelRes = R.string.boutique_picker_cat_restaurant,
            icon = Icons.Rounded.Restaurant,
            accentColor = colors.locationPinRed
        )
    )
    val rows = items.chunked(3)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.pureWhite,
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 20.dp)
                .widthIn(max = 460.dp)
                .heightIn(max = 640.dp)
                .testTag("boutique_category_picker_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 22.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(48.dp)
                            .testTag("boutique_category_picker_close")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.searchBarBg,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_boutique_picker_close),
                                    tint = colors.cardSubtitle,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, end = 38.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(56.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colors.brandOrange.copy(alpha = 0.12f),
                                border = BorderStroke(1.2.dp, colors.brandOrange.copy(alpha = 0.25f)),
                                modifier = Modifier.size(50.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.ShoppingCart,
                                        contentDescription = stringResource(R.string.cd_boutique_picker_icon),
                                        tint = colors.brandOrange,
                                        modifier = Modifier.size(27.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = colors.greenPrimary,
                                border = BorderStroke(1.5.dp, colors.pureWhite),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(20.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = colors.pureWhite,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = stringResource(R.string.boutique_picker_modal_title),
                                color = colors.boutiqueNavy,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    lineHeight = 19.sp
                                ),
                                modifier = Modifier.testTag("boutique_category_picker_title")
                            )
                            Text(
                                text = stringResource(R.string.boutique_picker_modal_subtitle),
                                color = colors.cardSubtitle,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.sp,
                                    lineHeight = 16.5.sp
                                ),
                                modifier = Modifier.testTag("boutique_category_picker_subtitle")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = colors.recapDivider)
                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    rows.forEach { rowItems ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            rowItems.forEach { item ->
                                val label = stringResource(item.labelRes)
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 96.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onSelectCategory(item.category) }
                                        .padding(horizontal = 4.dp, vertical = 6.dp)
                                        .testTag("boutique_category_grid_item_${item.category.firestoreValue}")
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = item.accentColor.copy(alpha = 0.13f),
                                        border = BorderStroke(
                                            1.2.dp,
                                            item.accentColor.copy(alpha = 0.30f)
                                        ),
                                        modifier = Modifier.size(62.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = item.icon,
                                                contentDescription = label,
                                                tint = item.accentColor,
                                                modifier = Modifier.size(30.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(7.dp))
                                    Text(
                                        text = label,
                                        color = colors.inkBlack,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp
                                        )
                                    )
                                }
                            }
                            repeat(3 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}
