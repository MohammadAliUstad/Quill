package com.yugentech.quill.ui.tabs.settingsScreen.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.yugentech.quill.ui.common.glow.LocalGlow

/**
 * An avatar in a circle. The circle is pale in the dark too, as the figures are drawn in black. The
 * drawings are tall portraits with space around the figure, so they're drawn larger than the circle
 * and nudged down.
 */
@Composable
internal fun AvatarCircle(avatarId: Int?, size: Dp, modifier: Modifier = Modifier) {
    val accent = LocalGlow.current.accent
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(lerp(accent, Color.White, 0.86f), lerp(accent, Color.White, 0.6f))))
    ) {
        // Its name is always written beside it, so it isn't read out as well
        Image(
            painter = painterResource((AvatarRepository.getAvatarById(avatarId) ?: AvatarRepository.getDefaultAvatar()).drawableRes),
            contentDescription = null,
            modifier = Modifier.offset(y = size * 0.06f).requiredSize(size * 1.38f)
        )
    }
}
