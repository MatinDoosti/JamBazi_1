package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.session.FloatingTabletopEmote
import com.example.session.UnifiedVictoryPodiumPayload
import com.example.session.social.BotReactionTrigger
import com.example.ui.motion.GamePacingConfig
import com.example.ui.theme.SaffronGold
import kotlinx.coroutines.delay

/**
 * دکمه شناور و غیرمسدودکننده «سکوی قهرمانی» برای تمام ۲۴ بازی در پایان مسابقه.
 * هیچ دکمه یا `testTag` موجود روی صفحه نتایج بازی‌ها را نمی‌پوشاند و تنها با لمس کاربر باز می‌شود.
 */
@Composable
fun BoxScope.UnifiedPodiumFloatingTrigger(
    visible: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)) + scaleIn(tween(200), initialScale = 0.88f),
        exit = fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.9f),
        modifier = modifier
            .align(Alignment.TopStart)
            .statusBarsPadding()
            .padding(start = 10.dp, top = 56.dp)
            .zIndex(34f)
    ) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(999.dp),
            color = Color(0xF0241A10),
            border = BorderStroke(1.3.dp, SaffronGold.copy(alpha = 0.88f)),
            shadowElevation = 6.dp,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("unified_podium_trigger_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = "مشاهده سکوی قهرمانی",
                    tint = Color(0xFFF9D976),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "سکو و جوایز",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFFFFF8E8),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * پوشش مودال با پس‌زمینه مستقل (sibling scrim) برای نمایش سکوی قهرمانی یکپارچه.
 */
@Composable
fun UnifiedVictoryPodiumOverlayModal(
    payload: UnifiedVictoryPodiumPayload,
    returnButtonLabelFa: String,
    onRematch: (() -> Unit)?,
    onReturnToLobby: (() -> Unit)?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    extraFooterContent: (@Composable () -> Unit)? = null
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(65f)
            .testTag("unified_podium_modal_overlay"),
        contentAlignment = Alignment.Center
    ) {
        // Sibling scrim to keep semantics separated cleanly
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xAA080604))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xE8241A10),
                    border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.65f))
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("unified_podium_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "بستن سکوی قهرمانی",
                            tint = Color(0xFFFFF8E8),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            UnifiedVictoryPodiumCard(
                payload = payload,
                returnButtonLabelFa = returnButtonLabelFa,
                onRematch = onRematch?.let { cb ->
                    {
                        onDismiss()
                        cb()
                    }
                },
                onReturnToLobby = onReturnToLobby?.let { cb ->
                    {
                        onDismiss()
                        cb()
                    }
                },
                compact = false
            )

            extraFooterContent?.invoke()
        }
    }
}

/**
 * نمایشگر حباب کوتاه و غیرمسدودکننده برای کل‌کل‌های متنی زمینه‌محور (محلی / ربات).
 * در حالت تست یا خاموش بودن انیمیشن‌ها کاملاً مخفی و بی‌اثر است.
 */
@Composable
fun BoxScope.LocalTabletopBanterBubble(
    bubble: FloatingTabletopEmote?,
    onExpired: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animationsEnabled = LocalTabletopAnimationsEnabled.current && !GamePacingConfig.instantForTests
    if (!animationsEnabled || bubble == null) return

    LaunchedEffect(bubble.id) {
        delay(BotReactionTrigger.BUBBLE_TTL_MS)
        onExpired()
    }

    AnimatedVisibility(
        visible = true,
        enter = fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.86f),
        exit = fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.9f),
        modifier = modifier
            .align(Alignment.TopEnd)
            .statusBarsPadding()
            .padding(top = 104.dp, end = 12.dp)
            .zIndex(38f)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xF017120D),
            border = BorderStroke(1.2.dp, SaffronGold.copy(alpha = 0.84f)),
            shadowElevation = 6.dp,
            modifier = Modifier
                .widthIn(max = 228.dp)
                .testTag("local_banter_bubble_${bubble.senderPlayerId.value}")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(text = bubble.emoji, fontSize = 15.sp)
                Text(
                    text = "${bubble.senderDisplayName}: ${bubble.phraseFa}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFF8E8),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
