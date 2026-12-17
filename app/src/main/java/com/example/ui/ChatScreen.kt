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
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ChatMessage
import com.example.data.Conversation
import com.example.ui.components.BackPillButton
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.theme.LocalRelationColors
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun ChatScreen(
    conversationId: String,
    currentUserId: String,
    conversation: Conversation?,
    messagesState: StreamUiState<List<ChatMessage>>,
    isSendingMessage: Boolean,
    onEnterChat: (String) -> Unit,
    onLeaveChat: () -> Unit,
    onMarkRead: (Conversation) -> Unit,
    onSendReply: (Conversation, String, () -> Unit) -> Unit,
    onBack: () -> Unit,
    onDeleteConversation: (Conversation, () -> Unit) -> Unit = { _, _ -> },
    onDeleteConversationById: ((String, () -> Unit) -> Unit)? = null
) {
    val colors = LocalRelationColors.current
    var draftMessage by rememberSaveable(conversationId) { mutableStateOf("") }
    var showDeleteDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    DisposableEffect(conversationId) {
        onEnterChat(conversationId)
        onDispose { onLeaveChat() }
    }

    LaunchedEffect(conversation?.unreadByUid, conversation?.lastMessageText) {
        if (conversation != null && conversation.unreadByUid == currentUserId) {
            onMarkRead(conversation)
        }
    }

    val messages = (messagesState as? StreamUiState.Success)?.data.orEmpty()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val interlocutorName = remember(conversation, currentUserId) {
        if (conversation == null) {
            ""
        } else if (conversation.workerUid == currentUserId) {
            conversation.visitorName.ifBlank { conversation.lastSenderName }
        } else {
            conversation.workerName
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.chatBeigeBg)
    ) {
        // En-tête vert fidèle à la capture d'écran
        Surface(
            color = colors.greenPrimary,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                BackPillButton(onClick = onBack)

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = interlocutorName.ifBlank { "Discussion" },
                        color = colors.pureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        modifier = Modifier.testTag("chat_header_name")
                    )
                    if (!conversation?.providerService.isNullOrBlank()) {
                        Text(
                            text = conversation?.providerService.orEmpty(),
                            color = colors.pureWhite.copy(alpha = 0.9f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.sp
                            )
                        )
                    }
                }

                if (conversation != null || (onDeleteConversationById != null && conversationId.isNotBlank())) {
                    IconButton(
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("chat_delete_conversation_button")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.pureWhite,
                            shadowElevation = 2.dp,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = stringResource(R.string.cd_delete_item),
                                    tint = colors.errorBorder,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Zone des messages chronologiques
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(colors.chatBeigeBg)
        ) {
            when (messagesState) {
                is StreamUiState.Loading -> {
                    CircularProgressIndicator(
                        color = colors.greenPrimary,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                is StreamUiState.Error -> {
                    Text(
                        text = messagesState.message,
                        color = colors.errorText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                    )
                }
                is StreamUiState.Success -> {
                    if (messages.isEmpty()) {
                        Text(
                            text = stringResource(R.string.msg_empty_chat),
                            color = colors.cardSubtitle,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 17.sp,
                                lineHeight = 24.sp
                            ),
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 36.dp)
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 16.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(messages, key = { it.id }) { msg ->
                                ChatMessageBubble(
                                    message = msg,
                                    isMine = msg.senderUid == currentUserId
                                )
                            }
                        }
                    }
                }
            }
        }

        // Barre d'envoi en bas fidèle à la capture d'écran
        Surface(
            color = colors.pureWhite,
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.pureWhite,
                    border = BorderStroke(1.5.dp, colors.chatInputBorder),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 12.dp)
                    ) {
                        if (draftMessage.isEmpty()) {
                            Text(
                                text = stringResource(R.string.msg_input_placeholder),
                                color = colors.chatInputBorder.copy(alpha = 0.7f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp)
                            )
                        }
                        BasicTextField(
                            value = draftMessage,
                            onValueChange = { draftMessage = it },
                            maxLines = 4,
                            cursorBrush = SolidColor(colors.greenPrimary),
                            textStyle = TextStyle(
                                color = colors.inkBlack,
                                fontSize = 16.sp,
                                fontFamily = MaterialTheme.typography.bodyLarge.fontFamily
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chat_message_input")
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                IconButton(
                    onClick = {
                        val conv = conversation ?: return@IconButton
                        onSendReply(conv, draftMessage) {
                            draftMessage = ""
                        }
                    },
                    enabled = conversation != null && draftMessage.trim().isNotEmpty() && !isSendingMessage,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = colors.greenPrimary,
                        contentColor = colors.pureWhite,
                        disabledContainerColor = colors.greenPrimary.copy(alpha = 0.5f),
                        disabledContentColor = colors.pureWhite
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            color = if (conversation != null && draftMessage.trim().isNotEmpty()) {
                                colors.greenPrimary
                            } else {
                                colors.greenPrimary.copy(alpha = 0.55f)
                            },
                            shape = CircleShape
                        )
                        .testTag("chat_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(R.string.cd_send_message),
                        tint = colors.pureWhite,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }

    if (showDeleteDialog && (conversation != null || (onDeleteConversationById != null && conversationId.isNotBlank()))) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.chat_delete_conversation_title),
            message = stringResource(R.string.chat_delete_conversation_message),
            onConfirm = {
                showDeleteDialog = false
                if (conversation != null) {
                    onDeleteConversation(conversation) { onBack() }
                } else {
                    onDeleteConversationById?.invoke(conversationId) { onBack() }
                }
            },
            onDismiss = { showDeleteDialog = false },
            dialogTag = "chat_delete_conversation_dialog"
        )
    }
}

@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    isMine: Boolean
) {
    val colors = LocalRelationColors.current
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.FRANCE) }
    val timeText = remember(message.createdAt) {
        val ts = message.createdAt
        if (ts != null) timeFormat.format(ts.toDate()) else ""
    }

    Box(
        contentAlignment = if (isMine) Alignment.CenterEnd else Alignment.CenterStart,
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isMine) 16.dp else 4.dp,
                bottomEnd = if (isMine) 4.dp else 16.dp
            ),
            color = if (isMine) colors.chatBubbleSentBg else colors.pureWhite,
            shadowElevation = 2.dp,
            modifier = Modifier.widthIn(max = 290.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text = message.senderName,
                    color = if (isMine) colors.greenDark else colors.brandOrange,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = message.text,
                    color = colors.inkBlack,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 15.5.sp,
                        lineHeight = 21.sp
                    )
                )
                if (timeText.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = timeText,
                        color = colors.recapLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }
        }
    }
}
