package com.example.ui.haftkhabis

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.SaffronGoldLight
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.core.util.PersianDigits
import com.example.game.bot.BotPlayerCatalog
import com.example.ui.components.GameAtmosphereOverlay
import com.example.ui.components.GameBackdropScaffold
import com.example.ui.components.GameTableAtmosphere
import com.example.ui.components.MatchVictoryHeader
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer
import com.example.game.carddeck.PlayingSuit
import com.example.game.haftkhabis.HaftKhabisMatchState
import com.example.game.haftkhabis.HaftKhabisPhase
import com.example.governance.EarlyTerminationVoteState
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomParticipant
import com.example.session.LiveSessionUiSnapshot
import com.example.ui.theme.PlayingCardBlackSuit
import com.example.ui.theme.PlayingCardIvoryFace
import com.example.ui.theme.PlayingCardRedSuit
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SaffronGoldInkFallback

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    LaunchedEffect(isMatchFinished) {
        if (isMatchFinished) {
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

    GameBackdropScaffold(gameId = "haft_khabis") {
        GameAtmosphereOverlay(
            atmosphere = if (isMatchFinished) {
                GameTableAtmosphere.VICTORY_GOLD
            } else {
                GameTableAtmosphere.MIDNIGHT_TABLE
            },
            overlayAlpha = if (isMatchFinished) 0.72f else 0.44f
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
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                ),
                title = {
                    Text(
                        text = if (isMatchFinished) {
                            "نتیجه نهایی هفت خبیث"
                        } else {
                            "نتایج راند ${PersianDigits.format(hkState.roundIndex)}"
                        },
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                actions = {
                    IconButton(
                        onClick = { showLeaveDialog = true },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "خروج از اتاق"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .navigationBarsPadding()
                    .testTag("haft_khabis_results_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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

                item(key = "hk_winner_card") {
                    val topWinner = if (isMatchFinished) {
                        hkState.standings.firstOrNull()?.playerId
                    } else {
                        lastRound?.winnerPlayerId
                    }
                    val winnerName = topWinner?.let {
                        room.participants[it]?.displayName ?: it.value
                    } ?: "نامشخص"

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        MatchVictoryHeader(
                            titleFa = if (isMatchFinished) {
                                "برنده نهایی (کمترین منفی): $winnerName"
                            } else {
                                "برنده راند ${PersianDigits.format(hkState.roundIndex)}: $winnerName"
                            },
                            subtitleFa = lastRound?.finishReasonFa
                                ?: "نتیجه راند ${PersianDigits.format(hkState.roundIndex)}",
                            accentColor = SaffronGold,
                            icon = Icons.Filled.EmojiEvents,
                            modifier = Modifier.testTag("haft_khabis_winner_banner")
                        )
                        if (lastRound != null && lastRound.jackFinishMultiplierApplied) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SaffronGold,
                                modifier = Modifier.testTag("hk_jack_multiplier_banner")
                            ) {
                                Text(
                                    text = "پایان با سرباز (امتیاز منفی ۲×)!",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Black,
                                    color = SaffronGoldInkFallback,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                if (lastRound != null && lastRound.revealedRemainingHands.isNotEmpty()) {
                    item(key = "hk_revealed_hands") {
                        ElevatedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "کارت‌های باقی‌مانده و امتیاز منفی راند",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                lastRound.revealedRemainingHands.forEach { (pid, cards) ->
                                    val pName = room.participants[pid]?.displayName ?: pid.value
                                    val pts = lastRound.opponentPenaltyPoints[pid] ?: 0
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(pName, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                text = "+${PersianDigits.format(pts)} امتیاز منفی",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            cards.forEach { card ->
                                                val suitColor = if (card.suit.isRed) {
                                                    PlayingCardRedSuit
                                                } else {
                                                    PlayingCardBlackSuit
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = PlayingCardIvoryFace,
                                                    border = BorderStroke(1.dp, suitColor.copy(alpha = 0.45f))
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

                item(key = "hk_standings_card") {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "جدول رده‌بندی (کمترین منفی = رتبه اول)",
                                style = MaterialTheme.typography.titleMedium
                            )
                            hkState.standings.forEach { st ->
                                val name = room.participants[st.playerId]?.displayName ?: st.playerId.value
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("hk_standing_${st.playerId.value}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "رتبه ${PersianDigits.format(st.rank)}: $name",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            text = "${PersianDigits.format(st.totalScore)} منفی",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "hk_results_actions") {
                    if (isMatchFinished) {
                        if (isSoloAiSession) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onReplaySoloMatch,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 52.dp)
                                        .testTag("hk_replay_solo_button")
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("بازی مجدد")
                                }
                                OutlinedButton(
                                    onClick = onRequestLeaveRoom,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 52.dp)
                                        .testTag("hk_return_home_button")
                                ) {
                                    Icon(Icons.Filled.Home, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("بازگشت به خانه")
                                }
                            }
                        } else {
                            Button(
                                onClick = onReturnToLobby,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("hk_return_to_lobby_button")
                            ) {
                                Icon(Icons.Filled.Home, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("بازگشت به لابی اتاق")
                            }
                        }
                    } else {
                        Button(
                            onClick = onAdvanceNextRound,
                            enabled = canControlMatch,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("hk_next_round_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (canControlMatch) {
                                    "شروع راند بعدی"
                                } else {
                                    "در انتظار میزبان برای شروع راند بعدی..."
                                }
                            )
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
internal fun HaftKhabisSuitPickerDialog(
    onSelectSuit: (PlayingSuit) -> Unit,
    onDismiss: () -> Unit
) {
    // Vibrant 4-Quadrant Royal Suit Medallion Wheel matching Uno's spinning wheel aesthetic
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color(0xF511232A),
            border = BorderStroke(
                width = 1.8.dp,
                brush = Brush.verticalGradient(listOf(SaffronGoldLight, SaffronGold, Color(0xFF9C6914)))
            ),
            shadowElevation = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hk_suit_picker_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "انتخاب خال سرباز",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = SaffronGoldLight,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "خال بعدی میز را انتخاب کنید",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFD6E2EA),
                    textAlign = TextAlign.Center
                )

                // 4-Quadrant Royal Suit Medallion Wheel
                Box(
                    modifier = Modifier
                        .size(214.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color(0xFF284852), Color(0xFF0A161C))
                            )
                        )
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            RoyalSuitWheelQuadrant(
                                suit = PlayingSuit.HEARTS,
                                topColor = Color(0xFFE53935),
                                bottomColor = Color(0xFF9B111E),
                                cornerShape = RoundedCornerShape(topStart = 100.dp, topEnd = 12.dp, bottomStart = 12.dp, bottomEnd = 12.dp),
                                onClick = { onSelectSuit(PlayingSuit.HEARTS) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                            )
                            RoyalSuitWheelQuadrant(
                                suit = PlayingSuit.SPADES,
                                topColor = Color(0xFF2F4361),
                                bottomColor = Color(0xFF141E2E),
                                cornerShape = RoundedCornerShape(topStart = 12.dp, topEnd = 100.dp, bottomStart = 12.dp, bottomEnd = 12.dp),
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
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            RoyalSuitWheelQuadrant(
                                suit = PlayingSuit.DIAMONDS,
                                topColor = Color(0xFFF59E0B),
                                bottomColor = Color(0xFFB45309),
                                cornerShape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 100.dp, bottomEnd = 12.dp),
                                onClick = { onSelectSuit(PlayingSuit.DIAMONDS) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                            )
                            RoyalSuitWheelQuadrant(
                                suit = PlayingSuit.CLUBS,
                                topColor = Color(0xFF10B981),
                                bottomColor = Color(0xFF047857),
                                cornerShape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 12.dp, bottomEnd = 100.dp),
                                onClick = { onSelectSuit(PlayingSuit.CLUBS) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                            )
                        }
                    }

                    // Golden central medallion hub
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF12232B),
                        border = BorderStroke(2.2.dp, SaffronGoldLight),
                        shadowElevation = 8.dp,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "J",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Black,
                                color = SaffronGoldLight
                            )
                        }
                    }
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 44.dp)
                ) {
                    Text("انصراف", color = Color(0xFFE0E6F2))
                }
            }
        }
    }
}

@Composable
private fun RoyalSuitWheelQuadrant(
    suit: PlayingSuit,
    topColor: Color,
    bottomColor: Color,
    cornerShape: RoundedCornerShape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = cornerShape,
        color = Color.Transparent,
        border = BorderStroke(1.4.dp, Color(0xAAFFE8A3)),
        shadowElevation = 6.dp,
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
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = suit.symbol + "\uFE0E",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
                Text(
                    text = suit.titleFa,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFF8E8)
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
        modifier = Modifier.testTag("hk_two_target_dialog"),
        icon = { Icon(Icons.Filled.Warning, contentDescription = null) },
        title = { Text("جریمه انتخابی کارت ۲ (+۱ کارت)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "انتخاب کنید کدام حریف ۱ کارت مخفی جریمه بکشد:",
                    style = MaterialTheme.typography.bodySmall
                )
                candidates.forEach { participant ->
                    val count = handCountsByPlayer[participant.playerId] ?: 0
                    OutlinedButton(
                        onClick = { onSelectTarget(participant.playerId) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("hk_pick_two_target_${participant.playerId.value}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(participant.displayName)
                            Text("${PersianDigits.format(count)} برگ")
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
                Text("انصراف")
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
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hk_early_term_banner"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "رأی‌گیری پایان زودهنگام بازی هفت خبیث فعال است",
                style = MaterialTheme.typography.titleSmall
            )
            if (myVote == null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onVote(true) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("موافق پایان")
                    }
                    OutlinedButton(
                        onClick = { onVote(false) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ادامه بازی")
                    }
                }
            } else {
                Text(
                    text = if (myVote) "رأی شما ثبت شد: موافق پایان" else "رأی شما ثبت شد: ادامه بازی",
                    style = MaterialTheme.typography.labelMedium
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
        title = { Text("خروج امن از اتاق") },
        text = { Text("آیا مطمئن هستید که می‌خواهید از بازی هفت خبیث و اتاق خارج شوید؟") },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("خروج")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("انصراف")
            }
        }
    )
}
