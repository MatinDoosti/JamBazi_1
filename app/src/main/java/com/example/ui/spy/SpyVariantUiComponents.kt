package com.example.ui.spy

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.core.GameParticipantSnapshot
import com.example.game.spy.SpyEliminatedRecord
import com.example.game.spy.SpyMatchState
import com.example.game.spy.SpyRoundRevealedOutcome
import com.example.game.spy.SpySecretRole
import com.example.game.spy.SpyVariantMode
import com.example.governance.PlayerId
import com.example.ui.motion.BeveledGameButton

@Composable
internal fun SpyEliminatedPlayersBanner(
    spyState: SpyMatchState,
    eliminatedHistory: List<SpyEliminatedRecord>,
    localPlayerId: PlayerId
) {
    if (eliminatedHistory.isEmpty() && localPlayerId !in (spyState.currentRound?.eliminatedPlayerIds ?: emptySet())) {
        return
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("spy_eliminated_players_banner"),
        shape = RoundedCornerShape(14.dp),
        color = SpyNoirPalette.ObsidianDossier,
        border = BorderStroke(1.2.dp, SpyNoirPalette.CrimsonBright.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.PersonOff,
                    contentDescription = null,
                    tint = SpyNoirPalette.CrimsonBright,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "بازیکنان حذف‌شده در این راند",
                        style = spyTightTextStyle(
                            MaterialTheme.typography.titleSmall,
                            fontSize = 12.5.sp,
                            lineHeight = 16.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = SpyNoirPalette.CrimsonBright
                    )
                    if (eliminatedHistory.any { it.viaSheriffShot }) {
                        Text(
                            text = "شلیک کلانتر در این راند ثبت شده است",
                            style = spyTightTextStyle(
                                MaterialTheme.typography.labelSmall,
                                fontSize = 10.5.sp,
                                lineHeight = 13.sp
                            ),
                            color = SpyNoirPalette.TextMutedWarm
                        )
                    }
                }
            }
            eliminatedHistory.forEach { rec ->
                val name = spyState.participants[rec.playerId]?.displayName ?: rec.playerId.value
                val cause = if (rec.viaSheriffShot) "با تیر کلانتر" else "با رأی‌گیری"
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SpyNoirPalette.ObsidianPlaque,
                    border = BorderStroke(0.9.dp, SpyNoirPalette.BrassMid.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$name ($cause)",
                            style = spyTightTextStyle(
                                MaterialTheme.typography.bodySmall,
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp
                            ),
                            color = SpyNoirPalette.IvoryCream,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "نقش: ${rec.eliminatedRole.titleFa}",
                            style = spyTightTextStyle(
                                MaterialTheme.typography.labelSmall,
                                fontSize = 11.sp,
                                lineHeight = 14.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = SpyNoirPalette.BrassBright
                        )
                    }
                }
            }
            if (localPlayerId in (spyState.currentRound?.eliminatedPlayerIds ?: emptySet())) {
                Text(
                    text = "شما در این راند حذف شده‌اید؛ تا پایان راند نظاره‌گر ادامه بحث خواهید بود.",
                    style = spyTightTextStyle(
                        MaterialTheme.typography.labelMedium,
                        fontSize = 11.sp,
                        lineHeight = 14.sp
                    ),
                    color = SpyNoirPalette.CrimsonBright,
                    modifier = Modifier.testTag("spy_local_eliminated_notice")
                )
            }
        }
    }
}

@Composable
internal fun SpyWordModeGuidanceCard(
    variantMode: SpyVariantMode,
    hasInformant: Boolean,
    hasUndercover: Boolean
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("spy_word_mode_rules_card"),
        shape = RoundedCornerShape(16.dp),
        color = SpyNoirPalette.ObsidianDossier,
        border = BorderStroke(1.2.dp, SpyNoirPalette.BrassMid.copy(alpha = 0.52f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Info,
                    contentDescription = null,
                    tint = SpyNoirPalette.BrassBright,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "راهنمای حالت ${variantMode.titleFa}",
                    style = spyTightTextStyle(
                        MaterialTheme.typography.titleSmall,
                        fontSize = 13.5.sp,
                        lineHeight = 17.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = SpyNoirPalette.BrassBright
                )
            }
            Text(
                text = when (variantMode) {
                    SpyVariantMode.BLIND_SPY -> buildString {
                        append("همه بازیکنان یک کلمه دریافت می‌کنند؛ اما جاسوس کور کلمه نزدیک دیگری دارد و خودش هم نمی‌داند جاسوس است! درباره کلمه خود سرنخ غیرمستقیم بدهید بدون آنکه لو بروید.")
                        if (hasInformant) {
                            append(" خبرچین جاسوس‌های کور را می‌شناسد.")
                        }
                    }
                    SpyVariantMode.MR_WHITE -> buildString {
                        append("شهروندان کلمه اصلی دارند و مستر وایت هیچ کلمه‌ای نمی‌گیرد و باید با گوش دادن به توصیف‌ها وانمود کند کلمه را می‌داند.")
                        if (hasUndercover) {
                            append(" یک نفوذی هم کلمه مشابهی دارد.")
                        }
                    }
                    else -> variantMode.shortSummaryFa
                },
                style = MaterialTheme.typography.bodySmall,
                color = SpyNoirPalette.TextMutedWarm
            )
        }
    }
}

@Composable
internal fun SpySheriffShootPickerDialog(
    candidates: List<GameParticipantSnapshot>,
    onConfirmShoot: (PlayerId) -> Unit,
    onDismiss: () -> Unit
) {
    var pendingTarget by remember { mutableStateOf<GameParticipantSnapshot?>(null) }

    if (pendingTarget == null) {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = SpyNoirPalette.WalnutCard,
            titleContentColor = SpyNoirPalette.CrimsonBright,
            textContentColor = SpyNoirPalette.TextMutedWarm,
            modifier = Modifier.testTag("spy_sheriff_shoot_dialog"),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_noir_vote_gavel),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(28.dp),
                    )
                    Text("شلیک مستقیم کلانتر", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "یک بار در کل راند می‌توانید مستقیماً شلیک کنید. اگر هدف جاسوس باشد حذف می‌شود، ولی اگر به شهروند یا جوکر شلیک کنید تیم جاسوس فوراً می‌برد!",
                        style = MaterialTheme.typography.bodySmall,
                        color = SpyNoirPalette.TextMutedWarm
                    )
                    candidates.forEach { candidate ->
                        SpySuspectDossierCard(
                            displayName = candidate.displayName,
                            subtitle = null,
                            trailingBadge = "شلیک",
                            enabled = true,
                            isHighlighted = true,
                            compact = true,
                            testTag = "spy_sheriff_target_${candidate.playerId.value}",
                            onClick = { pendingTarget = candidate }
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("انصراف", color = SpyNoirPalette.BrassBright)
                }
            }
        )
    } else {
        val target = pendingTarget!!
        AlertDialog(
            onDismissRequest = { pendingTarget = null },
            containerColor = SpyNoirPalette.WalnutCard,
            titleContentColor = SpyNoirPalette.CrimsonBright,
            textContentColor = SpyNoirPalette.IvoryCream,
            modifier = Modifier.testTag("spy_sheriff_confirm_dialog"),
            title = { Text("تأیید نهایی شلیک", fontWeight = FontWeight.Bold) },
            text = {
                Text("آیا مطمئن هستید می‌خواهید به «${target.displayName}» شلیک کنید؟ این تیر برگشت‌پذیر نیست.")
            },
            confirmButton = {
                Button(
                    onClick = { onConfirmShoot(target.playerId) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SpyNoirPalette.CrimsonAccent,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("spy_sheriff_confirm_shoot_button")
                ) {
                    Text("شلیک قطعی")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingTarget = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("بازگشت", color = SpyNoirPalette.BrassBright)
                }
            }
        )
    }
}

@Composable
internal fun MrWhiteWordGuessCard(
    onSubmitWordGuess: (String) -> Unit
) {
    var guessInput by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("spy_mr_white_guess_screen"),
        shape = RoundedCornerShape(18.dp),
        color = SpyNoirPalette.WalnutCard,
        border = BorderStroke(1.6.dp, spyBrassBorderBrush()),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SpyTopSecretStamp(textFa = "فرصت آخر مستر وایت", accent = SpyNoirPalette.BrassBright)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_spy_classified_badge),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(36.dp),
                )
                Text(
                    text = "شانس طلایی مستر وایت!",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = SpyNoirPalette.IvoryCream
                )
            }
            Text(
                text = "اگر کلمه مخفی شهروندان را درست بنویسید، فوراً برنده راند می‌شوید! (اختلاف ی/ي و ک/ك یا فاصله یکسان‌سازی می‌شود)",
                style = MaterialTheme.typography.bodySmall,
                color = SpyNoirPalette.TextMutedWarm
            )
            OutlinedTextField(
                value = guessInput,
                onValueChange = {
                    guessInput = it
                    validationError = null
                },
                label = { Text("کلمه مخفی شهروندان چیست؟") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SpyNoirPalette.BrassBright,
                    unfocusedBorderColor = SpyNoirPalette.BrassMid.copy(alpha = 0.55f),
                    focusedTextColor = SpyNoirPalette.IvoryCream,
                    unfocusedTextColor = SpyNoirPalette.IvoryCream,
                    focusedLabelColor = SpyNoirPalette.BrassBright,
                    unfocusedLabelColor = SpyNoirPalette.TextMutedWarm
                ),
                textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Rtl),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("spy_mr_white_guess_input")
            )
            if (validationError != null) {
                Text(
                    text = validationError!!,
                    style = MaterialTheme.typography.labelSmall,
                    color = SpyNoirPalette.CrimsonBright
                )
            }
            BeveledGameButton(
                text = "ثبت حدس کلمه مستر وایت",
                onClick = {
                    val trimmed = guessInput.trim()
                    if (trimmed.isEmpty()) {
                        validationError = "ابتدا کلمه حدس خود را وارد کنید."
                    } else {
                        onSubmitWordGuess(trimmed)
                    }
                },
                topColor = SpyNoirPalette.BrassMid,
                bottomLipColor = SpyNoirPalette.BrassDeep,
                contentColor = SpyNoirPalette.WalnutDeep,
                cornerRadius = 14.dp,
                lipDepth = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("spy_mr_white_guess_submit_button")
            )
        }
    }
}

@Composable
internal fun SpyRevealRolesBreakdownCard(
    spyState: SpyMatchState,
    outcome: SpyRoundRevealedOutcome
) {
    val payload = outcome.revealPayload
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("spy_reveal_roles_breakdown"),
        shape = RoundedCornerShape(16.dp),
        color = SpyNoirPalette.ObsidianDossier,
        border = BorderStroke(1.2.dp, SpyNoirPalette.BrassMid.copy(alpha = 0.48f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text(
                text = "افشای کامل نقش‌های راند (${payload.variantMode.titleFa})",
                style = spyTightTextStyle(
                    MaterialTheme.typography.titleSmall,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp
                ),
                fontWeight = FontWeight.Bold,
                color = SpyNoirPalette.BrassBright
            )
            HorizontalDivider(color = SpyNoirPalette.BrassMid.copy(alpha = 0.25f))
            val roundPlayerIds = spyState.currentRound?.sealedRoleCardsByPlayer?.keys
                ?: payload.trueRoleByPlayerId.keys
            roundPlayerIds.sortedBy { spyState.participants[it]?.joinOrder ?: 99 }.forEach { pid ->
                val name = spyState.participants[pid]?.displayName ?: pid.value
                val trueRole = payload.trueRoleByPlayerId[pid]
                    ?: if (pid in payload.spyPlayerIds) SpySecretRole.SPY else SpySecretRole.CITIZEN
                val subRole = payload.roleByPlayerId[pid]
                val roleDisplay = if (!subRole.isNullOrBlank() && trueRole == SpySecretRole.CITIZEN) {
                    "${trueRole.titleFa} ($subRole)"
                } else {
                    trueRole.titleFa
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("spy_reveal_role_row_${pid.value}"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = name,
                        style = spyTightTextStyle(
                            MaterialTheme.typography.bodyMedium,
                            fontSize = 12.5.sp,
                            lineHeight = 16.sp
                        ),
                        color = SpyNoirPalette.IvoryCream,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (trueRole.isSpyTeam) {
                            Color(0xFF47151E)
                        } else {
                            Color(0xFF123B30)
                        },
                        border = BorderStroke(
                            width = 0.9.dp,
                            color = if (trueRole.isSpyTeam) {
                                SpyNoirPalette.CrimsonBright.copy(alpha = 0.65f)
                            } else {
                                SpyNoirPalette.EmeraldBright.copy(alpha = 0.6f)
                            }
                        )
                    ) {
                        Text(
                            text = roleDisplay,
                            style = spyTightTextStyle(
                                MaterialTheme.typography.labelMedium,
                                fontSize = 11.sp,
                                lineHeight = 14.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = if (trueRole.isSpyTeam) {
                                SpyNoirPalette.CrimsonBright
                            } else {
                                SpyNoirPalette.EmeraldBright
                            },
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
