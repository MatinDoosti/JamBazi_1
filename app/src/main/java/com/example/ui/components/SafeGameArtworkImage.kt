package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.core.resources.AndroidDrawableResourceValidator

/**
 * نمایشگر ایمن تصویر کارت یا بنر بازی.
 * پیش از فراخوانی [painterResource] وجود معتبر منبع drawable را بررسی می‌کند تا در صورت
 * نامعتبر بودن شناسه منبع، به‌جای کرش برنامه، جایگزین استاندارد نمایش داده شود.
 */
@Composable
fun SafeGameArtworkImage(
    @DrawableRes cardImageRes: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    val isValidDrawable = remember(context, cardImageRes) {
        AndroidDrawableResourceValidator(context).isValidDrawable(cardImageRes)
    }

    if (isValidDrawable) {
        Image(
            painter = painterResource(id = cardImageRes),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier
                .background(MaterialTheme.colorScheme.primaryContainer)
                .semantics {
                    if (!contentDescription.isNullOrBlank()) {
                        this.contentDescription = contentDescription
                    }
                }
                .testTag("game_artwork_fallback"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Extension,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(36.dp)
            )
        }
    }
}
