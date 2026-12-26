package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.ChaharBargTableStyle

/**
 * نگاشت قطعی شناسه بازی به نام منبع پس‌زمینه تمام‌صفحه در `drawable-nodpi`.
 */
fun gameBackdropResName(gameId: String): String? = when (gameId) {
    "haft_khabis" -> "bg_chahar_barg_crimson_carpet"
    "uno" -> "bg_game_uno"
    "chahar_barg" -> "bg_game_chahar_barg"
    "hokm" -> "bg_chahar_barg_crimson_carpet"
    "yogi" -> "bg_game_yogi"
    "khafashi" -> "bg_game_khafashi"
    "dots_and_boxes" -> "bg_game_dots_and_boxes"
    "mensch" -> "bg_game_mensch"
    "esm_famil" -> "bg_game_esm_famil"
    "codenames" -> "bg_game_codenames"
    "spy" -> "bg_game_spy"
    "pantomime" -> "bg_card_pantomime"
    "snakes_and_ladders" -> "bg_card_snakes_and_ladders"
    "sher_yadet_nare" -> "bg_card_sher_yadet_nare"
    "tajer_shahr" -> "bg_card_tajer_shahr"
    "chess" -> "bg_card_chess"
    "battleship" -> "bg_card_battleship"
    "football" -> "bg_card_football"
    "bluff" -> "bg_card_bluff"
    "trivia" -> "bg_card_trivia"
    "gol_ya_pooch" -> "bg_card_gol_ya_pooch"
    "daberna" -> "bg_card_daberna"
    "kahroba" -> "bg_card_kahroba"
    else -> null
}

/**
 * نگاشت شناسه بازی به شناسه Drawable پس‌زمینه تمام‌صفحه.
 */
@DrawableRes
fun gameBackdropDrawableRes(gameId: String): Int? = when (gameId) {
    "haft_khabis" -> R.drawable.bg_chahar_barg_crimson_carpet
    "uno" -> R.drawable.bg_game_uno
    "chahar_barg" -> R.drawable.bg_game_chahar_barg
    "hokm" -> R.drawable.bg_chahar_barg_crimson_carpet
    "yogi" -> R.drawable.bg_game_yogi
    "khafashi" -> R.drawable.bg_game_khafashi
    "dots_and_boxes" -> R.drawable.bg_game_dots_and_boxes
    "mensch" -> R.drawable.bg_game_mensch
    "esm_famil" -> R.drawable.bg_game_esm_famil
    "codenames" -> R.drawable.bg_game_codenames
    "spy" -> R.drawable.bg_game_spy
    "pantomime" -> R.drawable.bg_card_pantomime
    "snakes_and_ladders" -> R.drawable.bg_card_snakes_and_ladders
    "sher_yadet_nare" -> R.drawable.bg_card_sher_yadet_nare
    "tajer_shahr" -> R.drawable.bg_card_tajer_shahr
    "chess" -> R.drawable.bg_card_chess
    "battleship" -> R.drawable.bg_card_battleship
    "football" -> R.drawable.bg_card_football
    "bluff" -> R.drawable.bg_card_bluff
    "trivia" -> R.drawable.bg_card_trivia
    "gol_ya_pooch" -> R.drawable.bg_card_gol_ya_pooch
    "daberna" -> R.drawable.bg_card_daberna
    "kahroba" -> R.drawable.bg_card_kahroba
    else -> null
}

/**
 * پوسته پس‌زمینه تمام‌صفحه برای هر ۹ بازی با حجاب خوانایی متناسب با تم روشن/تاریک.
 * در محیط‌های آزمون یا نبود منبع، بدون خطا به پس‌زمینه عادی تم بازمی‌گردد.
 */
@Composable
fun GameBackdropScaffold(
    gameId: String,
    modifier: Modifier = Modifier,
    ambientTintColor: Color? = null,
    chaharBargTableStyle: ChaharBargTableStyle? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val context = LocalContext.current
    val resolvedTableStyle = if (gameId == "chahar_barg" || gameId == "hokm" || gameId == "haft_khabis") {
        chaharBargTableStyle ?: LocalChaharBargTableStyle.current
    } else {
        null
    }
    val drawableRes = remember(gameId, resolvedTableStyle) {
        when (resolvedTableStyle) {
            ChaharBargTableStyle.CRIMSON_CARPET -> R.drawable.bg_chahar_barg_crimson_carpet
            ChaharBargTableStyle.NAVY_TERMEH -> R.drawable.bg_game_chahar_barg
            ChaharBargTableStyle.VELVET_BURGUNDY -> R.drawable.bg_game_haft_khabis
            ChaharBargTableStyle.EMERALD_CLASSIC -> null
            null -> gameBackdropDrawableRes(gameId)
        }
    }
    val hasValidResource = remember(context, drawableRes) {
        drawableRes != null && runCatching {
            context.resources.getResourceName(drawableRes)
        }.isSuccess
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("game_backdrop_$gameId")
    ) {
        when {
            resolvedTableStyle == ChaharBargTableStyle.EMERALD_CLASSIC -> {
                PersianCarpetProceduralBackdrop(isCrimson = false)
            }
            hasValidResource && drawableRes != null -> {
                Image(
                    painter = painterResource(id = drawableRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                if (resolvedTableStyle != ChaharBargTableStyle.CRIMSON_CARPET) {
                    val scrimColors = when {
                        resolvedTableStyle == ChaharBargTableStyle.VELVET_BURGUNDY -> listOf(
                            Color(0x99350918),
                            Color(0x664A0D22),
                            Color(0xA6240610)
                        )
                        resolvedTableStyle == ChaharBargTableStyle.NAVY_TERMEH -> listOf(
                            Color(0x70081226),
                            Color(0x300C1933),
                            Color(0x70060E1F)
                        )
                        isDark -> listOf(
                            Color(0xB8080D18),
                            Color(0x780B1222),
                            Color(0xB0070C17)
                        )
                        else -> listOf(
                            Color(0xD4F8F5EE),
                            Color(0xA6F7F3EA),
                            Color(0xCCF6F2E7)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(Brush.verticalGradient(scrimColors))
                    )
                }
            }
            resolvedTableStyle == ChaharBargTableStyle.CRIMSON_CARPET -> {
                PersianCarpetProceduralBackdrop(isCrimson = true)
            }
            else -> {
                val fallbackBg = when (resolvedTableStyle) {
                    ChaharBargTableStyle.VELVET_BURGUNDY -> Color(0xFF390B1C)
                    ChaharBargTableStyle.NAVY_TERMEH -> Color(0xFF0C1833)
                    else -> if (isDark) Color(0xFF0E1526) else Color(0xFFF9F7F2)
                }
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(fallbackBg)
                )
            }
        }

        if (ambientTintColor != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                ambientTintColor.copy(alpha = if (isDark) 0.16f else 0.10f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        content()
    }
}

@Composable
private fun PersianCarpetProceduralBackdrop(isCrimson: Boolean) {
    val outer = if (isCrimson) Color(0xFF3E0810) else Color(0xFF072217)
    val mid = if (isCrimson) Color(0xFF6B101C) else Color(0xFF0E452F)
    val inner = if (isCrimson) Color(0xFF831424) else Color(0xFF13593D)
    val gold = Color(0xFFD6B05C)
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 2f || h <= 2f) return@Canvas
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(inner, mid, outer),
                center = Offset(w * 0.5f, h * 0.48f),
                radius = maxOf(w, h) * 0.72f
            )
        )
        val margin1 = 10.dp.toPx()
        val margin2 = 18.dp.toPx()
        drawRoundRect(
            color = gold.copy(alpha = 0.28f),
            topLeft = Offset(margin1, margin1),
            size = Size((w - margin1 * 2).coerceAtLeast(1f), (h - margin1 * 2).coerceAtLeast(1f)),
            cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
            style = Stroke(width = 2.dp.toPx())
        )
        drawRoundRect(
            color = gold.copy(alpha = 0.16f),
            topLeft = Offset(margin2, margin2),
            size = Size((w - margin2 * 2).coerceAtLeast(1f), (h - margin2 * 2).coerceAtLeast(1f)),
            cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
            style = Stroke(width = 1.dp.toPx())
        )
        val center = Offset(w * 0.5f, h * 0.48f)
        val ringR = minOf(w, h) * 0.28f
        drawCircle(
            color = gold.copy(alpha = 0.14f),
            radius = ringR,
            center = center,
            style = Stroke(width = 1.5.dp.toPx())
        )
        drawCircle(
            color = gold.copy(alpha = 0.10f),
            radius = ringR * 0.74f,
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )
    }
}
