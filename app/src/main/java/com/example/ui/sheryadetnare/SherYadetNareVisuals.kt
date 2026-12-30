package com.example.ui.sheryadetnare

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.util.PersianDigits
import com.example.game.sheryadetnare.PoetryCoupletEntry
import com.example.game.sheryadetnare.PoetryDifficulty
import com.example.game.sheryadetnare.SherYadetNareConstants
import com.example.game.sheryadetnare.SherYadetNarePlayerState
import com.example.governance.PlayerId

@Composable
internal fun SherYadetNareScoreboardStrip(
    turnOrder: List<PlayerId>,
    players: Map<PlayerId, SherYadetNarePlayerState>,
    activePlayerId: PlayerId?,
    botPlayerIds: Set<PlayerId>,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("sher_scoreboard_strip"),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
    ) {
        turnOrder.forEach { pid ->
            val ps = players[pid] ?: return@forEach
            val isActive = pid == activePlayerId
            val isBot = pid in botPlayerIds
            Surface(
                shape = RoundedCornerShape(13.dp),
                color = if (isActive) {
                    SherSalonPalette.ObsidianDeck
                } else {
                    SherSalonPalette.WalnutCardInner
                },
                border = BorderStroke(
                    width = if (isActive) 1.6.dp else 1.dp,
                    color = if (isActive) SherSalonPalette.BrassBright else SherSalonPalette.BrassMid.copy(alpha = 0.34f)
                ),
                modifier = Modifier.semantics(mergeDescendants = true) {}
            ) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = if (compact) 7.dp else 10.dp,
                        vertical = if (compact) 3.dp else 6.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 0.dp else 2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isActive) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(SherSalonPalette.BrassBright)
                            )
                        }
                        Text(
                            text = if (isBot) "${ps.displayName} (ربات)" else ps.displayName,
                            style = synTightTextStyle(
                                MaterialTheme.typography.labelMedium,
                                fontSize = if (compact) 10.5.sp else 11.5.sp,
                                lineHeight = if (compact) 13.sp else 15.sp
                            ),
                            fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = if (isActive) SherSalonPalette.IvoryCream else SherSalonPalette.TextMutedWarm,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "${synBidiIsolate(PersianDigits.format(ps.score))} امتیاز",
                            style = synTightTextStyle(
                                MaterialTheme.typography.labelSmall,
                                fontSize = if (compact) 9.5.sp else 10.5.sp,
                                lineHeight = if (compact) 12.sp else 13.sp,
                                tabularNums = true
                            ),
                            fontWeight = FontWeight.Bold,
                            color = if (isActive) SherSalonPalette.BrassBright else SherSalonPalette.TurquoiseAccent
                        )
                        if (!compact) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.TipsAndUpdates,
                                    contentDescription = null,
                                    tint = SherSalonPalette.TurquoiseAccent,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = synBidiIsolate(PersianDigits.format(ps.hintsRemaining)),
                                    style = synTightTextStyle(
                                        MaterialTheme.typography.labelSmall,
                                        10.sp,
                                        12.sp,
                                        tabularNums = true
                                    ),
                                    color = SherSalonPalette.TextMutedWarm
                                )
                            }
                        }
                        if (ps.currentStreak >= 2) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0x38F97316)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = Color(0xFFFDBA74),
                                        modifier = Modifier.size(10.dp)
                                    )
                                    Text(
                                        text = synBidiIsolate(PersianDigits.format(ps.currentStreak)),
                                        style = synTightTextStyle(
                                            MaterialTheme.typography.labelSmall,
                                            9.5.sp,
                                            11.sp,
                                            tabularNums = true
                                        ),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFFFED7AA)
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

@Composable
internal fun SherYadetNareTimerBar(
    remainingSeconds: Int,
    totalSeconds: Int,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val safeTotal = totalSeconds.coerceAtLeast(1)
    val fraction = (remainingSeconds.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f)
    val barColor = when {
        remainingSeconds <= 5 -> SherSalonPalette.RubyAccent
        remainingSeconds <= 10 -> SherSalonPalette.AmberUrgent
        else -> SherSalonPalette.TurquoiseAccent
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("sher_timer_bar"),
        verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp)
    ) {
        if (!compact) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Timer,
                        contentDescription = null,
                        tint = barColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "زمان باقی‌مانده",
                        style = synTightTextStyle(MaterialTheme.typography.labelSmall, 11.sp, 13.sp),
                        color = SherSalonPalette.TextMutedWarm
                    )
                }
                Text(
                    text = "${synBidiIsolate(PersianDigits.format(remainingSeconds))} ثانیه",
                    style = synTightTextStyle(
                        MaterialTheme.typography.labelMedium,
                        12.sp,
                        14.sp,
                        tabularNums = true
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = barColor
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 6.dp else 8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.White.copy(alpha = 0.14f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(if (compact) 6.dp else 8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(barColor, SherSalonPalette.BrassBright)
                        )
                    )
            )
        }
    }
}

/**
 * لوح شعر مذهب چوب گردو و کاغذ عاجی با حاشیه برنجی کش‌شده (`drawWithCache`)
 * و هایلایت واضح جای خالی یا عبارت آشکارشده.
 */
@Composable
internal fun IlluminatedCoupletCard(
    couplet: PoetryCoupletEntry,
    firstHemistich: String,
    secondHemistich: String,
    isRevealed: Boolean,
    roundNumber: Int,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val paperBg = SherSalonPalette.ParchmentBg
    val inkColor = SherSalonPalette.InkOnParchment
    val highlightColor = if (isRevealed) Color(0xFF0F6B35) else Color(0xFF9A5207)
    val highlightBg = if (isRevealed) Color(0x2B10B981) else Color(0x36D4A24C)
    val difficultyColor = when (couplet.difficulty) {
        PoetryDifficulty.EASY -> Color(0xFF0F6B35)
        PoetryDifficulty.MEDIUM -> Color(0xFF0E6478)
        PoetryDifficulty.HARD -> Color(0xFF9A5207)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("sher_couplet_card"),
        shape = RoundedCornerShape(if (compact) 16.dp else 20.dp),
        color = paperBg,
        border = BorderStroke(if (compact) 1.8.dp else 2.2.dp, synBrassBorderBrush())
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawWithCache {
                    val inset = (if (compact) 5.dp else 8.dp).toPx()
                    val cornerLen = (if (compact) 13.dp else 18.dp).toPx()
                    val stroke = Stroke(width = 1.4.dp.toPx())
                    val filigreeColor = SherSalonPalette.BrassMid.copy(alpha = 0.72f)
                    val jewelColor = if (isRevealed) SherSalonPalette.EmeraldAccent.copy(alpha = 0.65f) else Color(0xFF0E7490).copy(alpha = 0.55f)
                    val corners = listOf(
                        Path().apply {
                            moveTo(inset, inset + cornerLen)
                            lineTo(inset, inset)
                            lineTo(inset + cornerLen, inset)
                        },
                        Path().apply {
                            moveTo(size.width - inset - cornerLen, inset)
                            lineTo(size.width - inset, inset)
                            lineTo(size.width - inset, inset + cornerLen)
                        },
                        Path().apply {
                            moveTo(inset, size.height - inset - cornerLen)
                            lineTo(inset, size.height - inset)
                            lineTo(inset + cornerLen, size.height - inset)
                        },
                        Path().apply {
                            moveTo(size.width - inset - cornerLen, size.height - inset)
                            lineTo(size.width - inset, size.height - inset)
                            lineTo(size.width - inset, size.height - inset - cornerLen)
                        }
                    )
                    val topJewel = Offset(size.width / 2f, inset)
                    val botJewel = Offset(size.width / 2f, size.height - inset)
                    val jewelR = 2.6.dp.toPx()
                    onDrawBehind {
                        corners.forEach { drawPath(it, color = filigreeColor, style = stroke) }
                        drawCircle(color = jewelColor, radius = jewelR, center = topJewel)
                        drawCircle(color = jewelColor, radius = jewelR, center = botJewel)
                    }
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (compact) 10.dp else 18.dp,
                        vertical = if (compact) 6.dp else 16.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 10.dp)
            ) {
                // Header pills: poet + collection & difficulty score badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0x1C0E7490),
                        border = BorderStroke(1.dp, Color(0x550E7490)),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = if (compact) 7.dp else 9.dp,
                                vertical = if (compact) 3.dp else 4.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_poetry_divan_feather),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(if (compact) 16.dp else 20.dp)
                            )
                            Text(
                                text = "${couplet.poetNameFa} • ${couplet.collection.labelFa}",
                                style = synTightTextStyle(
                                    MaterialTheme.typography.labelSmall,
                                    if (compact) 10.sp else 11.sp,
                                    14.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0E5358),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = difficultyColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, difficultyColor.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = synBidiIsolate("+${PersianDigits.format(couplet.difficulty.basePoints)}"),
                            style = synTightTextStyle(
                                MaterialTheme.typography.labelMedium,
                                if (compact) 10.5.sp else 11.5.sp,
                                14.sp,
                                tabularNums = true
                            ),
                            fontWeight = FontWeight.Black,
                            color = difficultyColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                // Round label (folded/omitted in compact portrait to preserve zero-scroll budget)
                if (!compact) {
                    Text(
                        text = "دور ${synBidiIsolate(PersianDigits.format(roundNumber))} • ${couplet.difficulty.labelFa}",
                        style = synTightTextStyle(MaterialTheme.typography.labelSmall, 11.sp, 13.sp),
                        color = inkColor.copy(alpha = 0.68f)
                    )
                }

                // Thin gold divider
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(1.dp)
                        .background(SherSalonPalette.BrassMid.copy(alpha = 0.5f))
                )

                // Classical two-line couplet with highlighted blank or revealed phrase
                val targetToken = if (isRevealed) {
                    couplet.missingPhraseFa
                } else {
                    SherYadetNareConstants.BLANK_MARKER_FA
                }
                val verseFontSize = if (compact) 12.sp else 16.sp
                val verseLineHeight = if (compact) 16.5.sp else 25.sp

                Text(
                    text = buildHighlightedHemistich(
                        text = firstHemistich,
                        token = targetToken,
                        inkColor = inkColor,
                        highlightColor = highlightColor,
                        highlightBg = highlightBg
                    ),
                    style = synTightTextStyle(MaterialTheme.typography.titleMedium, verseFontSize, verseLineHeight),
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = buildHighlightedHemistich(
                        text = secondHemistich,
                        token = targetToken,
                        inkColor = inkColor,
                        highlightColor = highlightColor,
                        highlightBg = highlightBg
                    ),
                    style = synTightTextStyle(MaterialTheme.typography.titleMedium, verseFontSize, verseLineHeight),
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(1.dp)
                        .background(SherSalonPalette.BrassMid.copy(alpha = 0.5f))
                )
            }
        }
    }
}

private fun buildHighlightedHemistich(
    text: String,
    token: String,
    inkColor: Color,
    highlightColor: Color,
    highlightBg: Color
) = buildAnnotatedString {
    val idx = text.indexOf(token)
    if (idx < 0 || token.isEmpty()) {
        withStyle(SpanStyle(color = inkColor)) {
            append(text)
        }
    } else {
        withStyle(SpanStyle(color = inkColor)) {
            append(text.substring(0, idx))
        }
        withStyle(
            SpanStyle(
                color = highlightColor,
                background = highlightBg,
                fontWeight = FontWeight.ExtraBold
            )
        ) {
            append(" $token ")
        }
        withStyle(SpanStyle(color = inkColor)) {
            append(text.substring(idx + token.length))
        }
    }
}
