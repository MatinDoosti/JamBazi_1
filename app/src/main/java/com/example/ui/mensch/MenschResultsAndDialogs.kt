package com.example.ui.mensch

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.core.util.PersianDigits
import com.example.game.bot.BotPlayerCatalog
import com.example.game.mensch.MenschColor
import com.example.game.mensch.MenschFinishReason
import com.example.game.mensch.MenschMatchState
import com.example.session.LiveSessionUiSnapshot
import com.example.ui.carddeck.shortTabletopPlayerName
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.motion.BeveledGameButton
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.theme.SaffronGold

private fun resultColorAccent(color: MenschColor?): Color = when (color) {
    MenschColor.RED -> menschRichPrimary(MenschColor.RED)
    MenschColor.BLUE -> menschRichPrimary(MenschColor.BLUE)
    MenschColor.GREEN -> menschRichPrimary(MenschColor.GREEN)
    MenschColor.YELLOW -> menschRichPrimary(MenschColor.YELLOW)
    null -> Color(0xFF64748B)
}

/**
 * مودال/صفحه پیروزی رومیزی و جمع‌وجور بازی «منچ» (Phase 73) — سازگار با Portrait و Landscape بدون اسکرول و بدون تداخل معنایی.
 */
@Composable
fun MenschResultsScreen(
    snapshot: LiveSessionUiSnapshot,
    menschState: MenschMatchState,
    onReturnToLobby: () -> Unit,
    onReplaySoloMatch: () -> Unit = {},
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    val winners = menschState.standings.filter { it.rank == 1 }
    val winnerNames = winners.joinToString(" و ") { standing ->
        val pid = standing.playerId
        val raw = menschState.participants[pid]?.displayName ?: pid.value
        shortTabletopPlayerName(raw, pid).first
    }
    val localWon = winners.any { it.playerId == snapshot.localPlayerId }

    val isSoloAiSession = snapshot.roomState.participants.values.any {
        it.playerId != snapshot.localPlayerId && BotPlayerCatalog.isBotPlayerId(it.playerId)
    } && snapshot.roomState.participants.values.count { !BotPlayerCatalog.isBotPlayerId(it.playerId) } <= 1

    val finishReasonText = when (menschState.finishReason) {
        MenschFinishReason.ALL_PAWNS_FINISHED -> "هر ۴ مهره برنده به پایان رسید"
        MenschFinishReason.EARLY_TERMINATION -> "پایان زودهنگام با رأی‌گیری"
        MenschFinishReason.INSUFFICIENT_ACTIVE_PLAYERS -> "کاهش بازیکنان فعال"
        null -> "مسابقه منچ تمام شد"
    }

    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    LaunchedEffect(Unit) {
        GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE)
    }

    MenschWoodTableShell(victoryGlow = true, modifier = modifier) {
        // لایه تارکننده مستقل (sibling، نه wrapper) تا معناشناسی فرزندان ادغام نشود
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x88080B10))
                .zIndex(1f)
        )

        ConfettiCannonOverlay(
            active = animationsEnabled,
            modifier = Modifier.zIndex(20f)
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .zIndex(10f)
                .testTag("mensch_results_screen"),
            contentAlignment = Alignment.Center
        ) {
            val isLandscape = maxWidth >= maxHeight
            val isCompactHeight = maxHeight < 560.dp || maxWidth < 360.dp
            val cardMaxWidth = if (isLandscape) 480.dp else 400.dp

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xF5121821),
                border = BorderStroke(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(MenschPalette.BrassBright, MenschPalette.BrassDeep, MenschPalette.BrassBright)
                    )
                ),
                shadowElevation = 18.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = cardMaxWidth)
                    .heightIn(max = maxHeight - 4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (isCompactHeight) 12.dp else 16.dp,
                            vertical = if (isCompactHeight) 9.dp else 14.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 5.dp else 9.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // ۱. هدر جام و برنده + دکمه خروج سریع
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = if (isCompactHeight) 48.dp else 56.dp)
                            .testTag("mensch_winner_card"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (isCompactHeight) 34.dp else 40.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(Color(0xFFFFF3B0), SaffronGold, Color(0xFF8A5D03))
                                    )
                                )
                                .border(1.4.dp, Color(0xFFFFF8D6), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = "جام قهرمانی",
                                tint = Color(0xFF2B1B05),
                                modifier = Modifier.size(if (isCompactHeight) 18.dp else 22.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.Start,
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = if (localWon) "پیروزی درخشان!" else "پایان مسابقه منچ",
                                style = menschTightTextStyle(
                                    base = MaterialTheme.typography.titleMedium,
                                    fontSize = if (isCompactHeight) 14.sp else 16.5.sp,
                                    lineHeight = if (isCompactHeight) 16.sp else 19.sp
                                ),
                                fontWeight = FontWeight.Black,
                                color = MenschPalette.BrassBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (winners.size > 1) {
                                    "برندگان مشترک: ${winnerNames.ifBlank { "—" }}"
                                } else {
                                    "قهرمان میز: ${winnerNames.ifBlank { "—" }}"
                                },
                                style = menschTightTextStyle(
                                    base = MaterialTheme.typography.labelMedium,
                                    fontSize = if (isCompactHeight) 10.5.sp else 12.sp,
                                    lineHeight = if (isCompactHeight) 12.sp else 14.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFE7F5EE),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onRequestLeaveRoom,
                            modifier = Modifier.testTag("mensch_results_leave_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = "خروج امن از اتاق",
                                tint = Color(0xFFFCA5A5),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // برچسب خلاصه قوانین / علت پایان
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MenschTensionPill(
                            label = finishReasonText,
                            accentColor = MenschPalette.BrassMid,
                            heightCap = 22.dp
                        )
                        if (menschState.config.safeStartSquares) {
                            MenschTensionPill(
                                label = "خانه امن",
                                accentColor = MenschPalette.EmeraldWin,
                                heightCap = 22.dp
                            )
                        }
                    }

                    // ۲. جدول رتبه‌بندی کامل (فشرده، با حداکثر ۴ سطر تمیز و ارتفاع کنترل‌شده)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mensch_results_list"),
                        verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 4.dp else 6.dp)
                    ) {
                        menschState.standings.forEach { standing ->
                            val rawName = menschState.participants[standing.playerId]?.displayName
                                ?: standing.playerId.value
                            val shortName = shortTabletopPlayerName(rawName, standing.playerId).first
                            val color = menschState.colorByPlayer[standing.playerId]
                            val accent = resultColorAccent(color)
                            val finished = menschState.finishedCountFor(standing.playerId)
                            val captures = menschState.capturesByPlayer[standing.playerId] ?: 0
                            val isWinner = standing.rank == 1
                            val isYou = standing.playerId == snapshot.localPlayerId
                            val medal = when (standing.rank) {
                                1 -> "🥇"
                                2 -> "🥈"
                                3 -> "🥉"
                                else -> menschBidiIsolate("${PersianDigits.format(standing.rank)}.")
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = when {
                                    isWinner -> Color(0x36F59E0B)
                                    isYou -> Color(0x2810B981)
                                    else -> Color(0x18FFFFFF)
                                },
                                border = BorderStroke(
                                    width = if (isWinner || isYou) 1.2.dp else 0.7.dp,
                                    color = when {
                                        isWinner -> MenschPalette.BrassBright
                                        isYou -> MenschPalette.EmeraldWin.copy(alpha = 0.85f)
                                        else -> accent.copy(alpha = 0.45f)
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 36.dp, max = if (isCompactHeight) 44.dp else 52.dp)
                                    .testTag("mensch_standing_${standing.playerId.value}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            horizontal = if (isCompactHeight) 8.dp else 10.dp,
                                            vertical = if (isCompactHeight) 4.dp else 6.dp
                                        ),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(if (isCompactHeight) 24.dp else 28.dp)
                                            .background(accent, CircleShape)
                                            .border(
                                                width = if (isWinner) 1.6.dp else 1.dp,
                                                color = if (isWinner) SaffronGold else Color.White.copy(alpha = 0.75f),
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = medal,
                                            style = menschTightTextStyle(
                                                base = MaterialTheme.typography.labelSmall,
                                                fontSize = if (isCompactHeight) 10.5.sp else 12.sp,
                                                lineHeight = if (isCompactHeight) 12.sp else 14.sp
                                            ),
                                            fontWeight = FontWeight.Black,
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(1.dp)
                                    ) {
                                        Text(
                                            text = if (isYou) "$shortName (شما)" else shortName,
                                            style = menschTightTextStyle(
                                                base = MaterialTheme.typography.titleSmall,
                                                fontSize = if (isCompactHeight) 11.sp else 12.5.sp,
                                                lineHeight = if (isCompactHeight) 13.sp else 14.5.sp
                                            ),
                                            fontWeight = if (isWinner || isYou) FontWeight.Black else FontWeight.SemiBold,
                                            color = if (isWinner) MenschPalette.BrassBright else Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "رنگ ${color?.titleFa ?: "—"} • زده: ${menschBidiIsolate(PersianDigits.format(captures))}",
                                            style = menschTightTextStyle(
                                                base = MaterialTheme.typography.labelSmall,
                                                fontSize = if (isCompactHeight) 8.8.sp else 9.8.sp,
                                                lineHeight = if (isCompactHeight) 10.sp else 11.5.sp
                                            ),
                                            color = Color(0xFFCBD5E1),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = accent.copy(alpha = 0.24f),
                                        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.75f))
                                    ) {
                                        Text(
                                            text = "${menschBidiIsolate("${PersianDigits.format(finished)}/۴")} مهره",
                                            style = menschTightTextStyle(
                                                base = MaterialTheme.typography.labelMedium,
                                                fontSize = if (isCompactHeight) 9.5.sp else 10.5.sp,
                                                lineHeight = if (isCompactHeight) 11.sp else 12.5.sp
                                            ),
                                            fontWeight = FontWeight.Black,
                                            color = Color.White,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // ۳. دکمه‌های کنار هم «دست دوباره» + «خروج»
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BeveledGameButton(
                            text = if (isSoloAiSession) "دست دوباره" else "بازگشت به لابی",
                            icon = Icons.Filled.Refresh,
                            onClick = if (isSoloAiSession) onReplaySoloMatch else onReturnToLobby,
                            topColor = MenschPalette.EmeraldWin,
                            bottomLipColor = MenschPalette.EmeraldWinDeep,
                            cornerRadius = 11.dp,
                            lipDepth = 4.dp,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1.25f)
                                .testTag(if (isSoloAiSession) "mensch_replay_solo_button" else "mensch_return_to_lobby_button")
                        )

                        Surface(
                            onClick = onRequestLeaveRoom,
                            shape = RoundedCornerShape(11.dp),
                            color = MenschPalette.SlateCard,
                            border = BorderStroke(1.2.dp, MenschPalette.SlateBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("mensch_return_home_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "خروج",
                                    color = Color(0xFFE2E8F0),
                                    fontWeight = FontWeight.Black,
                                    fontSize = 13.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
