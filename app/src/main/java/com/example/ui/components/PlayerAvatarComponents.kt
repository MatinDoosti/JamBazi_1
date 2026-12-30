package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.profile.PlayerAvatarCatalog
import com.example.ui.theme.LocalJamBaziIsDarkTheme
import com.example.core.profile.PlayerAvatarSpec

private fun iconForAvatarId(avatarId: String): ImageVector = when (avatarId) {
    "fox" -> Icons.Filled.Pets
    "owl" -> Icons.Filled.Visibility
    "rocket" -> Icons.Filled.RocketLaunch
    "crown" -> Icons.Filled.WorkspacePremium
    "gamepad" -> Icons.Filled.SportsEsports
    "palette" -> Icons.Filled.Palette
    "bolt" -> Icons.Filled.Bolt
    "music" -> Icons.Filled.MusicNote
    "smile" -> Icons.Filled.Mood
    else -> Icons.Filled.AutoAwesome
}

/**
 * نشان برداری سبک آواتار و قاب بازیکن برای نمایش در پروفایل، لابی و صندلی‌های بازی.
 */
@Composable
fun PlayerAvatarBadge(
    avatarToken: String?,
    displayName: String,
    modifier: Modifier = Modifier,
    fallbackSeed: String = displayName,
    size: Dp = 40.dp,
    isTurn: Boolean = false
) {
    val spec = PlayerAvatarSpec.fromAvatarToken(avatarToken, fallbackSeed = fallbackSeed)
    val avatar = PlayerAvatarCatalog.avatarFor(spec.avatarId)
    val frame = PlayerAvatarCatalog.frameFor(spec.frameId)
    val borderWidth = when {
        size <= 26.dp -> 2.dp
        isTurn -> 3.dp
        else -> 2.5.dp
    }
    val isDark = LocalJamBaziIsDarkTheme.current
    val frameBrush = Brush.linearGradient(
        colors = listOf(Color(frame.primaryColorHex), Color(frame.secondaryColorHex))
    )
    val baseAccent = Color(avatar.accentColorHex)
    val iconTint = if (isDark) lerp(baseAccent, Color.White, 0.36f) else baseAccent
    val fillTint = if (isDark) baseAccent.copy(alpha = 0.28f) else baseAccent.copy(alpha = 0.18f)

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(fillTint)
            .border(width = borderWidth, brush = frameBrush, shape = CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = iconForAvatarId(avatar.id),
            contentDescription = "${avatar.titleFa} - $displayName",
            tint = iconTint,
            modifier = Modifier.size(size * 0.56f)
        )
    }
}

/**
 * کارت انتخاب آواتار برداری و قاب پروفایل برای صفحات ساخت اتاق و پیوستن به اتاق.
 */
@Composable
fun PlayerAvatarPickerCard(
    selectedAvatarId: String,
    selectedFrameId: String,
    displayName: String,
    onSelectAvatar: (String) -> Unit,
    onSelectFrame: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentToken = PlayerAvatarSpec(selectedAvatarId, selectedFrameId).toAvatarToken()
    val currentAvatarTitle = PlayerAvatarCatalog.avatarFor(selectedAvatarId).titleFa
    val currentFrameTitle = PlayerAvatarCatalog.frameFor(selectedFrameId).titleFa

    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("avatar_picker_card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PlayerAvatarBadge(
                    avatarToken = currentToken,
                    displayName = displayName.ifBlank { "شما" },
                    size = 48.dp,
                    modifier = Modifier.testTag("avatar_preview_badge")
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "آواتار و قاب پروفایل",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "آواتار $currentAvatarTitle • قاب $currentFrameTitle",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val isDark = LocalJamBaziIsDarkTheme.current
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(start = 2.dp, end = 16.dp, top = 2.dp, bottom = 2.dp)
            ) {
                items(PlayerAvatarCatalog.avatars, key = { it.id }) { preset ->
                    val selected = preset.id == selectedAvatarId
                    val baseAccent = Color(preset.accentColorHex)
                    val iconTint = if (isDark) lerp(baseAccent, Color.White, 0.38f) else baseAccent
                    Surface(
                        shape = CircleShape,
                        color = if (selected) {
                            baseAccent.copy(alpha = if (isDark) 0.32f else 0.22f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        },
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) iconTint else MaterialTheme.colorScheme.outlineVariant,
                                shape = CircleShape
                            )
                            .clickable(role = Role.RadioButton) { onSelectAvatar(preset.id) }
                            .testTag("avatar_option_${preset.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = iconForAvatarId(preset.id),
                                contentDescription = preset.titleFa,
                                tint = iconTint,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(start = 2.dp, end = 16.dp)
            ) {
                items(PlayerAvatarCatalog.frames, key = { it.id }) { frame ->
                    val selected = frame.id == selectedFrameId
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectFrame(frame.id) },
                        modifier = Modifier.testTag("frame_option_${frame.id}"),
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                Color(frame.primaryColorHex),
                                                Color(frame.secondaryColorHex)
                                            )
                                        )
                                    )
                            )
                        },
                        label = {
                            Text(
                                text = frame.titleFa,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1
                            )
                        }
                    )
                }
            }
        }
    }
}
