package com.example.ui.haftkhabis

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import com.example.core.util.PersianDigits
import com.example.game.bot.BotPlayerCatalog
import com.example.game.carddeck.PlayingSuit
import com.example.game.haftkhabis.HaftKhabisMatchState
import com.example.game.haftkhabis.HaftKhabisPhase
import com.example.governance.EarlyTerminationVoteState
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomParticipant
import com.example.session.LiveSessionUiSnapshot
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.feedback.rememberTabletopHaptics
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.ui.theme.PlayingCardIvoryFace
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SaffronGoldInkFallback

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HaftKhabisResultsScreen(
    snapshot: LiveSessionUiSnapshot,
    hkState: HaftKhabisMatchState,
    onAdvanceNextRound: () -> Unit,
    onReturnToLobby: () -> Unit,
    onReplaySoloMatch: () -> Unit = {},
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showLeaveDialog by remember { mutableStateOf(false) }
    BackHandler { showLeaveDialog = true }

    val room = snapshot.roomState
    val isMatchFinished = hkState.phase == HaftKhabisPhase.MATCH_FINISHED
    val animationsEnabled = LocalTabletopAnimationsEnabled.current
    val haptics = rememberTabletopHaptics()
    LaunchedEffect(isMatchFinished) {
        if (isMatchFinished) {
            haptics.accentPulse()
            GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE)
        }
    }
    val isHumanHost = room.mode == RoomGovernanceMode.PLAYER_HOST &&
        room.humanHostPlayerId == snapshot.localPlayerId
    val canControlMatch = room.mode != RoomGovernanceMode.PLAYER_HOST || isHumanHost
    val isSoloAiSession = room.participants.values.any {
        it.playerId != snapshot.localPlayerId && BotPlayerCatalog.isBotPlayerId(it.playerId)
    } && room.participants.values.count { !BotPlayerCatalog.isBotPlayerId(it.playerId) } <= 1
    val lastRound = hkState.completedRounds.lastOrNull()
    val brassBorder = remember { hkBrassBorderBrush() }

    HaftKhabisWoodFeltTableShell(victoryGlow = isMatchFinished) {
        // لایه تاریک‌کننده مستقل (بدون ادغام semantics)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (isMatchFinished) 0.44f else 0.26f))
        )
        ConfettiCannonOverlay(
            active = isMatchFinished && animationsEnabled,
            modifier = Modifier.zIndex(20f)
        )

        Scaffold(
            modifier = modifier
                .fillMaxSize()
                .testTag("haft_khabis_results_screen"),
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
                                vertical = if (isCompactViewport) 2.dp else 6.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isMatchFinished) {
                                "نتیجه نهایی هفت خبیث"
                            } else {
                                "نتایج راند ${hkBidiIsolate(PersianDigits.format(hkState.roundIndex))}"
                            },
                            style = hkTightTextStyle(
                                if (isCompactViewport) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                                if (isCompactViewport) 14.sp else 18.sp,
                                if (isCompactViewport) 17.sp else 22.sp
                            ),
                            fontWeight = FontWeight.Black,
                            color = HkPalette.BrassBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { showLeaveDialog = true },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = HkPalette.ObsidianPlaque,
                                border = BorderStroke(0.9.dp, HkPalette.BrassMid.copy(alpha = 0.6f)),
                                modifier = Modifier.size(if (isCompactViewport) 34.dp else 40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                        contentDescription = "خروج از اتاق",
                                        tint = HkPalette.IvoryCream,
                                        modifier = Modifier.size(if (isCompactViewport) 16.dp else 18.dp)
                                    )
                                }
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .widthIn(max = if (isLandscape) 660.dp else 720.dp)
                            .navigationBarsPadding()
                            .testTag("haft_khabis_results_list"),
                        contentPadding = PaddingValues(
                            horizontal = if (isCompactViewport) 10.dp else 16.dp,
                            vertical = if (isCompactViewport) 6.dp else 12.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(if (isCompactViewport) 8.dp else 12.dp)
                    ) {
                        if (room.activeVote?.isOpen == true) {
                            item(key = "hk_res_early_vote") {
                                HaftKhabisEarlyTerminationBanner(
                                    vote = room.activeVote,
                                    localPlayerId = snapshot.localPlayerId,
                                    onVote = onCastEarlyTerminationVote
                                )
                            }
                        }

                        // کارت اصلی پیروزی چوب گردو و برنج دوبل + دکمه‌های اقدام (همیشه بدون اسکرول در دید)
                        item(key = "hk_winner_card") {
                            val topWinner = if (isMatchFinished) {
                                hkState.standings.firstOrNull()?.playerId
                            } else {
                                lastRound?.winnerPlayerId
                            }
                            val winnerName = topWinner?.let {
                                room.participants[it]?.displayName ?: it.value
                            } ?: "نامشخص"

                            Surface(
                                shape = RoundedCornerShape(if (isCompactViewport) 18.dp else 22.dp),
                                color = HkPalette.WalnutCard,
                                border = BorderStroke(1.6.dp, brassBorder),
                                shadowElevation = 14.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("haft_khabis_winner_banner")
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
                                            color = SaffronGold.copy(alpha = 0.22f),
                                            border = BorderStroke(1.dp, HkPalette.BrassBright.copy(alpha = 0.78f)),
                                            modifier = Modifier.size(if (isCompactViewport) 32.dp else 42.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.EmojiEvents,
                                                    contentDescription = null,
                                                    tint = HkPalette.BrassBright,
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
                                                    "برنده نهایی (کمترین منفی): $winnerName"
                                                } else {
                                                    "برنده راند ${hkBidiIsolate(PersianDigits.format(hkState.roundIndex))}: $winnerName"
                                                },
                                                style = hkTightTextStyle(
                                                    MaterialTheme.typography.titleMedium,
                                                    if (isCompactViewport) 13.5.sp else 17.sp,
                                                    if (isCompactViewport) 16.sp else 21.sp
                                                ),
                                                fontWeight = FontWeight.Black,
                                                color = HkPalette.BrassBright,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = lastRound?.finishReasonFa
                                                    ?: "نتیجه راند ${hkBidiIsolate(PersianDigits.format(hkState.roundIndex))}",
                                                style = hkTightTextStyle(
                                                    MaterialTheme.typography.bodySmall,
                                                    if (isCompactViewport) 10.sp else 12.sp,
                                                    if (isCompactViewport) 13.sp else 16.sp
                                                ),
                                                color = HkPalette.TextMutedWarm,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    if (lastRound != null && lastRound.jackFinishMultiplierApplied) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = SaffronGold,
                                            border = BorderStroke(1.dp, HkPalette.BrassBright),
                                            modifier = Modifier.testTag("hk_jack_multiplier_banner")
                                        ) {
                                            Text(
                                                text = "پایان با سرباز (امتیاز منفی ${hkBidiIsolate("۲×")})!",
                                                style = hkTightTextStyle(
                                                    MaterialTheme.typography.labelMedium,
                                                    if (isCompactViewport) 10.5.sp else 12.sp,
                                                    if (isCompactViewport) 13.sp else 15.sp
                                                ),
                                                fontWeight = FontWeight.Black,
                                                color = SaffronGoldInkFallback,
                                                modifier = Modifier.padding(
                                                    horizontal = if (isCompactViewport) 10.dp else 12.dp,
                                                    vertical = if (isCompactViewport) 4.dp else 6.dp
                                                )
                                            )
                                        }
                                    }

                                    // خلاصه فشرده امتیازات رده‌بندی بالای کارت پیروزی با BiDi ایمن
                                    if (hkState.standings.isNotEmpty()) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = HkPalette.WalnutCardInner,
                                            border = BorderStroke(0.9.dp, HkPalette.BrassMid.copy(alpha = 0.4f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            FlowRow(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(
                                                        horizontal = if (isCompactViewport) 8.dp else 12.dp,
                                                        vertical = if (isCompactViewport) 6.dp else 8.dp
                                                    ),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                hkState.standings.take(4).forEachIndexed { idx, st ->
                                                    val pName = room.participants[st.playerId]?.displayName
                                                        ?: st.playerId.value
                                                    val isLeader = idx == 0
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = if (isLeader) {
                                                            HkPalette.EmeraldAccent.copy(alpha = 0.36f)
                                                        } else {
                                                            HkPalette.ObsidianPlaque
                                                        },
                                                        border = BorderStroke(
                                                            0.8.dp,
                                                            if (isLeader) {
                                                                HkPalette.EmeraldBright.copy(alpha = 0.6f)
                                                            } else {
                                                                HkPalette.BrassMid.copy(alpha = 0.32f)
                                                            }
                                                        )
                                                    ) {
                                                        Text(
                                                            text = "$pName: ${hkBidiIsolate(PersianDigits.format(st.totalScore))}",
                                                            style = hkTightTextStyle(
                                                                MaterialTheme.typography.labelSmall,
                                                                if (isCompactViewport) 10.sp else 11.sp,
                                                                if (isCompactViewport) 12.sp else 14.sp
                                                            ),
                                                            fontWeight = if (isLeader) FontWeight.Black else FontWeight.SemiBold,
                                                            color = if (isLeader) HkPalette.EmeraldBright else HkPalette.IvoryCream,
                                                            maxLines = 1,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // دکمه‌های اقدام بلافاصله قابل‌دیدن و کلیک بدون نیاز به اسکرول
                                    when {
                                        isMatchFinished && isSoloAiSession -> {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Button(
                                                    onClick = onReplaySoloMatch,
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = HkPalette.EmeraldAccent,
                                                        contentColor = Color.White
                                                    ),
                                                    shape = RoundedCornerShape(12.dp),
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                        .testTag("hk_replay_solo_button")
                                                ) {
                                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("دست دوباره", fontWeight = FontWeight.Bold, maxLines = 1)
                                                }
                                                OutlinedButton(
                                                    onClick = onRequestLeaveRoom,
                                                    colors = ButtonDefaults.outlinedButtonColors(
                                                        containerColor = HkPalette.ObsidianPlaque,
                                                        contentColor = HkPalette.IvoryCream
                                                    ),
                                                    border = BorderStroke(1.dp, HkPalette.BrassMid.copy(alpha = 0.72f)),
                                                    shape = RoundedCornerShape(12.dp),
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                        .testTag("hk_return_home_button")
                                                ) {
                                                    Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("خروج", fontWeight = FontWeight.Bold, maxLines = 1)
                                                }
                                            }
                                        }

                                        isMatchFinished -> {
                                            Button(
                                                onClick = onReturnToLobby,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = HkPalette.BurgundyCore,
                                                    contentColor = HkPalette.IvoryCream
                                                ),
                                                border = BorderStroke(1.dp, HkPalette.BrassMid.copy(alpha = 0.7f)),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .testTag("hk_return_to_lobby_button")
                                            ) {
                                                Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text("بازگشت به لابی اتاق", fontWeight = FontWeight.Bold, maxLines = 1)
                                            }
                                        }

                                        else -> {
                                            Button(
                                                onClick = onAdvanceNextRound,
                                                enabled = canControlMatch,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = HkPalette.BurgundyCore,
                                                    contentColor = HkPalette.IvoryCream,
                                                    disabledContainerColor = Color(0xFF423033),
                                                    disabledContentColor = Color(0xFFBDAAAD)
                                                ),
                                                border = BorderStroke(1.dp, HkPalette.BrassMid.copy(alpha = if (canControlMatch) 0.7f else 0.25f)),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .testTag("hk_next_round_button")
                                            ) {
                                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = if (canControlMatch) {
                                                        "شروع راند بعدی"
                                                    } else {
                                                        "در انتظار میزبان برای شروع راند بعدی..."
                                                    },
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (lastRound != null && lastRound.revealedRemainingHands.isNotEmpty()) {
                            item(key = "hk_revealed_hands") {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    color = HkPalette.WalnutCard,
                                    border = BorderStroke(1.2.dp, HkPalette.BrassMid.copy(alpha = 0.62f)),
                                    shadowElevation = 8.dp
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(if (isCompactViewport) 11.dp else 15.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "کارت‌های باقی‌مانده و امتیاز منفی راند",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Black,
                                            color = HkPalette.BrassBright
                                        )
                                        lastRound.revealedRemainingHands.forEach { (pid, cards) ->
                                            val pName = room.participants[pid]?.displayName ?: pid.value
                                            val pts = lastRound.opponentPenaltyPoints[pid] ?: 0
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = HkPalette.WalnutCardInner,
                                                border = BorderStroke(0.8.dp, HkPalette.BrassMid.copy(alpha = 0.28f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 11.dp, vertical = 8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = pName,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = HkPalette.IvoryCream,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        Text(
                                                            text = "${hkBidiIsolate("+${PersianDigits.format(pts)}")} امتیاز منفی",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = HkPalette.SuitCrimsonBright
                                                        )
                                                    }
                                                    FlowRow(
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        cards.forEach { card ->
                                                            val suitColor = if (card.suit.isRed) {
                                                                HkPalette.SuitCrimson
                                                            } else {
                                                                HkPalette.SuitEbony
                                                            }
                                                            Surface(
                                                                shape = RoundedCornerShape(8.dp),
                                                                color = PlayingCardIvoryFace,
                                                                border = BorderStroke(1.dp, suitColor.copy(alpha = 0.5f))
                                                            ) {
                                                                CompositionLocalProvider(
                                                                    LocalLayoutDirection provides LayoutDirection.Ltr
                                                                ) {
                                                                    Text(
                                                                        text = card.displayTitleFa(),
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        fontWeight = FontWeight.Bold,
                                                                        color = suitColor,
                                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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

                        item(key = "hk_standings_card") {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = HkPalette.WalnutCard,
                                border = BorderStroke(1.2.dp, HkPalette.BrassMid.copy(alpha = 0.55f)),
                                shadowElevation = 8.dp
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(if (isCompactViewport) 11.dp else 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "جدول رده‌بندی (کمترین منفی = رتبه اول)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Black,
                                        color = HkPalette.BrassBright
                                    )
                                    hkState.standings.forEach { st ->
                                        val name = room.participants[st.playerId]?.displayName ?: st.playerId.value
                                        val isFirst = st.rank == 1
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isFirst) {
                                                HkPalette.EmeraldAccent.copy(alpha = 0.24f)
                                            } else {
                                                HkPalette.WalnutCardInner
                                            },
                                            border = BorderStroke(
                                                0.9.dp,
                                                if (isFirst) {
                                                    HkPalette.EmeraldBright.copy(alpha = 0.55f)
                                                } else {
                                                    HkPalette.BrassMid.copy(alpha = 0.28f)
                                                }
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("hk_standing_${st.playerId.value}")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "رتبه ${hkBidiIsolate(PersianDigits.format(st.rank))}: $name",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (isFirst) FontWeight.Bold else FontWeight.Normal,
                                                    color = HkPalette.IvoryCream
                                                )
                                                Text(
                                                    text = "${hkBidiIsolate(PersianDigits.format(st.totalScore))} منفی",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Black,
                                                    color = if (isFirst) HkPalette.EmeraldBright else HkPalette.BrassBright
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
        HaftKhabisLeaveConfirmDialog(
            onConfirm = {
                showLeaveDialog = false
                onRequestLeaveRoom()
            },
            onDismiss = { showLeaveDialog = false }
        )
    }
}

@Composable
internal fun HaftKhabisSuitPickerCard(
    compact: Boolean,
    landscape: Boolean,
    onSelectSuit: (PlayingSuit) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val wheelSize = when {
        landscape -> 154.dp
        compact -> 176.dp
        else -> 210.dp
    }
    val hubSize = when {
        landscape -> 36.dp
        compact -> 42.dp
        else -> 48.dp
    }
    val cardWidthMax = when {
        landscape -> 290.dp
        compact -> 276.dp
        else -> 320.dp
    }

    Surface(
        shape = RoundedCornerShape(if (compact) 22.dp else 26.dp),
        color = HkPalette.WalnutCard,
        border = BorderStroke(width = 1.8.dp, brush = hkBrassBorderBrush()),
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = cardWidthMax)
            .testTag("hk_suit_picker_dialog")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) 14.dp else 20.dp,
                    vertical = if (landscape) 10.dp else if (compact) 12.dp else 18.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (landscape) 8.dp else if (compact) 10.dp else 14.dp)
        ) {
            Text(
                text = "انتخاب خال سرباز",
                style = hkTightTextStyle(
                    MaterialTheme.typography.titleMedium,
                    if (compact) 15.sp else 19.sp,
                    if (compact) 18.sp else 23.sp
                ),
                fontWeight = FontWeight.Black,
                color = HkPalette.BrassBright,
                textAlign = TextAlign.Center
            )
            if (!landscape) {
                Text(
                    text = "خال بعدی میز را انتخاب کنید",
                    style = hkTightTextStyle(
                        MaterialTheme.typography.bodySmall,
                        if (compact) 10.5.sp else 12.sp,
                        if (compact) 13.sp else 16.sp
                    ),
                    color = HkPalette.TextMutedWarm,
                    textAlign = TextAlign.Center
                )
            }

            // چرخ ۴ربعی مدالیون خال با قاب گردو و برنج
            Box(
                modifier = Modifier
                    .size(wheelSize)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF1D4F49), HkPalette.WalnutDeep)
                        )
                    )
                    .padding(if (landscape) 6.dp else 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        RoyalSuitWheelQuadrant(
                            suit = PlayingSuit.HEARTS,
                            topColor = Color(0xFFD6323B),
                            bottomColor = Color(0xFF8B0F1A),
                            cornerShape = RoundedCornerShape(topStart = 100.dp, topEnd = 10.dp, bottomStart = 10.dp, bottomEnd = 10.dp),
                            compact = compact || landscape,
                            onClick = { onSelectSuit(PlayingSuit.HEARTS) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                        )
                        RoyalSuitWheelQuadrant(
                            suit = PlayingSuit.SPADES,
                            topColor = Color(0xFF2B3D57),
                            bottomColor = Color(0xFF111926),
                            cornerShape = RoundedCornerShape(topStart = 10.dp, topEnd = 100.dp, bottomStart = 10.dp, bottomEnd = 10.dp),
                            compact = compact || landscape,
                            onClick = { onSelectSuit(PlayingSuit.SPADES) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        RoyalSuitWheelQuadrant(
                            suit = PlayingSuit.DIAMONDS,
                            topColor = Color(0xFFE39318),
                            bottomColor = Color(0xFF9C5109),
                            cornerShape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 100.dp, bottomEnd = 10.dp),
                            compact = compact || landscape,
                            onClick = { onSelectSuit(PlayingSuit.DIAMONDS) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                        )
                        RoyalSuitWheelQuadrant(
                            suit = PlayingSuit.CLUBS,
                            topColor = Color(0xFF0E8F67),
                            bottomColor = Color(0xFF064C37),
                            cornerShape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 10.dp, bottomEnd = 100.dp),
                            compact = compact || landscape,
                            onClick = { onSelectSuit(PlayingSuit.CLUBS) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                        )
                    }
                }

                // مرکز طلایی مدالیون با نماد J
                Surface(
                    shape = CircleShape,
                    color = HkPalette.WalnutCardInner,
                    border = BorderStroke(2.dp, HkPalette.BrassBright),
                    shadowElevation = 0.dp,
                    modifier = Modifier.size(hubSize)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "J",
                                fontSize = if (landscape) 16.sp else if (compact) 19.sp else 22.sp,
                                fontWeight = FontWeight.Black,
                                color = HkPalette.BrassBright
                            )
                        }
                    }
                }
            }

            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = "انصراف",
                    fontWeight = FontWeight.Bold,
                    color = HkPalette.IvoryCream
                )
            }
        }
    }
}

@Composable
internal fun HaftKhabisSuitPickerDialog(
    onSelectSuit: (PlayingSuit) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        HaftKhabisSuitPickerCard(
            compact = false,
            landscape = false,
            onSelectSuit = onSelectSuit,
            onDismiss = onDismiss
        )
    }
}

@Composable
private fun RoyalSuitWheelQuadrant(
    suit: PlayingSuit,
    topColor: Color,
    bottomColor: Color,
    cornerShape: RoundedCornerShape,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = cornerShape,
        color = Color.Transparent,
        border = BorderStroke(1.3.dp, HkPalette.BrassBright.copy(alpha = 0.72f)),
        shadowElevation = 0.dp,
        modifier = modifier
            .clip(cornerShape)
            .clickable(onClick = onClick)
            .testTag("hk_pick_suit_${suit.wireCode}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(topColor, bottomColor))),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp)
            ) {
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(
                        id = com.example.ui.carddeck.PlayingCardAssetCatalog.suitEmblemDrawableRes(suit)
                    ),
                    contentDescription = suit.titleFa,
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                    modifier = Modifier.size(if (compact) 28.dp else 36.dp)
                )
                Text(
                    text = suit.titleFa,
                    style = hkTightTextStyle(
                        MaterialTheme.typography.labelSmall,
                        if (compact) 9.5.sp else 11.sp,
                        if (compact) 11.sp else 13.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = HkPalette.IvoryCream
                )
            }
        }
    }
}

@Composable
internal fun HaftKhabisTwoTargetDialog(
    candidates: List<RoomParticipant>,
    handCountsByPlayer: Map<PlayerId, Int>,
    onSelectTarget: (PlayerId) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HkPalette.WalnutCard,
        titleContentColor = HkPalette.BrassBright,
        textContentColor = HkPalette.IvoryCream,
        iconContentColor = HkPalette.BrassBright,
        modifier = Modifier.testTag("hk_two_target_dialog"),
        icon = { Icon(Icons.Filled.Warning, contentDescription = null) },
        title = {
            Text(
                text = "جریمه انتخابی کارت ۲ (${hkBidiIsolate("+۱")} کارت)",
                fontWeight = FontWeight.Black
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "انتخاب کنید کدام حریف ۱ کارت مخفی جریمه بکشد:",
                    style = MaterialTheme.typography.bodySmall,
                    color = HkPalette.TextMutedWarm
                )
                candidates.forEach { participant ->
                    val count = handCountsByPlayer[participant.playerId] ?: 0
                    OutlinedButton(
                        onClick = { onSelectTarget(participant.playerId) },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = HkPalette.WalnutCardInner,
                            contentColor = HkPalette.IvoryCream
                        ),
                        border = BorderStroke(1.dp, HkPalette.BrassMid.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("hk_pick_two_target_${participant.playerId.value}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(participant.displayName, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${hkBidiIsolate(PersianDigits.format(count))} برگ",
                                color = HkPalette.BrassBright,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("انصراف", color = HkPalette.IvoryCream)
            }
        }
    )
}

@Composable
internal fun HaftKhabisEarlyTerminationBanner(
    vote: EarlyTerminationVoteState,
    localPlayerId: PlayerId,
    onVote: (Boolean) -> Unit
) {
    val myVote = vote.votes[localPlayerId]
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hk_early_term_banner"),
        shape = RoundedCornerShape(14.dp),
        color = HkPalette.WalnutCard,
        border = BorderStroke(1.2.dp, HkPalette.BrassMid.copy(alpha = 0.72f)),
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "رأی‌گیری پایان زودهنگام بازی هفت خبیث فعال است",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = HkPalette.BrassBright
            )
            if (myVote == null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onVote(true) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HkPalette.BurgundyCore,
                            contentColor = HkPalette.IvoryCream
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("موافق پایان", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { onVote(false) },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = HkPalette.ObsidianPlaque,
                            contentColor = HkPalette.IvoryCream
                        ),
                        border = BorderStroke(1.dp, HkPalette.BrassMid.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ادامه بازی", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Text(
                    text = if (myVote) "رأی شما ثبت شد: موافق پایان" else "رأی شما ثبت شد: ادامه بازی",
                    style = MaterialTheme.typography.labelMedium,
                    color = HkPalette.TextMutedWarm
                )
            }
        }
    }
}

@Composable
internal fun HaftKhabisLeaveConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HkPalette.WalnutCard,
        titleContentColor = HkPalette.BrassBright,
        textContentColor = HkPalette.IvoryCream,
        title = { Text("خروج امن از اتاق", fontWeight = FontWeight.Black) },
        text = { Text("آیا مطمئن هستید که می‌خواهید از بازی هفت خبیث و اتاق خارج شوید؟") },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = HkPalette.PenaltyRed,
                    contentColor = Color.White
                ),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("خروج", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("انصراف", color = HkPalette.IvoryCream)
            }
        }
    )
}
