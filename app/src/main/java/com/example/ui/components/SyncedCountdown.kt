package com.example.ui.components

import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.example.core.util.PersianDigits
import kotlin.math.abs
import kotlinx.coroutines.delay

/**
 * شمارش‌گر معکوس همگام‌سازی‌شده با ساعت یکنواخت محلی (`SystemClock.elapsedRealtime`).
 *
 * - حتی اگر ساعت بین دو گوشی متفاوت باشد یا `LiveSessionUiSnapshot` لحظه‌ای به‌روزرسانی نشود،
 *   این تیکر هر ۲۰۰ میلی‌ثانیه به‌نرمی در همه دستگاه‌ها (بازیکن فعال و ناظرها) به عقب می‌شمارد.
 * - اگر [baseRemainingMs] از بیرون بیش از ۸۵۰ میلی‌ثانیه جهش کند (مانند بازنشانی یا تغییر وضعیت آزمون)،
 *   مبنای محلی فوراً با مقدار مرجع جدید هم‌تراز می‌شود.
 */
val LocalSessionMonotonicClockMs = staticCompositionLocalOf<StateFlow<Long>?> { null }

/**
 * Leaf-scoped collector for the decoupled session monotonic clock.
 * Falls back to [fallbackMs] when rendered without a live session clock (e.g. unit tests / static previews).
 */
@Composable
fun rememberLiveMonotonicClockMs(fallbackMs: Long): Long {
    val flow = LocalSessionMonotonicClockMs.current ?: return fallbackMs
    val clockMs by flow.collectAsStateWithLifecycle()
    return maxOf(clockMs, fallbackMs)
}

@Composable
fun rememberSyncedCountdownRemainingMs(
    phaseInstanceKey: Any?,
    baseRemainingMs: Long?,
    isActive: Boolean
): Long? {
    if (!isActive || baseRemainingMs == null) return null

    var anchoredBaseMs by remember(phaseInstanceKey) { mutableLongStateOf(baseRemainingMs) }
    var elapsedTickMs by remember(phaseInstanceKey) { mutableLongStateOf(0L) }

    val currentEstimate = (anchoredBaseMs - elapsedTickMs).coerceAtLeast(0L)

    // هم‌ترازسازی فوری در صورت جهش صریح زمان باقی‌مانده از مرجع یا صفر شدن کامل
    LaunchedEffect(phaseInstanceKey, baseRemainingMs) {
        val diff = abs(baseRemainingMs - currentEstimate)
        if ((baseRemainingMs == 0L && currentEstimate > 0L) || diff >= 850L) {
            anchoredBaseMs = baseRemainingMs
            elapsedTickMs = 0L
        }
    }

    val latestEstimate by rememberUpdatedState(currentEstimate)

    LaunchedEffect(phaseInstanceKey, isActive) {
        var lastRealtimeMs = SystemClock.elapsedRealtime()
        while (isActive && latestEstimate > 0L) {
            delay(200L)
            val nowRealtimeMs = SystemClock.elapsedRealtime()
            val rtDelta = (nowRealtimeMs - lastRealtimeMs).coerceAtLeast(0L)
            lastRealtimeMs = nowRealtimeMs
            val step = if (rtDelta > 0L) rtDelta else 200L
            elapsedTickMs += step
        }
    }

    return (anchoredBaseMs - elapsedTickMs).coerceAtLeast(0L)
}

/**
 * چیپ استاندارد نمایشگر تایمر با گذار نرم به رنگ سرخ هشدار و پالس ملایم در ۳ ثانیه پایانی بدون لرزش چیدمان.
 */
@Composable
fun SyncedCountdownPill(
    remainingMs: Long?,
    urgentThresholdSec: Int = 3,
    normalContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    normalContentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    unitSuffix: String = " ث",
    shape: Shape = CircleShape,
    textStyle: TextStyle = MaterialTheme.typography.labelLarge,
    iconSizeDp: Int = 16,
    testTag: String,
    modifier: Modifier = Modifier
) {
    if (remainingMs == null) return
    val remainingSec = ((remainingMs + 999L) / 1_000L).toInt().coerceAtLeast(0)
    val isUrgent = remainingSec <= urgentThresholdSec

    val containerColor by animateColorAsState(
        targetValue = if (isUrgent) MaterialTheme.colorScheme.errorContainer else normalContainerColor,
        animationSpec = tween(durationMillis = 280),
        label = "syncedTimerContainer"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isUrgent) MaterialTheme.colorScheme.onErrorContainer else normalContentColor,
        animationSpec = tween(durationMillis = 280),
        label = "syncedTimerContent"
    )

    val pulseScale = if (isUrgent && remainingSec > 0) {
        val transition = rememberInfiniteTransition(label = "syncedTimerUrgentPulse")
        val animatedScale by transition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 420),
                repeatMode = RepeatMode.Reverse
            ),
            label = "syncedTimerScale"
        )
        animatedScale
    } else {
        1.0f
    }

    Surface(
        shape = shape,
        color = containerColor,
        modifier = modifier
            .graphicsLayer {
                scaleX = pulseScale
                scaleY = pulseScale
            }
            .semantics(mergeDescendants = true) {}
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Timer,
                contentDescription = null,
                modifier = Modifier.size(iconSizeDp.dp),
                tint = contentColor
            )
            Text(
                text = "${PersianDigits.format(remainingSec)}$unitSuffix",
                style = textStyle,
                color = contentColor
            )
        }
    }
}

/**
 * نوار پیشرفت خطی تایمر با تغییر نرم رنگ به قرمز در ۳ ثانیه پایانی.
 */
@Composable
fun SyncedCountdownProgressBar(
    remainingMs: Long?,
    totalDurationMs: Long?,
    urgentThresholdSec: Int = 3,
    normalColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    if (remainingMs == null || totalDurationMs == null || totalDurationMs <= 0L) return
    val remainingSec = ((remainingMs + 999L) / 1_000L).toInt().coerceAtLeast(0)
    val isUrgent = remainingSec <= urgentThresholdSec
    val rawProgress = (remainingMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 180),
        label = "syncedTimerBarProgress"
    )
    val barColor by animateColorAsState(
        targetValue = if (isUrgent) MaterialTheme.colorScheme.error else normalColor,
        animationSpec = tween(durationMillis = 280),
        label = "syncedTimerBarColor"
    )
    LinearProgressIndicator(
        progress = { animatedProgress },
        color = barColor,
        trackColor = barColor.copy(alpha = 0.22f),
        strokeCap = StrokeCap.Round,
        modifier = modifier.fillMaxWidth()
    )
}
