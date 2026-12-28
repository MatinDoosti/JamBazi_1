package com.example.ui.yogi

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.core.util.PersianDigits
import com.example.game.yogi.YogiMatchState
import com.example.game.yogi.YogiPhase
import com.example.governance.RoomGovernanceMode
import com.example.session.LiveSessionUiSnapshot
import com.example.session.SyncedTimerKeys
import com.example.ui.components.LocalTabletopAnimationsEnabled
import com.example.ui.esmfamil.EarlyTerminationVoteBanner
import com.example.ui.feedback.rememberTabletopHaptics
import com.example.ui.motion.BeveledGameButton
import com.example.ui.motion.ConfettiCannonOverlay
import com.example.ui.motion.GamePacingConfig
import com.example.ui.motion.GameSfxCue
import com.example.ui.motion.GameSfxSynthesizer

@Composable
fun YogiResultsScreen(
    snapshot: LiveSessionUiSnapshot,
    ygState: YogiMatchState,
    onReturnToLobby: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showLeaveDialog by remember { mutableStateOf(false) }
    BackHandler { showLeaveDialog = true }

    val room = snapshot.roomState
    val isHumanHost = room.mode == RoomGovernanceMode.PLAYER_HOST &&
        room.humanHostPlayerId == snapshot.localPlayerId
    val canReturnLobby = room.mode != RoomGovernanceMode.PLAYER_HOST || isHumanHost

    val winnerIds = remember(ygState.standings) {
        ygState.standings.filter { it.rank == 1 }.map { it.playerId }.toSet()
    }
    val isLocalEliminated = snapshot.localPlayerId !in winnerIds && winnerIds.isNotEmpty()

    val haptics = rememberTabletopHaptics()
    val animationsEnabled = LocalTabletopAnimationsEnabled.current && !GamePacingConfig.instantForTests

    LaunchedEffect(animationsEnabled) {
        if (animationsEnabled) {
            haptics.accentPulse()
            GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE)
        }
    }

    val winnerNames = ygState.standings
        .filter { it.rank == 1 }
        .map { st -> ygState.participants[st.playerId]?.displayName ?: st.playerId.value }

    // Preserve exact substring: "قهرمان یوگی: ..."
    val headlineText = if (winnerNames.isNotEmpty()) {
        "قهرمان یوگی: ${winnerNames.joinToString("، ")}"
    } else {
        "پایان مسابقه یوگی"
    }

    YogiTabletopShell(
        mood = resolveYogiSalonMood(
            phase = YogiPhase.MATCH_FINISHED,
            isLocalEliminated = isLocalEliminated,
        ),
        modifier = modifier.testTag("yogi_results_screen"),
    ) {
        ConfettiCannonOverlay(
            active = animationsEnabled && !isLocalEliminated,
            modifier = Modifier.zIndex(20f),
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            val isLandscape = maxWidth >= maxHeight && maxWidth >= 560.dp
            val isCompact = !isLandscape && (maxHeight < 560.dp || maxWidth < 360.dp)
            val hPad = if (isCompact || isLandscape) 10.dp else 14.dp
            val vPad = if (isCompact || isLandscape) 6.dp else 10.dp

            val winnerBannerCard: @Composable () -> Unit = {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("yg_winner_banner"),
                    shape = RoundedCornerShape(20.dp),
                    color = YogiSalonPalette.WalnutCard,
                    border = BorderStroke(2.dp, ygBrassBorderBrush()),
                    shadowElevation = 10.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = if (isCompact) 12.dp else 16.dp,
                                vertical = if (isCompact) 10.dp else 14.dp,
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 6.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = YogiSalonPalette.MedalGold.copy(alpha = 0.22f),
                            border = BorderStroke(1.5.dp, YogiSalonPalette.BrassBright),
                            modifier = Modifier.size(if (isCompact) 40.dp else 50.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = "نشان قهرمانی",
                                    tint = YogiSalonPalette.MedalGold,
                                    modifier = Modifier.size(if (isCompact) 22.dp else 28.dp),
                                )
                            }
                        }
                        Text(
                            text = headlineText,
                            style = ygTightTextStyle(
                                MaterialTheme.typography.titleLarge,
                                if (isCompact) 15.sp else 18.sp,
                                if (isCompact) 19.sp else 23.sp,
                            ),
                            fontWeight = FontWeight.Black,
                            color = YogiSalonPalette.BrassBright,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = ygState.finishReason?.titleFa ?: "مسابقه یوگی به پایان رسید.",
                            style = ygTightTextStyle(
                                MaterialTheme.typography.bodySmall,
                                if (isCompact) 11.sp else 12.5.sp,
                                16.sp,
                            ),
                            color = YogiSalonPalette.TextMuted,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            val actionButtonsRow: @Composable () -> Unit = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BeveledGameButton(
                        text = if (canReturnLobby) "دست دوباره" else "منتظر میزبان...",
                        onClick = {
                            if (animationsEnabled) haptics.accentPulse()
                            if (animationsEnabled) GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP)
                            onReturnToLobby()
                        },
                        enabled = canReturnLobby,
                        icon = Icons.Filled.Replay,
                        topColor = YogiSalonPalette.EmeraldTop,
                        bottomLipColor = YogiSalonPalette.EmeraldLip,
                        contentColor = Color.White,
                        cornerRadius = 14.dp,
                        lipDepth = if (isCompact) 4.dp else 5.dp,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("yg_return_to_lobby_button"),
                    )
                    BeveledGameButton(
                        text = "خروج",
                        onClick = {
                            if (animationsEnabled) haptics.lightTap()
                            if (animationsEnabled) GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP)
                            showLeaveDialog = true
                        },
                        icon = Icons.AutoMirrored.Filled.ExitToApp,
                        topColor = YogiSalonPalette.SlateTop,
                        bottomLipColor = YogiSalonPalette.SlateLip,
                        contentColor = Color.White,
                        cornerRadius = 14.dp,
                        lipDepth = if (isCompact) 4.dp else 5.dp,
                        modifier = Modifier
                            .weight(if (isLandscape) 0.56f else 0.52f)
                            .heightIn(min = 48.dp)
                            .testTag("yg_leave_button"),
                    )
                }
            }

            val standingsCard: @Composable () -> Unit = {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("yg_standings_card"),
                    shape = RoundedCornerShape(18.dp),
                    color = YogiSalonPalette.WalnutCard,
                    border = BorderStroke(1.4.dp, YogiSalonPalette.BrassMid.copy(alpha = 0.52f)),
                    shadowElevation = 6.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(if (isCompact) 10.dp else 13.dp),
                        verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp),
                    ) {
                        Text(
                            text = "جدول رده‌بندی پایداری",
                            style = ygTightTextStyle(
                                MaterialTheme.typography.titleMedium,
                                if (isCompact) 13.sp else 15.sp,
                                19.sp,
                            ),
                            fontWeight = FontWeight.Black,
                            color = YogiSalonPalette.BrassBright,
                        )
                        ygState.standings.forEach { st ->
                            val name = ygState.participants[st.playerId]?.displayName ?: st.playerId.value
                            val maxHeld = ygState.maxConstraintsHeldByPlayer[st.playerId] ?: 0
                            val turns = ygState.turnsSurvivedByPlayer[st.playerId] ?: 0
                            val isWinner = st.rank == 1
                            val isEliminated = ygState.isPlayerEliminated(st.playerId)

                            Surface(
                                shape = RoundedCornerShape(13.dp),
                                color = when {
                                    isWinner -> Color(0xEE2C2412)
                                    isEliminated -> Color(0xDD271518)
                                    else -> YogiSalonPalette.WalnutInner
                                },
                                border = BorderStroke(
                                    width = if (isWinner) 1.5.dp else 1.dp,
                                    brush = if (isWinner) {
                                        ygBrassBorderBrush()
                                    } else {
                                        SolidColor(YogiSalonPalette.BrassMid.copy(alpha = 0.30f))
                                    },
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("yg_standing_row_${st.playerId.value}"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = if (isCompact) 7.dp else 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                                ) {
                                    YogiRankCrest(
                                        rank = st.rank,
                                        isEliminated = isEliminated && !isWinner,
                                        size = if (isCompact) 28.dp else 32.dp,
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = if (st.playerId == snapshot.localPlayerId) "$name (شما)" else name,
                                            style = ygTightTextStyle(
                                                MaterialTheme.typography.titleSmall,
                                                if (isCompact) 12.5.sp else 14.sp,
                                                17.sp,
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = if (isWinner) {
                                                YogiSalonPalette.BrassBright
                                            } else {
                                                YogiSalonPalette.IvoryCream
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "بیشترین کارت هم‌زمان: ${ygBidiIsolate(PersianDigits.format(maxHeld))} • نوبت پایدار: ${ygBidiIsolate(PersianDigits.format(turns))}",
                                            style = ygTightTextStyle(
                                                MaterialTheme.typography.labelSmall,
                                                if (isCompact) 10.sp else 11.5.sp,
                                                15.sp,
                                                tabularNums = true,
                                            ),
                                            color = YogiSalonPalette.TextMuted,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Keep yogi_results_list as the LazyColumn ancestor in BOTH landscape & portrait
            // so all existing performScrollToNode(...) assertions remain 100% compatible.
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = if (isLandscape) 1000.dp else 720.dp)
                    .align(Alignment.Center)
                    .padding(horizontal = hPad, vertical = vPad)
                    .testTag("yogi_results_list"),
                contentPadding = PaddingValues(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(if (isCompact) 7.dp else 10.dp),
            ) {
                if (room.activeVote?.isOpen == true) {
                    item(key = "yg_res_early_vote") {
                        EarlyTerminationVoteBanner(
                            roomState = room,
                            localPlayerId = snapshot.localPlayerId,
                            nowMonotonicMs = snapshot.currentMonotonicMs,
                            onCastVote = onCastEarlyTerminationVote,
                            syncedVoteRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_VOTE],
                            syncedCooldownRemainingMs = snapshot.syncedTimerRemainingMsByKey[SyncedTimerKeys.EARLY_TERMINATION_COOLDOWN],
                        )
                    }
                }

                if (isLandscape) {
                    item(key = "yg_landscape_results_grid") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = YogiSalonPalette.WalnutHud,
                                border = BorderStroke(1.dp, YogiSalonPalette.BrassMid.copy(alpha = 0.48f)),
                            ) {
                                Text(
                                    text = "نتیجه نهایی یوگی",
                                    style = ygTightTextStyle(MaterialTheme.typography.titleMedium, 15.sp, 19.sp),
                                    fontWeight = FontWeight.Black,
                                    color = YogiSalonPalette.BrassBright,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 6.dp),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(
                                    modifier = Modifier.weight(0.50f),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    winnerBannerCard()
                                    actionButtonsRow()
                                }
                                Column(
                                    modifier = Modifier.weight(0.50f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    standingsCard()
                                }
                            }
                        }
                    }
                } else {
                    item(key = "yg_results_title") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = YogiSalonPalette.WalnutHud,
                            border = BorderStroke(1.dp, YogiSalonPalette.BrassMid.copy(alpha = 0.48f)),
                        ) {
                            Text(
                                text = "نتیجه نهایی یوگی",
                                style = ygTightTextStyle(
                                    MaterialTheme.typography.titleMedium,
                                    if (isCompact) 13.5.sp else 16.sp,
                                    19.sp,
                                ),
                                fontWeight = FontWeight.Black,
                                color = YogiSalonPalette.BrassBright,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = if (isCompact) 6.dp else 8.dp),
                            )
                        }
                    }
                    item(key = "yg_winner_banner") {
                        winnerBannerCard()
                    }
                    item(key = "yg_action_buttons") {
                        actionButtonsRow()
                    }
                    item(key = "yg_standings_card") {
                        standingsCard()
                    }
                    item(key = "yg_results_bottom_spacer") {
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }

            if (showLeaveDialog) {
                YogiLeaveConfirmOverlay(
                    onConfirm = {
                        showLeaveDialog = false
                        onRequestLeaveRoom()
                    },
                    onDismiss = { showLeaveDialog = false },
                )
            }
        }
    }
}

/**
 * مودال تأیید خروج امن با scrim مجزا (برادر و نه والد) بدون ادغام معنایی Compose.
 */
@Composable
internal fun YogiLeaveConfirmOverlay(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    YogiSiblingModalOverlay(
        onDismiss = onDismiss,
        maxWidth = 380.dp,
        maxHeight = 260.dp,
        modifier = Modifier.testTag("yogi_leave_modal"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "خروج امن از اتاق",
                style = ygTightTextStyle(MaterialTheme.typography.titleMedium, 16.sp, 20.sp),
                fontWeight = FontWeight.Black,
                color = YogiSalonPalette.BrassBright,
            )
            Text(
                text = "با خروج امن، نوبت یا هماهنگ‌سازی به بازیکن بعدی منتقل می‌شود. ادامه می‌دهید؟",
                style = ygTightTextStyle(MaterialTheme.typography.bodyMedium, 13.sp, 19.sp),
                color = YogiSalonPalette.IvoryCream,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BeveledGameButton(
                    text = "خروج امن",
                    onClick = onConfirm,
                    topColor = YogiSalonPalette.CrimsonTop,
                    bottomLipColor = YogiSalonPalette.CrimsonLip,
                    contentColor = Color.White,
                    cornerRadius = 12.dp,
                    lipDepth = 4.dp,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("yg_confirm_leave_button"),
                )
                BeveledGameButton(
                    text = "انصراف",
                    onClick = onDismiss,
                    topColor = YogiSalonPalette.SlateTop,
                    bottomLipColor = YogiSalonPalette.SlateLip,
                    contentColor = Color.White,
                    cornerRadius = 12.dp,
                    lipDepth = 4.dp,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("yg_cancel_leave_button"),
                )
            }
        }
    }
}

@Composable
fun YogiLeaveConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("خروج امن از اتاق") },
        text = { Text("با خروج امن، نوبت یا هماهنگ‌سازی به بازیکن بعدی منتقل می‌شود. ادامه می‌دهید؟") },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) {
                Text("خروج امن")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("انصراف")
            }
        },
    )
}
