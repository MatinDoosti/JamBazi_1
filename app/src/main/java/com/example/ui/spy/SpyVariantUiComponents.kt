package com.example.ui.spy

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.game.core.GameParticipantSnapshot
import com.example.game.spy.SpyEliminatedRecord
import com.example.game.spy.SpyMatchState
import com.example.game.spy.SpyRoundRevealedOutcome
import com.example.game.spy.SpySecretRole
import com.example.game.spy.SpyVariantMode
import com.example.governance.PlayerId

@Composable
internal fun SpyEliminatedPlayersBanner(
    spyState: SpyMatchState,
    eliminatedHistory: List<SpyEliminatedRecord>,
    localPlayerId: PlayerId
) {
    if (eliminatedHistory.isEmpty() && localPlayerId !in (spyState.currentRound?.eliminatedPlayerIds ?: emptySet())) {
        return
    }
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("spy_eliminated_players_banner"),
        shape = MaterialTheme.shapes.large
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
                    imageVector = Icons.Filled.PersonOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
                Text(
                    text = "بازیکنان حذف‌شده در این راند",
                    style = MaterialTheme.typography.titleSmall
                )
            }
            eliminatedHistory.forEach { rec ->
                val name = spyState.participants[rec.playerId]?.displayName ?: rec.playerId.value
                val cause = if (rec.viaSheriffShot) "با تیر کلانتر" else "با رأی‌گیری"
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$name ($cause)",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "نقش افشاشده: ${rec.eliminatedRole.titleFa}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            if (localPlayerId in (spyState.currentRound?.eliminatedPlayerIds ?: emptySet())) {
                Text(
                    text = "شما در این راند حذف شده‌اید؛ تا پایان راند نظاره‌گر ادامه بحث خواهید بود.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error,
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
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("spy_word_mode_rules_card"),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "راهنمای حالت ${variantMode.titleFa}",
                    style = MaterialTheme.typography.titleMedium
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
                color = MaterialTheme.colorScheme.onSurfaceVariant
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
            modifier = Modifier.testTag("spy_sheriff_shoot_dialog"),
            title = { Text("شلیک مستقیم کلانتر") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "یک بار در کل راند می‌توانید مستقیماً شلیک کنید. اگر هدف جاسوس باشد حذف می‌شود، ولی اگر به شهروند یا جوکر شلیک کنید تیم جاسوس فوراً می‌برد!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    candidates.forEach { candidate ->
                        OutlinedButton(
                            onClick = { pendingTarget = candidate },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("spy_sheriff_target_${candidate.playerId.value}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Gavel,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(candidate.displayName)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("انصراف")
                }
            }
        )
    } else {
        val target = pendingTarget!!
        AlertDialog(
            onDismissRequest = { pendingTarget = null },
            modifier = Modifier.testTag("spy_sheriff_confirm_dialog"),
            title = { Text("تأیید نهایی شلیک") },
            text = {
                Text("آیا مطمئن هستید می‌خواهید به «${target.displayName}» شلیک کنید؟ این تیر برگشت‌پذیر نیست.")
            },
            confirmButton = {
                Button(
                    onClick = { onConfirmShoot(target.playerId) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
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
                    Text("بازگشت")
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

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("spy_mr_white_guess_screen"),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Psychology,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Text(
                    text = "شانس طلایی مستر وایت!",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
            Text(
                text = "شما با رأی‌گیری شناسایی شدید، اما اگر کلمه مخفی شهروندان را درست بنویسید، فوراً برنده راند می‌شوید! (اختلاف حروف ی/ي و ک/ك یا فاصله به‌صورت خودکار یکسان می‌شود)",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
            OutlinedTextField(
                value = guessInput,
                onValueChange = {
                    guessInput = it
                    validationError = null
                },
                label = { Text("کلمه مخفی شهروندان چیست؟") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("spy_mr_white_guess_input")
            )
            if (validationError != null) {
                Text(
                    text = validationError!!,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Button(
                onClick = {
                    val trimmed = guessInput.trim()
                    if (trimmed.isEmpty()) {
                        validationError = "ابتدا کلمه حدس خود را وارد کنید."
                    } else {
                        onSubmitWordGuess(trimmed)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("spy_mr_white_guess_submit_button")
            ) {
                Text("ثبت حدس کلمه مستر وایت")
            }
        }
    }
}

@Composable
internal fun SpyRevealRolesBreakdownCard(
    spyState: SpyMatchState,
    outcome: SpyRoundRevealedOutcome
) {
    val payload = outcome.revealPayload
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("spy_reveal_roles_breakdown"),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "افشای کامل نقش‌های راند (${payload.variantMode.titleFa})",
                style = MaterialTheme.typography.titleSmall
            )
            HorizontalDivider()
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
                    Text(text = name, style = MaterialTheme.typography.bodyMedium)
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = if (trueRole.isSpyTeam) {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                        }
                    ) {
                        Text(
                            text = roleDisplay,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = if (trueRole.isSpyTeam) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
