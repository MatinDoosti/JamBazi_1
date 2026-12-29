package com.example.ui.session

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.util.PersianDigits
import com.example.governance.PlayerId
import com.example.session.ContextualQuickPhrase
import com.example.session.ContextualQuickPhraseCatalog
import com.example.session.FloatingRoomReaction
import com.example.session.RoomChatMessage
import com.example.session.RoomSocialLimits
import com.example.session.TabletopEmotes
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.feedback.JamBaziSoundEffect
import com.example.ui.feedback.LocalJamBaziFeedback

val LocalSessionChatAction = compositionLocalOf<(@Composable () -> Unit)?> { null }

/**
 * دکمه جمع‌وجور چت و واکنش در نوار بالایی نشست زنده (بدون هم‌پوشانی با نوار امتیاز یا کارت‌ها).
 */
@Composable
fun SessionChatTriggerPill(
    unreadCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(44.dp)
            .testTag("session_chat_fab")
    ) {
        BadgedBox(
            badge = {
                if (unreadCount > 0) {
                    Badge(modifier = Modifier.testTag("session_chat_unread_badge")) {
                        Text(PersianDigits.format(unreadCount.coerceAtMost(99)))
                    }
                }
            }
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Chat,
                contentDescription = "چت و واکنش‌های اتاق",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/**
 * نمایشگر شناور و غیرمسدودکننده واکنش‌های ایموجی لحظه‌ای روی صفحه اتاق/بازی.
 */
@Composable
fun FloatingReactionsOverlay(
    reactions: List<FloatingRoomReaction>,
    modifier: Modifier = Modifier
) {
    val visibleReactions = reactions.takeLast(4)
    AnimatedVisibility(
        visible = visibleReactions.isNotEmpty(),
        enter = fadeIn() + slideInVertically { -it / 2 },
        exit = fadeOut() + slideOutVertically { -it / 2 },
        modifier = modifier
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            visibleReactions.forEach { rx ->
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.testTag("floating_reaction_${rx.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(text = rx.emoji, fontSize = 18.sp)
                        Text(
                            text = rx.senderDisplayName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * کشوی فشرده چت و واکنش‌های سریع درون اتاق و حین بازی (کاملاً آفلاین روی کانال امن JBS1).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionChatAndReactionsSheet(
    chatMessages: List<RoomChatMessage>,
    localPlayerId: PlayerId,
    onSendReaction: (String) -> Unit,
    onSendChatMessage: (String) -> Unit,
    onDismiss: () -> Unit,
    isSoloMode: Boolean = false,
    gameId: String = "",
    onSendQuickPhrase: ((ContextualQuickPhrase) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val listState = rememberLazyListState()
    val feedback = LocalJamBaziFeedback.current
    val view = LocalView.current
    var draftText by remember { mutableStateOf("") }
    val filteredMessages = remember(chatMessages) {
        chatMessages.filterNot { TabletopEmotes.isEmotePayload(it.text) }
    }
    val contextualPhrases = remember(gameId) {
        ContextualQuickPhraseCatalog.phrasesForGame(gameId)
    }

    LaunchedEffect(filteredMessages.size) {
        if (filteredMessages.isNotEmpty()) {
            listState.animateScrollToItem(filteredMessages.lastIndex)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("session_chat_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (isSoloMode) "واکنش‌های سریع با ربات‌ها" else "چت و واکنش‌های سریع اتاق",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoomSocialLimits.QUICK_REACTIONS.forEach { emoji ->
                    Surface(
                        onClick = {
                            feedback?.playCue(JamBaziSoundEffect.CARD_DEAL_FLICK, view = view)
                            onSendReaction(emoji)
                            if (isSoloMode) onDismiss()
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("quick_reaction_$emoji")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = emoji, fontSize = 22.sp)
                        }
                    }
                }
            }

            if (contextualPhrases.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("contextual_banter_row"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    contextualPhrases.forEach { phrase ->
                        Surface(
                            onClick = {
                                feedback?.playCue(JamBaziSoundEffect.CARD_DEAL_FLICK, view = view)
                                if (onSendQuickPhrase != null) {
                                    onSendQuickPhrase(phrase)
                                } else {
                                    onSendChatMessage(phrase.wireTextFa)
                                }
                                if (isSoloMode) onDismiss()
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("contextual_phrase_${phrase.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(text = phrase.emoji, fontSize = 15.sp)
                                Text(
                                    text = phrase.textFa,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            if (isSoloMode) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("solo_quick_reactions_hint")
                ) {
                    Text(
                        text = "روی ایموجی یا جمله‌های سریع بزنید تا روی میز نمایش داده شوند — ربات‌ها هم گاهی جواب می‌دهند!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                return@Column
            }

            if (filteredMessages.isEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "هنوز پیام متنی ارسال نشده است. واکنش‌های ایموجی به‌صورت لحظه‌ای روی صفحه نمایش داده می‌شوند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 260.dp)
                        .testTag("session_chat_list"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredMessages, key = { it.id }) { msg ->
                        val isMine = msg.isLocal || msg.senderPlayerId == localPlayerId
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isMine) Arrangement.Start else Arrangement.End,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            if (isMine) {
                                PlayerAvatarBadge(
                                    avatarToken = msg.senderAvatarToken,
                                    displayName = msg.senderDisplayName,
                                    fallbackSeed = msg.senderPlayerId.value,
                                    size = 28.dp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isMine) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                modifier = Modifier.weight(1f, fill = false)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = if (isMine) "شما" else msg.senderDisplayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                            if (!isMine) {
                                Spacer(modifier = Modifier.width(6.dp))
                                PlayerAvatarBadge(
                                    avatarToken = msg.senderAvatarToken,
                                    displayName = msg.senderDisplayName,
                                    fallbackSeed = msg.senderPlayerId.value,
                                    size = 28.dp
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it.take(RoomSocialLimits.MAX_CHAT_TEXT_CHARS) },
                    singleLine = true,
                    textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Rtl),
                    label = { Text("پیام کوتاه...") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("session_chat_input")
                )
                FilledTonalIconButton(
                    onClick = {
                        val trimmed = draftText.trim()
                        if (trimmed.isNotEmpty()) {
                            feedback?.triggerHapticOnly(view)
                            onSendChatMessage(trimmed)
                            draftText = ""
                        }
                    },
                    enabled = draftText.trim().isNotEmpty(),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("session_chat_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "ارسال پیام"
                    )
                }
            }
        }
    }
}
