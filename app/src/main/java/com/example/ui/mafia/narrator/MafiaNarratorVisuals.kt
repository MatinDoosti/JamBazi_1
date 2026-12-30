package com.example.ui.mafia.narrator

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.util.PersianDigits
import com.example.game.mafia.narrator.MafiaNarratorState
import com.example.game.mafia.narrator.NarratorFaction
import com.example.game.mafia.narrator.NarratorPhase
import com.example.game.mafia.narrator.NarratorPlayerSeat
import com.example.game.mafia.narrator.NarratorRole

internal object MafiaNarratorPalette {
    val ObsidianSurface = Color(0xFF141820)
    val ObsidianElevated = Color(0xFF1C222D)
    val CrimsonAccent = Color(0xFFDC2626)
    val CrimsonContainer = Color(0xFF451217)
    val CrimsonOnContainer = Color(0xFFFFDADA)
    val EmeraldAccent = Color(0xFF10B981)
    val EmeraldContainer = Color(0xFF0E3427)
    val EmeraldOnContainer = Color(0xFFC6F9E5)
    val AmberAccent = Color(0xFFF59E0B)
    val AmberContainer = Color(0xFF3E2908)
    val AmberOnContainer = Color(0xFFFFEAC2)
    val SlateOutline = Color(0xFF334155)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextMuted = Color(0xFF94A3B8)
}

internal fun formatNarratorTimerFa(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val minutes = safe / 60
    val seconds = safe % 60
    val mm = PersianDigits.format(minutes).padStart(2, '۰')
    val ss = PersianDigits.format(seconds).padStart(2, '۰')
    return "$mm:$ss"
}

internal fun factionAccentColor(faction: NarratorFaction): Color = when (faction) {
    NarratorFaction.MAFIA -> MafiaNarratorPalette.CrimsonAccent
    NarratorFaction.CITIZEN -> MafiaNarratorPalette.EmeraldAccent
}

internal fun factionContainerColor(faction: NarratorFaction): Color = when (faction) {
    NarratorFaction.MAFIA -> MafiaNarratorPalette.CrimsonContainer
    NarratorFaction.CITIZEN -> MafiaNarratorPalette.EmeraldContainer
}

internal fun factionOnContainerColor(faction: NarratorFaction): Color = when (faction) {
    NarratorFaction.MAFIA -> MafiaNarratorPalette.CrimsonOnContainer
    NarratorFaction.CITIZEN -> MafiaNarratorPalette.EmeraldOnContainer
}

internal fun phaseAccentColor(phase: NarratorPhase): Color = when (phase) {
    NarratorPhase.ROLE_DISTRIBUTION -> MafiaNarratorPalette.AmberAccent
    NarratorPhase.NIGHT_MAFIA -> MafiaNarratorPalette.CrimsonAccent
    NarratorPhase.NIGHT_DOCTOR -> MafiaNarratorPalette.EmeraldAccent
    NarratorPhase.NIGHT_DETECTIVE -> Color(0xFF38BDF8)
    NarratorPhase.NIGHT_SNIPER -> MafiaNarratorPalette.AmberAccent
    NarratorPhase.MORNING_REPORT -> MafiaNarratorPalette.AmberAccent
    NarratorPhase.DAY_DISCUSSION -> Color(0xFF60A5FA)
    NarratorPhase.DAY_VOTING -> MafiaNarratorPalette.CrimsonAccent
    NarratorPhase.MATCH_FINISHED -> MafiaNarratorPalette.EmeraldAccent
}

internal fun narratorPhaseDrawableRes(phase: NarratorPhase): Int? = when (phase) {
    NarratorPhase.NIGHT_MAFIA,
    NarratorPhase.NIGHT_DOCTOR,
    NarratorPhase.NIGHT_DETECTIVE,
    NarratorPhase.NIGHT_SNIPER -> R.drawable.ic_noir_night_moon
    NarratorPhase.MORNING_REPORT,
    NarratorPhase.DAY_DISCUSSION -> R.drawable.ic_noir_day_sun
    NarratorPhase.DAY_VOTING -> R.drawable.ic_noir_vote_gavel
    NarratorPhase.ROLE_DISTRIBUTION -> R.drawable.ic_noir_sealed_envelope
    NarratorPhase.MATCH_FINISHED -> null
}

internal fun narratorRoleDrawableRes(role: NarratorRole): Int? = when (role) {
    NarratorRole.GODFATHER,
    NarratorRole.MAFIA -> R.drawable.ic_mafia_role_godfather
    NarratorRole.DOCTOR -> R.drawable.ic_mafia_role_doctor
    NarratorRole.DETECTIVE -> R.drawable.ic_mafia_role_detective
    NarratorRole.SNIPER -> R.drawable.ic_noir_vote_gavel
    NarratorRole.CITIZEN -> R.drawable.ic_mafia_role_citizen
}

/**
 * سربرگ فاز با استایل Noir-Crimson شامل شماره دور، شمارنده زنده‌های دو جناح و عنوان فاز.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MafiaNarratorPhaseHeader(
    state: MafiaNarratorState,
    modifier: Modifier = Modifier
) {
    val accent = phaseAccentColor(state.phase)
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MafiaNarratorPalette.ObsidianSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        tonalElevation = 4.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        narratorPhaseDrawableRes(state.phase)?.let { crest ->
                            Image(
                                painter = painterResource(id = crest),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Text(
                            text = state.phase.titleFa,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MafiaNarratorPalette.ObsidianElevated,
                    border = BorderStroke(1.dp, MafiaNarratorPalette.SlateOutline)
                ) {
                    Text(
                        text = "دور ${PersianDigits.format(state.roundNumber)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MafiaNarratorPalette.TextPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                NarratorStatPill(
                    icon = Icons.Filled.Shield,
                    label = "شهروندان زنده: ${PersianDigits.format(state.aliveCitizenCount)}",
                    containerColor = MafiaNarratorPalette.EmeraldContainer,
                    contentColor = MafiaNarratorPalette.EmeraldOnContainer
                )
                NarratorStatPill(
                    icon = Icons.Filled.Warning,
                    label = "مافیا زنده: ${PersianDigits.format(state.aliveMafiaCount)}",
                    containerColor = MafiaNarratorPalette.CrimsonContainer,
                    contentColor = MafiaNarratorPalette.CrimsonOnContainer
                )
                if (state.phase != NarratorPhase.ROLE_DISTRIBUTION) {
                    NarratorStatPill(
                        icon = Icons.Filled.Groups,
                        label = "راوی: ${state.narratorName}",
                        containerColor = MafiaNarratorPalette.ObsidianElevated,
                        contentColor = MafiaNarratorPalette.TextMuted
                    )
                }
            }
        }
    }
}

@Composable
internal fun NarratorStatPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun MafiaNarratorRoleChip(
    role: NarratorRole,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = factionContainerColor(role.faction),
        border = BorderStroke(1.dp, factionAccentColor(role.faction).copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            narratorRoleDrawableRes(role)?.let { crest ->
                Image(
                    painter = painterResource(id = crest),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(15.dp),
                )
            }
            Text(
                text = role.titleFa,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = factionOnContainerColor(role.faction),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * کشوی جمع‌شونده نقش‌های محرمانه — به‌صورت پیش‌فرض کاملاً بسته است تا هنگام چرخاندن گوشی لو نرود.
 */
@Composable
internal fun MafiaNarratorRolesPeekDrawer(
    state: MafiaNarratorState,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember(state.rngSeed) { mutableStateOf(false) }
    val hasDoctor = state.players.any { it.role == NarratorRole.DOCTOR }
    val hasSniper = state.players.any { it.role == NarratorRole.SNIPER }
    val remainingSelfSaves = (state.config.maxDoctorSelfSaves - state.doctorSelfSavesUsed).coerceAtLeast(0)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MafiaNarratorPalette.ObsidianSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, MafiaNarratorPalette.SlateOutline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Surface(
                onClick = { isExpanded = !isExpanded },
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("narrator_roles_peek_toggle")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                            contentDescription = null,
                            tint = if (isExpanded) MafiaNarratorPalette.AmberAccent else MafiaNarratorPalette.TextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "نقش‌های بازیکنان — فقط راوی",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MafiaNarratorPalette.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (isExpanded) "پنهان کردن" else "مشاهده",
                            style = MaterialTheme.typography.labelSmall,
                            color = MafiaNarratorPalette.TextMuted
                        )
                        Icon(
                            imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            tint = MafiaNarratorPalette.TextMuted
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = MafiaNarratorPalette.SlateOutline)

                    if (hasDoctor || hasSniper) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (hasDoctor) {
                                NarratorStatPill(
                                    icon = Icons.Filled.Shield,
                                    label = "خودنجاتی دکتر: ${PersianDigits.format(remainingSelfSaves)}",
                                    containerColor = MafiaNarratorPalette.EmeraldContainer,
                                    contentColor = MafiaNarratorPalette.EmeraldOnContainer
                                )
                            }
                            if (hasSniper) {
                                NarratorStatPill(
                                    icon = Icons.Filled.Lock,
                                    label = "تیر تک‌تیرانداز: ${PersianDigits.format(state.sniperShotsRemaining)}",
                                    containerColor = MafiaNarratorPalette.AmberContainer,
                                    contentColor = MafiaNarratorPalette.AmberOnContainer
                                )
                            }
                        }
                    }

                    state.players.forEach { seat ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    color = if (seat.isAlive) {
                                        MafiaNarratorPalette.ObsidianElevated
                                    } else {
                                        MafiaNarratorPalette.ObsidianElevated.copy(alpha = 0.45f)
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = seat.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (seat.isAlive) {
                                        MafiaNarratorPalette.TextPrimary
                                    } else {
                                        MafiaNarratorPalette.TextMuted
                                    },
                                    textDecoration = if (seat.isAlive) null else TextDecoration.LineThrough,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!seat.isAlive) {
                                    val reason = seat.eliminationReason?.titleFa ?: "خارج شده"
                                    val roundSuffix = seat.eliminatedOnRound?.let {
                                        " • دور ${PersianDigits.format(it)}"
                                    }.orEmpty()
                                    Text(
                                        text = "$reason$roundSuffix",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MafiaNarratorPalette.TextMuted
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            MafiaNarratorRoleChip(role = seat.role)
                        }
                    }
                }
            }
        }
    }
}

/**
 * کارت انتخاب بازیکن با حداقل ارتفاع ۴۸dp و تمایز واضح بین زنده و حذف‌شده.
 */
@Composable
internal fun MafiaNarratorTargetCard(
    seat: NarratorPlayerSeat,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitleFa: String? = null,
    accentColor: Color = MafiaNarratorPalette.CrimsonAccent,
    trailingBadge: (@Composable () -> Unit)? = null
) {
    val effectiveEnabled = enabled && seat.isAlive
    val borderColor = when {
        selected -> accentColor
        !seat.isAlive -> MafiaNarratorPalette.SlateOutline.copy(alpha = 0.4f)
        !effectiveEnabled -> MafiaNarratorPalette.SlateOutline.copy(alpha = 0.6f)
        else -> MafiaNarratorPalette.SlateOutline
    }
    val containerColor = when {
        selected -> accentColor.copy(alpha = 0.2f)
        !seat.isAlive -> MafiaNarratorPalette.ObsidianSurface.copy(alpha = 0.5f)
        else -> MafiaNarratorPalette.ObsidianElevated
    }

    Surface(
        onClick = onClick,
        enabled = effectiveEnabled,
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (effectiveEnabled) {
                Icon(
                    imageVector = if (selected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (selected) accentColor else MafiaNarratorPalette.TextMuted,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .background(MafiaNarratorPalette.SlateOutline.copy(alpha = 0.4f), CircleShape)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = seat.displayName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (seat.isAlive) {
                        MafiaNarratorPalette.TextPrimary
                    } else {
                        MafiaNarratorPalette.TextMuted
                    },
                    textDecoration = if (seat.isAlive) null else TextDecoration.LineThrough,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val resolvedSubtitle = when {
                    !seat.isAlive -> "خارج شده" + (seat.eliminatedOnRound?.let { " (دور ${PersianDigits.format(it)})" } ?: "")
                    subtitleFa != null -> subtitleFa
                    else -> null
                }
                if (!resolvedSubtitle.isNullOrBlank()) {
                    Text(
                        text = resolvedSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MafiaNarratorPalette.TextMuted
                    )
                }
            }
            if (trailingBadge != null) {
                trailingBadge()
            }
        }
    }
}
