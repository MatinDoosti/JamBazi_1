package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import com.example.domain.model.GameGuideStep
import com.example.domain.model.GameQuickGuide
import com.example.domain.model.GameQuickGuideCatalog
import com.example.domain.model.GuideVisualKind
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * شیت تعاملی و مرحله‌به‌مرحله «آموزش سریع بازی» برای تمام ۱۲ بازی ثبت‌شده.
 * فقط از انیمیشن‌های محدود استفاده می‌کند (`rememberInfiniteTransition` ممنوع است).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameQuickGuideSheet(
    gameId: String,
    onDismiss: () -> Unit,
    onMarkSeen: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val guide = remember(gameId) { GameQuickGuideCatalog.guideFor(gameId) } ?: return
    GameQuickGuideSheetContent(
        guide = guide,
        onDismiss = onDismiss,
        onMarkSeen = onMarkSeen,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GameQuickGuideSheetContent(
    guide: GameQuickGuide,
    onDismiss: () -> Unit,
    onMarkSeen: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val totalSteps = guide.steps.size.coerceAtLeast(1)
    var currentStepIndex by remember(guide.gameId) { mutableIntStateOf(0) }
    var selectedQuizOption by remember(guide.gameId) { mutableStateOf<Int?>(null) }
    val safeStepIndex = currentStepIndex.coerceIn(0, totalSteps - 1)
    val activeStep = guide.steps[safeStepIndex]
    val isLastStep = safeStepIndex == totalSteps - 1
    val progress by animateFloatAsState(
        targetValue = (safeStepIndex + 1).toFloat() / totalSteps.toFloat(),
        animationSpec = tween(durationMillis = 240),
        label = "guide_step_progress"
    )

    val completeAndDismiss = {
        onMarkSeen?.invoke()
        onDismiss()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.testTag("game_quick_guide_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // هدر
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = guide.titleFa,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("guide_title")
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Timer,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "آموزش سریع (~${PersianDigits.format(guide.estimatedReadSeconds)} ثانیه)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("guide_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "بستن آموزش سریع"
                    )
                }
            }

            // نوار هدف یک‌خطی بازی
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "هدف: ${guide.goalFa}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // نشانگر پیشرفت مرحله + پیل‌های قابل لمس
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "مرحله ${PersianDigits.format(safeStepIndex + 1)} از ${PersianDigits.format(totalSteps)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("guide_step_counter")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        guide.steps.forEachIndexed { index, _ ->
                            val isSelected = index == safeStepIndex
                            val pillColor by animateColorAsState(
                                targetValue = when {
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    index < safeStepIndex -> MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                },
                                animationSpec = tween(durationMillis = 180),
                                label = "guide_pill_color_$index"
                            )
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable { currentStepIndex = index }
                                    .testTag("guide_step_pill_$index"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = if (isSelected) 22.dp else 10.dp, height = 8.dp)
                                        .clip(CircleShape)
                                        .background(pillColor)
                                )
                            }
                        }
                    }
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }

            // بدنه پیمایشی مرحله + آزمونک پایانی
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnimatedContent(
                    targetState = activeStep,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                    label = "guide_step_content"
                ) { step ->
                    GuideStepBodyCard(
                        step = step,
                        gameId = guide.gameId
                    )
                }

                if (isLastStep) {
                    // نکته حرفه‌ای
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("guide_pro_tip_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lightbulb,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(18.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "نکته حرفه‌ای:",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = guide.proTipFa,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }

                    // آزمونک تعاملی تک‌سؤالی
                    GuideQuickCheckCard(
                        questionFa = guide.quickCheck.questionFa,
                        optionsFa = guide.quickCheck.optionsFa,
                        correctOptionIndex = guide.quickCheck.correctOptionIndex,
                        explanationFa = guide.quickCheck.explanationFa,
                        selectedOptionIndex = selectedQuizOption,
                        onSelectOption = { selectedQuizOption = it }
                    )
                }
            }

            // دکمه‌های پیمایش پایین
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { if (safeStepIndex > 0) currentStepIndex = safeStepIndex - 1 },
                    enabled = safeStepIndex > 0,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("guide_prev_step_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("قبلی", maxLines = 1)
                }

                if (isLastStep) {
                    Button(
                        onClick = completeAndDismiss,
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                            .testTag("guide_done_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "فهمیدم، بزن بریم!",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Button(
                        onClick = { currentStepIndex = safeStepIndex + 1 },
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                            .testTag("guide_next_step_button")
                    ) {
                        Text("مرحله بعد", maxLines = 1)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideStepBodyCard(
    step: GameGuideStep,
    gameId: String
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("guide_step_card_${step.stepNumber}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GuideMiniVisualCanvas(
                visualKind = step.visualKind,
                gameId = gameId,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp)
                    .clip(RoundedCornerShape(14.dp))
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Text(
                        text = step.badgeFa,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = step.titleFa,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = step.summaryFa,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "مثال واقعی:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = step.concreteExampleFa,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun GuideQuickCheckCard(
    questionFa: String,
    optionsFa: List<String>,
    correctOptionIndex: Int,
    explanationFa: String,
    selectedOptionIndex: Int?,
    onSelectOption: (Int) -> Unit
) {
    val isAnswered = selectedOptionIndex != null
    val isCorrect = selectedOptionIndex == correctOptionIndex
    val feedbackColor = if (isCorrect) Color(0xFF1B8A5A) else Color(0xFFB4690E)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (isAnswered) 1.5.dp else 1.dp,
            color = if (isAnswered) feedbackColor else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("guide_quick_check_card")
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
                    imageVector = Icons.Filled.Quiz,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "آزمونک سریع (اختیاری)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text(
                text = questionFa,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            optionsFa.forEachIndexed { index, optionText ->
                val isThisSelected = selectedOptionIndex == index
                val isThisCorrect = index == correctOptionIndex
                val targetBg by animateColorAsState(
                    targetValue = when {
                        !isAnswered -> MaterialTheme.colorScheme.surface
                        isThisCorrect -> Color(0xFF1B8A5A).copy(alpha = 0.14f)
                        isThisSelected -> Color(0xFFB4690E).copy(alpha = 0.16f)
                        else -> MaterialTheme.colorScheme.surface
                    },
                    animationSpec = spring(),
                    label = "quiz_option_bg_$index"
                )
                val borderColor = when {
                    !isAnswered -> MaterialTheme.colorScheme.outlineVariant
                    isThisCorrect -> Color(0xFF1B8A5A)
                    isThisSelected -> Color(0xFFB4690E)
                    else -> MaterialTheme.colorScheme.outlineVariant
                }
                Surface(
                    onClick = { onSelectOption(index) },
                    shape = RoundedCornerShape(12.dp),
                    color = targetBg,
                    border = BorderStroke(if (isThisSelected || (isAnswered && isThisCorrect)) 1.5.dp else 1.dp, borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("guide_quiz_option_$index")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isThisSelected || (isAnswered && isThisCorrect)) borderColor else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(22.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = PersianDigits.format(index + 1),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isThisSelected || (isAnswered && isThisCorrect)) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = optionText,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (isThisSelected) FontWeight.Bold else FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (isAnswered) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = feedbackColor.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isCorrect) {
                            "آفرین، کاملاً درست است! $explanationFa"
                        } else {
                            "نزدیک بود! $explanationFa"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = feedbackColor,
                        textAlign = TextAlign.Start,
                        modifier = Modifier
                            .padding(10.dp)
                            .testTag("guide_quiz_feedback")
                    )
                }
            }
        }
    }
}

/**
 * تصویرسازی برداری سبک و شفاف با `Compose Canvas` برای هر نوع قانون بازی.
 */
@Composable
fun GuideMiniVisualCanvas(
    visualKind: GuideVisualKind,
    gameId: String,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .background(
                    brush = Brush.linearGradient(
                        colors = guideBackdropColors(visualKind, gameId, primary, secondary)
                    )
                )
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                when (visualKind) {
                    GuideVisualKind.TRICK_CARDS -> drawTrickCardsVisual()
                    GuideVisualKind.CARD_PAIR_ELEVEN -> drawCardPairElevenVisual()
                    GuideVisualKind.ACTION_CARD_STACK -> drawActionCardStackVisual(gameId)
                    GuideVisualKind.SUIT_POWER_CARDS -> drawSuitPowerCardsVisual()
                    GuideVisualKind.BOARD_PAWN_PATH -> drawBoardPawnPathVisual()
                    GuideVisualKind.DOTS_BOX_CLOSE -> drawDotsBoxCloseVisual()
                    GuideVisualKind.NIGHT_ROLE_SHIELD -> drawNightRoleShieldVisual()
                    GuideVisualKind.SPY_LOCATION_CARD -> drawSpyLocationCardVisual()
                    GuideVisualKind.NOTEBOOK_GRID -> drawNotebookGridVisual()
                    GuideVisualKind.CODENAMES_KEYCARD -> drawCodenamesKeycardVisual()
                    GuideVisualKind.MEMORY_NUMBER_RING -> drawMemoryNumberRingVisual()
                    GuideVisualKind.YOGI_POSE_CARDS -> drawYogiPoseCardsVisual(tertiary)
                    GuideVisualKind.THEATER_SPOTLIGHT_MASKS -> drawTheaterSpotlightMasksVisual()
                    GuideVisualKind.SNAKES_AND_LADDERS_BOARD -> drawSnakesAndLaddersVisual()
                    GuideVisualKind.ILLUMINATED_POETRY_DIVAN -> drawIlluminatedPoetryVisual()
                    GuideVisualKind.PERSIAN_BAZAAR_BOARD -> drawPersianBazaarBoardVisual()
                    GuideVisualKind.CHESS_BOARD_ROYAL -> drawChessBoardRoyalVisual()
                    GuideVisualKind.BATTLESHIP_NAVAL_RADAR -> drawBattleshipNavalRadarVisual()
                    GuideVisualKind.FOOTBALL_CAP_PITCH -> drawFootballCapPitchVisual()
                    GuideVisualKind.BLUFF_DECK_REVEAL -> drawBluffDeckRevealVisual()
                    GuideVisualKind.TRIVIA_QUIZ_STAGE -> drawTriviaQuizStageVisual()
                    GuideVisualKind.GOL_YA_POOCH_HANDS -> drawGolYaPoochHandsVisual()
                    GuideVisualKind.DABERNA_LOTTO_BOARD -> drawDabernaLottoBoardVisual()
                    GuideVisualKind.KAHROBA_GEM_MARKET -> drawKahrobaGemMarketVisual()
                }
            }

            // برچسب کوتاه برداری کنار دیاگرام (واضح‌تر و مقیاس‌پذیرتر از drawText بومی)
            when (visualKind) {
                GuideVisualKind.CARD_PAIR_ELEVEN -> {
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MiniCardLabelBadge("۴", Color(0xFFB71C1C))
                        Text("+", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = Color(0xFFF6E7C1))
                        MiniCardLabelBadge("۷", Color(0xFF1E293B))
                        Text("=", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = Color(0xFFF6E7C1))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFD9A441)
                        ) {
                            Text(
                                text = "۱۱",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF1E1608),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                GuideVisualKind.ACTION_CARD_STACK -> {
                    val leftLabel = if (gameId == "uno") "+۲" else "۷"
                    val rightLabel = if (gameId == "uno") "Ø" else "J"
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(26.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = leftLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                        Text(
                            text = rightLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFFFDE68A)
                        )
                    }
                }
                GuideVisualKind.MEMORY_NUMBER_RING -> {
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("۷", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black, color = Color(0xFF93C5FD))
                        Text("⇄", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFFFCD34D))
                        Text("۱۲", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black, color = Color(0xFFFCA5A5))
                    }
                }
                else -> Unit
            }
        }
    }
}

@Composable
private fun MiniCardLabelBadge(text: String, inkColor: Color) {
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = Color(0xFFFFFCF3),
        border = BorderStroke(1.2.dp, Color(0xFFD6BA80)),
        shadowElevation = 2.dp
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Black,
            color = inkColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

private fun guideBackdropColors(
    kind: GuideVisualKind,
    gameId: String,
    primary: Color,
    secondary: Color
): List<Color> = when (kind) {
    GuideVisualKind.TRICK_CARDS,
    GuideVisualKind.CARD_PAIR_ELEVEN,
    GuideVisualKind.SUIT_POWER_CARDS -> listOf(Color(0xFF0F4C3A), Color(0xFF0B2F26))
    GuideVisualKind.ACTION_CARD_STACK -> if (gameId == "uno") {
        listOf(Color(0xFF1F2937), Color(0xFF3F1D38))
    } else {
        listOf(Color(0xFF144536), Color(0xFF0C2A21))
    }
    GuideVisualKind.BOARD_PAWN_PATH -> listOf(Color(0xFF4A2E1A), Color(0xFF2F1C10))
    GuideVisualKind.DOTS_BOX_CLOSE -> listOf(Color(0xFF183153), Color(0xFF102038))
    GuideVisualKind.NIGHT_ROLE_SHIELD -> listOf(Color(0xFF111827), Color(0xFF28193B))
    GuideVisualKind.SPY_LOCATION_CARD -> listOf(Color(0xFF1E293B), Color(0xFF334155))
    GuideVisualKind.NOTEBOOK_GRID -> listOf(Color(0xFFFDF8EC), Color(0xFFF4EBD4))
    GuideVisualKind.CODENAMES_KEYCARD -> listOf(Color(0xFF2C231D), Color(0xFF1B1512))
    GuideVisualKind.MEMORY_NUMBER_RING -> listOf(Color(0xFF172554), Color(0xFF312E81))
    GuideVisualKind.YOGI_POSE_CARDS -> listOf(primary.copy(alpha = 0.85f), secondary.copy(alpha = 0.85f))
    GuideVisualKind.THEATER_SPOTLIGHT_MASKS -> listOf(Color(0xFF3E0D20), Color(0xFF1A0710))
    GuideVisualKind.SNAKES_AND_LADDERS_BOARD -> listOf(Color(0xFF1C3B2E), Color(0xFF2B1A10))
    GuideVisualKind.ILLUMINATED_POETRY_DIVAN -> listOf(Color(0xFF0E2340), Color(0xFF123E4B))
    GuideVisualKind.PERSIAN_BAZAAR_BOARD -> listOf(Color(0xFF082D22), Color(0xFF144F3B))
    GuideVisualKind.CHESS_BOARD_ROYAL -> listOf(Color(0xFF28160D), Color(0xFF472817))
    GuideVisualKind.BATTLESHIP_NAVAL_RADAR -> listOf(Color(0xFF061E33), Color(0xFF0E456B))
    GuideVisualKind.FOOTBALL_CAP_PITCH -> listOf(Color(0xFF063722), Color(0xFF15803D))
    GuideVisualKind.BLUFF_DECK_REVEAL -> listOf(Color(0xFF093626), Color(0xFF145C42))
    GuideVisualKind.TRIVIA_QUIZ_STAGE -> listOf(Color(0xFF1E1B4B), Color(0xFF4C1D95))
    GuideVisualKind.GOL_YA_POOCH_HANDS -> listOf(Color(0xFF4C0D1A), Color(0xFF7F1D2C))
    GuideVisualKind.DABERNA_LOTTO_BOARD -> listOf(Color(0xFF3E2212), Color(0xFF6B3E26))
    GuideVisualKind.KAHROBA_GEM_MARKET -> listOf(Color(0xFF0E1B33), Color(0xFF243B55))
}

private fun DrawScope.drawMiniPlayingCard(
    topLeft: Offset,
    cardSize: Size,
    rotationDeg: Float,
    fillColor: Color = Color(0xFFFFFCF3),
    borderColor: Color = Color(0xFFD6BA80),
    accentPipColor: Color = Color(0xFF9E1C2B)
) {
    val pivot = Offset(topLeft.x + cardSize.width / 2f, topLeft.y + cardSize.height / 2f)
    rotate(degrees = rotationDeg, pivot = pivot) {
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.24f),
            topLeft = Offset(topLeft.x + 2.dp.toPx(), topLeft.y + 3.dp.toPx()),
            size = cardSize,
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        )
        drawRoundRect(
            color = fillColor,
            topLeft = topLeft,
            size = cardSize,
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        )
        drawRoundRect(
            color = borderColor,
            topLeft = topLeft,
            size = cardSize,
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            style = Stroke(width = 1.4.dp.toPx())
        )
        drawCircle(
            color = accentPipColor,
            radius = cardSize.width * 0.14f,
            center = Offset(pivot.x, pivot.y)
        )
    }
}

private fun DrawScope.drawTrickCardsVisual() {
    val cw = 42.dp.toPx()
    val ch = 58.dp.toPx()
    val cx = size.width / 2f
    val cy = size.height / 2f
    drawMiniPlayingCard(Offset(cx - cw * 1.1f, cy - ch * 0.36f), Size(cw, ch), -16f, accentPipColor = Color(0xFF1E293B))
    drawMiniPlayingCard(Offset(cx + cw * 0.1f, cy - ch * 0.36f), Size(cw, ch), 16f, accentPipColor = Color(0xFF1E293B))
    drawMiniPlayingCard(
        Offset(cx - cw * 0.5f, cy - ch * 0.56f),
        Size(cw, ch),
        0f,
        borderColor = Color(0xFFE0B44A),
        accentPipColor = Color(0xFFB71C1C)
    )
    // نشان تاج/حکم طلایی بالای کارت وسط
    drawCircle(
        color = Color(0xFFE0B44A),
        radius = 7.dp.toPx(),
        center = Offset(cx, cy - ch * 0.52f)
    )
}

private fun DrawScope.drawCardPairElevenVisual() {
    // پس‌زمینه تزئینی ظریف دور نشان‌های ۴ + ۷ = ۱۱
    drawRoundRect(
        color = Color(0xFFD9A441).copy(alpha = 0.25f),
        topLeft = Offset(size.width * 0.12f, 12.dp.toPx()),
        size = Size(size.width * 0.76f, size.height - 24.dp.toPx()),
        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
        style = Stroke(width = 1.2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
    )
}

private fun DrawScope.drawActionCardStackVisual(gameId: String) {
    val cw = 46.dp.toPx()
    val ch = 64.dp.toPx()
    val cx = size.width / 2f
    val cy = size.height / 2f
    val leftFill = if (gameId == "uno") Color(0xFFDC2626) else Color(0xFF1D4ED8)
    val rightFill = if (gameId == "uno") Color(0xFF2563EB) else Color(0xFF111827)
    drawMiniPlayingCard(Offset(cx - cw * 1.05f, cy - ch * 0.45f), Size(cw, ch), -10f, fillColor = leftFill, borderColor = Color.White, accentPipColor = leftFill)
    drawMiniPlayingCard(Offset(cx + cw * 0.05f, cy - ch * 0.45f), Size(cw, ch), 10f, fillColor = rightFill, borderColor = Color(0xFFFCD34D), accentPipColor = rightFill)
}

private fun DrawScope.drawSuitPowerCardsVisual() {
    val colors = listOf(Color(0xFF1E293B), Color(0xFFDC2626), Color(0xFFF59E0B), Color(0xFF10B981))
    val spacing = 46.dp.toPx()
    val startX = size.width / 2f - spacing * 1.5f
    val cy = size.height / 2f
    colors.forEachIndexed { idx, color ->
        val x = startX + idx * spacing
        val r = if (idx == 2) 19.dp.toPx() else 15.dp.toPx()
        drawCircle(color = Color(0xFFFFFCF3), radius = r, center = Offset(x, cy))
        drawCircle(color = if (idx == 2) Color(0xFFE0B44A) else Color(0xFFD6BA80), radius = r, center = Offset(x, cy), style = Stroke(2.dp.toPx()))
        drawCircle(color = color, radius = r * 0.45f, center = Offset(x, cy))
    }
}

private fun DrawScope.drawBoardPawnPathVisual() {
    val cy = size.height * 0.56f
    val startX = size.width * 0.16f
    val endX = size.width * 0.84f
    val count = 6
    val step = (endX - startX) / (count - 1)
    drawLine(
        color = Color(0xFFD6BA80).copy(alpha = 0.65f),
        start = Offset(startX, cy),
        end = Offset(endX, cy),
        strokeWidth = 3.dp.toPx(),
        cap = StrokeCap.Round
    )
    for (i in 0 until count) {
        val x = startX + i * step
        val tileColor = when (i) {
            0 -> Color(0xFFEF4444)
            count - 1 -> Color(0xFF22C55E)
            else -> Color(0xFFFDF6E3)
        }
        drawCircle(color = tileColor, radius = 9.dp.toPx(), center = Offset(x, cy))
        drawCircle(color = Color(0xFF5A3821), radius = 9.dp.toPx(), center = Offset(x, cy), style = Stroke(1.5.dp.toPx()))
    }
    // مهره روی خانه ۳
    val pawnCenter = Offset(startX + 2 * step, cy - 12.dp.toPx())
    drawCircle(color = Color(0xFFFACC15), radius = 9.dp.toPx(), center = pawnCenter)
    drawCircle(color = Color(0xFF713F12), radius = 9.dp.toPx(), center = pawnCenter, style = Stroke(1.5.dp.toPx()))
    // تاس ۶ در گوشه بالا
    val dieSize = 26.dp.toPx()
    val dieTL = Offset(size.width * 0.72f, 10.dp.toPx())
    drawRoundRect(Color.White, dieTL, Size(dieSize, dieSize), CornerRadius(6.dp.toPx(), 6.dp.toPx()))
    val pipOffsets = listOf(0.28f to 0.25f, 0.72f to 0.25f, 0.28f to 0.5f, 0.72f to 0.5f, 0.28f to 0.75f, 0.72f to 0.75f)
    pipOffsets.forEach { (fx, fy) ->
        drawCircle(Color(0xFF1F2937), 2.1.dp.toPx(), Offset(dieTL.x + dieSize * fx, dieTL.y + dieSize * fy))
    }
}

private fun DrawScope.drawDotsBoxCloseVisual() {
    val grid = 52.dp.toPx()
    val left = size.width / 2f - grid / 2f
    val top = size.height / 2f - grid / 2f
    // مربع بسته نیمه‌شفاف
    drawRect(
        color = Color(0xFF22C55E).copy(alpha = 0.28f),
        topLeft = Offset(left, top),
        size = Size(grid, grid)
    )
    // ۳ ضلع پر
    drawLine(Color(0xFF38BDF8), Offset(left, top), Offset(left + grid, top), 3.5.dp.toPx(), StrokeCap.Round)
    drawLine(Color(0xFF38BDF8), Offset(left, top), Offset(left, top + grid), 3.5.dp.toPx(), StrokeCap.Round)
    drawLine(Color(0xFF38BDF8), Offset(left, top + grid), Offset(left + grid, top + grid), 3.5.dp.toPx(), StrokeCap.Round)
    // ضلع چهارم خط‌چین طلایی
    drawLine(
        color = Color(0xFFFACC15),
        start = Offset(left + grid, top),
        end = Offset(left + grid, top + grid),
        strokeWidth = 3.8.dp.toPx(),
        cap = StrokeCap.Round,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f))
    )
    // نقاط چهارگوشه
    listOf(Offset(left, top), Offset(left + grid, top), Offset(left, top + grid), Offset(left + grid, top + grid)).forEach { pt ->
        drawCircle(Color.White, 5.dp.toPx(), pt)
    }
}

private fun DrawScope.drawNightRoleShieldVisual() {
    val cx = size.width / 2f
    val cy = size.height / 2f
    // هلال ماه
    drawCircle(Color(0xFFFCD34D), 16.dp.toPx(), Offset(cx - 38.dp.toPx(), cy - 4.dp.toPx()))
    drawCircle(Color(0xFF1A182D), 14.dp.toPx(), Offset(cx - 31.dp.toPx(), cy - 8.dp.toPx()))
    // سپر محرمانه مرکزی
    val shield = Path().apply {
        moveTo(cx, cy - 26.dp.toPx())
        lineTo(cx + 22.dp.toPx(), cy - 16.dp.toPx())
        lineTo(cx + 18.dp.toPx(), cy + 10.dp.toPx())
        lineTo(cx, cy + 26.dp.toPx())
        lineTo(cx - 18.dp.toPx(), cy + 10.dp.toPx())
        lineTo(cx - 22.dp.toPx(), cy - 16.dp.toPx())
        close()
    }
    drawPath(shield, color = Color(0xFF7C3AED).copy(alpha = 0.72f))
    drawPath(shield, color = Color(0xFFE9D5FF), style = Stroke(2.dp.toPx()))
    drawCircle(Color(0xFFFDE68A), 5.dp.toPx(), Offset(cx, cy))
    // ستاره‌های ریز
    drawCircle(Color.White.copy(alpha = 0.8f), 2.dp.toPx(), Offset(cx + 46.dp.toPx(), cy - 16.dp.toPx()))
    drawCircle(Color.White.copy(alpha = 0.6f), 1.6.dp.toPx(), Offset(cx + 58.dp.toPx(), cy + 8.dp.toPx()))
}

private fun DrawScope.drawSpyLocationCardVisual() {
    val cw = 64.dp.toPx()
    val ch = 46.dp.toPx()
    val tl = Offset(size.width / 2f - cw / 2f - 10.dp.toPx(), size.height / 2f - ch / 2f)
    drawRoundRect(Color(0xFFFEF3C7), tl, Size(cw, ch), CornerRadius(8.dp.toPx(), 8.dp.toPx()))
    drawRoundRect(Color(0xFFD97706), tl, Size(cw, ch), CornerRadius(8.dp.toPx(), 8.dp.toPx()), style = Stroke(2.dp.toPx()))
    drawLine(Color(0xFF92400E).copy(alpha = 0.45f), Offset(tl.x + 10.dp.toPx(), tl.y + 16.dp.toPx()), Offset(tl.x + cw - 10.dp.toPx(), tl.y + 16.dp.toPx()), 2.dp.toPx())
    drawLine(Color(0xFF92400E).copy(alpha = 0.35f), Offset(tl.x + 10.dp.toPx(), tl.y + 28.dp.toPx()), Offset(tl.x + cw - 20.dp.toPx(), tl.y + 28.dp.toPx()), 2.dp.toPx())
    // ذره‌بین
    val lensCenter = Offset(size.width / 2f + 22.dp.toPx(), size.height / 2f - 2.dp.toPx())
    drawCircle(Color(0xFF38BDF8).copy(alpha = 0.35f), 14.dp.toPx(), lensCenter)
    drawCircle(Color.White, 14.dp.toPx(), lensCenter, style = Stroke(2.5.dp.toPx()))
    drawLine(Color.White, Offset(lensCenter.x + 10.dp.toPx(), lensCenter.y + 10.dp.toPx()), Offset(lensCenter.x + 22.dp.toPx(), lensCenter.y + 22.dp.toPx()), 3.5.dp.toPx(), StrokeCap.Round)
}

private fun DrawScope.drawNotebookGridVisual() {
    val stepY = 16.dp.toPx()
    var y = 16.dp.toPx()
    while (y < size.height - 8.dp.toPx()) {
        drawLine(Color(0xFF60A5FA).copy(alpha = 0.45f), Offset(16.dp.toPx(), y), Offset(size.width - 16.dp.toPx(), y), 1.2.dp.toPx())
        y += stepY
    }
    drawLine(Color(0xFFEF4444).copy(alpha = 0.65f), Offset(size.width - 36.dp.toPx(), 6.dp.toPx()), Offset(size.width - 36.dp.toPx(), size.height - 6.dp.toPx()), 1.5.dp.toPx())
    // مهر حرف راند
    val sealCenter = Offset(44.dp.toPx(), size.height / 2f)
    drawCircle(Color(0xFF9E1C2B), 18.dp.toPx(), sealCenter)
    drawCircle(Color(0xFFF6E7C1), 14.dp.toPx(), sealCenter, style = Stroke(1.5.dp.toPx()))
    // تیک سبز پاسخ درست
    drawPath(
        Path().apply {
            moveTo(size.width * 0.48f, size.height * 0.52f)
            lineTo(size.width * 0.53f, size.height * 0.62f)
            lineTo(size.width * 0.62f, size.height * 0.36f)
        },
        color = Color(0xFF15803D),
        style = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawCodenamesKeycardVisual() {
    val cell = 18.dp.toPx()
    val gap = 4.dp.toPx()
    val total = cell * 3 + gap * 2
    val ox = size.width / 2f - total / 2f
    val oy = size.height / 2f - total / 2f
    val tileColors = listOf(
        Color(0xFFDC2626), Color(0xFF2563EB), Color(0xFFD6C7A9),
        Color(0xFF2563EB), Color(0xFF111827), Color(0xFFDC2626),
        Color(0xFFD6C7A9), Color(0xFFDC2626), Color(0xFF2563EB)
    )
    for (r in 0 until 3) {
        for (c in 0 until 3) {
            drawRoundRect(
                color = tileColors[r * 3 + c],
                topLeft = Offset(ox + c * (cell + gap), oy + r * (cell + gap)),
                size = Size(cell, cell),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            if (r == 1 && c == 1) {
                drawRoundRect(
                    color = Color(0xFFFCA5A5),
                    topLeft = Offset(ox + c * (cell + gap), oy + r * (cell + gap)),
                    size = Size(cell, cell),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    style = Stroke(1.4.dp.toPx())
                )
            }
        }
    }
}

private fun DrawScope.drawMemoryNumberRingVisual() {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val radius = 32.dp.toPx()
    drawCircle(Color(0xFF60A5FA).copy(alpha = 0.25f), radius, Offset(cx, cy), style = Stroke(2.dp.toPx()))
    for (i in 0 until 12) {
        val angle = (i * 30.0 - 90.0) * PI / 180.0
        val px = cx + (radius * cos(angle)).toFloat()
        val py = cy + (radius * sin(angle)).toFloat()
        val dotColor = when (i) {
            2 -> Color(0xFFFCA5A5)
            8 -> Color(0xFF93C5FD)
            else -> Color.White.copy(alpha = 0.65f)
        }
        drawCircle(dotColor, if (i == 2 || i == 8) 4.dp.toPx() else 2.2.dp.toPx(), Offset(px, py))
    }
}

private fun DrawScope.drawYogiPoseCardsVisual(accent: Color) {
    val cw = 42.dp.toPx()
    val ch = 58.dp.toPx()
    val cx = size.width / 2f
    val cy = size.height / 2f
    drawMiniPlayingCard(
        Offset(cx - cw * 0.9f, cy - ch * 0.45f),
        Size(cw, ch),
        -12f,
        fillColor = Color(0xFF16A34A),
        borderColor = Color.White,
        accentPipColor = Color(0xFFDCFCE7)
    )
    drawMiniPlayingCard(
        Offset(cx - cw * 0.08f, cy - ch * 0.45f),
        Size(cw, ch),
        12f,
        fillColor = Color(0xFFEA580C),
        borderColor = Color(0xFFFEF08A),
        accentPipColor = accent
    )
}

private fun DrawScope.drawTheaterSpotlightMasksVisual() {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val gold = Color(0xFFF3C86A)
    // Spotlight beam cone
    val beamPath = Path().apply {
        moveTo(cx - 20.dp.toPx(), 0f)
        lineTo(cx + 20.dp.toPx(), 0f)
        lineTo(cx + 68.dp.toPx(), size.height)
        lineTo(cx - 68.dp.toPx(), size.height)
        close()
    }
    drawPath(beamPath, color = gold.copy(alpha = 0.14f))

    // Left dark mime mask oval
    drawOval(
        color = Color(0xFF1E1929),
        topLeft = Offset(cx - 46.dp.toPx(), cy - 22.dp.toPx()),
        size = Size(38.dp.toPx(), 46.dp.toPx())
    )
    drawOval(
        color = gold,
        topLeft = Offset(cx - 46.dp.toPx(), cy - 22.dp.toPx()),
        size = Size(38.dp.toPx(), 46.dp.toPx()),
        style = Stroke(width = 1.8.dp.toPx())
    )

    // Right ivory comedy mask oval
    drawOval(
        color = Color(0xFFFFF5DF),
        topLeft = Offset(cx + 8.dp.toPx(), cy - 26.dp.toPx()),
        size = Size(38.dp.toPx(), 46.dp.toPx())
    )
    drawOval(
        color = Color(0xFF7B1630),
        topLeft = Offset(cx + 8.dp.toPx(), cy - 26.dp.toPx()),
        size = Size(38.dp.toPx(), 46.dp.toPx()),
        style = Stroke(width = 1.8.dp.toPx())
    )
    // Smile arc on right mask
    drawArc(
        color = Color(0xFF7B1630),
        startAngle = 15f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(cx + 16.dp.toPx(), cy - 4.dp.toPx()),
        size = Size(22.dp.toPx(), 12.dp.toPx()),
        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
    )

    // Small golden timer dots across the spotlight floor
    for (i in -2..2) {
        drawCircle(
            color = if (i <= 0) gold else gold.copy(alpha = 0.35f),
            radius = 2.5.dp.toPx(),
            center = Offset(cx + (i * 11).dp.toPx(), size.height - 10.dp.toPx())
        )
    }
}

private fun DrawScope.drawSnakesAndLaddersVisual() {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val boardW = 136.dp.toPx()
    val boardH = 62.dp.toPx()
    val left = cx - boardW / 2f
    val top = cy - boardH / 2f
    val cols = 6
    val rows = 3
    val cw = boardW / cols
    val ch = boardH / rows
    for (r in 0 until rows) {
        for (c in 0 until cols) {
            val fill = if ((r + c) % 2 == 0) Color(0xFFF3E6C8) else Color(0xFF2F6F55)
            drawRect(
                color = fill,
                topLeft = Offset(left + c * cw, top + r * ch),
                size = Size(cw, ch)
            )
        }
    }
    drawRoundRect(
        color = Color(0xFFD9A441),
        topLeft = Offset(left, top),
        size = Size(boardW, boardH),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
        style = Stroke(width = 2.dp.toPx())
    )
    // Diagonal wooden ladder on left
    val lx1 = left + cw * 1.1f
    val ly1 = top + boardH - 6.dp.toPx()
    val lx2 = left + cw * 2.5f
    val ly2 = top + 6.dp.toPx()
    val railColor = Color(0xFFE5B24C)
    drawLine(Color(0xFF5A371E), Offset(lx1, ly1), Offset(lx2, ly2), 4.dp.toPx(), StrokeCap.Round)
    drawLine(Color(0xFF5A371E), Offset(lx1 + 10.dp.toPx(), ly1), Offset(lx2 + 10.dp.toPx(), ly2), 4.dp.toPx(), StrokeCap.Round)
    drawLine(railColor, Offset(lx1, ly1), Offset(lx2, ly2), 2.2.dp.toPx(), StrokeCap.Round)
    drawLine(railColor, Offset(lx1 + 10.dp.toPx(), ly1), Offset(lx2 + 10.dp.toPx(), ly2), 2.2.dp.toPx(), StrokeCap.Round)
    for (i in 1..3) {
        val t = i / 4f
        val rx = lx1 + (lx2 - lx1) * t
        val ry = ly1 + (ly2 - ly1) * t
        drawLine(Color(0xFFF7D88A), Offset(rx, ry), Offset(rx + 10.dp.toPx(), ry), 1.8.dp.toPx(), StrokeCap.Round)
    }
    // Curved coral/emerald snake on right
    val snakePath = Path().apply {
        moveTo(left + cw * 4.2f, top + 10.dp.toPx())
        cubicTo(
            left + cw * 5.6f, top + 18.dp.toPx(),
            left + cw * 3.6f, top + 38.dp.toPx(),
            left + cw * 5.2f, top + boardH - 8.dp.toPx()
        )
    }
    drawPath(snakePath, color = Color(0xFF1F8A5E), style = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round))
    drawPath(
        snakePath,
        color = Color(0xFFE26658),
        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
    )
    drawCircle(Color(0xFF1B7650), radius = 5.dp.toPx(), center = Offset(left + cw * 4.2f, top + 10.dp.toPx()))
    drawCircle(Color(0xFFFDE047), radius = 1.4.dp.toPx(), center = Offset(left + cw * 4.1f, top + 9.dp.toPx()))
    // Shield special badge on middle tile
    drawCircle(Color(0xFF38BDF8), radius = 7.dp.toPx(), center = Offset(cx, cy))
    drawCircle(Color.White, radius = 3.5.dp.toPx(), center = Offset(cx, cy))
}

private fun DrawScope.drawIlluminatedPoetryVisual() {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val bookW = 112.dp.toPx()
    val bookH = 62.dp.toPx()
    val left = cx - bookW / 2f
    val top = cy - bookH / 2f
    // Outer turquoise-gold cover
    drawRoundRect(
        color = Color(0xFF14525C),
        topLeft = Offset(left - 4.dp.toPx(), top - 3.dp.toPx()),
        size = Size(bookW + 8.dp.toPx(), bookH + 6.dp.toPx()),
        cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
    )
    drawRoundRect(
        color = Color(0xFFE0B354),
        topLeft = Offset(left - 4.dp.toPx(), top - 3.dp.toPx()),
        size = Size(bookW + 8.dp.toPx(), bookH + 6.dp.toPx()),
        cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
        style = Stroke(width = 1.6.dp.toPx())
    )
    // Parchment spread
    drawRoundRect(
        color = Color(0xFFFAF0D8),
        topLeft = Offset(left, top),
        size = Size(bookW, bookH),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
    )
    // Center spine crease
    drawLine(
        color = Color(0xFFBFA167),
        start = Offset(cx, top),
        end = Offset(cx, top + bookH),
        strokeWidth = 1.6.dp.toPx()
    )
    // Decorative lines on left page
    for (i in 0..2) {
        val y = top + 16.dp.toPx() + i * 14.dp.toPx()
        drawLine(
            color = Color(0xFF4A3724),
            start = Offset(left + 10.dp.toPx(), y),
            end = Offset(cx - 8.dp.toPx(), y),
            strokeWidth = 2.2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
    // Right page lines with golden blank pill
    drawLine(
        color = Color(0xFF4A3724),
        start = Offset(cx + 8.dp.toPx(), top + 16.dp.toPx()),
        end = Offset(left + bookW - 10.dp.toPx(), top + 16.dp.toPx()),
        strokeWidth = 2.2.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawRoundRect(
        color = Color(0x55E5A93C),
        topLeft = Offset(cx + 8.dp.toPx(), top + 25.dp.toPx()),
        size = Size(28.dp.toPx(), 9.dp.toPx()),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
    )
    drawRoundRect(
        color = Color(0xFFD9A441),
        topLeft = Offset(cx + 8.dp.toPx(), top + 25.dp.toPx()),
        size = Size(28.dp.toPx(), 9.dp.toPx()),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
        style = Stroke(width = 1.dp.toPx())
    )
    drawLine(
        color = Color(0xFF4A3724),
        start = Offset(cx + 8.dp.toPx(), top + 44.dp.toPx()),
        end = Offset(left + bookW - 10.dp.toPx(), top + 44.dp.toPx()),
        strokeWidth = 2.2.dp.toPx(),
        cap = StrokeCap.Round
    )
    // Gold reed pen accent
    drawLine(
        color = Color(0xFFE5B24C),
        start = Offset(left + bookW - 4.dp.toPx(), top - 6.dp.toPx()),
        end = Offset(left + bookW - 18.dp.toPx(), top + bookH - 8.dp.toPx()),
        strokeWidth = 3.2.dp.toPx(),
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawPersianBazaarBoardVisual() {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val boardW = 104.dp.toPx()
    val boardH = 62.dp.toPx()
    val left = cx - boardW / 2f
    val top = cy - boardH / 2f
    drawRoundRect(
        color = Color(0xFF114B39),
        topLeft = Offset(left, top),
        size = Size(boardW, boardH),
        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
    )
    drawRoundRect(
        color = Color(0xFFE2B153),
        topLeft = Offset(left, top),
        size = Size(boardW, boardH),
        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
        style = Stroke(width = 1.6.dp.toPx())
    )
    drawRoundRect(
        color = Color(0xFFF3E7C8),
        topLeft = Offset(left + 12.dp.toPx(), top + 10.dp.toPx()),
        size = Size(boardW - 24.dp.toPx(), boardH - 20.dp.toPx()),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
    )
    val bandColors = listOf(Color(0xFF7A4424), Color(0xFF2E9BD6), Color(0xFFE07A20), Color(0xFFD43737), Color(0xFF1E3A8A))
    bandColors.forEachIndexed { idx, c ->
        drawRect(
            color = c,
            topLeft = Offset(left + 12.dp.toPx() + idx * 16.dp.toPx(), top + 2.dp.toPx()),
            size = Size(14.dp.toPx(), 7.dp.toPx())
        )
    }
    drawCircle(
        color = Color(0xFFE5B24C),
        radius = 9.dp.toPx(),
        center = Offset(cx, cy)
    )
    drawCircle(
        color = Color(0xFF14746F),
        radius = 5.dp.toPx(),
        center = Offset(cx, cy)
    )
}

private fun DrawScope.drawChessBoardRoyalVisual() {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val boardSize = 68.dp.toPx()
    val left = cx - boardSize / 2f
    val top = cy - boardSize / 2f
    drawRoundRect(
        color = Color(0xFF3E1F11),
        topLeft = Offset(left - 5.dp.toPx(), top - 5.dp.toPx()),
        size = Size(boardSize + 10.dp.toPx(), boardSize + 10.dp.toPx()),
        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
    )
    drawRoundRect(
        color = Color(0xFFE5B85B),
        topLeft = Offset(left - 5.dp.toPx(), top - 5.dp.toPx()),
        size = Size(boardSize + 10.dp.toPx(), boardSize + 10.dp.toPx()),
        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
        style = Stroke(width = 1.6.dp.toPx())
    )
    val cell = boardSize / 4f
    for (r in 0..3) {
        for (c in 0..3) {
            drawRect(
                color = if ((r + c) % 2 == 0) Color(0xFFEEDAB7) else Color(0xFF9C6640),
                topLeft = Offset(left + c * cell, top + r * cell),
                size = Size(cell, cell)
            )
        }
    }
    // Highlighted legal target dot + miniature crown orb
    drawCircle(
        color = Color(0xFFF5D06B),
        radius = 4.dp.toPx(),
        center = Offset(left + 2.5f * cell, top + 1.5f * cell)
    )
    drawCircle(
        color = Color(0xFFFFFCF3),
        radius = 6.dp.toPx(),
        center = Offset(left + 1.5f * cell, top + 2.5f * cell)
    )
    drawCircle(
        color = Color(0xFF5E4020),
        radius = 6.dp.toPx(),
        center = Offset(left + 1.5f * cell, top + 2.5f * cell),
        style = Stroke(width = 1.2.dp.toPx())
    )
}

private fun DrawScope.drawBattleshipNavalRadarVisual() {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val outerR = 32.dp.toPx()
    drawCircle(
        color = Color(0x5522D3EE),
        radius = outerR,
        center = Offset(cx, cy),
        style = Stroke(width = 1.4.dp.toPx())
    )
    drawCircle(
        color = Color(0x4422D3EE),
        radius = outerR * 0.62f,
        center = Offset(cx, cy),
        style = Stroke(width = 1.1.dp.toPx())
    )
    drawLine(
        color = Color(0x3367E8F9),
        start = Offset(cx - outerR, cy),
        end = Offset(cx + outerR, cy),
        strokeWidth = 1.dp.toPx()
    )
    drawLine(
        color = Color(0x3367E8F9),
        start = Offset(cx, cy - outerR),
        end = Offset(cx, cy + outerR),
        strokeWidth = 1.dp.toPx()
    )
    // Stylized top-down vessel silhouette
    drawRoundRect(
        color = Color(0xFFCBD5E1),
        topLeft = Offset(cx - 18.dp.toPx(), cy - 5.dp.toPx()),
        size = Size(36.dp.toPx(), 10.dp.toPx()),
        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
    )
    // Hit burst blip
    drawCircle(
        color = Color(0xFFF97316),
        radius = 4.5.dp.toPx(),
        center = Offset(cx + 14.dp.toPx(), cy - 12.dp.toPx())
    )
    drawCircle(
        color = Color(0xFFFDE047),
        radius = 2.dp.toPx(),
        center = Offset(cx + 14.dp.toPx(), cy - 12.dp.toPx())
    )
}

private fun DrawScope.drawFootballCapPitchVisual() {
    val cx = size.width / 2f
    val cy = size.height / 2f
    drawLine(
        color = Color(0xAAFFFFFF),
        start = Offset(cx, 6.dp.toPx()),
        end = Offset(cx, size.height - 6.dp.toPx()),
        strokeWidth = 1.5.dp.toPx()
    )
    drawCircle(
        color = Color(0xAAFFFFFF),
        radius = 20.dp.toPx(),
        center = Offset(cx, cy),
        style = Stroke(width = 1.4.dp.toPx())
    )
    drawCircle(color = Color(0xFF2563EB), radius = 10.dp.toPx(), center = Offset(cx - 26.dp.toPx(), cy + 6.dp.toPx()))
    drawCircle(color = Color.White, radius = 6.5.dp.toPx(), center = Offset(cx - 26.dp.toPx(), cy + 6.dp.toPx()), style = Stroke(width = 1.2.dp.toPx()))
    drawCircle(color = Color(0xFFDC2626), radius = 10.dp.toPx(), center = Offset(cx + 26.dp.toPx(), cy - 6.dp.toPx()))
    drawCircle(color = Color.White, radius = 6.5.dp.toPx(), center = Offset(cx + 26.dp.toPx(), cy - 6.dp.toPx()), style = Stroke(width = 1.2.dp.toPx()))
    drawCircle(color = Color.White, radius = 6.dp.toPx(), center = Offset(cx, cy))
    drawCircle(color = Color(0xFF1E293B), radius = 2.5.dp.toPx(), center = Offset(cx, cy))
}

private fun DrawScope.drawBluffDeckRevealVisual() {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val cardW = 28.dp.toPx()
    val cardH = 40.dp.toPx()
    // Face-down card on left
    drawRoundRect(
        color = Color(0xFF8C1D2C),
        topLeft = Offset(cx - cardW - 6.dp.toPx(), cy - cardH / 2f + 2.dp.toPx()),
        size = Size(cardW, cardH),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
    )
    drawRoundRect(
        color = Color(0xFFFFD56B),
        topLeft = Offset(cx - cardW - 6.dp.toPx(), cy - cardH / 2f + 2.dp.toPx()),
        size = Size(cardW, cardH),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
        style = Stroke(width = 1.4.dp.toPx())
    )
    // Face-up card on right
    drawRoundRect(
        color = Color.White,
        topLeft = Offset(cx + 6.dp.toPx(), cy - cardH / 2f - 2.dp.toPx()),
        size = Size(cardW, cardH),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
    )
    drawRoundRect(
        color = Color(0xFFEF4444),
        topLeft = Offset(cx + 6.dp.toPx(), cy - cardH / 2f - 2.dp.toPx()),
        size = Size(cardW, cardH),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
        style = Stroke(width = 1.6.dp.toPx())
    )
    // Crimson alert badge in center
    drawCircle(color = Color(0xFFDC2626), radius = 10.dp.toPx(), center = Offset(cx, cy))
    drawCircle(color = Color(0xFFFFD56B), radius = 10.dp.toPx(), center = Offset(cx, cy), style = Stroke(width = 1.4.dp.toPx()))
    drawCircle(color = Color.White, radius = 2.dp.toPx(), center = Offset(cx, cy + 4.dp.toPx()))
    drawLine(
        color = Color.White,
        start = Offset(cx, cy - 5.dp.toPx()),
        end = Offset(cx, cy + 1.dp.toPx()),
        strokeWidth = 2.2.dp.toPx()
    )
}

private fun DrawScope.drawTriviaQuizStageVisual() {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val w = 36.dp.toPx()
    val h = 14.dp.toPx()
    val gap = 6.dp.toPx()
    // 4 colorful arcade quiz answer pills
    drawRoundRect(Color(0xFFE11D48), Offset(cx - w - gap / 2f, cy - h - gap / 2f), Size(w, h), CornerRadius(5.dp.toPx(), 5.dp.toPx()))
    drawRoundRect(Color(0xFF2563EB), Offset(cx + gap / 2f, cy - h - gap / 2f), Size(w, h), CornerRadius(5.dp.toPx(), 5.dp.toPx()))
    drawRoundRect(Color(0xFFD97706), Offset(cx - w - gap / 2f, cy + gap / 2f), Size(w, h), CornerRadius(5.dp.toPx(), 5.dp.toPx()))
    drawRoundRect(Color(0xFF10B981), Offset(cx + gap / 2f, cy + gap / 2f), Size(w, h), CornerRadius(5.dp.toPx(), 5.dp.toPx()))
    // Golden center star/medallion
    drawCircle(Color(0xFF0F172A), radius = 11.dp.toPx(), center = Offset(cx, cy))
    drawCircle(Color(0xFFFBBF24), radius = 11.dp.toPx(), center = Offset(cx, cy), style = Stroke(width = 1.6.dp.toPx()))
    drawCircle(Color(0xFFFDE68A), radius = 3.dp.toPx(), center = Offset(cx, cy))
}

private fun DrawScope.drawGolYaPoochHandsVisual() {
    val cx = size.width / 2f
    val cy = size.height / 2f
    // Two warm fists facing the player, right hand glowing with golden Gol
    val r = 18.dp.toPx()
    drawCircle(Color(0xFFE3A676), radius = r, center = Offset(cx - 28.dp.toPx(), cy))
    drawCircle(Color(0xFF6E3F22), radius = r, center = Offset(cx - 28.dp.toPx(), cy), style = Stroke(width = 1.6.dp.toPx()))
    drawCircle(Color(0xFFF5C7A3), radius = r, center = Offset(cx + 28.dp.toPx(), cy))
    drawCircle(Color(0xFFFBBF24), radius = r, center = Offset(cx + 28.dp.toPx(), cy), style = Stroke(width = 2.dp.toPx()))
    // Luminous Gol orb inside right hand
    drawCircle(Color(0x66FDE047), radius = 12.dp.toPx(), center = Offset(cx + 28.dp.toPx(), cy))
    drawCircle(Color(0xFFFBBF24), radius = 7.dp.toPx(), center = Offset(cx + 28.dp.toPx(), cy))
    drawCircle(Color(0xFFFFFBEB), radius = 2.5.dp.toPx(), center = Offset(cx + 26.dp.toPx(), cy - 2.dp.toPx()))
}

private fun DrawScope.drawDabernaLottoBoardVisual() {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val cardW = 108.dp.toPx()
    val cardH = 44.dp.toPx()
    val left = cx - cardW / 2f + 12.dp.toPx()
    val top = cy - cardH / 2f
    drawRoundRect(
        color = Color(0xFFFDF8EE),
        topLeft = Offset(left, top),
        size = Size(cardW, cardH),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
    )
    drawRoundRect(
        color = Color(0xFF9F1239),
        topLeft = Offset(left, top),
        size = Size(cardW, cardH),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
        style = Stroke(width = 1.6.dp.toPx())
    )
    // Mini 3x5 cells with ruby chips
    val cellW = cardW / 5f
    val cellH = cardH / 3f
    for (r in 0..2) {
        for (c in 0..4) {
            val cellCenter = Offset(left + cellW * c + cellW / 2f, top + cellH * r + cellH / 2f)
            if ((r + c) % 2 == 0) {
                drawCircle(Color(0xFFBE123C), radius = 4.6.dp.toPx(), center = cellCenter)
            } else {
                drawCircle(Color(0x280F766E), radius = 3.2.dp.toPx(), center = cellCenter)
            }
        }
    }
    // Wooden barrel tile on the left
    val tileCenter = Offset(left - 22.dp.toPx(), cy)
    drawCircle(Color(0xFF7C4A22), radius = 15.dp.toPx(), center = Offset(tileCenter.x, tileCenter.y + 2.dp.toPx()))
    drawCircle(Color(0xFFF4DCAA), radius = 14.dp.toPx(), center = tileCenter)
    drawCircle(Color(0xFF7F1D2C), radius = 10.5.dp.toPx(), center = tileCenter, style = Stroke(width = 1.4.dp.toPx()))
    drawCircle(Color(0xFF3D1E0B), radius = 3.dp.toPx(), center = tileCenter)
}

private fun DrawScope.drawKahrobaGemMarketVisual() {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val cardW = 40.dp.toPx()
    val cardH = 52.dp.toPx()
    // Two miniature gem development cards
    listOf(
        Triple(cx - 42.dp.toPx(), Color(0xFF047857), Color(0xFF10B981)),
        Triple(cx + 2.dp.toPx(), Color(0xFF1D4ED8), Color(0xFF3B82F6))
    ).forEach { (left, dark, light) ->
        drawRoundRect(
            color = Color(0xFFFDF8EE),
            topLeft = Offset(left, cy - cardH / 2f),
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        )
        drawRoundRect(
            color = dark,
            topLeft = Offset(left + 3.dp.toPx(), cy - cardH / 2f + 12.dp.toPx()),
            size = Size(cardW - 6.dp.toPx(), cardH - 15.dp.toPx()),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        drawCircle(
            color = light,
            radius = 5.dp.toPx(),
            center = Offset(left + cardW - 9.dp.toPx(), cy - cardH / 2f + 7.dp.toPx())
        )
        drawRoundRect(
            color = Color(0xFFD97706),
            topLeft = Offset(left, cy - cardH / 2f),
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            style = Stroke(width = 1.4.dp.toPx())
        )
    }
    // 3D poker-chip tokens stacked on the right
    val chipColors = listOf(Color(0xFFDC2626), Color(0xFFF59E0B), Color(0xFFE2E8F0))
    chipColors.forEachIndexed { idx, col ->
        val x = cx + 62.dp.toPx() + idx * 10.dp.toPx()
        val y = cy + 6.dp.toPx() - idx * 8.dp.toPx()
        drawCircle(Color(0xFF1E293B), radius = 12.dp.toPx(), center = Offset(x, y + 2.dp.toPx()))
        drawCircle(col, radius = 12.dp.toPx(), center = Offset(x, y))
        drawCircle(Color.White.copy(alpha = 0.85f), radius = 9.5.dp.toPx(), center = Offset(x, y), style = Stroke(1.6.dp.toPx()))
    }
}



