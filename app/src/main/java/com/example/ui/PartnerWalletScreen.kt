package com.example.ui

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PartnerPublicProfile
import com.example.data.PartnerWallet
import com.example.data.PartnerWalletSourceType
import com.example.data.PartnerWalletTransaction
import com.example.data.PartnerWalletTransactionType
import com.example.data.PartnershipFormConfig
import com.example.data.PartnershipRequest
import com.example.ui.components.BackPillButton
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.PageBackdropStyle
import com.example.ui.components.PageContainer
import com.example.ui.theme.LocalRelationColors
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun PartnerWalletScreen(
    wallets: List<PartnerWallet>,
    transactions: List<PartnerWalletTransaction>,
    myRequests: List<PartnershipRequest>,
    myPublicProfiles: List<PartnerPublicProfile>,
    onBack: () -> Unit,
    onBecomePartnerClick: () -> Unit,
    onDeleteWalletTransaction: (String) -> Unit = {}
) {
    val colors = LocalRelationColors.current
    var txPendingDelete by remember { mutableStateOf<PartnerWalletTransaction?>(null) }

    val resolvedWallets = remember(wallets, myRequests, myPublicProfiles) {
        val byPartnerId = linkedMapOf<String, PartnerWallet>()
        wallets.forEach { w ->
            val key = w.partnerId.ifBlank { w.id }
            if (key.isNotBlank()) {
                byPartnerId[key] = w.copy(partnerId = key)
            }
        }
        myPublicProfiles.forEach { pub ->
            val key = pub.partnerId.ifBlank { pub.id }
            if (key.isNotBlank() && key !in byPartnerId) {
                byPartnerId[key] = PartnerWallet(
                    id = key,
                    partnerId = key,
                    ownerUid = pub.ownerUid,
                    companyName = pub.companyName
                )
            }
        }
        myRequests.forEach { req ->
            val key = req.partnerId.ifBlank { req.id }
            if (key.isNotBlank() && key !in byPartnerId) {
                byPartnerId[key] = PartnerWallet(
                    id = key,
                    partnerId = key,
                    ownerUid = req.ownerUid,
                    companyName = req.companyName
                )
            }
        }
        byPartnerId.values.toList()
    }

    var selectedPartnerId by rememberSaveable {
        mutableStateOf(resolvedWallets.firstOrNull()?.partnerId.orEmpty())
    }

    LaunchedEffect(resolvedWallets) {
        if (resolvedWallets.isNotEmpty() && resolvedWallets.none { it.partnerId == selectedPartnerId }) {
            selectedPartnerId = resolvedWallets.first().partnerId
        }
    }

    val activeWallet = resolvedWallets.firstOrNull { it.partnerId == selectedPartnerId }
        ?: resolvedWallets.firstOrNull()

    val activeTransactions = remember(transactions, activeWallet) {
        if (activeWallet == null) {
            emptyList()
        } else {
            transactions.filter { it.partnerId == activeWallet.partnerId }
        }
    }

    PageContainer(
        bottomBackdropRes = R.drawable.bg_orange_form,
        bottomBackdropAlpha = 0.28f,
        bottomBackdropOverlayBottomAlpha = 0.12f,
        bottomBackdropHeightFraction = 0.36f,
        backdropStyle = PageBackdropStyle.NIGHT_BLUE_FORM
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                BackPillButton(onClick = onBack)

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.pureWhite.copy(alpha = 0.2f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = stringResource(R.string.partner_wallet_title),
                            tint = colors.pureWhite,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.partner_wallet_title),
                            color = colors.pureWhite,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 21.sp
                            ),
                            modifier = Modifier.testTag("partner_wallet_screen_title")
                        )
                        Text(
                            text = stringResource(R.string.partner_wallet_subtitle),
                            color = colors.pureWhite.copy(alpha = 0.9f),
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp
                        )
                    }
                }
            }

            if (activeWallet == null) {
                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = colors.pureWhite,
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                            .testTag("partner_wallet_not_partner_card")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colors.brandOrange.copy(alpha = 0.12f),
                                modifier = Modifier.size(64.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Handshake,
                                        contentDescription = null,
                                        tint = colors.brandOrange,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.partner_wallet_not_partner_title),
                                color = colors.inkBlack,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp
                            )
                            Text(
                                text = stringResource(R.string.partner_wallet_not_partner_desc),
                                color = colors.cardSubtitle,
                                fontSize = 13.5.sp,
                                lineHeight = 19.sp
                            )
                            Button(
                                onClick = onBecomePartnerClick,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.boutiqueBlue,
                                    contentColor = colors.pureWhite
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("partner_wallet_become_partner_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.profile_btn_sign_partnership),
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                ) {
                    if (resolvedWallets.size > 1) {
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(resolvedWallets, key = { it.partnerId }) { walletItem ->
                                    val selected = walletItem.partnerId == activeWallet.partnerId
                                    FilterChip(
                                        selected = selected,
                                        onClick = { selectedPartnerId = walletItem.partnerId },
                                        label = {
                                            Text(
                                                text = "${walletItem.companyName.ifBlank { "Partenaire" }} · ${walletItem.balanceCfa} F",
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = colors.pureWhite.copy(alpha = 0.9f),
                                            selectedContainerColor = colors.amountBoxBlack,
                                            labelColor = colors.inkBlack,
                                            selectedLabelColor = colors.pureWhite
                                        ),
                                        modifier = Modifier.testTag("partner_wallet_chip_${walletItem.partnerId}")
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = colors.amountBoxBlack,
                            shadowElevation = 10.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("partner_wallet_hero_card")
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                colors.amountBoxBlack,
                                                colors.greenDark.copy(alpha = 0.88f)
                                            )
                                        )
                                    )
                                    .padding(20.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = activeWallet.companyName.ifBlank { "Partenaire RELATION MG" },
                                            color = colors.pureWhite,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 17.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = stringResource(R.string.partner_wallet_balance_label),
                                            color = colors.pureWhite.copy(alpha = 0.78f),
                                            fontSize = 12.5.sp
                                        )
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = colors.brandOrange
                                    ) {
                                        Text(
                                            text = "+${PartnershipFormConfig.PARTNER_REWARD_PER_PUBLICATION_CFA} F / pub",
                                            color = colors.pureWhite,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 11.sp,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = "${activeWallet.balanceCfa} F CFA",
                                    color = colors.whatsappGreen,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 34.sp,
                                    modifier = Modifier.testTag("partner_wallet_balance_value")
                                )

                                HorizontalDivider(color = colors.pureWhite.copy(alpha = 0.16f))

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = colors.pureWhite.copy(alpha = 0.12f),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(
                                                text = stringResource(R.string.partner_wallet_credited_pubs_label),
                                                color = colors.pureWhite.copy(alpha = 0.75f),
                                                fontSize = 11.sp
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = activeWallet.creditedPublicationsCount.toString(),
                                                color = colors.pureWhite,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 16.sp,
                                                modifier = Modifier.testTag("partner_wallet_pubs_count")
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = colors.pureWhite.copy(alpha = 0.12f),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(
                                                text = stringResource(R.string.partner_wallet_total_earned_label),
                                                color = colors.pureWhite.copy(alpha = 0.75f),
                                                fontSize = 11.sp
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "${activeWallet.totalEarnedCfa} F CFA",
                                                color = colors.pureWhite,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 16.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.pureWhite,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = null,
                                    tint = colors.greenPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = stringResource(R.string.partner_wallet_history_title),
                                    color = colors.inkBlack,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    }

                    if (activeTransactions.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = colors.pureWhite,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("partner_wallet_history_empty")
                            ) {
                                Text(
                                    text = stringResource(R.string.partner_wallet_history_empty),
                                    color = colors.cardSubtitle,
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        }
                    } else {
                        items(activeTransactions, key = { it.id }) { tx ->
                            WalletTransactionRowCard(
                                tx = tx,
                                onDeleteClick = { txPendingDelete = tx }
                            )
                        }
                    }
                }
            }
        }
    }

    txPendingDelete?.let { targetTx ->
        val label = targetTx.sourceTitle.ifBlank {
            if (targetTx.transactionType == PartnerWalletTransactionType.DEBIT) {
                "Paiement par portefeuille"
            } else {
                "Publication associée"
            }
        }
        ConfirmDeleteDialog(
            title = stringResource(R.string.wallet_tx_delete_title),
            message = stringResource(R.string.wallet_tx_delete_message, label),
            onConfirm = {
                txPendingDelete = null
                onDeleteWalletTransaction(targetTx.id)
            },
            onDismiss = { txPendingDelete = null },
            dialogTag = "wallet_tx_delete_dialog"
        )
    }
}

@Composable
private fun WalletTransactionRowCard(
    tx: PartnerWalletTransaction,
    onDeleteClick: () -> Unit = {}
) {
    val colors = LocalRelationColors.current
    val isDebit = tx.transactionType == PartnerWalletTransactionType.DEBIT
    val accentColor = if (isDebit) colors.brandOrange else colors.greenPrimary
    val dateLabel = remember(tx.createdAt, isDebit) {
        val date = tx.createdAt?.toDate()
        if (date != null) {
            SimpleDateFormat("dd/MM/yyyy · HH:mm", Locale.FRANCE).format(date)
        } else if (isDebit) {
            "Débitée"
        } else {
            "Validée"
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.pureWhite,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, colors.recapDivider),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("partner_wallet_tx_${tx.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = accentColor.copy(alpha = 0.12f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isDebit) {
                            Icons.Rounded.RemoveCircleOutline
                        } else {
                            Icons.Rounded.AddCircleOutline
                        },
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.sourceTitle.ifBlank {
                        if (isDebit) "Paiement par portefeuille" else "Publication associée"
                    },
                    color = colors.inkBlack,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${PartnerWalletSourceType.labelFor(tx.sourceType, tx.transactionType)} · $dateLabel",
                    color = colors.cardSubtitle,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = CircleShape,
                color = accentColor
            ) {
                Text(
                    text = if (isDebit) "-${tx.amountCfa} F" else "+${tx.amountCfa} F",
                    color = colors.pureWhite,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.5.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }

            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("wallet_tx_delete_${tx.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = stringResource(R.string.cd_delete_item),
                    tint = colors.errorBorder,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}
