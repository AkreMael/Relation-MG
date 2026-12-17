package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

private val ExpiredOverlayScrimColor = Color.Black.copy(alpha = 0.74f)
private val ExpiredWarningIconGold = Color(0xFFD4A017)
private val ExpiredReactivateGreen = Color(0xFF108A00)
private val ExpiredRetireRed = Color(0xFF990000)

@Composable
fun PublicationExpiredOwnerOverlay(
    onReactivate: () -> Unit,
    onRetire: () -> Unit,
    modifier: Modifier = Modifier,
    cornerShape: Shape = RoundedCornerShape(16.dp),
    tagSuffix: String = "",
    content: @Composable () -> Unit
) {
    val suffix = if (tagSuffix.isNotBlank()) "_$tagSuffix" else ""
    val blockInteractionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier.clip(cornerShape)
    ) {
        Box(
            modifier = Modifier
                .clearAndSetSemantics {}
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            event.changes.forEach { it.consume() }
                        }
                    }
                }
        ) {
            content()
        }

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(ExpiredOverlayScrimColor)
                .clickable(
                    interactionSource = blockInteractionSource,
                    indication = null,
                    onClick = {}
                )
                .testTag("expired_owner_overlay$suffix"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = ExpiredWarningIconGold,
                    modifier = Modifier.size(34.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.publication_expired_owner_title),
                    color = Color.White,
                    fontSize = 15.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onReactivate,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ExpiredReactivateGreen,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .widthIn(max = 200.dp)
                        .defaultMinSize(minHeight = 40.dp)
                        .testTag("expired_owner_reactivate_btn$suffix")
                ) {
                    Text(
                        text = stringResource(R.string.publication_expired_reactivate_cta),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onRetire,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ExpiredRetireRed,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .widthIn(max = 200.dp)
                        .defaultMinSize(minHeight = 40.dp)
                        .testTag("expired_owner_retire_btn$suffix")
                ) {
                    Text(
                        text = stringResource(R.string.publication_expired_retire_cta),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun PublicationExpiredPublicOverlay(
    modifier: Modifier = Modifier,
    cornerShape: Shape = RoundedCornerShape(16.dp),
    tagSuffix: String = "",
    content: @Composable () -> Unit
) {
    val suffix = if (tagSuffix.isNotBlank()) "_$tagSuffix" else ""
    Box(
        modifier = modifier.clip(cornerShape)
    ) {
        Box(
            modifier = Modifier
                .clearAndSetSemantics {}
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            event.changes.forEach { it.consume() }
                        }
                    }
                }
        ) {
            content()
        }

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(ExpiredOverlayScrimColor)
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            event.changes.forEach { it.consume() }
                        }
                    }
                }
                .testTag("expired_public_overlay$suffix"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = ExpiredWarningIconGold,
                    modifier = Modifier.size(38.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.publication_expired_public_title),
                    color = Color.White,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.5.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun ExpiredPublicationDeleteConfirmationDialog(
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        modifier = Modifier.testTag("expired_delete_confirm_dialog"),
        onDismissRequest = onDismiss,
        text = {
            Text(
                text = stringResource(R.string.publication_expired_delete_confirm_message),
                style = MaterialTheme.typography.bodyLarge
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ExpiredRetireRed,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("expired_delete_confirm_btn")
            ) {
                Text(text = stringResource(R.string.publication_expired_retire_cta))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("expired_delete_cancel_btn")
            ) {
                Text(text = stringResource(R.string.apercu_delete_cancel))
            }
        }
    )
}
