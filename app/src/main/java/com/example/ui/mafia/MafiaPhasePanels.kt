package com.example.ui.mafia

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dangerous
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.GppMaybe
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.util.PersianDigits
import com.example.game.mafia.MafiaMatchState
import com.example.game.mafia.MafiaNightActionType
import com.example.game.mafia.MafiaPrivateDetectiveReport
import com.example.game.mafia.MafiaPrivateRoleCard
import com.example.game.mafia.MafiaRole
import com.example.game.mafia.MafiaWinnerTeam
import com.example.governance.PlayerId
import com.example.ui.components.GameMomentBanner
import com.example.ui.components.GamePhaseTimerPill
import com.example.ui.components.HoldToRevealSecretCard
import com.example.ui.feedback.rememberTabletopHaptics

internal data class MafiaRoleVisual(
    val icon: ImageVector,
    val accent: Color,
    val teamBg: Color,
    val crestDrawableRes: Int? = null,
)

internal fun mafiaRoleVisual(role: MafiaRole?): MafiaRoleVisual = when (role) {
    MafiaRole.GODFATHER -> MafiaRoleVisual(
        icon = Icons.Rounded.GppMaybe,
        accent = Color(0xFFE05263),
        teamBg = Color(0x459E1C31),
        crestDrawableRes = R.drawable.ic_mafia_role_godfather,
    )
    MafiaRole.MAFIA -> MafiaRoleVisual(
        icon = Icons.Rounded.Dangerous,
        accent = Color(0xFFEA6E6E),
        teamBg = Color(0x3D8F2525),
        crestDrawableRes = R.drawable.ic_mafia_role_godfather,
    )
    MafiaRole.DOCTOR -> MafiaRoleVisual(
        icon = Icons.Rounded.MedicalServices,
        accent = Color(0xFF4CC99B),
        teamBg = Color(0x381D7A58),
        crestDrawableRes = R.drawable.ic_mafia_role_doctor,
    )
    MafiaRole.DETECTIVE -> MafiaRoleVisual(
        icon = Icons.Rounded.Search,
        accent = Color(0xFF6BA6FF),
        teamBg = Color(0x382054A8),
        crestDrawableRes = R.drawable.ic_mafia_role_detective,
    )
    MafiaRole.SNIPER -> MafiaRoleVisual(
        icon = Icons.Rounded.TrackChanges,
        accent = Color(0xFFF2B652),
        teamBg = Color(0x38996A1E),
        crestDrawableRes = R.drawable.ic_noir_vote_gavel,
    )
    MafiaRole.CITIZEN -> MafiaRoleVisual(
        icon = Icons.Rounded.Shield,
        accent = Color(0xFF8CC4D6),
        teamBg = Color(0x382B5D70),
        crestDrawableRes = R.drawable.ic_mafia_role_citizen,
    )
    null -> MafiaRoleVisual(
        icon = Icons.Rounded.Person,
        accent = MafiaNoirPalette.BrassMid,
        teamBg = Color(0x2CD4A657),
        crestDrawableRes = null,
    )
}

internal fun mafiaDisplayName(state: MafiaMatchState, playerId: PlayerId): String =
    state.participants[playerId]?.displayName?.takeIf { it.isNotBlank() } ?: "بازیکن"

/**
 * استخراج صرفاً نقش‌های عمومی‌شده (برای حفظ کامل محرمانگی).
 */
internal fun mafiaPublicRevealedRole(
    state: MafiaMatchState,
    playerId: PlayerId,
): MafiaRole? {
    val fromFinal = state.finalRevealedRolesByPlayerId[playerId]
    if (fromFinal != null) return fromFinal
    return state.eliminatedHistory.firstOrNull { it.playerId == playerId }?.revealedRole
}

@Composable
internal fun MafiaRoleSecretBody(
    mafiaState: MafiaMatchState,
    roleCard: MafiaPrivateRoleCard?,
    detectiveReports: List<MafiaPrivateDetectiveReport>,
) {
    val role = roleCard?.role
    val visual = mafiaRoleVisual(role)

    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(visual.teamBg)
            .border(1.8.dp, visual.accent, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        val crest = visual.crestDrawableRes
        if (crest != null) {
            Image(
                painter = painterResource(id = crest),
                contentDescription = role?.titleFa ?: "نقش نامشخص",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(56.dp),
            )
        } else {
            Icon(
                imageVector = visual.icon,
                contentDescription = role?.titleFa ?: "نقش نامشخص",
                tint = visual.accent,
                modifier = Modifier.size(34.dp),
            )
        }
    }
    Text(
        text = role?.titleFa ?: "در حال دریافت نقش...",
        style = mafiaTightTextStyle(MaterialTheme.typography.headlineSmall, 20.sp, 26.sp),
        fontWeight = FontWeight.ExtraBold,
        color = MafiaNoirPalette.IvoryCream,
        textAlign = TextAlign.Center,
        modifier = Modifier.testTag("mafia_revealed_role_title"),
    )
    if (role != null) {
        Surface(
            shape = CircleShape,
            color = visual.teamBg,
            border = BorderStroke(1.dp, visual.accent.copy(alpha = 0.7f)),
        ) {
            Text(
                text = "تیم ${role.team.titleFa}",
                style = mafiaTightTextStyle(MaterialTheme.typography.labelLarge, 12.sp, 15.sp),
                fontWeight = FontWeight.Bold,
                color = visual.accent,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
            )
        }
        Text(
            text = role.shortSummaryFa,
            style = MaterialTheme.typography.bodySmall,
            color = MafiaNoirPalette.TextMutedWarm,
            textAlign = TextAlign.Center,
        )
    }
    if (roleCard != null && roleCard.mafiaTeammateIds.isNotEmpty()) {
        Spacer(modifier = Modifier.height(4.dp))
        MafiaTeammatesSection(
            mafiaState = mafiaState,
            teammateIds = roleCard.mafiaTeammateIds,
        )
    }
    if (role == MafiaRole.DETECTIVE && detectiveReports.isNotEmpty()) {
        Spacer(modifier = Modifier.height(4.dp))
        MafiaDetectiveReportsCard(
            mafiaState = mafiaState,
            reports = detectiveReports,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MafiaTeammatesSection(
    mafiaState: MafiaMatchState,
    teammateIds: List<PlayerId>,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mafia_teammates_box"),
        shape = RoundedCornerShape(14.dp),
        color = Color(0x3B9E1C31),
        border = BorderStroke(1.dp, Color(0x99E05263)),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "هم‌تیمی‌های مافیای شما",
                style = mafiaTightTextStyle(MaterialTheme.typography.labelLarge, 12.sp, 15.sp),
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFFB2BC),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                teammateIds.forEach { teammateId ->
                    Surface(
                        shape = CircleShape,
                        color = Color(0x5CE05263),
                        border = BorderStroke(1.dp, Color(0xBBE05263)),
                        modifier = Modifier.testTag("mafia_teammate_chip_$teammateId"),
                    ) {
                        Text(
                            text = mafiaDisplayName(mafiaState, teammateId),
                            style = mafiaTightTextStyle(MaterialTheme.typography.labelMedium, 11.5.sp, 14.sp),
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFEEF0),
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun MafiaDealingPendingPanel(compact: Boolean = false) {
    MafiaGlassCard(
        compact = compact,
        brassAccent = true,
        modifier = Modifier.testTag("mafia_dealing_pending_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = if (compact) 16.dp else 28.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 16.dp),
        ) {
            CircularProgressIndicator(
                color = MafiaNoirPalette.BrassBright,
                strokeWidth = 3.dp,
                modifier = Modifier.size(if (compact) 34.dp else 44.dp),
            )
            Text(
                text = "در حال توزیع محرمانه نقش‌ها...",
                style = mafiaTightTextStyle(MaterialTheme.typography.titleMedium, 14.sp, 18.sp),
                fontWeight = FontWeight.Bold,
                color = MafiaNoirPalette.IvoryCream,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "هر بازیکن تنها نقش خودش را روی دستگاه خودش مشاهده می‌کند.",
                style = MaterialTheme.typography.bodySmall,
                color = MafiaNoirPalette.TextMutedWarm,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
internal fun MafiaRoleRevealPanel(
    mafiaState: MafiaMatchState,
    localPlayerId: PlayerId,
    roleCard: MafiaPrivateRoleCard?,
    detectiveReports: List<MafiaPrivateDetectiveReport>,
    onAcknowledgeRoleSeen: () -> Unit,
    compact: Boolean = false,
) {
    val visual = mafiaRoleVisual(roleCard?.role)
    val alreadyAcked = localPlayerId in mafiaState.acknowledgedPlayers
    val activeCount = mafiaState.activePlayerIds.size.coerceAtLeast(1)
    val ackedCount = mafiaState.acknowledgedPlayers.intersect(mafiaState.activePlayerIds).size

    Column(verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)) {
        if (!compact) {
            GameMomentBanner(
                titleFa = "نقش محرمانه شما آماده است",
                subtitleFa = "مراقب صفحه نمایش باشید؛ پس از مشاهده نقش، دکمه تأیید را بزنید.",
                icon = Icons.Rounded.Lock,
                accentColor = MafiaNoirPalette.BrassBright,
            )
        }

        HoldToRevealSecretCard(
            hiddenTitleFa = "کارت نقش محرمانه",
            hiddenHintFa = "برای دیدن نقش، لمس کنید و نگه دارید",
            accentColor = visual.accent,
            toggleButtonTag = "mafia_role_reveal_toggle",
            cardTag = "mafia_role_secret_card",
            useWaxSealBack = true,
            flipDurationMs = 650,
        ) {
            MafiaRoleSecretBody(
                mafiaState = mafiaState,
                roleCard = roleCard,
                detectiveReports = detectiveReports,
            )
        }

        MafiaGlassCard(compact = compact) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Group,
                        contentDescription = null,
                        tint = MafiaNoirPalette.BrassBright,
                        modifier = Modifier.size(if (compact) 16.dp else 20.dp),
                    )
                    Text(
                        text = "آمادگی بازیکنان",
                        style = mafiaTightTextStyle(
                            MaterialTheme.typography.titleSmall,
                            if (compact) 11.5.sp else 13.sp,
                            if (compact) 14.sp else 16.sp,
                        ),
                        color = MafiaNoirPalette.IvoryCream,
                    )
                }
                Text(
                    text = "${mafiaBidiIsolate("${PersianDigits.format(ackedCount)} از ${PersianDigits.format(activeCount)}")} نفر نقش را دیدند",
                    style = mafiaTightTextStyle(
                        MaterialTheme.typography.labelLarge,
                        if (compact) 10.5.sp else 12.sp,
                        if (compact) 13.sp else 15.sp,
                        tabularNums = true,
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MafiaNoirPalette.BrassBright,
                    modifier = Modifier.testTag("mafia_ack_progress_text"),
                )
            }
        }

        Button(
            onClick = onAcknowledgeRoleSeen,
            enabled = !alreadyAcked && roleCard != null,
            colors = ButtonDefaults.buttonColors(
                containerColor = MafiaNoirPalette.BrassMid,
                contentColor = Color(0xFF1A1207),
                disabledContainerColor = Color(0xFF3E3326),
                disabledContentColor = Color(0xFFADA18F),
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("mafia_ack_role_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (alreadyAcked) "منتظر سایر بازیکنان..." else "نقش خود را دیدم",
                style = mafiaTightTextStyle(MaterialTheme.typography.titleSmall, 13.sp, 16.sp),
                fontWeight = FontWeight.Black,
            )
        }
    }
}

@Composable
internal fun MafiaDayDiscussionPanel(
    mafiaState: MafiaMatchState,
    localPlayerId: PlayerId,
    remainingMs: Long?,
    onAdvanceDiscussion: () -> Unit,
    compact: Boolean = false,
    showRoster: Boolean = true,
) {
    val isLocalAlive = localPlayerId in mafiaState.alivePlayerIds
    val hasSkipped = localPlayerId in mafiaState.discussionSkipVotes
    val aliveList = mafiaState.participants.keys.filter { it in mafiaState.alivePlayerIds }
    val deadList = mafiaState.participants.keys.filter { it !in mafiaState.alivePlayerIds }

    Column(verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)) {
        MafiaRoundBadge(
            text = "روز ${mafiaBidiIsolate(PersianDigits.format(mafiaState.dayRound))} • گفت‌وگو",
            icon = Icons.Rounded.WbSunny,
            accent = Color(0xFFF2B652),
            compact = compact,
            drawableRes = R.drawable.ic_noir_day_sun,
        )

        if (!compact) {
            GamePhaseTimerPill(
                remainingMs = remainingMs,
                totalDurationSec = mafiaState.config.dayDiscussionSeconds,
                labelFa = "زمان گفت‌وگو",
            )
        }

        mafiaState.lastMorningReport?.takeIf { it.summaryFa.isNotBlank() }?.let { report ->
            GameMomentBanner(
                titleFa = if (report.wasQuietNight) "خلاصه صبح: شب آرامی بود" else "خلاصه صبح اخیر",
                subtitleFa = report.summaryFa,
                icon = if (report.wasQuietNight) Icons.Rounded.WbSunny else Icons.Rounded.PersonOff,
                accentColor = if (report.wasQuietNight) Color(0xFF56C29B) else Color(0xFFE05263),
            )
        }

        if (!isLocalAlive) {
            MafiaSpectatorBanner(compact = compact)
        }

        if (showRoster) {
            MafiaCouncilRosterCard(
                title = "بازیکنان زنده (${mafiaBidiIsolate(PersianDigits.format(aliveList.size))})",
                mafiaState = mafiaState,
                localPlayerId = localPlayerId,
                playerIds = aliveList,
                isAlive = true,
                compact = compact,
            )

            if (deadList.isNotEmpty()) {
                MafiaCouncilRosterCard(
                    title = "حذف‌شده‌ها (${mafiaBidiIsolate(PersianDigits.format(deadList.size))})",
                    mafiaState = mafiaState,
                    localPlayerId = localPlayerId,
                    playerIds = deadList,
                    isAlive = false,
                    compact = compact,
                )
            }
        }

        Button(
            onClick = onAdvanceDiscussion,
            enabled = isLocalAlive && !hasSkipped,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFE6A853),
                contentColor = Color(0xFF1F1406),
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("mafia_advance_discussion_button"),
        ) {
            Icon(imageVector = Icons.Rounded.HowToVote, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (hasSkipped) "درخواست رأی‌گیری ثبت شد" else "رفتن به رأی‌گیری",
                style = mafiaTightTextStyle(MaterialTheme.typography.titleSmall, 13.sp, 16.sp),
                fontWeight = FontWeight.Black,
            )
        }
    }
}

@Composable
internal fun MafiaDayVotingPanel(
    mafiaState: MafiaMatchState,
    localPlayerId: PlayerId,
    remainingMs: Long?,
    onCastDayVote: (PlayerId?) -> Unit,
    compact: Boolean = false,
) {
    val haptics = rememberTabletopHaptics()
    val isLocalAlive = localPlayerId in mafiaState.alivePlayerIds
    val myCurrentVote = mafiaState.dayVotesByVoter[localPlayerId]
    val hasVoted = localPlayerId in mafiaState.dayVotesByVoter
    var selectedTarget by remember(mafiaState.dayRound, myCurrentVote) {
        mutableStateOf(myCurrentVote)
    }
    val selectableTargets = mafiaState.participants.keys.filter {
        it in mafiaState.alivePlayerIds && it != localPlayerId
    }
    val voteCounts = remember(mafiaState.dayVotesByVoter) {
        mafiaState.dayVotesByVoter.values.filterNotNull().groupingBy { it }.eachCount()
    }

    Column(verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)) {
        MafiaRoundBadge(
            text = "روز ${mafiaBidiIsolate(PersianDigits.format(mafiaState.dayRound))} • رأی‌گیری",
            icon = Icons.Rounded.HowToVote,
            accent = MafiaNoirPalette.CrimsonBright,
            compact = compact,
            drawableRes = R.drawable.ic_noir_vote_gavel,
        )

        if (!compact) {
            GamePhaseTimerPill(
                remainingMs = remainingMs,
                totalDurationSec = mafiaState.config.dayVotingSeconds,
                labelFa = "مهلت رأی‌گیری روز",
            )
        }

        if (!isLocalAlive) {
            MafiaSpectatorBanner(compact = compact)
        }

        MafiaGlassCard(compact = compact) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "چه کسی مشکوک به مافیا است؟",
                    style = mafiaTightTextStyle(
                        MaterialTheme.typography.titleMedium,
                        if (compact) 12.sp else 14.sp,
                        if (compact) 15.sp else 18.sp,
                    ),
                    fontWeight = FontWeight.Black,
                    color = MafiaNoirPalette.IvoryCream,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = mafiaBidiIsolate("${PersianDigits.format(mafiaState.dayVotesByVoter.size)}/${PersianDigits.format(mafiaState.alivePlayerIds.size)}"),
                    style = mafiaTightTextStyle(MaterialTheme.typography.labelSmall, 10.sp, 12.sp, tabularNums = true),
                    fontWeight = FontWeight.Bold,
                    color = MafiaNoirPalette.BrassBright,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)) {
                selectableTargets.forEach { targetId ->
                    val isSelected = selectedTarget == targetId
                    val count = voteCounts[targetId] ?: 0
                    MafiaSelectableTargetRow(
                        name = mafiaDisplayName(mafiaState, targetId),
                        badgeText = if (count > 0) mafiaBidiIsolate("${PersianDigits.format(count)} رأی") else null,
                        selected = isSelected,
                        enabled = isLocalAlive,
                        accent = Color(0xFFF2B652),
                        compact = compact,
                        testTag = "mafia_vote_target_$targetId",
                        onClick = {
                            haptics.lightTap()
                            selectedTarget = targetId
                        },
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = {
                    haptics.lightTap()
                    onCastDayVote(null)
                },
                enabled = isLocalAlive,
                border = BorderStroke(1.1.dp, MafiaNoirPalette.BrassMid.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = MafiaNoirPalette.ObsidianPlaque,
                    contentColor = MafiaNoirPalette.IvoryCream,
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("mafia_abstain_vote_button"),
            ) {
                Text(
                    text = if (hasVoted && myCurrentVote == null) "رأی سفید ثبت شد" else "رأی سفید",
                    style = mafiaTightTextStyle(MaterialTheme.typography.labelLarge, 11.5.sp, 14.sp),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Button(
                onClick = { selectedTarget?.let { onCastDayVote(it) } },
                enabled = isLocalAlive && selectedTarget != null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFE6A853),
                    contentColor = Color(0xFF1F1406),
                    disabledContainerColor = Color(0xFF3E3326),
                    disabledContentColor = Color(0xFFADA18F),
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier
                    .weight(1.25f)
                    .heightIn(min = 48.dp)
                    .testTag("mafia_cast_vote_button"),
            ) {
                Text(
                    text = "ثبت رأی",
                    style = mafiaTightTextStyle(MaterialTheme.typography.labelLarge, 12.5.sp, 15.sp),
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
internal fun MafiaDefensePanel(
    mafiaState: MafiaMatchState,
    localPlayerId: PlayerId,
    remainingMs: Long?,
    onFinishDefense: () -> Unit,
    compact: Boolean = false,
) {
    val nomineeId = mafiaState.defenseSpeakerPlayerId ?: mafiaState.nominatedPlayerId
    val nomineeName = nomineeId?.let { mafiaDisplayName(mafiaState, it) } ?: "متهم"
    val isLocalNominee = nomineeId == localPlayerId

    Column(verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)) {
        MafiaRoundBadge(
            text = "دفاعیه روز ${mafiaBidiIsolate(PersianDigits.format(mafiaState.dayRound))}",
            icon = Icons.Rounded.RecordVoiceOver,
            accent = Color(0xFFF0A83C),
            compact = compact,
            drawableRes = R.drawable.ic_noir_vote_gavel,
        )

        if (!compact) {
            GamePhaseTimerPill(
                remainingMs = remainingMs,
                totalDurationSec = mafiaState.config.defenseSeconds,
                labelFa = "زمان دفاعیه",
            )
        }

        GameMomentBanner(
            titleFa = "نوبت دفاعیه: $nomineeName",
            subtitleFa = if (isLocalNominee) {
                "شما بیشترین رأی روز را آورده‌اید؛ دفاع خود را مطرح کنید و سپس پایان دفاعیه را بزنید."
            } else {
                "به صحبت‌های $nomineeName گوش دهید تا برای رأی‌گیری نهایی حذف تصمیم بگیرید."
            },
            icon = Icons.Rounded.Gavel,
            accentColor = Color(0xFFF0A83C),
        )

        if (isLocalNominee) {
            Button(
                onClick = onFinishDefense,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFF0A83C),
                    contentColor = Color(0xFF1F1406),
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("mafia_finish_defense_button"),
            ) {
                Text(
                    text = "پایان دفاعیه",
                    style = mafiaTightTextStyle(MaterialTheme.typography.titleSmall, 13.sp, 16.sp),
                    fontWeight = FontWeight.Black,
                )
            }
        }
    }
}

@Composable
internal fun MafiaEliminationVotePanel(
    mafiaState: MafiaMatchState,
    localPlayerId: PlayerId,
    remainingMs: Long?,
    onCastEliminationVote: (Boolean) -> Unit,
    compact: Boolean = false,
) {
    val nomineeId = mafiaState.nominatedPlayerId
    val nomineeName = nomineeId?.let { mafiaDisplayName(mafiaState, it) } ?: "نامزد"
    val canVote = localPlayerId in mafiaState.alivePlayerIds && localPlayerId != nomineeId
    val myVote = mafiaState.eliminationVotesByVoter[localPlayerId]
    val yesCount = mafiaState.eliminationVotesByVoter.values.count { it }
    val noCount = mafiaState.eliminationVotesByVoter.values.count { !it }
    val eligibleCount = (mafiaState.alivePlayerIds - setOfNotNull(nomineeId)).size

    Column(verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)) {
        MafiaRoundBadge(
            text = "رأی نهایی حذف • روز ${mafiaBidiIsolate(PersianDigits.format(mafiaState.dayRound))}",
            icon = Icons.Rounded.Gavel,
            accent = MafiaNoirPalette.CrimsonBright,
            compact = compact,
            drawableRes = R.drawable.ic_noir_vote_gavel,
        )

        if (!compact) {
            GamePhaseTimerPill(
                remainingMs = remainingMs,
                totalDurationSec = mafiaState.config.dayVotingSeconds,
                labelFa = "مهلت رأی حذف",
            )
        }

        GameMomentBanner(
            titleFa = "تصمیم درباره $nomineeName",
            subtitleFa = "آیا با حذف این بازیکن موافق هستید؟ (${mafiaBidiIsolate("${PersianDigits.format(mafiaState.eliminationVotesByVoter.size)} از ${PersianDigits.format(eligibleCount)}")} رأی)",
            icon = Icons.Rounded.Gavel,
            accentColor = Color(0xFFE05263),
        )

        if (!canVote) {
            MafiaGlassCard(compact = compact) {
                Text(
                    text = if (localPlayerId == nomineeId) {
                        "شما نامزد حذف هستید و در این رأی‌گیری شرکت نمی‌کنید."
                    } else {
                        "شما در حال تماشای رأی‌گیری هستید."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MafiaNoirPalette.TextMutedWarm,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MafiaDecisionVoteCard(
                title = "حذف شود",
                count = yesCount,
                icon = Icons.Rounded.ThumbDown,
                accent = Color(0xFFE05263),
                selected = myVote == true,
                enabled = canVote,
                compact = compact,
                testTag = "mafia_elim_vote_yes",
                modifier = Modifier.weight(1f),
                onClick = { onCastEliminationVote(true) },
            )
            MafiaDecisionVoteCard(
                title = "بماند",
                count = noCount,
                icon = Icons.Rounded.ThumbUp,
                accent = Color(0xFF4CC99B),
                selected = myVote == false,
                enabled = canVote,
                compact = compact,
                testTag = "mafia_elim_vote_no",
                modifier = Modifier.weight(1f),
                onClick = { onCastEliminationVote(false) },
            )
        }
    }
}

@Composable
internal fun MafiaNightActionsPanel(
    mafiaState: MafiaMatchState,
    localPlayerId: PlayerId,
    roleCard: MafiaPrivateRoleCard?,
    detectiveReports: List<MafiaPrivateDetectiveReport>,
    remainingMs: Long?,
    onSubmitNightAction: (MafiaNightActionType, PlayerId?) -> Unit,
    compact: Boolean = false,
) {
    val haptics = rememberTabletopHaptics()
    val isLocalAlive = localPlayerId in mafiaState.alivePlayerIds
    val hasSubmitted = localPlayerId in mafiaState.sealedNightActionsByPlayer
    val role = roleCard?.role
    val visual = mafiaRoleVisual(role)
    val teammates = roleCard?.mafiaTeammateIds.orEmpty().toSet()

    val validTargets = remember(mafiaState.alivePlayerIds, role, teammates, localPlayerId) {
        mafiaState.participants.keys.filter { candidate ->
            if (candidate !in mafiaState.alivePlayerIds) return@filter false
            when (role) {
                MafiaRole.GODFATHER, MafiaRole.MAFIA ->
                    candidate != localPlayerId && candidate !in teammates
                MafiaRole.DOCTOR -> true
                MafiaRole.DETECTIVE -> candidate != localPlayerId
                MafiaRole.SNIPER -> candidate != localPlayerId
                MafiaRole.CITIZEN, null -> false
            }
        }
    }
    var selectedTarget by remember(mafiaState.dayRound, role) { mutableStateOf<PlayerId?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)) {
        MafiaRoundBadge(
            text = "شب ${mafiaBidiIsolate(PersianDigits.format(mafiaState.dayRound))} • عملیات مخفی",
            icon = Icons.Rounded.NightsStay,
            accent = Color(0xFF9AB8FF),
            compact = compact,
            drawableRes = R.drawable.ic_noir_night_moon,
        )

        if (!compact) {
            GamePhaseTimerPill(
                remainingMs = remainingMs,
                totalDurationSec = mafiaState.config.nightActionsSeconds,
                labelFa = "مهلت فاز شب",
            )
        }

        when {
            !isLocalAlive -> MafiaSpectatorBanner(compact = compact)
            hasSubmitted -> {
                MafiaGlassCard(compact = compact, modifier = Modifier.testTag("mafia_night_submitted_card")) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = if (compact) 12.dp else 18.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MafiaNoirPalette.EmeraldBright,
                            modifier = Modifier.size(if (compact) 34.dp else 44.dp),
                        )
                        Text(
                            text = "اقدام شب شما به‌صورت امن ثبت شد — منتظر سایر بازیکنان...",
                            style = mafiaTightTextStyle(MaterialTheme.typography.titleSmall, 12.5.sp, 16.sp),
                            fontWeight = FontWeight.Bold,
                            color = MafiaNoirPalette.IvoryCream,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "${mafiaBidiIsolate("${PersianDigits.format(mafiaState.sealedNightActionsByPlayer.size)} از ${PersianDigits.format(mafiaState.alivePlayerIds.size)}")} بسته شب دریافت شده",
                            style = MaterialTheme.typography.bodySmall,
                            color = MafiaNoirPalette.TextMutedWarm,
                        )
                    }
                }
            }
            role == MafiaRole.CITIZEN || role == null -> {
                MafiaGlassCard(compact = compact, modifier = Modifier.testTag("mafia_citizen_sleep_card")) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bedtime,
                            contentDescription = null,
                            tint = Color(0xFF9EB9F5),
                            modifier = Modifier.size(if (compact) 32.dp else 42.dp),
                        )
                        Text(
                            text = "شهروند در شب بیدار نیست — برای حفظ محرمانگی، بسته خواب را ثبت کنید",
                            style = mafiaTightTextStyle(MaterialTheme.typography.titleSmall, 12.sp, 16.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = MafiaNoirPalette.IvoryCream,
                            textAlign = TextAlign.Center,
                        )
                        Button(
                            onClick = { onSubmitNightAction(MafiaNightActionType.CITIZEN_SLEEP, null) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF4C72CE),
                                contentColor = Color.White,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("mafia_submit_citizen_sleep_button"),
                        ) {
                            Text(
                                text = "ثبت بسته خواب شب",
                                style = mafiaTightTextStyle(MaterialTheme.typography.labelLarge, 12.5.sp, 15.sp),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
            else -> {
                val (promptTitle, hintText, actionType) = when (role) {
                    MafiaRole.GODFATHER, MafiaRole.MAFIA -> Triple(
                        "انتخاب هدف شلیک مافیا",
                        if (role == MafiaRole.GODFATHER) {
                            "رأی شما در صورت تساوی تیم مافیا تعیین‌کننده نهایی است."
                        } else {
                            "یک شهروند زنده را برای رأی تیم مافیا انتخاب کنید."
                        },
                        MafiaNightActionType.MAFIA_VOTE_KILL,
                    )
                    MafiaRole.DOCTOR -> Triple(
                        "انتخاب بازیکن برای نجات",
                        buildString {
                            append("حداکثر خودنجاتی: ${mafiaBidiIsolate(PersianDigits.format(mafiaState.config.doctorMaxSelfSaves))} بار.")
                            if (mafiaState.config.preventConsecutiveDoctorSave) {
                                append(" نجات دو شب پیاپی یک بازیکن مجاز نیست.")
                            }
                        },
                        MafiaNightActionType.DOCTOR_SAVE,
                    )
                    MafiaRole.DETECTIVE -> Triple(
                        "استعلام محرمانه یک بازیکن",
                        "پاسخ کارآگاه به‌صورت محرمانه فقط روی دستگاه شما نمایش داده می‌شود.",
                        MafiaNightActionType.DETECTIVE_INSPECT,
                    )
                    MafiaRole.SNIPER -> Triple(
                        "تصمیم تک‌تیرانداز (تک‌تیر)",
                        "در کل بازی تنها یک تیر دارید. شلیک اشتباه به شهروند باعث حذف خودتان می‌شود.",
                        MafiaNightActionType.SNIPER_SHOOT,
                    )
                    MafiaRole.CITIZEN -> Triple("", "", MafiaNightActionType.CITIZEN_SLEEP)
                }

                if (role == MafiaRole.DETECTIVE && detectiveReports.isNotEmpty()) {
                    MafiaDetectiveReportsCard(
                        mafiaState = mafiaState,
                        reports = detectiveReports,
                        compact = compact,
                    )
                }

                MafiaGlassCard(compact = compact) {
                    Text(
                        text = promptTitle,
                        style = mafiaTightTextStyle(
                            MaterialTheme.typography.titleMedium,
                            if (compact) 12.5.sp else 14.5.sp,
                            if (compact) 15.5.sp else 18.sp,
                        ),
                        fontWeight = FontWeight.Black,
                        color = visual.accent,
                    )
                    if (!compact) {
                        Text(
                            text = hintText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MafiaNoirPalette.TextMutedWarm,
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)) {
                        validTargets.forEach { targetId ->
                            val isSelf = targetId == localPlayerId
                            MafiaSelectableTargetRow(
                                name = if (isSelf) {
                                    "${mafiaDisplayName(mafiaState, targetId)} (خودتان)"
                                } else {
                                    mafiaDisplayName(mafiaState, targetId)
                                },
                                badgeText = null,
                                selected = selectedTarget == targetId,
                                enabled = true,
                                accent = visual.accent,
                                compact = compact,
                                testTag = "mafia_night_target_$targetId",
                                onClick = {
                                    haptics.lightTap()
                                    selectedTarget = targetId
                                },
                            )
                        }
                    }
                }

                Button(
                    onClick = { selectedTarget?.let { onSubmitNightAction(actionType, it) } },
                    enabled = selectedTarget != null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = visual.accent,
                        contentColor = Color(0xFF10131C),
                        disabledContainerColor = Color(0xFF343844),
                        disabledContentColor = Color(0xFF9EA4B0),
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("mafia_submit_night_action_button"),
                ) {
                    Text(
                        text = "ثبت رمزنگاری‌شده اقدام شب",
                        style = mafiaTightTextStyle(MaterialTheme.typography.labelLarge, 12.5.sp, 15.sp),
                        fontWeight = FontWeight.Black,
                    )
                }

                if (role == MafiaRole.SNIPER) {
                    OutlinedButton(
                        onClick = { onSubmitNightAction(MafiaNightActionType.CITIZEN_SLEEP, null) },
                        border = BorderStroke(1.2.dp, Color(0x88F2B652)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MafiaNoirPalette.ObsidianPlaque,
                            contentColor = Color(0xFFF6D99C),
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("mafia_sniper_hold_button"),
                    ) {
                        Text(
                            text = "شلیک نمی‌کنم (نگه داشتن تیر)",
                            style = mafiaTightTextStyle(MaterialTheme.typography.labelLarge, 12.sp, 15.sp),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun MafiaDetectiveReportsCard(
    mafiaState: MafiaMatchState,
    reports: List<MafiaPrivateDetectiveReport>,
    compact: Boolean = false,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mafia_detective_reports_card"),
        shape = RoundedCornerShape(16.dp),
        color = Color(0x4019376B),
        border = BorderStroke(1.dp, Color(0x996BA6FF)),
    ) {
        Column(
            modifier = Modifier.padding(if (compact) 10.dp else 13.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = Color(0xFF9AB8FF),
                    modifier = Modifier.size(if (compact) 15.dp else 18.dp),
                )
                Text(
                    text = "سابقه استعلام‌های محرمانه کارآگاه",
                    style = mafiaTightTextStyle(
                        MaterialTheme.typography.titleSmall,
                        if (compact) 11.sp else 12.5.sp,
                        if (compact) 13.5.sp else 15.5.sp,
                    ),
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFDCE8FF),
                )
            }
            reports.sortedBy { it.nightRound }.forEach { report ->
                val targetName = mafiaDisplayName(mafiaState, report.targetPlayerId)
                val resultColor = if (report.isMafiaResult) Color(0xFFFF7A8A) else Color(0xFF6FE0B4)
                val resultLabel = if (report.isMafiaResult) "مافیا" else "شهروند / غیرمافیا"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "شب ${mafiaBidiIsolate(PersianDigits.format(report.nightRound))}: $targetName",
                        style = mafiaTightTextStyle(MaterialTheme.typography.bodySmall, 11.5.sp, 14.sp),
                        color = Color(0xFFF0F4FF),
                    )
                    Surface(
                        shape = CircleShape,
                        color = resultColor.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, resultColor.copy(alpha = 0.65f)),
                    ) {
                        Text(
                            text = resultLabel,
                            style = mafiaTightTextStyle(MaterialTheme.typography.labelSmall, 10.sp, 12.sp),
                            fontWeight = FontWeight.Bold,
                            color = resultColor,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun MafiaPendingResolvePanel(compact: Boolean = false) {
    MafiaGlassCard(
        compact = compact,
        brassAccent = true,
        modifier = Modifier.testTag("mafia_pending_resolve_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = if (compact) 16.dp else 28.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp),
        ) {
            CircularProgressIndicator(
                color = MafiaNoirPalette.BrassBright,
                strokeWidth = 3.dp,
                modifier = Modifier.size(if (compact) 34.dp else 42.dp),
            )
            Text(
                text = "در حال پردازش نتیجه...",
                style = mafiaTightTextStyle(MaterialTheme.typography.titleMedium, 14.sp, 18.sp),
                fontWeight = FontWeight.Bold,
                color = MafiaNoirPalette.IvoryCream,
            )
            Text(
                text = "تأیید و بازگشایی امن نتیجه توسط اجماع شبکه در حال انجام است.",
                style = MaterialTheme.typography.bodySmall,
                color = MafiaNoirPalette.TextMutedWarm,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
internal fun MafiaMorningReportPanel(
    mafiaState: MafiaMatchState,
    remainingMs: Long?,
    onAdvanceMorningReport: () -> Unit,
    compact: Boolean = false,
) {
    val report = mafiaState.lastMorningReport
    val isQuiet = report == null || report.wasQuietNight || report.eliminatedPlayerIds.isEmpty()

    Column(verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)) {
        MafiaRoundBadge(
            text = "گزارش صبح روز ${mafiaBidiIsolate(PersianDigits.format(mafiaState.dayRound))}",
            icon = Icons.Rounded.WbSunny,
            accent = if (isQuiet) MafiaNoirPalette.EmeraldBright else MafiaNoirPalette.CrimsonBright,
            compact = compact,
            drawableRes = R.drawable.ic_noir_day_sun,
        )

        if (!compact) {
            GamePhaseTimerPill(
                remainingMs = remainingMs,
                totalDurationSec = (mafiaState.config.morningReportDurationMs / 1000L).toInt().coerceAtLeast(1),
                labelFa = "نمایش گزارش صبح",
            )
        }

        GameMomentBanner(
            titleFa = if (isQuiet) "شب آرامی بود — کسی حذف نشد" else "خسارت شب گذشته",
            subtitleFa = report?.summaryFa?.takeIf { it.isNotBlank() }
                ?: if (isQuiet) "شهر در آرامش بیدار شد." else "بازیکنان زیر از بازی خارج شدند.",
            icon = if (isQuiet) Icons.Rounded.WbSunny else Icons.Rounded.PersonOff,
            accentColor = if (isQuiet) Color(0xFF4CC99B) else Color(0xFFE05263),
            modifier = Modifier.testTag("mafia_morning_banner"),
        )

        if (!isQuiet) {
            MafiaGlassCard(compact = compact) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    report.eliminatedPlayerIds.forEach { eliminatedId ->
                        val revealed = report.revealedRolesByPlayerId[eliminatedId]
                        val visual = mafiaRoleVisual(revealed)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0x3BE05263))
                                .border(1.dp, Color(0x55E05263), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PersonOff,
                                    contentDescription = null,
                                    tint = Color(0xFFFF8896),
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = mafiaDisplayName(mafiaState, eliminatedId),
                                    style = mafiaTightTextStyle(MaterialTheme.typography.titleSmall, 13.sp, 16.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFFF0F2),
                                )
                            }
                            if (revealed != null) {
                                Surface(
                                    shape = CircleShape,
                                    color = visual.teamBg,
                                    border = BorderStroke(1.dp, visual.accent.copy(alpha = 0.72f)),
                                ) {
                                    Text(
                                        text = revealed.titleFa,
                                        style = mafiaTightTextStyle(MaterialTheme.typography.labelMedium, 11.sp, 13.5.sp),
                                        fontWeight = FontWeight.Bold,
                                        color = visual.accent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = onAdvanceMorningReport,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFE6A853),
                contentColor = Color(0xFF1F1406),
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("mafia_advance_morning_button"),
        ) {
            Text(
                text = "شروع روز جدید",
                style = mafiaTightTextStyle(MaterialTheme.typography.titleSmall, 13.sp, 16.sp),
                fontWeight = FontWeight.Black,
            )
        }
    }
}

/**
 * صفحه نتایج و افشای نقش‌های مافیا با کارت پیروزی چوب گردو و برنج دوبل
 * و دکمه‌های هم‌ردیف «دست دوباره» + «خروج» بلافاصله قابل‌دیدن در لندسکیپ و پرتره فشرده.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MafiaFinishedResultsPanel(
    mafiaState: MafiaMatchState,
    onReturnToLobby: () -> Unit,
    onRequestLeaveRoom: () -> Unit = {},
    compact: Boolean = false,
) {
    val winner = mafiaState.winnerTeam
    val headerTitle = when (winner) {
        MafiaWinnerTeam.CITIZENS -> "شهروندان پیروز شدند!"
        MafiaWinnerTeam.MAFIA -> "مافیا پیروز شد!"
        null -> "پایان مسابقه مافیا"
    }
    val headerAccent = when (winner) {
        MafiaWinnerTeam.CITIZENS -> MafiaNoirPalette.EmeraldBright
        MafiaWinnerTeam.MAFIA -> MafiaNoirPalette.CrimsonBright
        null -> MafiaNoirPalette.BrassBright
    }
    val headerBadgeBg = when (winner) {
        MafiaWinnerTeam.CITIZENS -> MafiaNoirPalette.EmeraldAccent.copy(alpha = 0.28f)
        MafiaWinnerTeam.MAFIA -> MafiaNoirPalette.CrimsonAccent.copy(alpha = 0.30f)
        null -> MafiaNoirPalette.BrassDeep.copy(alpha = 0.28f)
    }
    val aliveCount = mafiaState.alivePlayerIds.size
    val deadCount = (mafiaState.participants.size - aliveCount).coerceAtLeast(0)
    val brassBrush = remember { mafiaBrassBorderBrush() }

    Column(verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)) {
        // کارت پیروزی چوب گردو و برنج دوبل + دکمه‌های اقدام بلافاصله قابل‌دسترس بدون اسکرول
        Surface(
            shape = RoundedCornerShape(if (compact) 18.dp else 22.dp),
            color = MafiaNoirPalette.WalnutCard,
            border = BorderStroke(1.6.dp, brassBrush),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("mafia_victory_header"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (compact) 12.dp else 18.dp,
                        vertical = if (compact) 10.dp else 15.dp,
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = headerBadgeBg,
                        border = BorderStroke(1.2.dp, headerAccent.copy(alpha = 0.8f)),
                        modifier = Modifier.size(if (compact) 34.dp else 44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when (winner) {
                                    MafiaWinnerTeam.CITIZENS -> Icons.Rounded.Shield
                                    MafiaWinnerTeam.MAFIA -> Icons.Rounded.GppMaybe
                                    null -> Icons.Rounded.EmojiEvents
                                },
                                contentDescription = null,
                                tint = headerAccent,
                                modifier = Modifier.size(if (compact) 19.dp else 24.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        Text(
                            text = headerTitle,
                            style = mafiaTightTextStyle(
                                MaterialTheme.typography.titleMedium,
                                if (compact) 14.sp else 18.sp,
                                if (compact) 17.sp else 22.sp,
                            ),
                            fontWeight = FontWeight.Black,
                            color = headerAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "پایان در روز ${mafiaBidiIsolate(PersianDigits.format(mafiaState.dayRound))} • افشای کامل نقش‌ها",
                            style = mafiaTightTextStyle(
                                MaterialTheme.typography.bodySmall,
                                if (compact) 10.sp else 12.sp,
                                if (compact) 12.5.sp else 15.sp,
                                tabularNums = true,
                            ),
                            color = MafiaNoirPalette.TextMutedWarm,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // خلاصه آماری زنده/حذف‌شده با ایزوله‌سازی BiDi
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MafiaNoirPalette.WalnutCardInner,
                    border = BorderStroke(0.9.dp, MafiaNoirPalette.BrassMid.copy(alpha = 0.36f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = if (compact) 5.dp else 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MafiaNoirPalette.EmeraldAccent.copy(alpha = 0.24f),
                            border = BorderStroke(0.8.dp, MafiaNoirPalette.EmeraldBright.copy(alpha = 0.55f)),
                        ) {
                            Text(
                                text = "زنده: ${mafiaBidiIsolate(PersianDigits.format(aliveCount))}",
                                style = mafiaTightTextStyle(MaterialTheme.typography.labelSmall, 10.sp, 12.sp, tabularNums = true),
                                fontWeight = FontWeight.Bold,
                                color = MafiaNoirPalette.EmeraldBright,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = MafiaNoirPalette.CrimsonAccent.copy(alpha = 0.26f),
                            border = BorderStroke(0.8.dp, MafiaNoirPalette.CrimsonBright.copy(alpha = 0.55f)),
                        ) {
                            Text(
                                text = "حذف‌شده: ${mafiaBidiIsolate(PersianDigits.format(deadCount))}",
                                style = mafiaTightTextStyle(MaterialTheme.typography.labelSmall, 10.sp, 12.sp, tabularNums = true),
                                fontWeight = FontWeight.Bold,
                                color = MafiaNoirPalette.CrimsonBright,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = MafiaNoirPalette.ObsidianPlaque,
                            border = BorderStroke(0.8.dp, MafiaNoirPalette.BrassMid.copy(alpha = 0.4f)),
                        ) {
                            Text(
                                text = "بازیکنان: ${mafiaBidiIsolate(PersianDigits.format(mafiaState.participants.size))}",
                                style = mafiaTightTextStyle(MaterialTheme.typography.labelSmall, 10.sp, 12.sp, tabularNums = true),
                                fontWeight = FontWeight.Bold,
                                color = MafiaNoirPalette.BrassBright,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            )
                        }
                    }
                }

                // دکمه‌های هم‌ردیف «دست دوباره» + «خروج» همیشه در دید بدون اسکرول
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onReturnToLobby,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MafiaNoirPalette.EmeraldAccent,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("mafia_return_to_lobby_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "دست دوباره",
                            style = mafiaTightTextStyle(MaterialTheme.typography.labelLarge, 12.sp, 14.5.sp),
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                        )
                    }
                    OutlinedButton(
                        onClick = onRequestLeaveRoom,
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MafiaNoirPalette.ObsidianPlaque,
                            contentColor = MafiaNoirPalette.IvoryCream,
                        ),
                        border = BorderStroke(1.dp, MafiaNoirPalette.BrassMid.copy(alpha = 0.72f)),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("mafia_exit_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "خروج",
                            style = mafiaTightTextStyle(MaterialTheme.typography.labelLarge, 12.sp, 14.5.sp),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // فهرست کامل افشای نقش‌های همه بازیکنان
        MafiaGlassCard(compact = compact, modifier = Modifier.testTag("mafia_final_roster_card")) {
            Text(
                text = "فهرست نهایی نقش‌ها",
                style = mafiaTightTextStyle(MaterialTheme.typography.titleSmall, 13.sp, 16.sp),
                fontWeight = FontWeight.Black,
                color = MafiaNoirPalette.BrassBright,
            )
            Column(verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)) {
                mafiaState.participants.keys.forEach { playerId ->
                    val role = mafiaState.finalRevealedRolesByPlayerId[playerId]
                    val visual = mafiaRoleVisual(role)
                    val isAlive = playerId in mafiaState.alivePlayerIds
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mafia_final_player_$playerId"),
                        shape = RoundedCornerShape(13.dp),
                        color = if (isAlive) MafiaNoirPalette.ObsidianDossier else Color(0xB3150E10),
                        border = BorderStroke(1.dp, visual.accent.copy(alpha = 0.50f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = if (compact) 7.dp else 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp),
                            ) {
                                val crest = visual.crestDrawableRes
                                if (crest != null) {
                                    Image(
                                        painter = painterResource(id = crest),
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(if (compact) 24.dp else 28.dp),
                                    )
                                } else {
                                    Icon(
                                        imageVector = visual.icon,
                                        contentDescription = null,
                                        tint = visual.accent,
                                        modifier = Modifier.size(if (compact) 19.dp else 22.dp),
                                    )
                                }
                                Column {
                                    Text(
                                        text = mafiaDisplayName(mafiaState, playerId),
                                        style = mafiaTightTextStyle(MaterialTheme.typography.titleSmall, 12.5.sp, 15.sp),
                                        fontWeight = FontWeight.Bold,
                                        color = MafiaNoirPalette.IvoryCream,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (isAlive) "زنده" else "حذف‌شده",
                                        style = mafiaTightTextStyle(MaterialTheme.typography.labelSmall, 10.sp, 12.sp),
                                        color = if (isAlive) MafiaNoirPalette.EmeraldBright else MafiaNoirPalette.CrimsonBright,
                                    )
                                }
                            }
                            if (role != null) {
                                Surface(
                                    shape = CircleShape,
                                    color = visual.teamBg,
                                    border = BorderStroke(1.dp, visual.accent.copy(alpha = 0.7f)),
                                ) {
                                    Text(
                                        text = role.titleFa,
                                        style = mafiaTightTextStyle(MaterialTheme.typography.labelMedium, 11.sp, 13.5.sp),
                                        fontWeight = FontWeight.Bold,
                                        color = visual.accent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (mafiaState.morningReportsHistory.isNotEmpty()) {
            MafiaGlassCard(compact = compact) {
                Text(
                    text = "مرور شب‌های گذشته",
                    style = mafiaTightTextStyle(MaterialTheme.typography.titleSmall, 12.5.sp, 15.sp),
                    fontWeight = FontWeight.Black,
                    color = MafiaNoirPalette.BrassBright,
                )
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    mafiaState.morningReportsHistory.forEach { entry ->
                        val text = entry.summaryFa.ifBlank {
                            if (entry.wasQuietNight) "شب آرامی بود" else "حذف ثبت شد"
                        }
                        Text(
                            text = "شب ${mafiaBidiIsolate(PersianDigits.format(entry.roundNumber))}: $text",
                            style = MaterialTheme.typography.bodySmall,
                            color = MafiaNoirPalette.TextMutedWarm,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun MafiaGlassCard(
    compact: Boolean = false,
    brassAccent: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(if (compact) 16.dp else 20.dp),
        color = MafiaNoirPalette.WalnutCard.copy(alpha = 0.90f),
        border = if (brassAccent) {
            BorderStroke(1.4.dp, mafiaBrassBorderBrush())
        } else {
            BorderStroke(1.dp, MafiaNoirPalette.BrassMid.copy(alpha = 0.34f))
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 10.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
            content = content,
        )
    }
}

@Composable
private fun MafiaRoundBadge(
    text: String,
    icon: ImageVector,
    accent: Color,
    compact: Boolean = false,
    drawableRes: Int? = null,
) {
    Surface(
        shape = CircleShape,
        color = accent.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
        modifier = Modifier.heightIn(max = if (compact) 28.dp else 34.dp),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 9.dp else 12.dp,
                vertical = if (compact) 3.dp else 5.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (drawableRes != null) {
                Image(
                    painter = painterResource(id = drawableRes),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(if (compact) 16.dp else 19.dp),
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(if (compact) 14.dp else 17.dp),
                )
            }
            Text(
                text = text,
                style = mafiaTightTextStyle(
                    MaterialTheme.typography.labelLarge,
                    if (compact) 10.5.sp else 12.sp,
                    if (compact) 13.sp else 15.sp,
                    tabularNums = true,
                ),
                fontWeight = FontWeight.Black,
                color = MafiaNoirPalette.IvoryCream,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun MafiaSpectatorBanner(compact: Boolean = false) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mafia_spectator_banner"),
        shape = RoundedCornerShape(14.dp),
        color = Color(0x4D3D141E),
        border = BorderStroke(1.dp, Color(0x99E05263)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 10.dp else 13.dp, vertical = if (compact) 7.dp else 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.PersonOff,
                contentDescription = null,
                tint = MafiaNoirPalette.CrimsonBright,
                modifier = Modifier.size(if (compact) 16.dp else 19.dp),
            )
            Text(
                text = "شما حذف شده‌اید و در حال تماشای ادامه بازی هستید.",
                style = mafiaTightTextStyle(
                    MaterialTheme.typography.bodySmall,
                    if (compact) 10.5.sp else 12.sp,
                    if (compact) 13.sp else 15.sp,
                ),
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFFFE5E8),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MafiaCouncilRosterCard(
    title: String,
    mafiaState: MafiaMatchState,
    localPlayerId: PlayerId,
    playerIds: List<PlayerId>,
    isAlive: Boolean,
    compact: Boolean,
) {
    val voteCounts = remember(mafiaState.dayVotesByVoter) {
        mafiaState.dayVotesByVoter.values.filterNotNull().groupingBy { it }.eachCount()
    }
    val accusedId = mafiaState.defenseSpeakerPlayerId ?: mafiaState.nominatedPlayerId

    MafiaGlassCard(compact = compact) {
        MafiaCouncilZoneHeader(
            titleFa = title,
            accent = if (isAlive) MafiaNoirPalette.EmeraldBright else MafiaNoirPalette.CrimsonBright,
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            playerIds.forEach { playerId ->
                MafiaCouncilSeatDossier(
                    displayName = mafiaDisplayName(mafiaState, playerId),
                    isAlive = isAlive,
                    voteCount = voteCounts[playerId] ?: 0,
                    isAccusedOrSpeaker = accusedId == playerId,
                    isLocalPlayer = playerId == localPlayerId,
                    publiclyRevealedRole = mafiaPublicRevealedRole(mafiaState, playerId),
                    compact = compact,
                    modifier = Modifier.fillMaxWidth(if (compact) 0.48f else 0.485f),
                )
            }
        }
    }
}

@Composable
private fun MafiaSelectableTargetRow(
    name: String,
    badgeText: String?,
    selected: Boolean,
    enabled: Boolean,
    accent: Color,
    compact: Boolean = false,
    testTag: String,
    onClick: () -> Unit,
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = 0.24f) else MafiaNoirPalette.ObsidianDossier,
        animationSpec = tween(durationMillis = 160),
        label = "target_row_bg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) accent else MafiaNoirPalette.BrassMid.copy(alpha = 0.28f),
        animationSpec = tween(durationMillis = 160),
        label = "target_row_border",
    )
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(13.dp),
        color = bgColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 11.dp else 14.dp, vertical = if (compact) 7.dp else 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                Icon(
                    imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.Person,
                    contentDescription = null,
                    tint = if (selected) accent else MafiaNoirPalette.TextMutedWarm,
                    modifier = Modifier.size(if (compact) 18.dp else 20.dp),
                )
                Text(
                    text = name,
                    style = mafiaTightTextStyle(
                        MaterialTheme.typography.titleSmall,
                        if (compact) 12.sp else 13.5.sp,
                        if (compact) 14.5.sp else 16.5.sp,
                    ),
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = MafiaNoirPalette.IvoryCream,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!badgeText.isNullOrBlank()) {
                Surface(
                    shape = CircleShape,
                    color = MafiaNoirPalette.CrimsonAccent.copy(alpha = 0.85f),
                    border = BorderStroke(1.2.dp, MafiaNoirPalette.BrassBright),
                ) {
                    Text(
                        text = badgeText,
                        style = mafiaTightTextStyle(MaterialTheme.typography.labelSmall, 10.sp, 12.sp, tabularNums = true),
                        fontWeight = FontWeight.Black,
                        color = MafiaNoirPalette.IvoryCream,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MafiaDecisionVoteCard(
    title: String,
    count: Int,
    icon: ImageVector,
    accent: Color,
    selected: Boolean,
    enabled: Boolean,
    compact: Boolean = false,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .heightIn(min = if (compact) 84.dp else 104.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        color = if (selected) accent.copy(alpha = 0.28f) else MafiaNoirPalette.ObsidianDossier,
        border = BorderStroke(if (selected) 2.dp else 1.2.dp, accent.copy(alpha = if (selected) 1f else 0.55f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = if (compact) 10.dp else 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 7.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(if (compact) 23.dp else 28.dp),
            )
            Text(
                text = title,
                style = mafiaTightTextStyle(
                    MaterialTheme.typography.titleMedium,
                    if (compact) 13.sp else 15.sp,
                    if (compact) 16.sp else 18.sp,
                ),
                fontWeight = FontWeight.ExtraBold,
                color = MafiaNoirPalette.IvoryCream,
            )
            Text(
                text = mafiaBidiIsolate("${PersianDigits.format(count)} رأی"),
                style = mafiaTightTextStyle(MaterialTheme.typography.labelMedium, 11.sp, 13.sp, tabularNums = true),
                fontWeight = FontWeight.Bold,
                color = accent,
            )
        }
    }
}
