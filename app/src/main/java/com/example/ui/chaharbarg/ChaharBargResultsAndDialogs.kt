package com.example.ui.chaharbarg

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.core.util.PersianDigits
import com.example.game.bot.BotPlayerCatalog
import com.example.game.carddeck.PlayingRank
import com.example.game.carddeck.PlayingSuit
import com.example.game.carddeck.StandardPlayingCard
import com.example.game.chaharbarg.ChaharBargMatchState
import com.example.game.chaharbarg.ChaharBargPhase
import com.example.governance.EarlyTerminationVoteState
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.session.LiveSessionUiSnapshot
import com.example.ui.carddeck.StandardPlayingCardFace
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.feedback.rememberTabletopHaptics
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SaffronGoldLight

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChaharBargResultsScreen(
    snapshot: LiveSessionUiSnapshot,
    cbState: ChaharBargMatchState,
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
    val isMatchFinished = cbState.phase == ChaharBargPhase.MATCH_FINISHED
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val haptics = rememberTabletopHaptics()
    LaunchedEffect(isMatchFinished) {
        if (isMatchFinished) {
            haptics.accentPulse()
            GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE)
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
    val lastHand = cbState.completedHands.lastOrNull()
    val myScorerKey = cbState.scorerKeyFor(snapshot.localPlayerId)

    val brassBorder = remember {
        Brush.linearGradient(
            listOf(CbPalette.BrassBright, CbPalette.BrassMid, CbPalette.BrassDeep, CbPalette.BrassMid)
        )
    }

    ChaharBargWoodCarpetTableShell(victoryGlow = isMatchFinished) {
        // لایه تاریک‌کننده مستقل (بدون ادغام semantics)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (isMatchFinished) 0.42f else 0.26f))
        )
        ConfettiCannonOverlay(
            active = isMatchFinished && animationsEnabled,
            modifier = Modifier.zIndex(20f)
        )

        Scaffold(
            modifier = modifier
                .fillMaxSize()
                .testTag("chahar_barg_results_screen"),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val isLandscape = maxWidth >= maxHeight
                val isCompactPortrait = !isLandscape && (maxHeight < 560.dp || maxWidth < 360.dp)
                val isCompactViewport = isLandscape || isCompactPortrait

                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // نوار عنوان باریک بالای صفحه
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 720.dp)
                            .statusBarsPadding()
                            .padding(
                                horizontal = if (isCompactViewport) 10.dp else 14.dp,
                                vertical = if (isCompactViewport) 4.dp else 8.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isMatchFinished) {
                                "نتیجه نهایی چهاربرگ"
                            } else {
                                "دست ${cbBidiIsolate(PersianDigits.format(cbState.handIndex))} • خلاصه امتیازات"
                            },
                            style = cbTightTextStyle(
                                if (isCompactViewport) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                                if (isCompactViewport) 14.sp else 18.sp,
                                if (isCompactViewport) 17.sp else 22.sp
                            ),
                            fontWeight = FontWeight.Black,
                            color = CbPalette.BrassBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = CircleShape,
                            color = CbPalette.ObsidianPlaque,
                            border = BorderStroke(0.9.dp, CbPalette.BrassMid.copy(alpha = 0.55f)),
                            modifier = Modifier.size(if (isCompactViewport) 34.dp else 40.dp)
                        ) {
                            IconButton(
                                onClick = { showLeaveDialog = true },
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                    contentDescription = "خروج از اتاق",
                                    tint = CbPalette.IvoryCream,
                                    modifier = Modifier.size(if (isCompactViewport) 16.dp else 18.dp)
                                )
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .widthIn(max = if (isLandscape) 640.dp else 720.dp)
                            .navigationBarsPadding()
                            .testTag("chahar_barg_results_list"),
                        contentPadding = PaddingValues(
                            horizontal = if (isCompactViewport) 10.dp else 16.dp,
                            vertical = if (isCompactViewport) 6.dp else 12.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(if (isCompactViewport) 8.dp else 12.dp)
                    ) {
                        if (room.activeVote?.isOpen == true) {
                            item(key = "cb_res_early_vote") {
                                ChaharBargEarlyTerminationBanner(
                                    vote = room.activeVote,
                                    localPlayerId = snapshot.localPlayerId,
                                    onVote = onCastEarlyTerminationVote
                                )
                            }
                        }

                        // کارت اصلی پیروزی / نتیجه دست + امتیاز نهایی BiDi + دکمه‌های اقدام (همیشه بدون اسکرول در دید)
                        item(key = "cb_winner_card") {
                            val topStanding = cbState.standings.firstOrNull()
                            val winnerText = if (cbState.isTeamMode && topStanding != null) {
                                val winningTeam = cbState.teamAssignmentsByPlayer[topStanding.playerId]
                                winningTeam?.titleFa ?: "تیم برتر"
                            } else {
                                topStanding?.playerId?.let {
                                    room.participants[it]?.displayName ?: it.value
                                } ?: "نامشخص"
                            }
                            val subtitle = buildString {
                                if (lastHand != null) {
                                    append(lastHand.finishReasonFa)
                                    if (lastHand.leftoverTableCardsSwept.isNotEmpty()) {
                                        append(" • جاروی آخر زمین: ${cbBidiIsolate(PersianDigits.format(lastHand.leftoverTableCardsSwept.size))} کارت")
                                    }
                                } else {
                                    append("نتیجه دست ${cbBidiIsolate(PersianDigits.format(cbState.handIndex))}")
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(if (isCompactViewport) 18.dp else 22.dp),
                                color = CbPalette.WalnutCard,
                                border = BorderStroke(1.6.dp, brassBorder),
                                shadowElevation = 14.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chahar_barg_winner_banner")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            horizontal = if (isCompactViewport) 12.dp else 18.dp,
                                            vertical = if (isCompactViewport) 10.dp else 16.dp
                                        ),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(if (isCompactViewport) 7.dp else 10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = SaffronGold.copy(alpha = 0.2f),
                                            border = BorderStroke(1.dp, CbPalette.BrassBright.copy(alpha = 0.72f)),
                                            modifier = Modifier.size(if (isCompactViewport) 32.dp else 40.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.EmojiEvents,
                                                    contentDescription = null,
                                                    tint = CbPalette.BrassBright,
                                                    modifier = Modifier.size(if (isCompactViewport) 18.dp else 22.dp)
                                                )
                                            }
                                        }
                                        Column(
                                            horizontalAlignment = Alignment.Start,
                                            modifier = Modifier.weight(1f, fill = false)
                                        ) {
                                            Text(
                                                text = if (isMatchFinished) {
                                                    "قهرمان نهایی: $winnerText"
                                                } else {
                                                    "پیشتاز دست ${cbBidiIsolate(PersianDigits.format(cbState.handIndex))}: $winnerText"
                                                },
                                                style = cbTightTextStyle(
                                                    MaterialTheme.typography.titleMedium,
                                                    if (isCompactViewport) 13.5.sp else 17.sp,
                                                    if (isCompactViewport) 16.sp else 21.sp
                                                ),
                                                fontWeight = FontWeight.Black,
                                                color = CbPalette.BrassBright,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = subtitle,
                                                style = cbTightTextStyle(
                                                    MaterialTheme.typography.bodySmall,
                                                    if (isCompactViewport) 10.sp else 12.sp,
                                                    if (isCompactViewport) 13.sp else 16.sp
                                                ),
                                                color = CbPalette.TextMutedWarm,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    // نمایش بزرگ و خوانای امتیاز دو طرف با ایزوله‌سازی BiDi
                                    if (lastHand != null && lastHand.scorerBreakdowns.size == 2) {
                                        val mine = lastHand.scorerBreakdowns.firstOrNull { it.scorerKey == myScorerKey }
                                            ?: lastHand.scorerBreakdowns[0]
                                        val opp = lastHand.scorerBreakdowns.firstOrNull { it.scorerKey != mine.scorerKey }
                                            ?: lastHand.scorerBreakdowns[1]
                                        val myLabel = if (lastHand.isTeamMode) "ما" else "شما"
                                        val oppLabel = if (lastHand.isTeamMode) {
                                            "حریف"
                                        } else {
                                            room.participants[opp.memberPlayerIds.firstOrNull()]?.displayName ?: "حریف"
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = CbPalette.WalnutCardInner,
                                            border = BorderStroke(1.dp, CbPalette.BrassMid.copy(alpha = 0.42f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(
                                                        horizontal = if (isCompactViewport) 10.dp else 16.dp,
                                                        vertical = if (isCompactViewport) 7.dp else 11.dp
                                                    ),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceEvenly
                                            ) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text(
                                                        text = myLabel,
                                                        style = cbTightTextStyle(MaterialTheme.typography.labelSmall, 10.sp, 12.sp),
                                                        color = CbPalette.SurEmeraldBright,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        text = cbBidiIsolate("+${PersianDigits.format(mine.handTotalPoints)}"),
                                                        style = cbTightTextStyle(MaterialTheme.typography.labelSmall, 9.5.sp, 11.sp),
                                                        color = CbPalette.TextMutedWarm
                                                    )
                                                }
                                                Text(
                                                    text = cbBidiIsolate(
                                                        "${PersianDigits.format(mine.cumulativeAfterHand)} - ${PersianDigits.format(opp.cumulativeAfterHand)}"
                                                    ),
                                                    style = cbTightTextStyle(
                                                        MaterialTheme.typography.headlineMedium,
                                                        if (isCompactViewport) 22.sp else 30.sp,
                                                        if (isCompactViewport) 26.sp else 34.sp
                                                    ),
                                                    fontWeight = FontWeight.Black,
                                                    color = CbPalette.IvoryCream,
                                                    maxLines = 1
                                                )
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text(
                                                        text = oppLabel,
                                                        style = cbTightTextStyle(MaterialTheme.typography.labelSmall, 10.sp, 12.sp),
                                                        color = Color(0xFFFFA4A4),
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = cbBidiIsolate("+${PersianDigits.format(opp.handTotalPoints)}"),
                                                        style = cbTightTextStyle(MaterialTheme.typography.labelSmall, 9.5.sp, 11.sp),
                                                        color = CbPalette.TextMutedWarm
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // دکمه‌های اقدام بلافاصله قابل‌دیدن و کلیک بدون نیاز به اسکرول
                                    when {
                                        !isMatchFinished -> {
                                            Button(
                                                onClick = onAdvanceNextHand,
                                                enabled = canControlMatch,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = CbPalette.CrimsonButton,
                                                    contentColor = Color.White,
                                                    disabledContainerColor = Color(0xFF423033),
                                                    disabledContentColor = Color(0xFFBDAAAD)
                                                ),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = if (isCompactViewport) 44.dp else 50.dp)
                                                    .testTag("cb_next_hand_button")
                                            ) {
                                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "ادامه بازی (شروع دست بعدی)",
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1
                                                )
                                            }
                                        }

                                        isSoloAiSession -> {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Button(
                                                    onClick = onReplaySoloMatch,
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = CbPalette.SurEmerald,
                                                        contentColor = Color.White
                                                    ),
                                                    shape = RoundedCornerShape(12.dp),
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                        .testTag("cb_replay_solo_button")
                                                ) {
                                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("دست دوباره", fontWeight = FontWeight.Bold, maxLines = 1)
                                                }
                                                OutlinedButton(
                                                    onClick = onRequestLeaveRoom,
                                                    colors = ButtonDefaults.outlinedButtonColors(
                                                        containerColor = CbPalette.ObsidianPlaque,
                                                        contentColor = CbPalette.IvoryCream
                                                    ),
                                                    border = BorderStroke(1.dp, CbPalette.BrassMid.copy(alpha = 0.72f)),
                                                    shape = RoundedCornerShape(12.dp),
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                        .testTag("cb_return_home_button")
                                                ) {
                                                    Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("خروج", fontWeight = FontWeight.Bold, maxLines = 1)
                                                }
                                            }
                                        }

                                        else -> {
                                            Button(
                                                onClick = onReturnToLobby,
                                                enabled = canControlMatch,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = CbPalette.CrimsonButton,
                                                    contentColor = Color.White,
                                                    disabledContainerColor = Color(0xFF423033),
                                                    disabledContentColor = Color(0xFFBDAAAD)
                                                ),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = if (isCompactViewport) 44.dp else 50.dp)
                                                    .testTag("cb_return_to_lobby_button")
                                            ) {
                                                Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("بازگشت به لابی اتاق", fontWeight = FontWeight.Bold, maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (isMatchFinished && cbState.standings.isNotEmpty()) {
                            item(key = "cb_unified_podium") {
                                val cbPodium = remember(snapshot, cbState) {
                                    com.example.session.MatchAwardResolver.buildPayload(
                                        gameId = com.example.game.chaharbarg.ChaharBargConstants.GAME_ID,
                                        standings = cbState.standings,
                                        displayNames = room.participants.mapValues { it.value.displayName },
                                        avatars = snapshot.participantAvatars,
                                        localPlayerId = snapshot.localPlayerId,
                                        localAvatarToken = snapshot.localAvatarToken
                                    )
                                }
                                if (cbPodium != null) {
                                    com.example.ui.components.UnifiedVictoryPodiumCard(
                                        payload = cbPodium,
                                        compact = isCompactViewport
                                    )
                                }
                            }
                        }

                        // جزئیات کلاسیک امتیازات دست: خاج، ۱۰ خشت، ۲ خاج، سربازها، آس‌ها و سورها
                        if (lastHand != null) {
                            item(key = "cb_hand_breakdown") {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("cb_hand_breakdown_card"),
                                    shape = RoundedCornerShape(18.dp),
                                    color = CbPalette.WalnutCard,
                                    border = BorderStroke(1.2.dp, CbPalette.BrassMid.copy(alpha = 0.65f)),
                                    shadowElevation = 8.dp
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(if (isCompactViewport) 11.dp else 15.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "ریز امتیازات دست ${cbBidiIsolate(PersianDigits.format(lastHand.handIndex))}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Black,
                                            color = CbPalette.BrassBright,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth()
                                        )

                                        lastHand.scorerBreakdowns.forEach { bd ->
                                            val isMySide = bd.scorerKey == myScorerKey
                                            val memberNames = bd.memberPlayerIds.joinToString(" و ") { pid ->
                                                room.participants[pid]?.displayName ?: pid.value.take(6)
                                            }
                                            val header = if (bd.scorerKey.startsWith("TEAM_")) {
                                                val prefix = if (isMySide) "امتیاز ما" else "امتیاز حریف"
                                                "$prefix • $memberNames"
                                            } else {
                                                memberNames.ifBlank { bd.scorerKey }
                                            }
                                            val scoringCards = remember(cbState.capturedCardsByScorer, bd.scorerKey) {
                                                chaharBargScoringCardsForDisplay(
                                                    cbState.capturedCardsByScorer[bd.scorerKey].orEmpty()
                                                )
                                            }
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("cb_breakdown_card_${bd.scorerKey}"),
                                                shape = RoundedCornerShape(13.dp),
                                                color = if (isMySide) CbPalette.ObsidianMySide else CbPalette.ObsidianOppSide,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isMySide) CbPalette.SurEmeraldBright.copy(alpha = 0.45f) else CbPalette.BrassMid.copy(alpha = 0.35f)
                                                )
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(11.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = header,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = CbPalette.IvoryCream,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        Text(
                                                            text = "${cbBidiIsolate("+${PersianDigits.format(bd.handTotalPoints)}")} (کل: ${cbBidiIsolate(PersianDigits.format(bd.cumulativeAfterHand))})",
                                                            style = MaterialTheme.typography.labelLarge,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = if (isMySide) CbPalette.SurEmeraldBright else SaffronGoldLight
                                                        )
                                                    }

                                                    FlowRow(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        ChaharBargScoreChecklistChip(
                                                            label = "هفت خاج",
                                                            earned = bd.mostClubsPoints > 0,
                                                            detail = "${cbBidiIsolate(PersianDigits.format(bd.clubCount))} خاج"
                                                        )
                                                        ChaharBargScoreChecklistChip(
                                                            label = "۱۰ خشت",
                                                            earned = bd.hasTenDiamonds
                                                        )
                                                        ChaharBargScoreChecklistChip(
                                                            label = "۲ خاج",
                                                            earned = bd.hasTwoClubs
                                                        )
                                                        ChaharBargScoreChecklistChip(
                                                            label = "${cbBidiIsolate(PersianDigits.format(bd.jackCount))} سرباز",
                                                            earned = bd.jackCount > 0
                                                        )
                                                        ChaharBargScoreChecklistChip(
                                                            label = "${cbBidiIsolate(PersianDigits.format(bd.aceCount))} آس",
                                                            earned = bd.aceCount > 0
                                                        )
                                                        ChaharBargScoreChecklistChip(
                                                            label = "${cbBidiIsolate(PersianDigits.format(bd.normalSurCount))} سور",
                                                            earned = bd.normalSurCount > 0,
                                                            highlightGold = bd.normalSurCount > 0
                                                        )
                                                        if (bd.jackSurCount > 0 || cbState.config.allowJackSur) {
                                                            ChaharBargScoreChecklistChip(
                                                                label = "${cbBidiIsolate(PersianDigits.format(bd.jackSurCount))} سور سرباز",
                                                                earned = bd.jackSurCount > 0,
                                                                highlightGold = bd.jackSurCount > 0
                                                            )
                                                        }
                                                    }

                                                    if (scoringCards.isNotEmpty()) {
                                                        HorizontalDivider(color = CbPalette.BrassMid.copy(alpha = 0.22f))
                                                        Text(
                                                            text = "کارت‌های امتیازآور (${cbBidiIsolate(PersianDigits.format(scoringCards.size))} از ${cbBidiIsolate(PersianDigits.format(bd.capturedCount))}):",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = CbPalette.TextMutedWarm
                                                        )
                                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                            LazyRow(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .testTag("cb_scoring_cards_strip_${bd.scorerKey}"),
                                                                horizontalArrangement = Arrangement.spacedBy((-10).dp)
                                                            ) {
                                                                items(scoringCards) { card ->
                                                                    StandardPlayingCardFace(
                                                                        card = card,
                                                                        cardWidth = 40.dp,
                                                                        cardHeight = 56.dp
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

                        // جدول رده‌بندی مسابقه
                        item(key = "cb_standings") {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = CbPalette.WalnutCard,
                                border = BorderStroke(1.2.dp, CbPalette.BrassMid.copy(alpha = 0.55f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(if (isCompactViewport) 11.dp else 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "جدول رده‌بندی مسابقه",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Black,
                                        color = CbPalette.BrassBright
                                    )
                                    cbState.standings.forEach { st ->
                                        val name = room.participants[st.playerId]?.displayName ?: st.playerId.value
                                        val teamLabel = cbState.teamAssignmentsByPlayer[st.playerId]?.titleFa?.let { " ($it)" }.orEmpty()
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = CbPalette.WalnutCardInner,
                                            border = BorderStroke(0.8.dp, CbPalette.BrassMid.copy(alpha = 0.28f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "رتبه ${cbBidiIsolate(PersianDigits.format(st.rank))} — $name$teamLabel",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = CbPalette.IvoryCream
                                                )
                                                Text(
                                                    text = "${cbBidiIsolate(PersianDigits.format(st.totalScore))} امتیاز",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = SaffronGoldLight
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
        ChaharBargLeaveConfirmDialog(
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
fun ChaharBargEarlyTerminationBanner(
    vote: EarlyTerminationVoteState,
    localPlayerId: PlayerId,
    onVote: (Boolean) -> Unit
) {
    val myChoice = vote.votes[localPlayerId]
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cb_early_vote_banner"),
        shape = RoundedCornerShape(16.dp),
        color = CbPalette.WalnutCard,
        border = BorderStroke(1.4.dp, CbPalette.BrassBright.copy(alpha = 0.78f))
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
                    tint = CbPalette.BrassBright,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "رأی‌گیری پایان زودهنگام چهاربرگ",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = CbPalette.IvoryCream
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onVote(true) },
                    enabled = myChoice == null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CbPalette.CrimsonButton,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("cb_early_vote_yes")
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("موافق")
                }
                OutlinedButton(
                    onClick = { onVote(false) },
                    enabled = myChoice == null,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CbPalette.IvoryCream),
                    border = BorderStroke(1.dp, CbPalette.BrassMid.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("cb_early_vote_no")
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
private fun ChaharBargScoreChecklistChip(
    label: String,
    earned: Boolean,
    detail: String? = null,
    highlightGold: Boolean = false
) {
    val bgColor = when {
        earned && highlightGold -> Color(0x47F5B727)
        earned -> Color(0x3D10B981)
        else -> Color(0x26FFFFFF)
    }
    val textColor = when {
        earned && highlightGold -> CbPalette.BrassBright
        earned -> CbPalette.SurEmeraldBright
        else -> CbPalette.TextMutedWarm.copy(alpha = 0.68f)
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bgColor,
        border = BorderStroke(
            width = if (earned) 1.dp else 0.7.dp,
            color = if (earned) textColor.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.14f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (earned) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = if (detail != null) "$label • $detail" else label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (earned) FontWeight.Bold else FontWeight.Normal,
                color = textColor,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

private fun chaharBargScoringCardsForDisplay(
    captured: List<StandardPlayingCard>
): List<StandardPlayingCard> {
    if (captured.isEmpty()) return emptyList()
    return captured.filter { card ->
        card.suit == PlayingSuit.CLUBS ||
            card.rank == PlayingRank.ACE ||
            card.rank == PlayingRank.JACK ||
            (card.rank == PlayingRank.TEN && card.suit == PlayingSuit.DIAMONDS)
    }.sortedBy { card ->
        when {
            card.rank == PlayingRank.TEN && card.suit == PlayingSuit.DIAMONDS -> 0
            card.rank == PlayingRank.TWO && card.suit == PlayingSuit.CLUBS -> 1
            card.rank == PlayingRank.JACK -> 2
            card.rank == PlayingRank.ACE -> 3
            else -> 4 + card.rank.numericOrder
        }
    }
}

@Composable
fun ChaharBargLeaveConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CbPalette.WalnutCard,
        titleContentColor = CbPalette.BrassBright,
        textContentColor = CbPalette.IvoryCream,
        title = { Text("خروج از بازی چهاربرگ", fontWeight = FontWeight.Black) },
        text = { Text("آیا مطمئن هستید که می‌خواهید اتاق بازی را ترک کنید؟") },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = CbPalette.CrimsonButton)
            ) {
                Text("خروج از اتاق", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("ادامه بازی", color = CbPalette.BrassBright)
            }
        }
    )
}
