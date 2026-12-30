package com.example.ui.hokm

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.core.util.PersianDigits
import com.example.game.bot.BotPlayerCatalog
import com.example.game.hokm.HokmMatchState
import com.example.game.hokm.HokmPhase
import com.example.governance.EarlyTerminationVoteState
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.session.LiveSessionUiSnapshot
import com.example.ui.chaharbarg.CardRoomSoorStarburstEmblem
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.feedback.rememberTabletopHaptics
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.theme.ChaharBargSurEmerald
import com.example.ui.theme.PlayingCardIvoryFace
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SaffronGoldInkFallback
import com.example.ui.theme.SaffronGoldLight

@Composable
fun HokmResultsScreen(
    snapshot: LiveSessionUiSnapshot,
    hokmState: HokmMatchState,
    onAdvanceNextHand: () -> Unit,
    onReturnToLobby: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier,
    onReplaySoloMatch: () -> Unit = onReturnToLobby
) {
    var showLeaveDialog by remember { mutableStateOf(false) }
    BackHandler { showLeaveDialog = true }

    val room = snapshot.roomState
    val isMatchFinished = hokmState.phase == HokmPhase.MATCH_FINISHED
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val haptics = rememberTabletopHaptics()
    LaunchedEffect(isMatchFinished) {
        if (isMatchFinished) {
            GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE)
            haptics.accentPulse()
        }
    }
    val isSoloAiSession = remember(room.activeParticipants, snapshot.localPlayerId) {
        val active = room.activeParticipants
        active.any { BotPlayerCatalog.isBotPlayerId(it.playerId) } &&
            active.all { it.playerId == snapshot.localPlayerId || BotPlayerCatalog.isBotPlayerId(it.playerId) }
    }
    val isHumanHost = room.mode == RoomGovernanceMode.PLAYER_HOST &&
        room.humanHostPlayerId == snapshot.localPlayerId
    val canControlMatch = room.mode != RoomGovernanceMode.PLAYER_HOST || isHumanHost
    val lastHand = hokmState.completedHands.lastOrNull()
    val isKotResult = lastHand != null && (lastHand.isKot || lastHand.isHakemKot)
    LaunchedEffect(isKotResult, hokmState.handIndex) {
        if (isKotResult && !isMatchFinished) {
            GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE)
            haptics.accentPulse()
        }
    }

    val brassBorder = Brush.linearGradient(
        listOf(HokmPalette.BrassBright, HokmPalette.BrassMid, HokmPalette.BrassDeep, HokmPalette.BrassMid)
    )

    HokmWoodFeltTableShell(victoryGlow = isMatchFinished) {
        // لایه تیره (scrim) مستقل برای تمرکز روی تابلوی نتیجه چوب گردو بدون ادغام semantics
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x52080402))
        )
        ConfettiCannonOverlay(
            active = isMatchFinished && animationsEnabled,
            modifier = Modifier.zIndex(20f)
        )
        Scaffold(
            modifier = modifier
                .fillMaxSize()
                .testTag("hokm_results_screen"),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                val isLandscape = maxWidth >= maxHeight
                val isCompactPortrait = !isLandscape && (maxHeight < 560.dp || maxWidth < 360.dp)
                val isCompact = isLandscape || isCompactPortrait

                val topStanding = hokmState.standings.firstOrNull()
                val winnerText = if (hokmState.isTeamMode && topStanding != null) {
                    val myTeam = hokmState.teamAssignmentsByPlayer[snapshot.localPlayerId]
                    val winTeam = hokmState.teamAssignmentsByPlayer[topStanding.playerId]
                    if (winTeam == myTeam) "تیم ما (${winTeam?.titleFa ?: ""})" else winTeam?.titleFa ?: "تیم برتر"
                } else {
                    topStanding?.playerId?.let {
                        room.participants[it]?.displayName ?: it.value
                    } ?: "نامشخص"
                }

                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // نوار عنوان جمع‌وجور میز چوب گردو
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = if (isLandscape) 660.dp else 560.dp)
                            .padding(
                                horizontal = if (isCompact) 12.dp else 16.dp,
                                vertical = if (isCompact) 4.dp else 10.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isMatchFinished) {
                                "نتیجه نهایی حکم"
                            } else {
                                "دست ${hokmBidiIsolate(PersianDigits.format(hokmState.handIndex))} • خلاصه دست"
                            },
                            style = hokmTightTextStyle(
                                MaterialTheme.typography.titleMedium,
                                if (isCompact) 14.sp else 18.sp,
                                if (isCompact) 18.sp else 22.sp
                            ),
                            fontWeight = FontWeight.Black,
                            color = HokmPalette.BrassBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { showLeaveDialog = true },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = "خروج از اتاق",
                                tint = HokmPalette.IvoryCream
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .widthIn(max = if (isLandscape) 620.dp else 560.dp)
                            .navigationBarsPadding()
                            .testTag("hokm_results_list"),
                        contentPadding = PaddingValues(
                            horizontal = if (isCompact) 10.dp else 16.dp,
                            vertical = if (isCompact) 4.dp else 8.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 12.dp)
                    ) {
                        if (room.activeVote?.isOpen == true) {
                            item(key = "hokm_res_early_vote") {
                                HokmEarlyTerminationBanner(
                                    vote = room.activeVote,
                                    localPlayerId = snapshot.localPlayerId,
                                    onVote = onCastEarlyTerminationVote
                                )
                            }
                        }

                        // کارت اصلی نتیجه با قاب چوب گردو و زه برنجی دوبل + امتیاز نهایی BiDi + دکمه‌های کنارهم
                        item(key = "hokm_winner_card") {
                            Surface(
                                shape = RoundedCornerShape(if (isCompact) 18.dp else 22.dp),
                                color = HokmPalette.WalnutCard,
                                border = BorderStroke(width = 2.dp, brush = brassBorder),
                                shadowElevation = 0.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            horizontal = if (isCompact) 12.dp else 18.dp,
                                            vertical = if (isCompact) 10.dp else 16.dp
                                        ),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(if (isCompact) 7.dp else 10.dp)
                                ) {
                                    // مدالیون پیروزی + عنوان قهرمان
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 6.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("hokm_winner_banner")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = SaffronGold.copy(alpha = 0.22f),
                                                border = BorderStroke(1.2.dp, HokmPalette.BrassBright.copy(alpha = 0.85f)),
                                                modifier = Modifier.size(if (isCompact) 32.dp else 40.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Filled.EmojiEvents,
                                                        contentDescription = null,
                                                        tint = SaffronGoldLight,
                                                        modifier = Modifier.size(if (isCompact) 18.dp else 22.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = if (isMatchFinished) {
                                                    "قهرمان نهایی: $winnerText"
                                                } else {
                                                    "پیشتاز دست ${hokmBidiIsolate(PersianDigits.format(hokmState.handIndex))}: $winnerText"
                                                },
                                                style = hokmTightTextStyle(
                                                    MaterialTheme.typography.titleMedium,
                                                    if (isCompact) 14.5.sp else 18.sp,
                                                    if (isCompact) 18.sp else 22.sp
                                                ),
                                                fontWeight = FontWeight.Black,
                                                color = HokmPalette.BrassBright,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                        Text(
                                            text = lastHand?.finishReasonFa
                                                ?: "نتیجه رسمی دست ${hokmBidiIsolate(PersianDigits.format(hokmState.handIndex))}",
                                            style = hokmTightTextStyle(
                                                MaterialTheme.typography.bodySmall,
                                                if (isCompact) 10.5.sp else 12.5.sp,
                                                if (isCompact) 13.sp else 16.sp
                                            ),
                                            color = HokmPalette.TextMutedWarm,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    // نشان کُت / حاکم‌کُت (متن دقیق تست‌ها حفظ می‌شود)
                                    if (lastHand != null && (lastHand.isKot || lastHand.isHakemKot)) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (lastHand.isHakemKot) SaffronGold else ChaharBargSurEmerald,
                                            border = BorderStroke(1.dp, HokmPalette.BrassBright.copy(alpha = 0.72f)),
                                            modifier = Modifier.testTag("hokm_kot_badge")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                CardRoomSoorStarburstEmblem(
                                                    size = if (isCompact) 22.dp else 26.dp,
                                                    contentDescription = if (lastHand.isHakemKot) "نشان حاکم‌کُت" else "نشان کُت"
                                                )
                                                Text(
                                                    text = if (lastHand.isHakemKot) {
                                                        "حاکم‌کُت! +${PersianDigits.format(lastHand.pointsAwarded)} امتیاز"
                                                    } else {
                                                        "کُت! +${PersianDigits.format(lastHand.pointsAwarded)} امتیاز"
                                                    },
                                                    style = hokmTightTextStyle(
                                                        MaterialTheme.typography.labelMedium,
                                                        if (isCompact) 11.sp else 12.5.sp,
                                                        if (isCompact) 13.sp else 15.sp
                                                    ),
                                                    fontWeight = FontWeight.Black,
                                                    color = if (lastHand.isHakemKot) SaffronGoldInkFallback else PlayingCardIvoryFace
                                                )
                                            }
                                        }
                                    }

                                    // خلاصه امتیاز نهایی تیم‌ها با ایزوله‌سازی BiDi در داخل همان کارت قهرمانی
                                    if (lastHand != null && lastHand.tricksByScorer.size == 2) {
                                        val myScorerKey = hokmState.scorerKeyFor(snapshot.localPlayerId)
                                        val entries = lastHand.tricksByScorer.entries.toList()
                                        val myEntry = entries.firstOrNull { it.key == myScorerKey } ?: entries[0]
                                        val oppEntry = entries.firstOrNull { it.key != myEntry.key } ?: entries[1]
                                        val myCum = lastHand.cumulativeAfterHand[myEntry.key] ?: 0
                                        val oppCum = lastHand.cumulativeAfterHand[oppEntry.key] ?: 0
                                        val myLabel = if (lastHand.isTeamMode) "تیم ما" else "شما"
                                        val oppLabel = if (lastHand.isTeamMode) "تیم حریف" else room.participants[PlayerId(oppEntry.key)]?.displayName ?: "حریف"
                                        val scoreSummary = hokmBidiIsolate("${PersianDigits.format(myCum)} - ${PersianDigits.format(oppCum)}")
                                        val tricksSummary = hokmBidiIsolate("${PersianDigits.format(myEntry.value)}/${PersianDigits.format(oppEntry.value)}")

                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = Color(0xCC0E2A20),
                                            border = BorderStroke(1.dp, HokmPalette.BrassMid.copy(alpha = 0.55f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("hokm_hand_breakdown_card")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(
                                                        horizontal = if (isCompact) 10.dp else 14.dp,
                                                        vertical = if (isCompact) 6.dp else 10.dp
                                                    ),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text(
                                                        text = myLabel,
                                                        style = hokmTightTextStyle(MaterialTheme.typography.labelSmall, if (isCompact) 10.sp else 11.5.sp, 13.sp),
                                                        color = HokmPalette.TextMutedWarm,
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        text = hokmBidiIsolate("${PersianDigits.format(myEntry.value)} دست"),
                                                        style = hokmTightTextStyle(MaterialTheme.typography.labelSmall, if (isCompact) 9.5.sp else 11.sp, 12.sp),
                                                        color = SaffronGoldLight,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1
                                                    )
                                                }
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                                    modifier = Modifier.padding(horizontal = 8.dp)
                                                ) {
                                                    Text(
                                                        text = scoreSummary,
                                                        style = hokmTightTextStyle(
                                                            MaterialTheme.typography.headlineSmall,
                                                            if (isCompact) 20.sp else 26.sp,
                                                            if (isCompact) 22.sp else 28.sp
                                                        ),
                                                        fontWeight = FontWeight.Black,
                                                        color = HokmPalette.BrassBright,
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        text = "دست‌ها: $tricksSummary • ${lastHand.trumpSuit.symbol}\uFE0E ${lastHand.trumpSuit.titleFa}",
                                                        style = hokmTightTextStyle(
                                                            MaterialTheme.typography.labelSmall,
                                                            if (isCompact) 9.sp else 10.5.sp,
                                                            12.sp
                                                        ),
                                                        color = HokmPalette.IvoryCream,
                                                        maxLines = 1
                                                    )
                                                }
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text(
                                                        text = oppLabel,
                                                        style = hokmTightTextStyle(MaterialTheme.typography.labelSmall, if (isCompact) 10.sp else 11.5.sp, 13.sp),
                                                        color = HokmPalette.TextMutedWarm,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = hokmBidiIsolate("${PersianDigits.format(oppEntry.value)} دست"),
                                                        style = hokmTightTextStyle(MaterialTheme.typography.labelSmall, if (isCompact) 9.5.sp else 11.sp, 12.sp),
                                                        color = HokmPalette.IvoryCream,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // دکمه‌های عملیات کنارهم داخل همان کارت (بدون نیاز به اسکرول در Landscape و 320×470dp)
                                    if (!isMatchFinished) {
                                        val nextHakemName = hokmState.hakemPlayerId?.let {
                                            if (it == snapshot.localPlayerId) "شما" else room.participants[it]?.displayName ?: it.value.take(6)
                                        } ?: ""
                                        Button(
                                            onClick = onAdvanceNextHand,
                                            enabled = canControlMatch,
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = SaffronGold,
                                                contentColor = SaffronGoldInkFallback
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("hokm_next_hand_button")
                                        ) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (nextHakemName.isNotBlank()) {
                                                    "شروع دست بعدی (حاکم: $nextHakemName)"
                                                } else {
                                                    "ادامه بازی (شروع دست بعدی)"
                                                },
                                                fontWeight = FontWeight.Black,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    } else if (isSoloAiSession) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = onReplaySoloMatch,
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = SaffronGold,
                                                    contentColor = SaffronGoldInkFallback
                                                ),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp, max = 48.dp)
                                                    .testTag("hokm_replay_solo_button")
                                            ) {
                                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = "دست دوباره",
                                                    style = hokmTightTextStyle(
                                                        MaterialTheme.typography.labelLarge,
                                                        if (isCompact) 11.5.sp else 13.sp,
                                                        15.sp
                                                    ),
                                                    fontWeight = FontWeight.Black,
                                                    maxLines = 1
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = onRequestLeaveRoom,
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    containerColor = Color(0xCC24150C),
                                                    contentColor = HokmPalette.IvoryCream
                                                ),
                                                border = BorderStroke(1.2.dp, HokmPalette.BrassMid.copy(alpha = 0.82f)),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp, max = 48.dp)
                                                    .testTag("hokm_return_home_button")
                                            ) {
                                                Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(17.dp))
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = "خروج",
                                                    style = hokmTightTextStyle(
                                                        MaterialTheme.typography.labelLarge,
                                                        if (isCompact) 11.5.sp else 13.sp,
                                                        15.sp
                                                    ),
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    } else {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = onReturnToLobby,
                                                enabled = canControlMatch,
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = SaffronGold,
                                                    contentColor = SaffronGoldInkFallback
                                                ),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp, max = 48.dp)
                                                    .testTag("hokm_return_to_lobby_button")
                                            ) {
                                                Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(17.dp))
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = "بازگشت به لابی",
                                                    style = hokmTightTextStyle(
                                                        MaterialTheme.typography.labelLarge,
                                                        if (isCompact) 11.5.sp else 13.sp,
                                                        15.sp
                                                    ),
                                                    fontWeight = FontWeight.Black,
                                                    maxLines = 1
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = onRequestLeaveRoom,
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    containerColor = Color(0xCC24150C),
                                                    contentColor = HokmPalette.IvoryCream
                                                ),
                                                border = BorderStroke(1.2.dp, HokmPalette.BrassMid.copy(alpha = 0.82f)),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                                modifier = Modifier
                                                    .weight(0.75f)
                                                    .heightIn(min = 48.dp, max = 48.dp)
                                                    .testTag("hokm_return_home_button")
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(17.dp))
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = "خروج",
                                                    style = hokmTightTextStyle(
                                                        MaterialTheme.typography.labelLarge,
                                                        if (isCompact) 11.5.sp else 13.sp,
                                                        15.sp
                                                    ),
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (isMatchFinished && hokmState.standings.isNotEmpty()) {
                            item(key = "hokm_unified_podium") {
                                val hokmPodium = remember(snapshot, hokmState) {
                                    com.example.session.MatchAwardResolver.buildPayload(
                                        gameId = com.example.game.hokm.HokmConstants.GAME_ID,
                                        standings = hokmState.standings,
                                        displayNames = room.participants.mapValues { it.value.displayName },
                                        avatars = snapshot.participantAvatars,
                                        localPlayerId = snapshot.localPlayerId,
                                        localAvatarToken = snapshot.localAvatarToken
                                    )
                                }
                                if (hokmPodium != null) {
                                    com.example.ui.components.UnifiedVictoryPodiumCard(
                                        payload = hokmPodium,
                                        compact = isCompact
                                    )
                                }
                            }
                        }

                        // جزئیات ۳ نفره (فقط وقتی ۲ تیم نداریم)
                        if (lastHand != null && lastHand.tricksByScorer.size != 2) {
                            item(key = "hokm_hand_breakdown_3p") {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = HokmPalette.WalnutCard,
                                    border = BorderStroke(1.2.dp, HokmPalette.BrassMid.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("hokm_hand_breakdown_card")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "جزئیات دست ${hokmBidiIsolate(PersianDigits.format(lastHand.handIndex))} • حکم: ${lastHand.trumpSuit.titleFa} ${lastHand.trumpSuit.symbol}\uFE0E",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = HokmPalette.BrassBright
                                        )
                                        HorizontalDivider(color = HokmPalette.BrassDeep.copy(alpha = 0.35f))
                                        lastHand.tricksByScorer.entries.forEach { (key, tricks) ->
                                            val name = room.participants[PlayerId(key)]?.displayName ?: key.take(6)
                                            val cumScore = lastHand.cumulativeAfterHand[key] ?: 0
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = name,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = HokmPalette.IvoryCream
                                                )
                                                Text(
                                                    text = "${PersianDigits.format(tricks)} دست • کل: ${hokmBidiIsolate("${PersianDigits.format(cumScore)}/${PersianDigits.format(hokmState.config.targetMatchPoints)}")}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = SaffronGoldLight
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // جدول امتیازات کامل مسابقه
                        item(key = "hokm_standings") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = HokmPalette.WalnutCard,
                                border = BorderStroke(1.2.dp, HokmPalette.BrassMid.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(if (isCompact) 11.dp else 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp)
                                ) {
                                    Text(
                                        text = "جدول امتیازات (هدف: ${hokmBidiIsolate(PersianDigits.format(hokmState.config.targetMatchPoints))} امتیاز)",
                                        style = hokmTightTextStyle(
                                            MaterialTheme.typography.titleSmall,
                                            if (isCompact) 12.sp else 14.sp,
                                            if (isCompact) 15.sp else 18.sp
                                        ),
                                        fontWeight = FontWeight.Black,
                                        color = HokmPalette.BrassBright
                                    )
                                    hokmState.standings.forEach { st ->
                                        val name = room.participants[st.playerId]?.displayName ?: st.playerId.value
                                        val teamLabel = hokmState.teamAssignmentsByPlayer[st.playerId]?.let { team ->
                                            val isMyTeam = team == hokmState.teamAssignmentsByPlayer[snapshot.localPlayerId]
                                            if (isMyTeam) " (تیم ما)" else " (تیم حریف)"
                                        }.orEmpty()
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (st.rank == 1) Color(0xCC133326) else Color(0xB82A1A11),
                                            border = BorderStroke(
                                                0.8.dp,
                                                if (st.rank == 1) SaffronGold.copy(alpha = 0.55f) else HokmPalette.BrassDeep.copy(alpha = 0.35f)
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(
                                                        horizontal = if (isCompact) 10.dp else 12.dp,
                                                        vertical = if (isCompact) 6.dp else 8.dp
                                                    ),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "رتبه ${PersianDigits.format(st.rank)} — $name$teamLabel",
                                                    style = hokmTightTextStyle(
                                                        MaterialTheme.typography.bodySmall,
                                                        if (isCompact) 11.sp else 13.sp,
                                                        if (isCompact) 14.sp else 16.sp
                                                    ),
                                                    fontWeight = FontWeight.Bold,
                                                    color = HokmPalette.IvoryCream,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = "${hokmBidiIsolate(PersianDigits.format(st.totalScore))} امتیاز",
                                                    style = hokmTightTextStyle(
                                                        MaterialTheme.typography.labelMedium,
                                                        if (isCompact) 11.sp else 12.5.sp,
                                                        14.sp
                                                    ),
                                                    fontWeight = FontWeight.Black,
                                                    color = if (st.rank == 1) SaffronGoldLight else HokmPalette.TextMutedWarm,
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
            }
        }
    }

    if (showLeaveDialog) {
        HokmLeaveConfirmDialog(
            onConfirm = {
                showLeaveDialog = false
                onRequestLeaveRoom()
            },
            onDismiss = { showLeaveDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HokmEarlyTerminationBanner(
    vote: EarlyTerminationVoteState,
    localPlayerId: PlayerId,
    onVote: (Boolean) -> Unit
) {
    val myChoice = vote.votes[localPlayerId]
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hokm_early_vote_banner"),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "رأی‌گیری پایان زودهنگام حکم",
                    style = MaterialTheme.typography.titleSmall
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onVote(true) },
                    enabled = myChoice == null,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("hokm_early_vote_yes")
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("موافق")
                }
                OutlinedButton(
                    onClick = { onVote(false) },
                    enabled = myChoice == null,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("hokm_early_vote_no")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("ادامه بازی")
                }
            }
        }
    }
}

@Composable
fun HokmLeaveConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("خروج از بازی حکم") },
        text = { Text("آیا مطمئن هستید که می‌خواهید اتاق بازی را ترک کنید؟") },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text("خروج از اتاق")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("ادامه بازی")
            }
        }
    )
}
