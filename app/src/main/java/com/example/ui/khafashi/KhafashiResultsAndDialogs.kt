package com.example.ui.khafashi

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
import androidx.compose.material.icons.filled.SwapHoriz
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
import com.example.game.khafashi.KhafashiMatchState
import com.example.game.khafashi.KhafashiPhase
import com.example.game.khafashi.KhafashiScoringMode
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
import com.example.ui.theme.KhafashiCrimsonMistake

@Composable
fun KhafashiResultsScreen(
    snapshot: LiveSessionUiSnapshot,
    khState: KhafashiMatchState,
    onReturnToLobby: () -> Unit,
    onCastEarlyTerminationVote: (Boolean) -> Unit,
    onRequestLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showLeaveDialog by remember { mutableStateOf(false) }
    BackHandler { showLeaveDialog = true }

    val room = snapshot.roomState
    val isHumanHost = room.mode == RoomGovernanceMode.PLAYER_HOST &&
        room.humanHostPlayerId == snapshot.localPlayerId
    val canReturnLobby = room.mode != RoomGovernanceMode.PLAYER_HOST || isHumanHost
    val isLocalLoser = khState.soleLoserPlayerId == snapshot.localPlayerId

    val haptics = rememberTabletopHaptics()
    val animationsEnabled = LocalTabletopAnimationsEnabled.current && !GamePacingConfig.instantForTests

    LaunchedEffect(animationsEnabled) {
        if (animationsEnabled) {
            haptics.accentPulse()
            GameSfxSynthesizer.play(GameSfxCue.VICTORY_FANFARE)
        }
    }

    val loserId = khState.soleLoserPlayerId
    val loserName = loserId?.let { khState.participants[it]?.displayName ?: it.value }
    val winnerNames = khState.standings
        .filter { it.rank == 1 }
        .map { st -> khState.participants[st.playerId]?.displayName ?: st.playerId.value }

    // Preserve exact substring: "بازنده این دست: $loserName"
    val headlineText = when {
        khState.config.scoringMode == KhafashiScoringMode.FRIENDLY && loserName != null ->
            "بازنده این دست: $loserName • بقیه جمع برنده شدند!"
        khState.config.scoringMode == KhafashiScoringMode.FRIENDLY ->
            "برد دسته جمعی! همه بازیکنان برنده شدند!"
        winnerNames.isNotEmpty() ->
            "قهرمان خفاشی: ${winnerNames.joinToString("، ")}"
        else -> "پایان مسابقه خفاشی"
    }

    KhafashiSalonTableShell(
        mood = resolveKhafashiSalonMood(KhafashiPhase.MATCH_FINISHED, isLocalLoser = isLocalLoser),
        modifier = modifier.testTag("khafashi_results_screen"),
    ) {
        ConfettiCannonOverlay(
            active = animationsEnabled && !isLocalLoser,
            modifier = Modifier.zIndex(20f),
        )
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            val isLandscape = maxWidth >= maxHeight && maxWidth >= 560.dp
            val isCompact = !isLandscape && (maxHeight < 560.dp || maxWidth < 360.dp)
            val hPad = if (isCompact) 10.dp else 14.dp
            val vPad = if (isCompact) 6.dp else 10.dp

            val winnerBannerCard: @Composable () -> Unit = {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kh_winner_banner"),
                    shape = RoundedCornerShape(20.dp),
                    color = KhafashiSalonPalette.WalnutCard,
                    border = BorderStroke(2.dp, khBrassBorderBrush()),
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
                            color = (if (loserId != null && isLocalLoser) KhafashiCrimsonMistake else KhafashiSalonPalette.MedalGold).copy(alpha = 0.22f),
                            border = BorderStroke(1.5.dp, KhafashiSalonPalette.BrassBright),
                            modifier = Modifier.size(if (isCompact) 40.dp else 50.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = "نشان نتیجه",
                                    tint = if (loserId != null && isLocalLoser) KhafashiCrimsonMistake else KhafashiSalonPalette.MedalGold,
                                    modifier = Modifier.size(if (isCompact) 22.dp else 28.dp),
                                )
                            }
                        }
                        Text(
                            text = headlineText,
                            style = khTightTextStyle(
                                MaterialTheme.typography.titleLarge,
                                if (isCompact) 15.sp else 18.sp,
                                if (isCompact) 19.sp else 23.sp,
                            ),
                            fontWeight = FontWeight.Black,
                            color = KhafashiSalonPalette.BrassBright,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = (khState.finishReason?.titleFa ?: "مسابقه به پایان رسید.") +
                                " • دور: ${khBidiIsolate(PersianDigits.format(khState.completedRunsCount))} • مأموریت: ${khBidiIsolate("${PersianDigits.format(khState.unlockedMissionsCount)}/${PersianDigits.format(khState.config.difficulty.missionCount)}")}",
                            style = khTightTextStyle(
                                MaterialTheme.typography.bodySmall,
                                if (isCompact) 10.5.sp else 12.sp,
                                16.sp,
                                tabularNums = true,
                            ),
                            color = KhafashiSalonPalette.TextMuted,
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
                            haptics.accentPulse()
                            GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP)
                            onReturnToLobby()
                        },
                        enabled = canReturnLobby,
                        icon = Icons.Filled.Replay,
                        topColor = KhafashiSalonPalette.EmeraldTop,
                        bottomLipColor = KhafashiSalonPalette.EmeraldLip,
                        contentColor = Color.White,
                        cornerRadius = 14.dp,
                        lipDepth = if (isCompact) 4.dp else 5.dp,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("kh_return_to_lobby_button"),
                    )
                    BeveledGameButton(
                        text = "خروج",
                        onClick = {
                            haptics.lightTap()
                            GameSfxSynthesizer.play(GameSfxCue.BUTTON_TAP)
                            showLeaveDialog = true
                        },
                        icon = Icons.AutoMirrored.Filled.ExitToApp,
                        topColor = KhafashiSalonPalette.SlateTop,
                        bottomLipColor = KhafashiSalonPalette.SlateLip,
                        contentColor = Color.White,
                        cornerRadius = 14.dp,
                        lipDepth = if (isCompact) 4.dp else 5.dp,
                        modifier = Modifier
                            .weight(if (isLandscape) 0.56f else 0.52f)
                            .heightIn(min = 48.dp)
                            .testTag("kh_leave_button"),
                    )
                }
            }

            val scoreboardColumn: @Composable () -> Unit = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kh_scoreboard_list"),
                    verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp),
                ) {
                    khState.standings.forEach { st ->
                        val name = khState.participants[st.playerId]?.displayName ?: st.playerId.value
                        val mistakes = khState.mistakesByPlayer[st.playerId] ?: 0
                        val isLoser = st.playerId == khState.soleLoserPlayerId
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("kh_standing_row_${st.playerId.value}"),
                            shape = RoundedCornerShape(14.dp),
                            color = when {
                                isLoser -> Color(0xEE351218)
                                st.rank == 1 -> Color(0xEE2C2212)
                                else -> KhafashiSalonPalette.WalnutCard
                            },
                            border = BorderStroke(
                                width = if (st.rank == 1 || isLoser) 1.5.dp else 1.dp,
                                brush = when {
                                    isLoser -> SolidColor(KhafashiCrimsonMistake)
                                    st.rank == 1 -> khBrassBorderBrush()
                                    else -> SolidColor(KhafashiSalonPalette.BrassMid.copy(alpha = 0.34f))
                                },
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = if (isCompact) 7.dp else 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    KhafashiRankCrest(
                                        rank = st.rank,
                                        isLoser = isLoser,
                                        size = if (isCompact) 28.dp else 32.dp,
                                    )
                                    Text(
                                        text = if (st.playerId == snapshot.localPlayerId) "$name (شما)" else name,
                                        style = khTightTextStyle(
                                            MaterialTheme.typography.titleSmall,
                                            if (isCompact) 12.5.sp else 14.sp,
                                            17.sp,
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = KhafashiSalonPalette.IvoryCream,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = "${khBidiIsolate("${PersianDigits.format(mistakes)} / ${PersianDigits.format(khState.config.mistakeLimit)}")} خطا",
                                    style = khTightTextStyle(
                                        MaterialTheme.typography.labelLarge,
                                        if (isCompact) 11.5.sp else 12.5.sp,
                                        16.sp,
                                        tabularNums = true,
                                    ),
                                    color = if (mistakes >= khState.config.mistakeLimit) {
                                        Color(0xFFFCA5A5)
                                    } else {
                                        KhafashiSalonPalette.TextMuted
                                    },
                                )
                            }
                        }
                    }
                }
            }

            val fullRulesArchiveCard: @Composable () -> Unit = {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kh_full_rules_archive"),
                    shape = RoundedCornerShape(16.dp),
                    color = KhafashiSalonPalette.WalnutCard,
                    border = BorderStroke(1.dp, KhafashiSalonPalette.BrassMid.copy(alpha = 0.42f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = if (isCompact) 8.dp else 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SwapHoriz,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = KhafashiSalonPalette.BrassBright,
                            )
                            Text(
                                text = "مرور تمام قوانین این مسابقه",
                                style = khTightTextStyle(MaterialTheme.typography.titleSmall, 13.sp, 17.sp),
                                fontWeight = FontWeight.Black,
                                color = KhafashiSalonPalette.BrassBright,
                            )
                        }
                        Text(
                            text = "• جابه‌جایی اولیه: ${PersianDigits.format(khState.swapNumberA)} ⇄ ${PersianDigits.format(khState.swapNumberB)}",
                            style = khTightTextStyle(MaterialTheme.typography.bodySmall, 12.sp, 16.sp),
                            color = KhafashiSalonPalette.IvoryCream,
                        )
                        if (khState.unlockedMissionRules.isEmpty()) {
                            Text(
                                text = "هیچ مأموریت جنگولکی در این دست باز نشده است.",
                                style = khTightTextStyle(MaterialTheme.typography.bodySmall, 11.5.sp, 15.sp),
                                color = KhafashiSalonPalette.TextMuted,
                            )
                        } else {
                            khState.unlockedMissionRules.forEach { rule ->
                                Text(
                                    text = "${PersianDigits.format(rule.unlockOrder)}. عدد ${PersianDigits.format(rule.targetNumber)} → ${rule.mission?.titleFa.orEmpty()}",
                                    style = khTightTextStyle(MaterialTheme.typography.bodySmall, 12.sp, 16.sp),
                                    color = KhafashiSalonPalette.IvoryCream,
                                )
                            }
                        }
                    }
                }
            }

            // Keep khafashi_results_list as the LazyColumn ancestor in BOTH landscape & portrait
            // so existing performScrollToNode(...) assertions remain 100% compatible!
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = if (isLandscape) 1000.dp else 720.dp)
                    .align(Alignment.Center)
                    .padding(horizontal = hPad, vertical = vPad)
                    .testTag("khafashi_results_list"),
                contentPadding = PaddingValues(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(if (isCompact) 7.dp else 10.dp),
            ) {
                if (room.activeVote?.isOpen == true) {
                    item(key = "kh_res_early_vote") {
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
                    item(key = "kh_landscape_results_grid") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = KhafashiSalonPalette.WalnutHud,
                                border = BorderStroke(1.dp, KhafashiSalonPalette.BrassMid.copy(alpha = 0.48f)),
                            ) {
                                Text(
                                    text = "نتیجه نهایی خفاشی",
                                    style = khTightTextStyle(MaterialTheme.typography.titleMedium, 15.sp, 19.sp),
                                    fontWeight = FontWeight.Black,
                                    color = KhafashiSalonPalette.BrassBright,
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
                                    modifier = Modifier.weight(0.52f),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    winnerBannerCard()
                                    actionButtonsRow()
                                }
                                Column(
                                    modifier = Modifier.weight(0.48f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    scoreboardColumn()
                                    fullRulesArchiveCard()
                                }
                            }
                        }
                    }
                } else {
                    item(key = "kh_results_title") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = KhafashiSalonPalette.WalnutHud,
                            border = BorderStroke(1.dp, KhafashiSalonPalette.BrassMid.copy(alpha = 0.48f)),
                        ) {
                            Text(
                                text = "نتیجه نهایی خفاشی",
                                style = khTightTextStyle(
                                    MaterialTheme.typography.titleMedium,
                                    if (isCompact) 13.5.sp else 16.sp,
                                    19.sp,
                                ),
                                fontWeight = FontWeight.Black,
                                color = KhafashiSalonPalette.BrassBright,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = if (isCompact) 6.dp else 8.dp),
                            )
                        }
                    }
                    item(key = "kh_winner_banner") {
                        winnerBannerCard()
                    }
                    item(key = "kh_return_lobby_btn") {
                        actionButtonsRow()
                    }
                    item(key = "kh_scoreboard_header") {
                        Text(
                            text = "جدول خطاها و رتبه‌بندی",
                            style = khTightTextStyle(MaterialTheme.typography.titleSmall, if (isCompact) 12.5.sp else 14.sp, 17.sp),
                            fontWeight = FontWeight.Bold,
                            color = KhafashiSalonPalette.BrassBright,
                        )
                    }
                    item(key = "kh_scoreboard_cards") {
                        scoreboardColumn()
                    }
                    item(key = "kh_full_rules_archive") {
                        fullRulesArchiveCard()
                    }
                    item(key = "kh_results_bottom_spacer") {
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }

            if (showLeaveDialog) {
                KhafashiLeaveConfirmOverlay(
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
 * مودال تأیید خروج با scrim مجزا (برادر و نه والد) بدون ادغام معنایی Compose.
 */
@Composable
internal fun KhafashiLeaveConfirmOverlay(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    KhafashiSiblingModalOverlay(
        onDismiss = onDismiss,
        maxWidth = 380.dp,
        maxHeight = 260.dp,
        modifier = Modifier.testTag("khafashi_leave_modal"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "خروج امن از اتاق",
                style = khTightTextStyle(MaterialTheme.typography.titleMedium, 16.sp, 20.sp),
                fontWeight = FontWeight.Black,
                color = KhafashiSalonPalette.BrassBright,
            )
            Text(
                text = "با خروج امن، نوبت یا هماهنگ‌سازی به بازیکن بعدی منتقل می‌شود. ادامه می‌دهید؟",
                style = khTightTextStyle(MaterialTheme.typography.bodyMedium, 13.sp, 19.sp),
                color = KhafashiSalonPalette.IvoryCream,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BeveledGameButton(
                    text = "خروج امن",
                    onClick = onConfirm,
                    topColor = KhafashiSalonPalette.CrimsonTop,
                    bottomLipColor = KhafashiSalonPalette.CrimsonLip,
                    contentColor = Color.White,
                    cornerRadius = 12.dp,
                    lipDepth = 4.dp,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("kh_confirm_leave_button"),
                )
                BeveledGameButton(
                    text = "انصراف",
                    onClick = onDismiss,
                    topColor = KhafashiSalonPalette.SlateTop,
                    bottomLipColor = KhafashiSalonPalette.SlateLip,
                    contentColor = Color.White,
                    cornerRadius = 12.dp,
                    lipDepth = 4.dp,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("kh_cancel_leave_button"),
                )
            }
        }
    }
}

@Composable
fun KhafashiLeaveConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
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
